'use strict';
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { app, nativeImage, shell } = require('electron');
const P = require('./paths');
const Tx = require('../../renderer/i18n');

const FLAG = '--aurora-play=';
const SIZES = [16, 24, 32, 48, 64, 128, 256];

const encode = (t) => FLAG + Buffer.from(JSON.stringify([t.id, t.world || '', t.server || ''])).toString('base64url');

function clean(t) {
  const id = String(t?.id || ''), world = String(t?.world || ''), server = String(t?.server || '');
  if (!id || id.length > 80) throw new Error(Tx('Profil nicht gefunden'));
  if (world.length > 255 || /[\\/\0]/.test(world) || world === '..' || world === '.') throw new Error(Tx('Welt nicht gefunden'));
  if (server.length > 255 || /[\s"'\0]/.test(server) || server.startsWith('-')) throw new Error(Tx('Ungültige Serveradresse'));
  return { id, world, server: world ? '' : server };
}

function parse(argv) {
  const arg = (argv || []).find((a) => typeof a === 'string' && a.startsWith(FLAG));
  if (!arg || arg.length > 2000) return null;
  try {
    const [id, world, server] = JSON.parse(Buffer.from(arg.slice(FLAG.length), 'base64url').toString('utf8'));
    return clean({ id, world, server });
  } catch { return null; }
}

const isOurs = (link) => String(link?.args || '').includes(FLAG);

function fileName(name) {
  const s = String(name || '').replace(/[<>:"/\\|?*\u0000-\u001f]/g, ' ').replace(/\s+/g, ' ').trim().slice(0, 80).replace(/[. ]+$/, '');
  return !s || /^(con|prn|aux|nul|com\d|lpt\d)$/i.test(s) ? 'Aurora ' + (s || 'Minecraft') : s;
}

function toIco(img) {
  const parts = SIZES.map((n) => img.resize({ width: n, height: n, quality: 'best' }).toPNG());
  const head = Buffer.alloc(6 + 16 * parts.length);
  head.writeUInt16LE(1, 2);
  head.writeUInt16LE(parts.length, 4);
  let at = head.length;
  parts.forEach((b, i) => {
    const o = 6 + 16 * i;
    head[o] = head[o + 1] = SIZES[i] % 256;
    head.writeUInt16LE(1, o + 4);
    head.writeUInt16LE(32, o + 6);
    head.writeUInt32LE(b.length, o + 8);
    head.writeUInt32LE(at, o + 12);
    at += b.length;
  });
  return Buffer.concat([head, ...parts]);
}

function saveIcon(dataUrl) {
  const m = /^data:image\/png;base64,([A-Za-z0-9+/=]+)$/.exec(String(dataUrl || ''));
  const img = m && m[1].length < 2e6 ? nativeImage.createFromBuffer(Buffer.from(m[1], 'base64')) : null;
  if (!img || img.isEmpty()) return '';
  const win = process.platform === 'win32';
  const data = win ? toIco(img) : img.toPNG();
  const dir = path.join(P.root, 'shortcut-icons');
  fs.mkdirSync(dir, { recursive: true });
  const f = path.join(dir, crypto.createHash('sha1').update(data).digest('hex').slice(0, 16) + (win ? '.ico' : '.png'));
  if (!fs.existsSync(f)) fs.writeFileSync(f, data);
  return f;
}

function freeFile(dir, base, ext, mine) {
  for (let i = 1; i < 100; i++) {
    const f = path.join(dir, base + (i > 1 ? ` (${i})` : '') + ext);
    if (!fs.existsSync(f) || mine(f)) return f;
  }
  throw new Error(Tx('Verknüpfung konnte nicht erstellt werden.'));
}

const has = (f, text) => { try { return fs.readFileSync(f, 'utf8').includes(text); } catch { return false; } };

function create(target, name, png) {
  const flag = encode(clean(target));
  const dir = app.getPath('desktop');
  const base = fileName(name);
  const exe = process.env.APPIMAGE || process.execPath;
  const pre = app.isPackaged ? [] : [app.getAppPath()];
  const icon = saveIcon(png);

  if (process.platform === 'win32') {
    const args = [...pre.map((a) => `"${a}"`), flag].join(' ');
    const f = freeFile(dir, base, '.lnk', (x) => { try { return String(shell.readShortcutLink(x).args).includes(flag); } catch { return false; } });
    const ok = shell.writeShortcutLink(f, fs.existsSync(f) ? 'replace' : 'create', { target: exe, args, cwd: path.dirname(exe), icon: icon || exe, iconIndex: 0, description: Tx('Mit Aurora Client spielen') });
    if (!ok) throw new Error(Tx('Verknüpfung konnte nicht erstellt werden.'));
    return path.basename(f, '.lnk');
  }

  const mac = process.platform === 'darwin';
  const ext = mac ? '.command' : '.desktop';
  const f = freeFile(dir, base, ext, (x) => has(x, flag));
  const sh = (s) => "'" + String(s).replace(/'/g, "'\\''") + "'";
  const dq = (s) => '"' + String(s).replace(/(["`$\\])/g, '\\$1').replace(/\\/g, '\\\\').replace(/%/g, '%%') + '"';
  fs.writeFileSync(f, mac
    ? `#!/bin/sh\nnohup ${[exe, ...pre, flag].map(sh).join(' ')} >/dev/null 2>&1 &\n`
    : `[Desktop Entry]\nType=Application\nName=${base}\nExec=${[exe, ...pre, flag].map(dq).join(' ')}\n${icon ? `Icon=${icon}\n` : ''}Terminal=false\nCategories=Game;\n`, { mode: 0o755 });
  fs.chmodSync(f, 0o755);
  return path.basename(f, ext);
}

module.exports = { create, parse, isOurs, encode };
