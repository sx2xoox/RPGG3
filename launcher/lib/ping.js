'use strict';
const net = require('node:net');

function varint(n) {
  const out = [];
  do {
    let b = n & 0x7f;
    n >>>= 7;
    if (n) b |= 0x80;
    out.push(b);
  } while (n);
  return Buffer.from(out);
}

function readVarint(buf, at) {
  let n = 0;
  for (let i = 0; i < 5; i++) {
    if (at + i >= buf.length) return null;
    const b = buf[at + i];
    n |= (b & 0x7f) << (7 * i);
    if (!(b & 0x80)) return [n, at + i + 1];
  }
  throw new Error('varint');
}

function packet(...parts) {
  const body = Buffer.concat(parts);
  return Buffer.concat([varint(body.length), body]);
}

/** "주소" 또는 "주소:포트". 형식이 틀리면 null. */
function parse(text) {
  const m = /^([a-zA-Z0-9.-]{1,253})(?::(\d{1,5}))?$/.exec((text || '').trim());
  if (!m || (m[2] && (+m[2] < 1 || +m[2] > 65535))) return null;
  return { host: m[1], port: m[2] ? +m[2] : 25565 };
}

/** 서버 목록에 뜨는 것과 같은 방법으로 접속 인원을 묻는다. 답이 없으면 null. */
function ping(address, timeout = 4000) {
  const to = parse(address);
  if (!to) return Promise.resolve(null);
  return new Promise((resolve) => {
    let buf = Buffer.alloc(0);
    const s = net.connect(to.port, to.host), end = (v) => {
      s.destroy();
      resolve(v);
    };
    s.setTimeout(timeout, () => end(null));
    s.on('error', () => end(null));
    s.on('close', () => resolve(null));
    s.on('connect', () => {
      const host = Buffer.from(to.host), port = Buffer.alloc(2);
      port.writeUInt16BE(to.port);
      s.write(Buffer.concat([packet(varint(0), varint(0), varint(host.length), host, port, varint(1)), packet(varint(0))]));
    });
    s.on('data', (d) => {
      buf = Buffer.concat([buf, d]);
      try {
        if (buf.length > 1 << 20) return end(null);
        const len = readVarint(buf, 0);
        if (!len || buf.length < len[1] + len[0]) return;
        const id = readVarint(buf, len[1]), size = readVarint(buf, id[1]);
        const j = JSON.parse(buf.subarray(size[1], size[1] + size[0]).toString('utf8'));
        end({ online: j.players?.online ?? 0, max: j.players?.max ?? 0 });
      } catch {
        end(null);
      }
    });
  });
}

module.exports = { ping, parse, varint };
