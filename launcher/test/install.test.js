'use strict';
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { test } = require('node:test');
const { install, pending, checkManifest, getJson } = require('../lib/install');
const { ping, parse } = require('../lib/ping');
const { commands } = require('../lib/open');
const { minecraftDir } = require('../lib/paths');
const { site, game } = require('./fake');

function folders(t) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'rift-launcher-')), minecraft = path.join(dir, '.minecraft'), gameDir = path.join(dir, 'game');
  t.after(() => fs.rmSync(dir, { recursive: true, force: true }));
  fs.mkdirSync(minecraft);
  fs.writeFileSync(path.join(minecraft, 'launcher_profiles.json'), JSON.stringify({ profiles: { mine: { name: '내 프로필', lastVersionId: 'latest-release' } }, settings: { keepLauncherOpen: true }, version: 6 }));
  return { minecraft, gameDir };
}
const A = Buffer.alloc(200000, 'a'), B = Buffer.alloc(90000, 'b');

test('처음 설치: 파일, 버전, 프로필이 생기고 다른 프로필은 그대로다', async (t) => {
  const s = await site({ 'mods/rift.jar': A, 'mods/fabric-api.jar': B }), f = folders(t), seen = [];
  t.after(s.close);
  const manifest = await getJson(`${s.url}/manifest.json`, '목록을');
  const r = await install({ manifest, ...f, memory: 5, server: 'play.example.com', fabricMeta: s.url, progress: (p) => seen.push(p) });
  assert.equal(r.downloaded, 2);
  assert.deepEqual(fs.readFileSync(path.join(f.gameDir, 'mods/rift.jar')), A);
  const v = JSON.parse(fs.readFileSync(path.join(f.minecraft, 'versions/RIFT-26.4.1/RIFT-26.4.1.json')));
  assert.equal(v.id, 'RIFT-26.4.1');
  assert.equal(v.inheritsFrom, '26.4.1');
  assert.deepEqual(v.arguments.game, ['--quickPlayMultiplayer', 'play.example.com']);
  const p = JSON.parse(fs.readFileSync(path.join(f.minecraft, 'launcher_profiles.json')));
  assert.equal(p.profiles.mine.name, '내 프로필');
  assert.equal(p.settings.keepLauncherOpen, true);
  assert.equal(p.profiles.rift.gameDir, f.gameDir);
  assert.equal(p.profiles.rift.javaArgs, '-Xmx5G');
  assert.ok(seen.some((x) => x.done > 0 && x.done < x.total));
  assert.equal(seen.at(-1).done, 290000);
  assert.deepEqual(await pending(manifest, f.gameDir), []);
});

test('업데이트: 달라진 파일만 받고, 빠진 모드는 지우고, 직접 넣은 모드는 남긴다', async (t) => {
  const s = await site({ 'mods/rift.jar': A, 'mods/old.jar': B }), f = folders(t);
  t.after(s.close);
  const go = async () => install({ manifest: await getJson(`${s.url}/manifest.json`, '목록을'), ...f, memory: 4, server: '', fabricMeta: s.url });
  await go();
  fs.writeFileSync(path.join(f.gameDir, 'mods/mine.jar'), 'x');
  s.state.files = { 'mods/rift.jar': A, 'mods/new.jar': B };
  s.hits.length = 0;
  assert.equal((await go()).downloaded, 1);
  assert.deepEqual(s.hits.filter((h) => h.startsWith('/file/')), ['/file/mods/new.jar']);
  assert.deepEqual(fs.readdirSync(path.join(f.gameDir, 'mods')).sort(), ['mine.jar', 'new.jar', 'rift.jar']);
  fs.writeFileSync(path.join(f.gameDir, 'mods/rift.jar'), '깨진 파일');
  assert.equal((await go()).downloaded, 1);
  assert.deepEqual(fs.readFileSync(path.join(f.gameDir, 'mods/rift.jar')), A);
});

test('손상된 파일은 설치하지 않는다', async (t) => {
  const s = await site({ 'mods/rift.jar': A }), f = folders(t);
  t.after(s.close);
  s.state.broken = 'mods/rift.jar';
  await assert.rejects(install({ manifest: await getJson(`${s.url}/manifest.json`, '목록을'), ...f, memory: 4, fabricMeta: s.url }), { code: 'corrupt' });
  assert.deepEqual(fs.readdirSync(path.join(f.gameDir, 'mods')), []);
  assert.equal(JSON.parse(fs.readFileSync(path.join(f.minecraft, 'launcher_profiles.json'))).profiles.rift, undefined);
});

test('마인크래프트 런처가 없으면 받기 전에 알린다', async (t) => {
  const s = await site({ 'mods/rift.jar': A }), f = folders(t);
  t.after(s.close);
  fs.rmSync(path.join(f.minecraft, 'launcher_profiles.json'));
  await assert.rejects(install({ manifest: await getJson(`${s.url}/manifest.json`, '목록을'), ...f, memory: 4, fabricMeta: s.url }), { code: 'no-launcher' });
  assert.ok(!fs.existsSync(f.gameDir));
});

test('배포 목록은 정해진 폴더 밖에 쓸 수 없다', () => {
  const ok = { path: 'mods/a.jar', url: 'https://example.com/a', size: 1, sha256: 'a'.repeat(64) }, m = (f) => ({ version: '1', minecraft: '26.4.1', loader: '0.20.1', files: [{ ...ok, ...f }] });
  checkManifest(m({}));
  for (const p of ['../a.jar', 'mods/../../a.jar', '/etc/a', 'C:\\a', 'mods/..', 'saves/a', 'mods\\a']) assert.throws(() => checkManifest(m({ path: p })), { code: 'manifest' }, p);
  assert.throws(() => checkManifest(m({ url: 'file:///etc/passwd' })), { code: 'manifest' });
  assert.throws(() => checkManifest({ ...m({}), minecraft: '../x' }), { code: 'manifest' });
});

test('배포가 아직 없을 때와 연결이 안 될 때를 구분한다', async (t) => {
  const s = await site({});
  await assert.rejects(getJson(`${s.url}/none`, '목록을'), { code: 'missing' });
  await s.close();
  await assert.rejects(getJson(`${s.url}/none`, '목록을'), { code: 'offline' });
});

test('서버 접속 인원', async (t) => {
  const g = await game(7);
  assert.deepEqual(await ping(g.address), { online: 7, max: 20 });
  g.close();
  assert.equal(await ping('127.0.0.1:1', 500), null);
  assert.equal(await ping('', 500), null);
  assert.deepEqual(parse(' play.example.com:25570 '), { host: 'play.example.com', port: 25570 });
  for (const a of ['a b', 'x:99999', 'http://x', 'x:0', '--demo x']) assert.equal(parse(a), null, a);
});

test('운영체제마다 마인크래프트 폴더와 여는 방법', () => {
  assert.equal(minecraftDir({ APPDATA: '/x/Roaming' }, 'win32', '/h'), path.join('/x/Roaming', '.minecraft'));
  assert.equal(minecraftDir({}, 'darwin', '/h'), path.join('/h', 'Library', 'Application Support', 'minecraft'));
  assert.equal(commands('win32', { ProgramFiles: 'C:\\Program Files' }).at(-1).file, 'explorer.exe');
  assert.equal(commands('darwin', {})[0].file, 'open');
});
