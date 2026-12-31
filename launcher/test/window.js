'use strict';
/** 실제 창을 띄워 설치부터 실행까지 눌러 보고 사진을 찍는다. node test/window.js [사진 폴더] */
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
let _electron;
try {
  ({ _electron } = require('playwright'));
} catch {
  ({ _electron } = require('playwright-core'));
}
const { site, game } = require('./fake');

(async () => {
  const out = process.argv[2] || path.join(__dirname, '..', 'dist', 'shots'), dir = fs.mkdtempSync(path.join(os.tmpdir(), 'rift-window-')), minecraft = path.join(dir, '.minecraft');
  fs.mkdirSync(out, { recursive: true });
  fs.mkdirSync(minecraft);
  const s = await site({ 'mods/rift.jar': Buffer.alloc(6e6, 'a'), 'mods/fabric-api.jar': Buffer.alloc(2e6, 'b') }, { slow: 12 }), g = await game(3);
  s.state.news = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'news.json')));
  const mark = path.join(dir, 'opened'), fake = path.join(dir, 'minecraft-launcher');
  const windows = process.platform === 'win32';
  fs.writeFileSync(fake, `#!/bin/sh\ntouch "${mark}"\n`, { mode: 0o755 });
  const { NODE_OPTIONS: _n, ...env } = process.env;
  const app = await _electron.launch({
    executablePath: require('electron'), args: ['--no-sandbox', '--force-device-scale-factor=2', path.join(__dirname, '..')],
    env: { ...env, RIFT_MANIFEST: `${s.url}/manifest.json`, RIFT_NEWS: `${s.url}/news.json`, RIFT_SERVER: g.address, RIFT_DATA: path.join(dir, 'data'), RIFT_MINECRAFT: minecraft, RIFT_OPEN: windows ? 'where.exe' : fake, RIFT_FABRIC: s.url },
  });
  const w = await app.firstWindow(), wrong = [];
  w.on('pageerror', (e) => wrong.push(String(e)));
  w.on('console', (m) => m.type() === 'error' && wrong.push(m.text()));
  const shot = (n) => w.screenshot({ path: path.join(out, `launcher_${n}.png`) }), button = (t) => w.waitForFunction((x) => document.querySelector('#play strong').textContent === x, t, { timeout: 15000 });
  const check = (what, ok) => {
    assert.ok(ok, what);
    console.log('통과', what);
  };
  try {
    await button('마인크래프트 받기');
    check('마인크래프트 런처가 없으면 안내한다', true);
    await shot('missing');
    fs.writeFileSync(path.join(minecraft, 'launcher_profiles.json'), '{"profiles":{}}');
    await w.evaluate(() => window.dispatchEvent(new Event('focus')));
    await button('설치하고 시작');
    check('설치하고 돌아오면 알아차린다', true);
    check('접속 인원', (await w.textContent('#server')).trim() === '접속 3명');
    await w.click('#news button');
    await shot('install');
    await w.click('#news button');
    await w.click('#play');
    await w.waitForFunction(() => parseInt(document.querySelector('#amount').textContent) > 45);
    check('받는 동안 단추가 잠긴다', await w.isDisabled('#play'));
    await shot('progress');
    await button('다시 열기');
    check('설치가 끝나면 마인크래프트 런처를 연다', windows || fs.existsSync(mark));
    check('RIFT 프로필', JSON.parse(fs.readFileSync(path.join(minecraft, 'launcher_profiles.json'))).profiles.rift.lastVersionId === 'RIFT-26.4.1');
    await shot('opened');
    await w.click('#gear');
    await w.fill('#address', '잘못된 주소');
    await w.click('#settings .main');
    check('잘못된 주소는 저장하지 않는다', (await w.textContent('#wrong')).includes('주소는'));
    await shot('settings');
    await w.fill('#address', '');
    await w.click('#verify');
    await button('시작');
    await w.click('#settings .main');
    await w.waitForSelector('#settings', { state: 'hidden' });
    check('서버를 비우면 접속 표시가 사라진다', await w.isHidden('#server'));
    await shot('ready');
    await s.close();
    await w.evaluate(() => window.rift.check());
    await w.waitForFunction(() => document.querySelector('#label').textContent.startsWith('오프라인'));
    check('연결이 끊겨도 설치된 버전으로 시작할 수 있다', !(await w.isDisabled('#play')));
    const over = await w.evaluate(() => [...document.querySelectorAll('button,h1,h2,#label,#amount,#version,#tag')].filter((e) => e.offsetParent && e.scrollWidth > e.clientWidth + 1).map((e) => e.textContent));
    check(`넘치는 글자 없음 ${over}`, !over.length);
    check(`오류 없음 ${wrong}`, !wrong.length);
  } catch (e) {
    await shot('failed').catch(() => {});
    throw e;
  } finally {
    await app.close();
    g.close();
    if (fs.existsSync(dir)) fs.rmSync(dir, { recursive: true, force: true });
  }
})().then(() => process.exit(0), (e) => {
  console.error('실패', e.message);
  process.exit(1);
});
