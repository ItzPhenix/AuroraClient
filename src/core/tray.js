'use strict';
const path = require('path');
const { Tray, Menu, nativeImage } = require('electron');
const Tx = require('../../renderer/i18n');

const ASSETS = path.join(__dirname, '..', '..', 'renderer', 'assets');
const TOP = 5;
let tray = null;
let api = null;
let timer = null;

const cut = (s, n = 40) => { const t = String(s || ''); return (t.length > n ? t.slice(0, n - 1) + '…' : t).replace(/&/g, '&&'); };

function image() {
  if (process.platform === 'win32') return nativeImage.createFromPath(path.join(ASSETS, 'app-icon.ico'));
  const size = process.platform === 'darwin' ? 18 : 24;
  return nativeImage.createFromPath(path.join(ASSETS, 'app-icon.png')).resize({ width: size, height: size, quality: 'best' });
}

function profileItem(p, states) {
  const st = states[p.id];
  const name = cut(p.name);
  if (st === 'installing') return { label: Tx`${name} startet …`, enabled: false };
  if (st === 'running') return { label: Tx`${name} beenden`, click: () => api.stop(p.id) };
  return { label: `${name} · ${p.mc}`, click: () => api.launch(p.id) };
}

function friendLabel(f) {
  const name = cut(f.name, 24);
  if (f.hosting) return Tx`${name} · hat eine Welt offen`;
  if (f.ingame) return f.server ? Tx`${name} · spielt auf ${cut(f.server, 30)}` : Tx`${name} · im Spiel`;
  return Tx`${name} · im Launcher`;
}

function template() {
  const { profiles, states, hub } = api.state();
  const active = (p) => (states[p.id] ? 1 : 0);
  const sorted = [...profiles].sort((a, b) => active(b) - active(a) || !!b.pin - !!a.pin || (b.lastPlayed || 0) - (a.lastPlayed || 0));
  const running = sorted.filter(active).length;
  const top = sorted.slice(0, Math.max(TOP, running));
  const rest = sorted.slice(top.length);
  const items = [{ label: Tx('Aurora Client öffnen'), click: () => api.show() }, { type: 'separator' }];
  if (top.length) items.push({ label: Tx('Spielen'), enabled: false }, ...top.map((p) => profileItem(p, states)));
  else items.push({ label: Tx('Noch keine Profile'), enabled: false });
  if (rest.length) items.push({ label: Tx('Weitere Profile'), submenu: rest.map((p) => profileItem(p, states)) });
  items.push({ type: 'separator' });
  if (hub.status === 'online') {
    const on = hub.friends.filter((f) => f.online).sort((a, b) => (b.ingame ? 1 : 0) - (a.ingame ? 1 : 0) || a.name.localeCompare(b.name));
    if (on.length) items.push({ label: Tx`Freunde online (${on.length})`, submenu: on.slice(0, 25).map((f) => ({ label: friendLabel(f), click: () => api.chat(f.name) })) });
    else items.push({ label: Tx('Keine Freunde online'), enabled: false });
    items.push({ type: 'separator' });
  }
  items.push({ label: Tx('Aurora Client beenden'), click: () => api.quit() });
  return items;
}

function tooltip() {
  const { profiles, states } = api.state();
  const names = profiles.filter((p) => states[p.id] === 'running').map((p) => p.name);
  const text = names.length ? Tx`Aurora Client · ${names.join(', ')} läuft` : 'Aurora Client';
  return text.length > 120 ? text.slice(0, 119) + '…' : text;
}

function refresh() {
  if (!tray || timer) return;
  timer = setTimeout(() => {
    timer = null;
    if (!tray) return;
    tray.setToolTip(tooltip());
    if (process.platform === 'linux') tray.setContextMenu(Menu.buildFromTemplate(template()));
  }, 250);
}

function start(actions) {
  api = actions;
  if (tray) return true;
  try { tray = new Tray(image()); } catch { tray = null; return false; }
  const menu = () => tray.popUpContextMenu(Menu.buildFromTemplate(template()));
  if (process.platform === 'darwin') tray.on('click', menu);
  else tray.on('click', () => api.show());
  tray.on('right-click', menu);
  refresh();
  return true;
}

function stop() {
  clearTimeout(timer);
  timer = null;
  if (tray) tray.destroy();
  tray = null;
}

module.exports = { start, stop, refresh, template, tooltip, active: () => !!tray };
