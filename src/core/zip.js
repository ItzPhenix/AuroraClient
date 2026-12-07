'use strict';
const fs = require('fs');
const fsp = fs.promises;
const path = require('path');
const zlib = require('zlib');
const { pipeline } = require('stream/promises');
const { Readable, Transform, Writable } = require('stream');

const MAX32 = 0xFFFFFFFF;
const STORED = /\.(png|jpe?g|gif|webp|ogg|mp3|jar|zip|gz|aurorasettings)$/i;

function dosTime(ms) {
  const d = new Date(ms); const y = Math.min(2107, Math.max(1980, d.getFullYear()));
  return [(d.getHours() << 11) | (d.getMinutes() << 5) | (d.getSeconds() >> 1), ((y - 1980) << 9) | ((d.getMonth() + 1) << 5) | d.getDate()];
}
const z64 = (vals) => {
  const b = Buffer.alloc(vals.length ? 4 + vals.length * 8 : 0);
  if (vals.length) { b.writeUInt16LE(1, 0); b.writeUInt16LE(vals.length * 8, 2); vals.forEach((v, i) => b.writeBigUInt64LE(BigInt(v), 4 + i * 8)); }
  return b;
};

async function create(target, entries, { onBytes, cancelled } = {}) {
  await fsp.mkdir(path.dirname(target), { recursive: true });
  const fh = await fsp.open(target, 'w');
  const central = []; let pos = 0; let raw = 0;
  const write = async (buf) => { await fh.write(buf, 0, buf.length, pos); pos += buf.length; };
  try {
    for (const e of entries) {
      if (cancelled?.()) throw new Error('cancelled');
      let st = null; let src = null;
      if (e.file) { try { st = await fsp.stat(e.file); src = await fsp.open(e.file, 'r'); } catch (err) { if (err.code === 'ENOENT') continue; throw err; } }
      const name = Buffer.from(e.name, 'utf8'); const big = (st?.size || 0) >= 0xF0000000; const method = STORED.test(e.name) ? 0 : 8;
      const [time, date] = dosTime(st?.mtimeMs || Date.now());
      const head = Buffer.alloc(30 + name.length + (big ? 20 : 0)); const at = pos;
      head.writeUInt32LE(0x04034b50, 0); head.writeUInt16LE(big ? 45 : 20, 4); head.writeUInt16LE(0x0800, 6); head.writeUInt16LE(method, 8);
      head.writeUInt16LE(time, 10); head.writeUInt16LE(date, 12); head.writeUInt16LE(name.length, 26); head.writeUInt16LE(big ? 20 : 0, 28); name.copy(head, 30);
      await write(head);
      let crc = 0; let usize = 0; const dataAt = pos;
      const add = (c) => { crc = zlib.crc32(c, crc); usize += c.length; raw += c.length; onBytes?.(c.length); if (cancelled?.()) throw new Error('cancelled'); };
      if (e.data) {
        add(e.data); await write(method ? zlib.deflateRawSync(e.data) : e.data);
      } else {
        const count = new Transform({ transform(c, _e, cb) { try { add(c); cb(null, c); } catch (x) { cb(x); } } });
        const sink = new Writable({ write(c, _e, cb) { write(c).then(() => cb(), cb); } });
        const input = src.createReadStream({ highWaterMark: 1 << 20 });
        await pipeline(...(method ? [input, count, zlib.createDeflateRaw({ level: /\.mca$/i.test(e.name) ? 1 : 6 }), sink] : [input, count, sink]));
      }
      const csize = pos - dataAt;
      if (!big && (usize >= MAX32 || csize >= MAX32)) throw new Error('zip: ' + e.name);
      head.writeUInt32LE(crc >>> 0, 14);
      if (big) { head.writeUInt32LE(MAX32, 18); head.writeUInt32LE(MAX32, 22); z64([usize, csize]).copy(head, 30 + name.length); } else { head.writeUInt32LE(csize, 18); head.writeUInt32LE(usize, 22); }
      await fh.write(head, 0, head.length, at);
      const extra = z64([...(big ? [usize, csize] : []), ...(at >= MAX32 ? [at] : [])]);
      const c = Buffer.alloc(46 + name.length + extra.length);
      c.writeUInt32LE(0x02014b50, 0); c.writeUInt16LE(45, 4); c.writeUInt16LE(extra.length ? 45 : 20, 6); c.writeUInt16LE(0x0800, 8); c.writeUInt16LE(method, 10);
      c.writeUInt16LE(time, 12); c.writeUInt16LE(date, 14); c.writeUInt32LE(crc >>> 0, 16); c.writeUInt32LE(big ? MAX32 : csize, 20); c.writeUInt32LE(big ? MAX32 : usize, 24);
      c.writeUInt16LE(name.length, 28); c.writeUInt16LE(extra.length, 30); c.writeUInt32LE(at >= MAX32 ? MAX32 : at, 42);
      name.copy(c, 46); extra.copy(c, 46 + name.length); central.push(c);
    }
    const cdAt = pos; const n = central.length;
    await write(Buffer.concat(central)); const cdSize = pos - cdAt;
    if (n >= 0xFFFF || cdAt >= MAX32 || cdSize >= MAX32) {
      const e = Buffer.alloc(76); const at64 = pos;
      e.writeUInt32LE(0x06064b50, 0); e.writeBigUInt64LE(44n, 4); e.writeUInt16LE(45, 12); e.writeUInt16LE(45, 14); e.writeBigUInt64LE(BigInt(n), 24); e.writeBigUInt64LE(BigInt(n), 32); e.writeBigUInt64LE(BigInt(cdSize), 40); e.writeBigUInt64LE(BigInt(cdAt), 48);
      e.writeUInt32LE(0x07064b50, 56); e.writeBigUInt64LE(BigInt(at64), 64); e.writeUInt32LE(1, 72);
      await write(e);
    }
    const end = Buffer.alloc(22);
    end.writeUInt32LE(0x06054b50, 0); end.writeUInt16LE(Math.min(n, 0xFFFF), 8); end.writeUInt16LE(Math.min(n, 0xFFFF), 10); end.writeUInt32LE(Math.min(cdSize, MAX32), 12); end.writeUInt32LE(Math.min(cdAt, MAX32), 16);
    await write(end);
    return { files: n, size: pos, raw };
  } finally { await fh.close(); }
}

async function list(file) {
  const fh = await fsp.open(file, 'r');
  try {
    const { size } = await fh.stat();
    const tail = Buffer.alloc(Math.min(size, 65557 + 20)); await fh.read(tail, 0, tail.length, size - tail.length);
    let p = tail.length - 22; while (p >= 0 && tail.readUInt32LE(p) !== 0x06054b50) p--;
    if (p < 0) throw new Error('zip');
    let n = tail.readUInt16LE(p + 10); let cdSize = tail.readUInt32LE(p + 12); let cdAt = tail.readUInt32LE(p + 16);
    if (p >= 20 && tail.readUInt32LE(p - 20) === 0x07064b50) {
      const e = Buffer.alloc(56); await fh.read(e, 0, 56, Number(tail.readBigUInt64LE(p - 12)));
      if (e.readUInt32LE(0) !== 0x06064b50) throw new Error('zip');
      n = Number(e.readBigUInt64LE(32)); cdSize = Number(e.readBigUInt64LE(40)); cdAt = Number(e.readBigUInt64LE(48));
    }
    if (cdAt + cdSize > size || cdSize > 512 * 1024 * 1024) throw new Error('zip');
    const cd = Buffer.alloc(cdSize); await fh.read(cd, 0, cdSize, cdAt);
    const out = []; let o = 0;
    for (let i = 0; i < n; i++) {
      if (cd.readUInt32LE(o) !== 0x02014b50) throw new Error('zip');
      const nl = cd.readUInt16LE(o + 28); const xl = cd.readUInt16LE(o + 30); const cl = cd.readUInt16LE(o + 32);
      const e = { method: cd.readUInt16LE(o + 10), crc: cd.readUInt32LE(o + 16), csize: cd.readUInt32LE(o + 20), usize: cd.readUInt32LE(o + 24), at: cd.readUInt32LE(o + 42), name: cd.toString('utf8', o + 46, o + 46 + nl) };
      const xe = o + 46 + nl + xl;
      for (let x = o + 46 + nl; x + 4 <= xe; x += 4 + cd.readUInt16LE(x + 2)) {
        if (cd.readUInt16LE(x) !== 1) continue;
        let q = x + 4; for (const k of ['usize', 'csize', 'at']) if (e[k] === MAX32 && q + 8 <= xe) { e[k] = Number(cd.readBigUInt64LE(q)); q += 8; }
      }
      e.dir = e.name.endsWith('/'); out.push(e); o = xe + cl;
    }
    return out;
  } finally { await fh.close(); }
}

function safe(root, name) {
  const parts = name.replace(/\/$/, '').split('/');
  if (/[\\:\0]/.test(name) || parts.some((p) => p === '..' || p === '.' || p === '')) throw new Error('Unsicherer Pfad: ' + name);
  const t = path.resolve(root, ...parts);
  if (!t.startsWith(path.resolve(root) + path.sep)) throw new Error('Unsicherer Pfad: ' + name);
  return t;
}
async function stream(file, e, sink) {
  const fh = await fsp.open(file, 'r'); const h = Buffer.alloc(30);
  try { await fh.read(h, 0, 30, e.at); } finally { await fh.close(); }
  if (h.readUInt32LE(0) !== 0x04034b50 || ![0, 8].includes(e.method)) throw new Error('zip');
  const start = e.at + 30 + h.readUInt16LE(26) + h.readUInt16LE(28);
  let crc = 0; let n = 0;
  const check = new Transform({ transform(c, _e, cb) { crc = zlib.crc32(c, crc); n += c.length; cb(n > e.usize ? new Error('zip: ' + e.name) : null, c); } });
  const input = e.csize ? fs.createReadStream(file, { start, end: start + e.csize - 1, highWaterMark: 1 << 20 }) : Readable.from([]);
  await pipeline(...(e.method === 8 && e.csize ? [input, zlib.createInflateRaw(), check, sink] : [input, check, sink]));
  if (n !== e.usize || (crc >>> 0) !== e.crc) throw new Error('Beschaedigt: ' + e.name);
}
async function read(file, e) {
  const a = []; await stream(file, e, new Writable({ write(c, _e, cb) { a.push(c); cb(); } }));
  return Buffer.concat(a);
}
async function extract(file, root, { map = (n) => n, onBytes } = {}) {
  const items = [];
  for (const e of await list(file)) { const name = map(e.name); if (name) items.push([e, safe(root, name)]); }
  for (const [e, t] of items) {
    if (e.dir) { await fsp.mkdir(t, { recursive: true }); continue; }
    await fsp.mkdir(path.dirname(t), { recursive: true });
    await stream(file, e, fs.createWriteStream(t));
    onBytes?.(e.usize);
  }
  return items.length;
}

module.exports = { create, list, read, extract, safe };
