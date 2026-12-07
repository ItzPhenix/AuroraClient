'use strict';
const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const P = require('./paths');
const S = require('./store');
const U = require('./util');

const dir = () => { const d = path.join(P.root, 'skins'); fs.mkdirSync(d, { recursive: true }); return d; };
const fileOf = (id) => path.join(dir(), id + '.png');
const lib = () => { const c = S.get(); c.skins = c.skins || []; return c.skins; };

function pngSize(buf) {
  if (buf.length < 24 || buf.readUInt32BE(0) !== 0x89504e47) throw new Error(Tx('Das ist keine PNG-Datei.'));
  return { w: buf.readUInt32BE(16), h: buf.readUInt32BE(20) };
}

function add(name, pngBuf, model = 'classic') {
  const { w, h } = pngSize(pngBuf);
  if (w !== 64 || h !== 64) throw new Error(Tx`Der Skin muss 64x64 Pixel groß sein (ist ${w}x${h}).`);
  if (pngBuf.length > 200 * 1024) throw new Error(Tx('Die Datei ist zu groß.'));
  const id = crypto.randomBytes(5).toString('hex');
  fs.writeFileSync(fileOf(id), pngBuf);
  lib().push({ id, name: String(name || 'Skin').slice(0, 32), model: model === 'slim' ? 'slim' : 'classic', added: Date.now() });
  S.save();
  return id;
}

async function fromUser(name) {
  if (!/^[A-Za-z0-9_]{3,16}$/.test(name)) throw new Error(Tx('Ungültiger Spielername.'));
  const p = await U.getJson('https://api.mojang.com/users/profiles/minecraft/' + encodeURIComponent(name));
  const prof = await U.getJson('https://sessionserver.mojang.com/session/minecraft/profile/' + p.id);
  const tex = (prof.properties || []).find((x) => x.name === 'textures');
  const t = JSON.parse(Buffer.from(tex.value, 'base64').toString('utf8'));
  const skin = t.textures?.SKIN;
  if (!skin) throw new Error(Tx('Dieser Spieler hat keinen eigenen Skin.'));
  const r = await fetch(skin.url, { headers: { 'User-Agent': U.UA } });
  const buf = Buffer.from(await r.arrayBuffer());
  const { h } = pngSize(buf);
  if (h !== 64) throw new Error(Tx('Dieser Skin hat ein altes 64x32-Format. Bitte als Datei hinzufügen.'));
  return add(p.name || name, buf, skin.metadata?.model === 'slim' ? 'slim' : 'classic');
}

function list() {
  return lib().map((s) => ({ ...s, dataUrl: fs.existsSync(fileOf(s.id)) ? 'data:image/png;base64,' + fs.readFileSync(fileOf(s.id)).toString('base64') : null }));
}

function remove(id) {
  const c = S.get();
  c.skins = lib().filter((s) => s.id !== id);
  for (const a of c.accounts) if (a.skin === id) delete a.skin;
  try { fs.unlinkSync(fileOf(id)); } catch {  }
  S.save();
}

function setModel(id, model) {
  const s = lib().find((x) => x.id === id);
  if (s) { s.model = model === 'slim' ? 'slim' : 'classic'; S.save(); }
}

async function use(acc, id, getToken) {
  const s = lib().find((x) => x.id === id);
  if (!s) throw new Error(Tx('Skin nicht gefunden.'));
  if (acc.type === 'msa') {
    const token = await getToken();
    const fd = new FormData();
    fd.append('variant', s.model === 'slim' ? 'slim' : 'classic');
    fd.append('file', new Blob([fs.readFileSync(fileOf(id))], { type: 'image/png' }), 'skin.png');
    const r = await fetch('https://api.minecraftservices.com/minecraft/profile/skins', { method: 'POST', headers: { Authorization: 'Bearer ' + token, 'User-Agent': U.UA }, body: fd });
    if (!r.ok) throw new Error(Tx('Skin-Upload fehlgeschlagen (HTTP ') + r.status + ')');
  }
  acc.skin = id;
  S.save();
  return acc.type === 'msa' ? Tx('Skin bei Mojang hochgeladen') : Tx('Skin gesetzt (nur auf deinem Bildschirm sichtbar)');
}

function forGame(acc) {
  if (acc.type === 'msa' || !acc.skin) return {};
  const s = lib().find((x) => x.id === acc.skin);
  return s && fs.existsSync(fileOf(s.id)) ? { skinFile: fileOf(s.id), skinModel: s.model } : {};
}

module.exports = { add, fromUser, list, remove, setModel, use, forGame };
