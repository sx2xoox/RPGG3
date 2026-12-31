'use strict';
const $ = (id) => document.getElementById(id);
const mb = (n) => (n / 2 ** 20 < 10 ? (n / 2 ** 20).toFixed(1) : Math.round(n / 2 ** 20)).toString();

const BUTTON = {
  busy: ['잠시만 기다려 주세요', '확인 중'],
  progress: ['창을 닫지 마세요', '설치 중'],
  install: ['처음 한 번만 받습니다', '설치하고 시작'],
  update: ['달라진 파일만 받습니다', '업데이트하고 시작'],
  ready: ['준비 완료', '시작'],
  opened: ['창이 안 보이면 다시 누르세요', '다시 열기'],
  'no-launcher': ['설치하고 한 번 실행한 뒤 돌아오세요', '마인크래프트 받기'],
  error: ['', '다시 시도'],
};
let kind = 'busy';

function show(s) {
  kind = s.kind;
  $('label').textContent = s.label;
  $('status').classList.toggle('wrong', kind === 'error' || kind === 'no-launcher');
  const moving = kind === 'progress' && s.total > 0, part = moving ? Math.min(1, s.done / s.total) : kind === 'ready' || kind === 'opened' ? 1 : 0;
  $('amount').textContent = moving ? `${Math.floor(part * 100)}% (${mb(s.done)} / ${mb(s.total)}MB)` : s.size ? `${mb(s.size)}MB` : '';
  $('bar').classList.toggle('run', moving);
  $('bar').children[0].style.width = `${part * 100}%`;
  $('bar').children[1].style.left = `${part * 100}%`;
  const [small, big] = BUTTON[kind], play = $('play');
  play.children[0].textContent = small;
  play.children[0].hidden = !small;
  play.children[1].textContent = big;
  play.disabled = kind === 'busy' || kind === 'progress';
  $('version').textContent = s.version ? `게임 ${s.version}${s.minecraft ? ` · 마인크래프트 ${s.minecraft}` : ''}` : '';
}

function news(list) {
  const box = $('news'), fresh = Date.now() - 7 * 864e5;
  box.replaceChildren();
  if (!list.length) {
    const none = document.createElement('span');
    none.className = 'none';
    none.textContent = '아직 올라온 공지가 없습니다.';
    box.append(none);
  }
  for (const n of list) {
    const b = document.createElement('button'), t = document.createElement('time'), title = document.createElement('strong'), body = document.createElement('p');
    t.dateTime = n.date;
    t.append(n.date.slice(5).replace('-', '.'));
    if (Date.parse(n.date) > fresh) {
      const tag = document.createElement('em');
      tag.textContent = '새 글';
      t.append(tag);
    }
    title.textContent = n.title;
    body.textContent = n.body || '';
    b.setAttribute('aria-expanded', 'false');
    b.append(t, title, body);
    b.onclick = () => b.setAttribute('aria-expanded', String(b.getAttribute('aria-expanded') !== 'true'));
    box.append(b);
  }
}

async function server(address) {
  const chip = $('server');
  chip.hidden = !address;
  if (!address) return;
  const r = await window.rift.server();
  chip.classList.toggle('off', !r);
  chip.lastElementChild.textContent = r ? `접속 ${r.online}명` : '서버 꺼짐';
}

function panel(settings) {
  $('settings').hidden = !settings;
  $('news').hidden = settings;
  $('side').textContent = settings ? '설정' : '공지';
  $('gear').lastElementChild.textContent = settings ? '공지' : '설정';
}

$('play').onclick = () => (kind === 'no-launcher' ? window.rift.link('minecraft') : window.rift.play());
$('gear').onclick = () => panel($('settings').hidden);
$('support').onclick = () => window.rift.link('support');
$('community').onclick = () => window.rift.link('community');
$('folder').onclick = () => window.rift.folder();
$('verify').onclick = () => window.rift.check();
$('memory').oninput = () => ($('gb').textContent = `${$('memory').value}GB`);
$('settings').onsubmit = async (e) => {
  e.preventDefault();
  const r = await window.rift.save({ memory: +$('memory').value, server: $('address').value });
  $('wrong').textContent = r.error || '';
  if (r.error) return;
  panel(false);
  server(r.settings.server);
};
for (const b of document.querySelectorAll('[data-window]')) b.onclick = () => window.rift.window(b.dataset.window);
// 마인크래프트를 깔고 돌아왔을 때 바로 알아차린다
window.addEventListener('focus', () => kind === 'no-launcher' && window.rift.check());

window.rift.onState(show);
show({ kind: 'busy', label: '새 버전 확인 중' });
window.rift.start().then((s) => {
  $('app').textContent = s.app;
  $('community').hidden = !s.community;
  $('support').hidden = !s.support;
  $('memory').max = s.maxMemory;
  $('memory').value = s.settings.memory;
  $('memory').oninput();
  $('address').value = s.settings.server;
  server(s.settings.server);
  setInterval(() => server($('server').hidden ? '' : 'on'), 60000);
});
window.rift.news().then(news);
