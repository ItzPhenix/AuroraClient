'use strict';
const net = require('net');
const dns = require('dns').promises;

const varint = (n) => { const b = []; n >>>= 0; do { let x = n & 0x7f; n >>>= 7; if (n) x |= 0x80; b.push(x); } while (n); return Buffer.from(b); };
const str = (s) => { const b = Buffer.from(s, 'utf8'); return Buffer.concat([varint(b.length), b]); };
const packet = (id, ...parts) => { const body = Buffer.concat([varint(id), ...parts]); return Buffer.concat([varint(body.length), body]); };
function readVarint(buf, o) {
  let v = 0; let s = 0;
  for (let i = 0; i < 5; i++) { if (o >= buf.length) return null; const x = buf[o++]; v |= (x & 0x7f) << s; if (!(x & 0x80)) return [v >>> 0, o]; s += 7; }
  throw new Error('VarInt zu lang');
}

async function resolve(address) {
  const m = /^\[?([^\]]+?)\]?(?::(\d{1,5}))?$/.exec(String(address).trim());
  if (!m) throw new Error('Ungueltige Adresse');
  const host = m[1].toLowerCase(); let port = m[2] ? Number(m[2]) : 25565;
  if (!/^[a-z0-9.-]{1,253}$/.test(host) && !net.isIP(host)) throw new Error('Ungueltige Adresse');
  if (!m[2] && !net.isIP(host)) {
    try { const srv = await dns.resolveSrv(`_minecraft._tcp.${host}`); if (srv[0]) return { host: srv[0].name, port: srv[0].port, shown: host }; } catch {  }
  }
  return { host, port, shown: host };
}

const COLORS = { black: '#000000', dark_blue: '#0000AA', dark_green: '#00AA00', dark_aqua: '#00AAAA', dark_red: '#AA0000', dark_purple: '#AA00AA', gold: '#FFAA00', gray: '#AAAAAA', dark_gray: '#555555', blue: '#5555FF', green: '#55FF55', aqua: '#55FFFF', red: '#FF5555', light_purple: '#FF55FF', yellow: '#FFFF55', white: '#FFFFFF' };
const CODES = '0123456789abcdef'.split('').reduce((o, c, i) => { o[c] = Object.values(COLORS)[i]; return o; }, {});
function motd(d, color = null, out = []) {
  if (d == null) return out;
  if (typeof d === 'string') {
    let c = color;
    for (const part of d.split(/(§[0-9a-fk-or])/i)) {
      if (/^§[0-9a-f]$/i.test(part)) c = CODES[part[1].toLowerCase()];
      else if (/^§r$/i.test(part)) c = null;
      else if (part && !/^§/.test(part)) out.push([part, c]);
    }
    return out;
  }
  if (Array.isArray(d)) { for (const x of d) motd(x, color, out); return out; }
  const c = d.color ? (COLORS[d.color] || (/^#[0-9a-f]{6}$/i.test(d.color) ? d.color : color)) : color;
  if (d.text != null) motd(String(d.text), c, out);
  if (Array.isArray(d.extra)) for (const x of d.extra) motd(x, c, out);
  return out;
}

async function status(address, timeout = 4000) {
  const { host, port, shown } = await resolve(address);
  return new Promise((res, rej) => {
    const sock = net.connect({ host, port });
    let buf = Buffer.alloc(0); let info = null; let sent = 0; let done = false;
    const end = (err, val) => { if (done) return; done = true; clearTimeout(t); sock.destroy(); if (err) rej(err); else res(val); };
    const t = setTimeout(() => end(new Error('Zeitueberschreitung')), timeout);
    sock.on('error', (e) => end(e));
    sock.on('connect', () => {
      const p = Buffer.alloc(2); p.writeUInt16BE(port);
      sock.write(packet(0, varint(767), str(shown), p, varint(1)));
      sock.write(packet(0));
    });
    const feed = (d) => {
      buf = Buffer.concat([buf, d]);
      if (buf.length > 2 * 1024 * 1024) return end(new Error('Antwort zu gross'));
      for (;;) {
        const l = readVarint(buf, 0); if (!l) return;
        const [len, o] = l; if (buf.length < o + len) return;
        const body = buf.subarray(o, o + len); buf = buf.subarray(o + len);
        const head = readVarint(body, 0); if (!head) throw new Error('Ungueltige Antwort');
        const [id, p2] = head;
        if (id === 0 && !info) {
          const sz = readVarint(body, p2); if (!sz) throw new Error('Ungueltige Antwort');
          const [sl, p3] = sz;
          info = JSON.parse(body.subarray(p3, p3 + sl).toString('utf8'));
          if (!info || typeof info !== 'object') throw new Error('Ungueltige Antwort');
          const ping = Buffer.alloc(8); ping.writeBigInt64BE(BigInt(Date.now()));
          sent = Date.now(); sock.write(packet(1, ping));
        } else if (id === 1 && info) {
          const icon = typeof info.favicon === 'string' && /^data:image\/png;base64,[A-Za-z0-9+/=]+$/.test(info.favicon) && info.favicon.length < 200000 ? info.favicon : null;
          end(null, {
            online: true, ping: Date.now() - sent, version: String(info.version?.name || '').slice(0, 60), protocol: Number(info.version?.protocol) || 0,
            players: { online: Number(info.players?.online) || 0, max: Number(info.players?.max) || 0, sample: (Array.isArray(info.players?.sample) ? info.players.sample : []).slice(0, 12).map((x) => String(x?.name || '').slice(0, 40)) },
            motd: motd(info.description).slice(0, 80).map(([s, c]) => [s.slice(0, 200), c]), icon,
          });
        }
      }
    };
    sock.on('data', (d) => { try { feed(d); } catch (e) { end(e); } });
    sock.on('close', () => end(new Error('Verbindung getrennt')));
  });
}

module.exports = { status, motd, resolve };
