'use strict';
const zlib = require('zlib');

const MAX = 64 * 1024 * 1024;

function parse(raw) {
  const gz = raw[0] === 0x1f && raw[1] === 0x8b;
  const b = gz ? zlib.gunzipSync(raw, { maxOutputLength: MAX }) : raw[0] === 0x78 ? zlib.inflateSync(raw, { maxOutputLength: MAX }) : raw;
  let p = 0;
  const str = () => { const n = b.readUInt16BE(p); p += 2; const s = b.toString('utf8', p, p + n); p += n; return s; };
  const len = (size) => { const n = b.readInt32BE(p); p += 4; if (n < 0 || n * size > b.length - p) throw new Error('nbt'); return n; };
  const arr = (size, get) => { const n = len(size); const a = new Array(n); for (let i = 0; i < n; i++) { a[i] = get(p); p += size; } return a; };
  const read = (t, depth) => {
    if (depth > 256) throw new Error('nbt');
    switch (t) {
      case 1: return b.readInt8(p++);
      case 2: p += 2; return b.readInt16BE(p - 2);
      case 3: p += 4; return b.readInt32BE(p - 4);
      case 4: p += 8; return b.readBigInt64BE(p - 8);
      case 5: p += 4; return b.readFloatBE(p - 4);
      case 6: p += 8; return b.readDoubleBE(p - 8);
      case 7: { const n = len(1); p += n; return b.subarray(p - n, p); }
      case 8: return str();
      case 9: { const k = b[p++]; const n = b.readInt32BE(p); p += 4; const a = []; if (n > 0 && (k === 0 || n > b.length - p)) throw new Error('nbt'); for (let i = 0; i < n; i++) a.push(read(k, depth + 1)); return a; }
      case 10: { const o = Object.create(null); for (;;) { if (p >= b.length) throw new Error('nbt'); const k = b[p++]; if (!k) return o; const name = str(); o[name] = read(k, depth + 1); } }
      case 11: return arr(4, (i) => b.readInt32BE(i));
      case 12: return arr(8, (i) => b.readBigInt64BE(i));
      default: throw new Error('nbt');
    }
  };
  const t = b[p++];
  if (t !== 10) throw new Error('nbt');
  str();
  return read(t, 0);
}

module.exports = { parse };
