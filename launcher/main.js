'use strict';
const { app, BrowserWindow, ipcMain, shell } = require('electron');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { install, pending, checkManifest, versionId, getJson } = require('./lib/install');
const { minecraftDir, profileFiles } = require('./lib/paths');
const { ping, parse } = require('./lib/ping');
const { openMinecraft } = require('./lib/open');

const config = { ...require('./config.json') };
// 시험할 때만 주소를 바꾼다. 설치된 런처에서는 듣지 않는다.
if (!app.isPackaged) {
  for (const k of ['manifest', 'news', 'server']) config[k] = process.env[`RIFT_${k.toUpperCase()}`] || config[k];
  if (process.env.RIFT_DATA) app.setPath('userData', process.env.RIFT_DATA);
}
const minecraft = (!app.isPackaged && process.env.RIFT_MINECRAFT) || minecraftDir();
const data = app.getPath('userData'), gameDir = path.join(data, 'game');
const settingsFile = path.join(data, 'settings.json'), savedManifest = path.join(data, 'manifest.json');
const maxMemory = Math.max(4, Math.min(16, Math.floor(os.totalmem() / 2 ** 30) - 3));

let win, manifest = null, busy = false;

function read(file, otherwise) {
  try {
    return JSON.parse(fs.readFileSync(file, 'utf8'));
  } catch {
    return otherwise;
  }
}

function settings() {
  const s = read(settingsFile, {});
  const memory = Number.isInteger(s.memory) ? s.memory : Math.min(6, maxMemory);
  return { memory: Math.max(3, Math.min(maxMemory, memory)), server: typeof s.server === 'string' ? s.server : config.server };
}

function send(state) {
  if (win && !win.isDestroyed()) win.webContents.send('state', state);
}

function problem(e) {
  if (!e.code) console.error(e);
  return { kind: 'error', code: e.code || 'unknown', label: e.code ? e.message : '알 수 없는 문제가 생겼습니다. 다시 시도해 주세요.', version: manifest?.version };
}

/** 설치 상태를 살핀다: 새로 받을 것이 있는지, 바로 시작할 수 있는지. */
async function check() {
  if (busy) return;
  busy = true;
  send({ kind: 'busy', label: '새 버전 확인 중' });
  try {
    let offline = false;
    try {
      manifest = checkManifest(await getJson(config.manifest, '배포된 게임 파일을'));
    } catch (e) {
      manifest = read(savedManifest, null);
      if (!manifest) throw e;
      checkManifest(manifest);
      offline = true;
    }
    const todo = await pending(manifest, gameDir), size = todo.reduce((n, f) => n + f.size, 0);
    const ready = !todo.length && fs.existsSync(path.join(minecraft, 'versions', versionId(manifest), `${versionId(manifest)}.json`));
    if (!profileFiles(minecraft).length) send({ kind: 'no-launcher', label: '마인크래프트 런처가 필요합니다', version: manifest.version });
    else if (ready) send({ kind: 'ready', label: offline ? '오프라인 · 설치된 버전으로 시작' : '최신 버전', version: manifest.version, minecraft: manifest.minecraft });
    else send({ kind: fs.existsSync(savedManifest) ? 'update' : 'install', label: fs.existsSync(savedManifest) ? '새 버전이 있습니다' : '설치가 필요합니다', size, version: manifest.version, minecraft: manifest.minecraft });
  } catch (e) {
    send(problem(e));
  } finally {
    busy = false;
  }
}

async function play() {
  if (busy || !manifest) return check();
  busy = true;
  try {
    const s = settings(), icon = 'data:image/png;base64,' + fs.readFileSync(path.join(__dirname, 'res', 'icon.png')).toString('base64');
    let last = 0;
    await install({
      manifest, minecraft, gameDir, fabricMeta: (!app.isPackaged && process.env.RIFT_FABRIC) || undefined, memory: s.memory, server: s.server, icon,
      progress: (p) => {
        if (Date.now() - last < 60 && p.done < p.total) return;
        last = Date.now();
        send({ kind: 'progress', ...p, version: manifest.version, minecraft: manifest.minecraft });
      },
    });
    fs.writeFileSync(savedManifest, JSON.stringify(manifest));
    if (!(await openMinecraft(!app.isPackaged && process.env.RIFT_OPEN ? [{ file: process.env.RIFT_OPEN, args: [] }] : undefined))) {
      send({ kind: 'error', code: 'open', label: '마인크래프트 런처를 열지 못했습니다. 직접 열어 RIFT를 고르세요.', version: manifest.version });
    } else {
      send({ kind: 'opened', label: '열린 창에서 RIFT를 고르고 플레이를 누르세요', version: manifest.version, minecraft: manifest.minecraft });
    }
  } catch (e) {
    send(problem(e));
  } finally {
    busy = false;
  }
}

async function news() {
  const ok = (l) => Array.isArray(l) && l.every((n) => typeof n.title === 'string' && /^\d{4}-\d\d-\d\d$/.test(n.date));
  try {
    const l = await getJson(config.news, '공지를');
    if (ok(l)) return l.slice(0, 30);
  } catch {
    // 연결이 안 되면 런처에 든 공지를 보여 준다
  }
  return read(path.join(__dirname, 'news.json'), []);
}

function create() {
  win = new BrowserWindow({
    width: 1006, height: 570, minWidth: 900, minHeight: 540, frame: false, show: false, backgroundColor: '#141b22', title: 'RIFT', icon: path.join(__dirname, 'res', 'icon.png'),
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, sandbox: true, nodeIntegration: false },
  });
  win.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  win.webContents.on('will-navigate', (e) => e.preventDefault());
  win.once('ready-to-show', () => win.show());
  win.loadFile(path.join(__dirname, 'ui', 'index.html'));
}

function handlers() {
  ipcMain.handle('start', async () => {
    check();
    return { app: app.getVersion(), community: !!config.community, support: !!config.support, settings: settings(), maxMemory };
  });
  ipcMain.handle('news', news);
  ipcMain.handle('server', () => ping(settings().server));
  ipcMain.handle('play', play);
  ipcMain.handle('check', check);
  ipcMain.handle('save', (_e, s) => {
    const server = String(s.server || '').trim();
    if (server && !parse(server)) return { error: '주소는 play.example.com 또는 play.example.com:25565 처럼 적어 주세요.' };
    fs.mkdirSync(data, { recursive: true });
    fs.writeFileSync(settingsFile, JSON.stringify({ memory: Math.max(3, Math.min(maxMemory, Math.round(Number(s.memory)) || 4)), server }));
    return { settings: settings() };
  });
  ipcMain.handle('folder', () => {
    fs.mkdirSync(gameDir, { recursive: true });
    return shell.openPath(gameDir);
  });
  ipcMain.handle('link', (_e, name) => {
    const url = { community: config.community, support: config.support, minecraft: 'https://www.minecraft.net/download' }[name];
    if (url) shell.openExternal(url);
  });
  ipcMain.handle('window', (_e, what) => {
    if (what === 'min') win.minimize();
    else if (what === 'max') win.isMaximized() ? win.unmaximize() : win.maximize();
    else if (what === 'close') win.close();
  });
}

/** 런처 자신의 새 버전. 받아 두었다가 다음에 켤 때 바뀐다. */
function updateSelf() {
  if (!app.isPackaged) return;
  const { autoUpdater } = require('electron-updater');
  autoUpdater.checkForUpdatesAndNotify({ title: 'RIFT 런처', body: '새 버전을 받았습니다. 런처를 다시 켜면 적용됩니다.' }).catch(() => {});
}

if (!app.requestSingleInstanceLock()) {
  app.quit();
} else {
  app.on('second-instance', () => {
    if (win.isMinimized()) win.restore();
    win.focus();
  });
  app.on('window-all-closed', () => app.quit());
  app.whenReady().then(() => {
    handlers();
    create();
    updateSelf();
  });
}
