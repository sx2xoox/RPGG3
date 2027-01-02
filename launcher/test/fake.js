'use strict';
const crypto = require('node:crypto');
const http = require('node:http');
const net = require('node:net');
const { varint } = require('../lib/ping');

const FABRIC = { id: 'fabric-loader-0.20.1-26.4.1', inheritsFrom: '26.4.1', type: 'release', mainClass: 'net.fabricmc.loader.impl.launch.knot.KnotClient', arguments: { game: [], jvm: ['-DFabricMcEmu= x '] }, libraries: [] };

/** 배포 서버 흉내: 파일, 배포 목록, 패브릭 정보, 공지. slow 는 덩어리 사이의 밀리초. */
async function site(files, { version = '0.1.0', slow = 0 } = {}) {
  const hits = [], state = { files, version, broken: null };
  const s = http.createServer(async (q, r) => {
    hits.push(q.url);
    const base = `http://127.0.0.1:${s.address().port}`, name = q.url.slice(6);
    if (q.url === '/manifest.json') {
      const list = Object.entries(state.files).map(([path, b]) => ({ path, url: `${base}/file/${path}`, size: b.length, sha256: crypto.createHash('sha256').update(b).digest('hex') }));
      return r.end(JSON.stringify({ version: state.version, minecraft: '26.4.1', loader: '0.20.1', files: list }));
    }
    if (q.url.startsWith('/v2/versions/loader/26.4.1/0.20.1/')) return r.end(JSON.stringify(FABRIC));
    if (q.url === '/news.json') return r.end(JSON.stringify(state.news || []));
    if (q.url.startsWith('/file/') && state.files[name]) {
      const b = state.broken === name ? Buffer.alloc(state.files[name].length, 1) : state.files[name];
      for (let i = 0; i < b.length; i += 65536) {
        r.write(b.subarray(i, i + 65536));
        if (slow) await new Promise((d) => setTimeout(d, slow));
      }
      return r.end();
    }
    r.statusCode = 404;
    r.end();
  });
  await new Promise((d) => s.listen(0, '127.0.0.1', d));
  return { url: `http://127.0.0.1:${s.address().port}`, hits, state, close: () => new Promise((d) => { s.closeAllConnections(); s.close(d); }) };
}

/** 접속 인원을 묻는 질문에만 답하는 마인크래프트 서버 흉내. 답을 두 조각으로 나눠 보낸다. */
async function game(online) {
  const s = net.createServer((c) => {
    c.on('error', () => {});
    c.once('data', () => {
      const j = Buffer.from(JSON.stringify({ description: '가나다'.repeat(60), players: { online, max: 20 } })), body = Buffer.concat([varint(0), varint(j.length), j]), all = Buffer.concat([varint(body.length), body]);
      c.write(all.subarray(0, 40));
      setTimeout(() => c.write(all.subarray(40)), 30);
    });
  });
  await new Promise((d) => s.listen(0, '127.0.0.1', d));
  return { address: `127.0.0.1:${s.address().port}`, close: () => s.close() };
}

module.exports = { site, game };
