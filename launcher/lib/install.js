'use strict';
const crypto = require('node:crypto');
const fs = require('node:fs');
const fsp = require('node:fs/promises');
const path = require('node:path');
const { profileFiles } = require('./paths');

const PROFILE = 'rift';

class Problem extends Error {
  constructor(code, message) {
    super(message);
    this.code = code;
  }
}

async function getJson(url, what) {
  let r;
  try {
    r = await fetch(url, { signal: AbortSignal.timeout(15000), cache: 'no-store' });
  } catch {
    throw new Problem('offline', '인터넷에 연결할 수 없습니다.');
  }
  if (r.status === 404) throw new Problem('missing', `${what} 찾을 수 없습니다.`);
  if (!r.ok) throw new Problem('server', `${what} 받지 못했습니다. (${r.status})`);
  return r.json();
}

/** 배포 목록의 모양을 확인한다. 파일은 mods 등 정해진 폴더 안에만 놓을 수 있다. */
function checkManifest(m) {
  const bad = (why) => new Problem('manifest', `배포 목록이 올바르지 않습니다. (${why})`);
  if (!m || typeof m !== 'object') throw bad('형식');
  for (const k of ['version', 'minecraft', 'loader']) {
    if (typeof m[k] !== 'string' || !/^[\w.+-]+$/.test(m[k])) throw bad(k);
  }
  if (!Array.isArray(m.files) || !m.files.length) throw bad('files');
  for (const f of m.files) {
    if (typeof f.path !== 'string' || !/^(mods|config|resourcepacks)\/[\w.+-]+$/.test(f.path) || f.path.includes('..')) throw bad(f.path);
    if (!/^https?:\/\//.test(f.url) || !/^[0-9a-f]{64}$/.test(f.sha256) || !(f.size > 0)) throw bad(f.path);
  }
  return m;
}

async function sha256(file) {
  const h = crypto.createHash('sha256');
  try {
    for await (const b of fs.createReadStream(file)) h.update(b);
  } catch {
    return null;
  }
  return h.digest('hex');
}

/** 아직 없거나 달라진 파일만 고른다. */
async function pending(manifest, gameDir) {
  const out = [];
  for (const f of manifest.files) {
    if ((await sha256(path.join(gameDir, f.path))) !== f.sha256) out.push(f);
  }
  return out;
}

async function download(f, gameDir, onBytes) {
  const to = path.join(gameDir, f.path), part = to + '.part';
  await fsp.mkdir(path.dirname(to), { recursive: true });
  const h = crypto.createHash('sha256');
  let r;
  try {
    r = await fetch(f.url, { signal: AbortSignal.timeout(600000) });
  } catch {
    throw new Problem('offline', '내려받는 중에 연결이 끊겼습니다.');
  }
  if (!r.ok) throw new Problem('server', `${path.basename(f.path)} 파일을 받지 못했습니다. (${r.status})`);
  const out = await fsp.open(part, 'w');
  try {
    for await (const b of r.body) {
      h.update(b);
      await out.write(b);
      onBytes(b.length);
    }
  } catch {
    throw new Problem('offline', '내려받는 중에 연결이 끊겼습니다.');
  } finally {
    await out.close();
  }
  if (h.digest('hex') !== f.sha256) {
    await fsp.rm(part, { force: true });
    throw new Problem('corrupt', `${path.basename(f.path)} 파일이 손상되어 지웠습니다. 다시 시도해 주세요.`);
  }
  await fsp.rename(part, to);
}

/** 지난 버전에서 이 런처가 깔았던 모드만 지운다. 사용자가 넣은 파일은 건드리지 않는다. */
async function sweep(manifest, gameDir) {
  const list = path.join(gameDir, 'rift-files.json'), keep = new Set(manifest.files.map((f) => f.path));
  let old = [];
  try {
    old = JSON.parse(await fsp.readFile(list, 'utf8'));
  } catch {
    // 처음 설치
  }
  for (const p of old) {
    if (typeof p === 'string' && /^(mods|config|resourcepacks)\/[\w.+-]+$/.test(p) && !keep.has(p)) await fsp.rm(path.join(gameDir, p), { force: true });
  }
  await write(list, JSON.stringify([...keep]));
}

async function write(file, text) {
  await fsp.mkdir(path.dirname(file), { recursive: true });
  await fsp.writeFile(file + '.new', text);
  await fsp.rename(file + '.new', file);
}

function versionId(m) {
  return `RIFT-${m.minecraft}`;
}

/** 패브릭이 주는 실행 정보에 접속할 서버만 더한다. */
function versionJson(fabric, manifest, server) {
  const v = structuredClone(fabric);
  v.id = versionId(manifest);
  v.arguments = v.arguments || {};
  v.arguments.game = [...(v.arguments.game || [])];
  if (server) v.arguments.game.push('--quickPlayMultiplayer', server);
  return v;
}

/** 공식 런처에 RIFT 프로필을 더하거나 고친다. 다른 프로필은 그대로 둔다. */
async function addProfile(dir, manifest, gameDir, memory, icon) {
  const files = profileFiles(dir);
  if (!files.length) throw new Problem('no-launcher', '마인크래프트 런처를 설치하고 한 번 실행해 주세요.');
  for (const file of files) {
    const text = await fsp.readFile(file, 'utf8');
    let j;
    try {
      j = JSON.parse(text);
    } catch {
      throw new Problem('profiles', '마인크래프트 런처의 설정 파일을 읽을 수 없습니다.');
    }
    if (!fs.existsSync(file + '.rift-backup')) await fsp.writeFile(file + '.rift-backup', text);
    const now = new Date().toISOString();
    j.profiles = j.profiles || {};
    j.profiles[PROFILE] = {
      ...j.profiles[PROFILE], name: 'RIFT', type: 'custom', created: j.profiles[PROFILE]?.created || now, lastUsed: now,
      lastVersionId: versionId(manifest), gameDir, javaArgs: `-Xmx${memory}G`, ...(icon ? { icon } : {}),
    };
    await write(file, JSON.stringify(j, null, 2));
  }
}

/**
 * 설치 전체. progress({label, done, total}) 로 진행 상황을 알린다.
 * fabricMeta: 패브릭 메타 서버 주소(시험에서 바꾼다).
 */
async function install({ manifest, minecraft, gameDir, memory, server, icon, progress = () => {}, fabricMeta = 'https://meta.fabricmc.net' }) {
  checkManifest(manifest);
  if (!profileFiles(minecraft).length) throw new Problem('no-launcher', '마인크래프트 런처를 설치하고 한 번 실행해 주세요.');
  const todo = await pending(manifest, gameDir), total = todo.reduce((n, f) => n + f.size, 0);
  let done = 0;
  for (const f of todo) {
    await download(f, gameDir, (n) => progress({ label: '게임 파일 받는 중', done: (done += n), total }));
  }
  await sweep(manifest, gameDir);
  progress({ label: '실행 준비 중', done: total, total });
  const fabric = await getJson(`${fabricMeta}/v2/versions/loader/${encodeURIComponent(manifest.minecraft)}/${encodeURIComponent(manifest.loader)}/profile/json`, '패브릭 실행 정보를');
  const id = versionId(manifest);
  await write(path.join(minecraft, 'versions', id, `${id}.json`), JSON.stringify(versionJson(fabric, manifest, server), null, 2));
  await addProfile(minecraft, manifest, gameDir, memory, icon);
  return { downloaded: todo.length };
}

module.exports = { install, pending, checkManifest, versionJson, versionId, getJson, Problem };
