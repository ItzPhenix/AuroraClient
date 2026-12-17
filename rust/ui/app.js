const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => [...r.querySelectorAll(s)];
const api = (c, ...a) => aurora.invoke(c, ...a);
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const ICON = {
  home: '<path d="M3 11l9-8 9 8v9a1 1 0 01-1 1h-5v-6H9v6H4a1 1 0 01-1-1z"/>',
  layers: '<path d="M12 2l10 5-10 5L2 7z"/><path d="M2 12l10 5 10-5"/><path d="M2 17l10 5 10-5"/>',
  upload: '<path d="M12 16V4m0 0l-4 4m4-4l4 4M4 20h16"/>',
  mic: '<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5 11a7 7 0 0014 0M12 18v3"/>',
  'mic-off': '<path d="M3 3l18 18"/><path d="M9 9v2a3 3 0 005 2.1M15 9.3V6a3 3 0 00-5.9-.8"/><path d="M5 11a7 7 0 0011.2 5.6M19 11a7 7 0 01-.6 2.8M12 18v3"/>',
  headphones: '<path d="M4 15v-3a8 8 0 0116 0v3"/><rect x="3" y="14" width="4" height="7" rx="1.5"/><rect x="17" y="14" width="4" height="7" rx="1.5"/>',
  'headphones-off': '<path d="M3 3l18 18"/><path d="M4 15v-3a8 8 0 0113.7-5.6M20 12v3"/><rect x="3" y="14" width="4" height="7" rx="1.5"/><rect x="17" y="14" width="4" height="7" rx="1.5"/>',
  'phone-off': '<path d="M9 21H5a2 2 0 01-2-2V5a2 2 0 012-2h4M16 17l5-5-5-5M21 12H9"/>',
  volume: '<path d="M4 9v6h4l5 4V5L8 9z"/><path d="M16.5 8.5a5 5 0 010 7M19 6a8.5 8.5 0 010 12"/>',
  puzzle: '<path d="M20 12v6a2 2 0 01-2 2h-3v-2a2 2 0 10-4 0v2H6a2 2 0 01-2-2v-3h2a2 2 0 100-4H4V6a2 2 0 012-2h3V3a2 2 0 114 0v1h3a2 2 0 012 2v3h-1a2 2 0 100 4z"/>',
  bolt: '<path d="M13 2L4 14h7l-1 8 9-12h-7z"/>',
  terminal: '<path d="M4 17l6-6-6-6"/><path d="M12 19h8"/>',
  settings: '<path d="M4 6h10M18 6h2M4 12h2M10 12h10M4 18h12M20 18h0"/><circle cx="16" cy="6" r="2"/><circle cx="8" cy="12" r="2"/><circle cx="18" cy="18" r="2"/>',
  play: '<path d="M6 4l14 8-14 8z" fill="currentColor"/>',
  stop: '<rect x="6" y="6" width="12" height="12" rx="2" fill="currentColor"/>',
  folder: '<path d="M3 6a2 2 0 012-2h4l2 2h8a2 2 0 012 2v10a2 2 0 01-2 2H5a2 2 0 01-2-2z"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  chevron: '<path d="M15 6l-6 6 6 6"/>',
  trash: '<path d="M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"/>',
  download: '<path d="M12 3v12M7 10l5 5 5-5M4 20h16"/>',
  search: '<circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/>',
  refresh: '<path d="M20 11a8 8 0 10-2 6M20 4v7h-7"/>',
  copy: '<rect x="9" y="9" width="11" height="11" rx="2"/><path d="M5 15V6a2 2 0 012-2h9"/>',
  x: '<path d="M6 6l12 12M18 6L6 18"/>',
  check: '<path d="M5 12l5 5 9-10"/>',
  edit: '<path d="M4 20h4L19 9l-4-4L4 16z"/>',
  user: '<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4 4-6 8-6s8 2 8 6"/>',
  loader: '<path d="M12 3a9 9 0 019 9" />',
  globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 010 18M12 3a14 14 0 000 18"/>',
  image: '<rect x="3" y="4" width="18" height="16" rx="2"/><circle cx="9" cy="10" r="2"/><path d="M21 16l-5-5-8 8"/>',
  server: '<rect x="3" y="4" width="18" height="7" rx="2"/><rect x="3" y="13" width="18" height="7" rx="2"/><path d="M7 7.5h.01M7 16.5h.01"/>',
  chat: '<path d="M21 12a8 8 0 01-11.6 7.1L4 20l1-4.6A8 8 0 1121 12z"/>',
  send: '<path d="M22 2L11 13M22 2l-7 20-4-9-9-4 20-7z"/>',
  users: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c0-3.6 3-5.5 6.5-5.5s6.5 1.9 6.5 5.5"/><path d="M16 4.6a3.5 3.5 0 010 6.8M18 14.8c2.2.6 3.5 2.3 3.5 5.2"/>',
  star: '<path d="M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z"/>',
};
const icon = (n, s = 18) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${ICON[n]}</svg>`;
const spinner = () => `<span class="spin" style="display:inline-flex">${icon('loader')}</span>`;

const COLORS = ['#8b5cf6', '#22d3ee', '#f472b6', '#34d399', '#fbbf24', '#fb7185', '#60a5fa'];
const LOADERS = { vanilla: 'Vanilla', fabric: 'Fabric', quilt: 'Quilt', forge: 'Forge', neoforge: 'NeoForge' };
const OPT_PRESETS = {
  balanced: { title: 'Ausgewogen', tag: 'Empfohlen', mods: 'balanced', options: 'balanced', items: ['Sodium, Lithium, FerriteCore & Co.', 'Ausgewogene Videoeinstellungen', 'Optimierte JVM-Flags'] },
  max: { title: 'Maximale FPS', tag: 'Turbo', mods: 'max', options: 'low', items: ['Alles aus „Ausgewogen“ + Krypton, Noisium …', 'Minimale Renderdistanz & Partikel', 'Optimierte JVM-Flags'] },
  settings: { title: 'Nur Einstellungen', tag: 'Ohne Mods', mods: 'none', options: 'balanced', items: ['Keine Mods nötig (auch Vanilla)', 'Ausgewogene Videoeinstellungen', 'Optimierte JVM-Flags'] },
};

const S = {
  profiles: [], servers: [], selectedProfile: null, accounts: [], selectedAccount: null, settings: {}, sys: {},
  hub: { status: 'offline', friends: [], incoming: [], outgoing: [], joined: [] },
  view: 'home', game: { state: 'idle', stage: '', pct: 0 }, logs: [], versions: null,
};
const M = { type: 'mod', tab: 'discover', q: '', sort: 'relevance', results: [], total: 0, loading: false, installed: [], busy: new Set(), error: '' };
const OP = { preset: 'balanced', running: false, steps: [], opts: {} };

const cur = () => S.profiles.find((p) => p.id === S.selectedProfile) || S.profiles[0];
const account = () => S.accounts.find((a) => a.id === S.selectedAccount);
const pLabel = (p) => `${LOADERS[p.loader] || p.loader} ${p.mc}`;
const gb = (mb) => (mb / 1024).toFixed(mb % 1024 ? 1 : 0).replace('.', ',') + ' GB';
function ago(ts) {
  if (!ts) return 'noch nie gespielt';
  const m = Math.round((Date.now() - ts) / 60000);
  if (m < 1) return 'gerade eben';
  if (m < 60) return `vor ${m} Min.`;
  if (m < 1440) return `vor ${Math.round(m / 60)} Std.`;
  return `vor ${Math.round(m / 1440)} Tagen`;
}

function toast(msg, type = 'info', ms = 4200) {
  const t = document.createElement('div');
  t.className = `toast ${type}`;
  t.innerHTML = `<span>${esc(msg)}</span>`;
  $('#toasts').append(t);
  setTimeout(() => { t.classList.add('out'); setTimeout(() => t.remove(), 320); }, ms);
}
const openModal = (html) => { $('#modal').innerHTML = `<div class="dialog">${html}</div>`; $('#modal').classList.add('open'); };
const closeModal = () => { $('#modal').classList.remove('open'); $('#modal').innerHTML = ''; };
async function guard(fn, okMsg) {
  try { const r = await fn(); if (okMsg) toast(okMsg, 'ok'); return r; }
  catch (e) { toast(e.message, 'err', 7000); return undefined; }
}
async function reload() {
  Object.assign(S, await api('state'));
  renderSide();
}
function confirmDialog(title, text, { danger = false, extra = '' } = {}) {
  return new Promise((res) => {
    openModal(`<h1>${esc(title)}</h1><p class="sub">${text}</p>${extra}<div class="foot"><button class="btn" id="cn">Abbrechen</button><button class="btn ${danger ? 'danger' : 'pri'}" id="cy">Bestätigen</button></div>`);
    $('#cn').onclick = () => { closeModal(); res(null); };
    $('#cy').onclick = () => { const chk = $('#cx'); const r = { checked: chk ? chk.checked : false }; closeModal(); res(r); };
  });
}

const NAV = [['home', 'Start', 'home'], ['profiles', 'Profile', 'layers'], ['mods', 'Mods', 'puzzle'], ['friends', 'Freunde', 'users'], ['skins', 'Skins', 'user'], ['optimize', 'Boost', 'bolt'], ['worlds', 'Welten', 'globe'], ['gallery', 'Galerie', 'image'], ['console', 'Konsole', 'terminal'], ['settings', 'Setup', 'settings']];
const THEMES = { aurora: ['#8b5cf6', '#22d3ee'], sunset: ['#f97316', '#ec4899'], forest: ['#22c55e', '#14b8a6'], ocean: ['#3b82f6', '#06b6d4'], rose: ['#f43f5e', '#a855f7'], gold: ['#f59e0b', '#ef4444'] };
function applyTheme(name) {
  const t = THEMES[name] || THEMES.aurora;
  document.documentElement.style.setProperty('--a1', t[0]);
  document.documentElement.style.setProperty('--a2', t[1]);
  try { localStorage.setItem('aurora-theme', name); } catch { }
}
const curTheme = () => { try { return localStorage.getItem('aurora-theme') || 'aurora'; } catch { return 'aurora'; } };

function renderSide() {
  const a = account();
  $('#side').innerHTML = `
    <img class="logo-mark" src="assets/logo.png" alt="Aurora">
    ${NAV.map(([id, label, ic], ix) => `<div style="--i:${ix}" class="nav ${(S.view === id || (S.view === 'instance' && id === 'profiles')) ? 'on' : ''}" data-act="nav" data-id="${id}">${icon(ic, 22)}<span>${label}</span>${id === 'friends' && (S.hub?.incoming?.length || 0) + (S.hub?.friends || []).reduce((a, f) => a + (f.unread || 0), 0) ? `<i class="badge">${(S.hub.incoming.length) + S.hub.friends.reduce((a, f) => a + (f.unread || 0), 0)}</i>` : ''}</div>`).join('')}
    <div class="spacer"></div>
    <div class="avatar" data-act="nav" data-id="settings" title="${esc(a?.name || 'Kein Account')}">${esc((a?.name || '?')[0].toUpperCase())}${a ? `<img src="https://minotar.net/helm/${encodeURIComponent(a.name)}/64" alt="">` : ''}</div>`;
}

const VIEWS = { skins: vSkins, instance: vInstance, home: vHome, profiles: vProfiles, mods: vMods, friends: vFriends, optimize: vOptimize, worlds: vWorlds, gallery: vGallery, console: vConsole, settings: vSettings };

async function go(view) {
  S.view = view;
  renderSide();
  const v = $('#view');
  v.scrollTop = 0;
  v.innerHTML = `<div class="view">${await VIEWS[view]()}</div>`;
  if (view === 'mods') afterMods();
  if (view === 'instance') afterInstance();
  if (view === 'skins') afterSkins();
  if (view === 'optimize') afterOptimize();
  if (view === 'console') { const c = $('#con'); if (c) c.scrollTop = c.scrollHeight; }
  updatePlay();
}

function playLabel() {
  const g = S.game;
  if (g.state === 'running') return `${icon('stop', 20)} Beenden`;
  if (g.state === 'installing') return `${spinner()} ${esc(g.stage || 'Bereite vor')}${g.pct ? ` ${g.pct}%` : ''}`;
  return `${icon('play', 20)} Spielen`;
}
function updatePlay() {
  const b = $('#playbtn');
  if (!b) return;
  b.className = `btn pri play ${S.game.state === 'running' ? 'run' : ''} ${S.game.state === 'installing' ? 'busy' : ''}`;
  b.innerHTML = `<div class="fill" style="width:${S.game.state === 'installing' ? S.game.pct : 0}%"></div><span>${playLabel()}</span>`;
  const pb = $('#pbar');
  if (pb) { pb.classList.toggle('on', S.game.state === 'installing'); pb.firstElementChild.style.width = S.game.pct + '%'; }
  const ps = $('#pstage');
  if (ps) ps.textContent = S.game.state === 'installing' ? `${S.game.stage}…` : S.game.state === 'running' ? 'Minecraft läuft' : '';
}

function profileSelect(id = 'psel') {
  return `<select id="${id}" data-act="pick-profile" style="min-width:200px">${S.profiles.map((p) => `<option value="${p.id}" ${p.id === cur()?.id ? 'selected' : ''}>${esc(p.name)} · ${esc(pLabel(p))}</option>`).join('')}</select>`;
}

function fmtTime(ms) {
  if (!ms) return '0 Min.';
  const h = ms / 3600000;
  return h < 1 ? Math.max(1, Math.round(ms / 60000)) + ' Min.' : h.toFixed(h < 10 ? 1 : 0).replace('.', ',') + ' Std.';
}
const lsGet = (k) => { try { return localStorage.getItem(k); } catch { return null; } };
const lsSet = (k, v) => { try { if (v) localStorage.setItem(k, v); else localStorage.removeItem(k); } catch { } };
function greet() { const h = new Date().getHours(); return h < 5 ? 'Nachtschicht' : h < 11 ? 'Guten Morgen' : h < 18 ? 'Hallo' : 'Guten Abend'; }
const fmtBytes = (n) => (n > 2 ** 30 ? (n / 2 ** 30).toFixed(1) + ' GB' : Math.max(1, Math.round(n / 2 ** 20)) + ' MB').replace('.', ',');

async function vHome() {
  const p = cur();
  if (!p) return `<div class="empty">${icon('layers', 44)}<h1>Willkommen bei Aurora</h1><p>Erstelle dein erstes Profil, um loszulegen.</p><br><button class="btn pri" data-act="new-profile">${icon('plus')} Profil erstellen</button></div>`;
  let mods = 0;
  try { mods = (await api('mods:installed', p.id)).filter((m) => m.type === 'mod' && m.enabled).length; } catch { }
  const a = account();
  setTimeout(homeAsync, 30);
  const smp = S.servers.find((x) => x.pinned);
  return `
  <div id="updatebox">${updateBanner()}</div>
  <div class="hero" style="--c:${p.color}">
    <div>
      <div class="eyebrow">${greet()}, ${esc(a?.name || 'Spieler')}</div>
      <h1>${esc(p.name)}</h1>
      <div class="row" style="margin-bottom:24px"><span class="pill acc">${esc(pLabel(p))}</span><span class="pill">zuletzt ${ago(p.lastPlayed)}</span></div>
      <div class="row"><button id="playbtn" data-act="play"></button>${smp ? `<button class="btn" data-act="join" data-addr="${esc(smp.address)}">${icon('server', 17)} ${esc(smp.name)}</button>` : ''}${profileSelect()}<button class="btn ghost" data-act="edit-profile" data-id="${p.id}">${icon('edit')} Bearbeiten</button></div>
      <div class="pbar" id="pbar"><i></i></div><div class="sub" id="pstage" style="min-height:20px;margin-top:6px"></div>
    </div>
    <div class="skinstage"><canvas id="skincv" width="440" height="640"></canvas></div>
  </div>
  <div class="hstatrow">
    <div class="hstat"><b>${fmtTime(p.playtime)}</b><span>Spielzeit</span></div>
    <div class="hstat"><b>${gb(p.ram)}</b><span>Arbeitsspeicher</span></div>
    <div class="hstat"><b>${mods}</b><span>Aktive Mods</span></div>
  </div>
  <section><div class="grid g3">
    <div class="card lift tile" data-act="nav" data-id="optimize"><div class="ti">${icon('bolt', 22)}</div><b>FPS-Boost</b><span class="sub">Mods, Einstellungen & JVM in einem Klick optimieren.</span></div>
    <div class="card lift tile" data-act="nav" data-id="mods"><div class="ti">${icon('puzzle', 22)}</div><b>Mods & Modpacks</b><span class="sub">Tausende Mods, Packs und Shader aus Modrinth.</span></div>
    <div class="card lift tile" data-act="nav" data-id="worlds"><div class="ti">${icon('globe', 22)}</div><b>Welten & Backups</b><span class="sub">Sichere deine Welten mit einem Klick.</span></div>
  </div></section>
  <section style="display:grid;grid-template-columns:1.3fr 1fr;gap:16px">
    <div class="card"><h2>${icon('server', 15)} Server <button class="btn sm ghost" style="margin-left:auto" data-act="add-server">${icon('plus', 14)} Hinzufügen</button></h2>
      <div id="servers">${S.servers.map((s) => `<div class="srv" id="srv-${s.id}"><div class="ico">${icon('server', 20)}</div><div class="info"><b>${esc(s.name)}</b><span><i class="dot"></i>${esc(s.address)}</span></div></div>`).join('') || '<p class="sub">Noch keine Server – füge deinen Lieblingsserver hinzu.</p>'}</div>
    </div>
    <div class="card"><h2>${icon('image', 15)} Letzte Screenshots</h2><div id="homeshots" class="sub">Lade …</div></div>
  </section>
  <section><h2>${icon('star', 15)} Neuigkeiten von Mojang</h2><div class="grid gp" id="news"><div class="skel"></div><div class="skel"></div><div class="skel"></div></div></section>`;
}

function drawSkin(cv, name, libUrl) {
  if (!cv) return;
  const ls = (k) => { try { return localStorage.getItem(k); } catch { return null; } };
  const load = (cors) => new Promise((res, rej) => {
    const i = new Image();
    if (cors) i.crossOrigin = 'anonymous';
    i.onload = () => res(i);
    i.onerror = () => (cors ? load(false).then(res, rej) : rej(new Error('skin')));
    i.src = ls('aurora-skin-file') || libUrl || `https://minotar.net/skin/${encodeURIComponent(ls('aurora-skin-name') || name || 'Steve')}`;
  });
  load(true).catch(() => null).then((img) => {
    if (!img || !cv.isConnected) return;
    const W = cv.width; const H = cv.height;
    const g = cv.getContext('2d');
    g.clearRect(0, 0, W, H);
    g.imageSmoothingEnabled = false;
    const texH = img.naturalHeight >= 64 ? 64 : 32;
    const old = texH < 64;
    let slim = false;
    try {
      const t = document.createElement('canvas'); t.width = img.naturalWidth; t.height = img.naturalHeight;
      const c = t.getContext('2d'); c.drawImage(img, 0, 0);
      slim = c.getImageData(47, 20, 1, 1).data[3] === 0;
    } catch { }

    const shaded = (b) => {
      const t = document.createElement('canvas'); t.width = img.naturalWidth; t.height = img.naturalHeight;
      const c = t.getContext('2d'); c.drawImage(img, 0, 0);
      if (b < 1) { c.globalCompositeOperation = 'source-atop'; c.fillStyle = `rgba(6,8,20,${1 - b})`; c.fillRect(0, 0, t.width, t.height); }
      return t;
    };
    const TX = { top: shaded(1), front: shaded(0.93), side: shaded(0.8), back: shaded(0.66) };

    const yaw = (-32 * Math.PI) / 180; const pit = (-15 * Math.PI) / 180;
    const cy = Math.cos(yaw); const sy = Math.sin(yaw); const cp = Math.cos(pit); const sp = Math.sin(pit);
    const R = (x, y, z) => { const x1 = x * cy + z * sy; const z1 = -x * sy + z * cy; return [x1, y * cp - z1 * sp, y * sp + z1 * cp]; };

    const aw = slim ? 3 : 4;
    const part = (b, u, v, w, h, d, ou, ov, grow = 0.5) => ({
      b, u, v, w, h, d, ou, ov, grow,
      c: R((b[0] + b[1]) / 2, (b[2] + b[3]) / 2, (b[4] + b[5]) / 2),
    });
    const parts = [
      part([0, 4, 20, 32, -2, 2], 16, 48 - (old ? 32 : 0), 4, 12, 4, 0, 48 - (old ? 16 : 0)),
      part([-4, 0, 20, 32, -2, 2], 0, 16, 4, 12, 4, 0, 32),
      part([-4, 4, 8, 20, -2, 2], 16, 16, 8, 12, 4, 16, 32),
      part([4, 4 + aw, 8, 20, -2, 2], old ? 40 : 32, old ? 16 : 48, aw, 12, 4, old ? 40 : 48, old ? 32 : 48),
      part([-4 - aw, -4, 8, 20, -2, 2], 40, 16, aw, 12, 4, 40, 32),
      part([-4, 4, 0, 8, -4, 4], 0, 0, 8, 8, 8, 32, 0),
    ].sort((a, b) => a.c[2] - b.c[2]);

    let minX = 1e9; let maxX = -1e9; let minY = 1e9; let maxY = -1e9;
    for (const p of parts) for (const x of [p.b[0] - 1, p.b[1] + 1]) for (const y of [p.b[2] - 1, p.b[3] + 1]) for (const z of [p.b[4] - 1, p.b[5] + 1]) {
      const r = R(x, y, z); minX = Math.min(minX, r[0]); maxX = Math.max(maxX, r[0]); minY = Math.min(minY, r[1]); maxY = Math.max(maxY, r[1]);
    }
    const K = Math.min((W - 8) / (maxX - minX), (H - 8) / (maxY - minY));
    const offX = (W - (maxX - minX) * K) / 2 - minX * K;
    const offY = H - 4 - maxY * K;

    const face = (tex, O, U, V, sx, sy2, sw, sh) => {
      const o = R(...O); const u = R(...U); const v = R(...V);
      g.setTransform(u[0] * K, u[1] * K, v[0] * K, v[1] * K, o[0] * K + offX, o[1] * K + offY);
      g.translate(sw / 2, sh / 2); g.scale(1.035, 1.035); g.translate(-sw / 2, -sh / 2);
      g.drawImage(tex, sx, sy2, sw, sh, 0, 0, sw, sh);
    };
    const drawBox = (p, u, v, grow) => {
      const [bx0, bx1, by0, by1, bz0, bz1] = p.b;
      const x0 = bx0 - grow; const x1 = bx1 + grow; const y0 = by0 - grow; const y1 = by1 + grow; const z0 = bz0 - grow; const z1 = bz1 + grow;
      const { w, h, d } = p;
      const ex = (x1 - x0) / w; const ey = (y1 - y0) / h; const ez = (z1 - z0) / d;
      const vis = (n) => R(...n)[2] > 0.001;
      if (vis([0, 0, -1])) face(TX.back, [x1, y0, z0], [-ex, 0, 0], [0, ey, 0], u + 2 * d + w, v + d, w, h);
      if (vis([-1, 0, 0])) face(TX.side, [x0, y0, z0], [0, 0, ez], [0, ey, 0], u, v + d, d, h);
      if (vis([1, 0, 0])) face(TX.side, [x1, y0, z1], [0, 0, -ez], [0, ey, 0], u + d + w, v + d, d, h);
      if (vis([0, 0, 1])) face(TX.front, [x0, y0, z1], [ex, 0, 0], [0, ey, 0], u + d, v + d, w, h);
      if (vis([0, -1, 0])) face(TX.top, [x0, y0, z0], [ex, 0, 0], [0, 0, ez], u + d, v, w, d);
    };
    for (const p of parts) {
      drawBox(p, p.u, p.v, 0);
      if (!old || p.d === 8) drawBox(p, p.ou, p.ov, p.grow);
    }
    g.setTransform(1, 0, 0, 1, 0, 0);
  });
}

async function homeAsync() {
  const p = cur();
  if (!p || S.view !== 'home') return;
  api('skins:list').then((r) => r.skins.find((x) => x.id === r.active)?.dataUrl || null).catch(() => null).then((u) => drawSkin($('#skincv'), account()?.name, u));
  for (const s of S.servers) {
    api('servers:status', s.address).then((st) => {
      const el = $(`#srv-${s.id}`);
      if (!el) return;
      el.innerHTML = `${st.icon ? `<img class="ico" src="${esc(st.icon)}" alt="">` : `<div class="ico">${icon('server', 20)}</div>`}
        <div class="info"><b>${esc(s.name)}</b><span><i class="dot ${st.online ? 'on' : 'off'}"></i>${st.online ? `${st.players?.online ?? '?'} / ${st.players?.max ?? '?'} Spieler · ${esc(st.version || '')}` : 'Offline oder nicht erreichbar'}</span></div>
        <button class="btn sm" data-act="join" data-addr="${esc(s.address)}" ${st.online ? '' : 'disabled'}>${icon('play', 14)} Beitreten</button>
        ${s.pinned ? '<span class="pill acc">Standard</span>' : `<button class="btn sm ghost" data-act="del-server" data-id="${s.id}">${icon('x', 14)}</button>`}`;
    });
  }
  api('screens:list', p.id, 4).then((sh) => {
    const el = $('#homeshots');
    if (el) el.innerHTML = sh.length ? `<div class="grid g2" style="gap:10px">${sh.map((x) => `<div class="shot" data-act="open-shot" data-name="${esc(x.name)}"><img src="${x.url}" loading="lazy" alt=""></div>`).join('')}</div>` : 'Noch keine Screenshots – drücke F2 im Spiel.';
  }).catch(() => {});
  api('news').then((n) => {
    const el = $('#news');
    if (!el) return;
    el.innerHTML = n.map((x) => `<div class="card news lift"><div class="imgw">${x.image ? `<img src="${esc(x.image)}" loading="lazy" alt="">` : ''}</div><div class="nb"><span class="pill ${x.type === 'release' ? 'acc' : ''}">${esc(x.type)}</span><h3 style="margin-top:8px">${esc(x.title)}</h3><p>${esc(x.text)}</p></div></div>`).join('');
  }).catch(() => { const el = $('#news'); if (el) el.innerHTML = '<p class="sub">Keine Verbindung zu den Mojang-News.</p>'; });
}

async function vProfiles() {
  return `
  <div class="head"><div><h1>Profile</h1><p class="sub">Jedes Profil hat eigene Version, Mods, Welten und Einstellungen.</p></div>
    <div class="row"><button class="btn" data-act="import-open">${icon('download')} Importieren</button><button class="btn pri" data-act="new-profile">${icon('plus')} Neues Profil</button></div></div>
  <div class="grid gp">${S.profiles.map((p) => `
    <div class="card lift pcard ${p.id === S.selectedProfile ? 'sel' : ''}" style="--c:${p.color}" data-act="open-instance" data-id="${p.id}">
      <div class="t">${esc(p.name)}</div>
      <div class="row"><span class="pill acc">${esc(pLabel(p))}</span><span class="pill">${gb(p.ram)}</span></div>
      <div class="sub">${ago(p.lastPlayed)}</div>
      <div class="acts">
        <button class="btn sm" data-act="edit-profile" data-id="${p.id}">${icon('edit', 15)}</button>
        <button class="btn sm" data-act="dup-profile" data-id="${p.id}" title="Duplizieren">${icon('copy', 15)}</button>
        <button class="btn sm" data-act="folder" data-id="${p.id}" title="Ordner">${icon('folder', 15)}</button>
        <button class="btn sm danger" data-act="del-profile" data-id="${p.id}" title="Löschen">${icon('trash', 15)}</button>
      </div>
    </div>`).join('')}</div>`;
}

const SK = { list: [], active: null };
async function vSkins() {
  const r = await api('skins:list').catch(() => ({ skins: [], active: null }));
  SK.list = r.skins; SK.active = r.active;
  const a = account();
  return `<div class="head"><div><h1>Skins</h1><p class="sub">${a ? (a.type === 'msa' ? 'Dein Skin wird bei Mojang hochgeladen und ist für alle sichtbar.' : 'Melde dich mit Microsoft an.') : 'Lege zuerst einen Account an.'}</p></div>
    <div class="row"><input type="file" id="skinpick" accept="image/png" hidden><button class="btn" data-act="skin-file">${icon('image', 15)} PNG hinzufügen</button><button class="btn pri" data-act="skin-user">${icon('user', 15)} Von Spielername</button></div></div>
    ${SK.list.length ? `<div class="grid gp" style="grid-template-columns:repeat(auto-fill,minmax(200px,1fr))">${SK.list.map((s) => `
      <div class="card lift skcard ${SK.active === s.id ? 'sel' : ''}">
        <canvas class="skprev" data-skin="${s.id}" width="144" height="132"></canvas>
        <div class="t" style="margin-top:8px">${esc(s.name)}</div>
        <div class="row" style="justify-content:space-between;margin-top:6px"><span class="pill ${s.model === 'slim' ? 'acc' : ''}" data-act="skin-model" data-id="${s.id}" style="cursor:pointer" title="Modell wechseln">${s.model === 'slim' ? 'Slim (Alex)' : 'Classic (Steve)'}</span>${SK.active === s.id ? '<span class="pill acc">Aktiv</span>' : ''}</div>
        <div class="row" style="margin-top:10px"><button class="btn sm pri" data-act="skin-use" data-id="${s.id}" ${a ? '' : 'disabled'}>Verwenden</button><button class="btn sm ghost" data-act="skin-del" data-id="${s.id}" title="Löschen">${icon('trash', 14)}</button></div>
      </div>`).join('')}</div>` : `<div class="empty">${icon('user', 44)}<p>Noch keine Skins. Füge eine PNG-Datei (64×64) hinzu oder lade den Skin eines Spielers.</p></div>`}
    ${SK.active ? `<div class="row" style="margin-top:16px"><button class="btn" data-act="skinlib-reset">Standard-Skin wiederherstellen</button></div>` : ''}`;
}
function drawSkinPreview(canvas, src, slim) {
  const img = new Image();
  img.onload = () => {
    const ctx = canvas.getContext('2d'); ctx.imageSmoothingEnabled = false; ctx.clearRect(0, 0, canvas.width, canvas.height);
    const sc = 4; const aw = slim ? 3 : 4;
    const part = (sx, sy, sw, sh, dx, dy, ox) => ctx.drawImage(img, sx, sy, sw, sh, (ox + dx) * sc, dy * sc, sw * sc, sh * sc);
    const side = (ox, back) => {
      const o = back ? 16 : 0;
      part(8 + o, 8, 8, 8, 4, 0, ox); part(40 + o, 8, 8, 8, 4, 0, ox);
      part(20 + (back ? 12 : 0), 20, 8, 12, 4, 8, ox); part(20 + (back ? 12 : 0), 36, 8, 12, 4, 8, ox);
      const ra = back ? 52 : 44; const la = back ? 44 : 36;
      part(ra, 20, aw, 12, 4 - aw, 8, ox); part(ra, 36, aw, 12, 4 - aw, 8, ox);
      part(la, 52, aw, 12, 12, 8, ox); part(la + 16, 52, aw, 12, 12, 8, ox);
      const rl = back ? 12 : 4; const ll = back ? 28 : 20;
      part(rl, 20, 4, 12, 4, 20, ox); part(rl, 36, 4, 12, 4, 20, ox);
      part(ll, 52, 4, 12, 8, 20, ox); part(ll - 16, 52, 4, 12, 8, 20, ox);
    };
    side(0, false); side(18, true);
  };
  img.src = src;
}
function afterSkins() { document.querySelectorAll('canvas.skprev').forEach((c) => { const s = SK.list.find((x) => x.id === c.dataset.skin); if (s?.dataUrl) drawSkinPreview(c, s.dataUrl, s.model === 'slim'); }); }
function readSkinFile(file) {
  return new Promise((resolve, reject) => {
    const fr = new FileReader();
    fr.onerror = () => reject(new Error('Datei nicht lesbar'));
    fr.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('Das ist keine gültige PNG-Datei'));
      img.onload = () => {
        if (img.width !== 64 || (img.height !== 64 && img.height !== 32)) return reject(new Error(`Der Skin muss 64×64 groß sein (ist ${img.width}×${img.height})`));
        const c = document.createElement('canvas'); c.width = 64; c.height = 64;
        const ctx = c.getContext('2d'); ctx.imageSmoothingEnabled = false; ctx.drawImage(img, 0, 0);
        if (img.height === 32) {
          const flip = (sx, sy, sw, sh, dx, dy) => { ctx.save(); ctx.translate(dx + sw, dy); ctx.scale(-1, 1); ctx.drawImage(img, sx, sy, sw, sh, 0, 0, sw, sh); ctx.restore(); };
          flip(0, 16, 16, 16, 16, 48); flip(40, 16, 16, 16, 32, 48);
        }
        resolve(c.toDataURL('image/png'));
      };
      img.src = fr.result;
    };
    fr.readAsDataURL(file);
  });
}

const IMP = { list: [], q: '', busy: null };
function impHtml() {
  const q = IMP.q.trim().toLowerCase();
  const groups = {};
  for (const e of [...IMP.list].sort((a, b) => (b.supported - a.supported) || a.name.localeCompare(b.name))) { if (q && !(`${e.name} ${e.launcher} ${e.mc} ${e.loader}`.toLowerCase().includes(q))) continue; (groups[e.launcher] = groups[e.launcher] || []).push(e); }
  const body = IMP.busy
    ? `<div class="empty" style="padding:40px 0">${spinner()}<p id="impmsg">${esc(IMP.busy)}</p><div class="pbar on" style="width:260px;margin:12px auto 0"><i id="impbar" style="width:0%"></i></div></div>`
    : IMP.list.length ? Object.entries(groups).map(([l, es]) => `<h2 style="margin:18px 0 8px">${esc(l)} <span class="sub">(${es.length})</span></h2><div class="list">${es.map((e) => `
        <div class="card mrow" style="padding:10px 14px;${e.supported ? '' : 'opacity:.5'}"><div class="info"><b>${esc(e.name)}</b><span>${esc(e.mc || '?')} · ${esc(e.loader)}${e.note ? ' · ' + esc(e.note) : ''}</span></div>
        ${e.supported ? `<button class="btn sm pri" data-act="import-go" data-id="${e.id}">Importieren</button>` : '<span class="pill">nicht möglich</span>'}</div>`).join('')}</div>`).join('') || '<p class="sub">Keine Treffer.</p>'
    : `<div class="empty">${icon('download', 40)}<p>Keine Instanzen anderer Launcher gefunden. Du kannst einen Ordner oder eine .mrpack-Datei wählen.</p></div>`;
  return `<h1>Instanzen importieren</h1><p class="sub">Modrinth App, Prism/MultiMC, CurseForge, Minecraft-Launcher und ATLauncher werden automatisch gefunden. Die Dateien werden kopiert, deine Originale bleiben unverändert. Aurora unterstützt Vanilla, Fabric, Quilt, Forge und NeoForge.</p>
    <div class="row" style="margin:14px 0"><div class="search" style="flex:1">${icon('search', 16)}<input type="search" id="impq" placeholder="Suchen …" value="${esc(IMP.q)}"></div><button class="btn" data-act="import-folder">${icon('folder', 15)} Ordner wählen</button><button class="btn" data-act="import-mrpack">${icon('puzzle', 15)} .mrpack</button></div>
    <div style="max-height:52vh;overflow:auto;padding-right:6px" id="implist">${body}</div>
    <div class="foot"><button class="btn" data-act="import-close" ${IMP.busy ? 'disabled' : ''}>Schließen</button></div>`;
}
function impDraw() { const dlg = $('#modal .dialog'); if (dlg && dlg.querySelector('#implist, #impmsg')) dlg.innerHTML = impHtml(); else openModal(impHtml()); const q = $('#impq'); if (q) q.addEventListener('input', debounce((e) => { IMP.q = e.target.value; impDraw(); const n = $('#impq'); if (n) { n.focus(); n.setSelectionRange(n.value.length, n.value.length); } }, 150)); $('.dialog')?.classList.add('wide'); }
async function impDone(r) {
  IMP.busy = null; closeModal(); await reload();
  toast(`Importiert: ${r.copied} Ordner/Dateien kopiert${r.identified ? `, ${r.identified} Inhalte bei Modrinth erkannt` : ''}`, 'ok', 7000);
  INST.id = r.id; INST.tab = 'content'; INST.items = []; INST.updates = {}; INST.q = ''; INST.filter = 'all'; go('instance');
}

const INST = { id: null, tab: 'content', filter: 'all', q: '', items: [], updates: {}, checking: false, worlds: null };
const CTYPES = { all: 'Alle', mod: 'Mods', resourcepack: 'Resourcepacks', shader: 'Shader' };
async function vInstance() {
  const p = S.profiles.find((x) => x.id === INST.id) || cur();
  if (!p) return `<div class="empty">Profil nicht gefunden.</div>`;
  INST.id = p.id;
  return `
  <div class="head"><div class="row" style="flex-wrap:nowrap;gap:16px">
      <button class="btn sm ghost" data-act="nav" data-id="profiles" title="Zurück">${icon('chevron', 16)}</button>
      <div class="itile" style="--c:${p.color}">${esc(p.name[0].toUpperCase())}</div>
      <div><h1 style="margin:0">${esc(p.name)}</h1><div class="row" style="margin-top:6px"><span class="pill acc">${esc(pLabel(p))}</span><span class="pill">${gb(p.ram)}</span><span class="sub" style="font-size:12.5px">${ago(p.lastPlayed)}</span></div></div></div>
    <div class="row"><button class="btn" data-act="folder" data-id="${p.id}">${icon('folder', 15)} Ordner</button><button class="btn" data-act="settings-export" data-id="${p.id}" title="Alle Minecraft- und Mod-Einstellungen als Datei sichern">${icon('upload', 15)} Einstellungen exportieren</button><button class="btn" data-act="settings-import" data-id="${p.id}" title="Einstellungen aus einer Datei übernehmen">${icon('download', 15)} Importieren</button><button class="btn" data-act="edit-profile" data-id="${p.id}">${icon('edit', 15)} Bearbeiten</button><button class="btn pri" data-act="inst-play" data-id="${p.id}">${icon('play', 15)} Spielen</button></div></div>
  <div class="seg" style="margin-bottom:18px"><button class="${INST.tab === 'content' ? 'on' : ''}" data-act="inst-tab" data-id="content">Inhalt</button><button class="${INST.tab === 'worlds' ? 'on' : ''}" data-act="inst-tab" data-id="worlds">Welten</button></div>
  <div id="ibody"></div>`;
}
async function afterInstance() { await renderInstBody(true); }
async function renderInstBody(reload) {
  const body = $('#ibody');
  if (!body) return;
  const id = INST.id;
  if (INST.tab === 'worlds') {
    body.innerHTML = '<div class="skel"></div>';
    const w = await api('worlds:list', id);
    body.innerHTML = `<h2>${icon('globe', 15)} Welten (${w.worlds.length})</h2><div class="list">${w.worlds.map((x) => `<div class="card mrow"><div class="noimg">${icon('globe')}</div><div class="info"><b>${esc(x.name)}</b><span>${esc(String(x.size ? gb(Math.round(x.size / 2 ** 20)) : ''))}</span></div><button class="btn sm" data-act="inst-backup" data-name="${esc(x.name)}">${icon('download', 14)} Backup</button></div>`).join('') || `<div class="empty">${icon('globe', 40)}<p>Noch keine Welten.</p></div>`}</div>`;
    return;
  }
  if (reload || !INST.items.length) {
    body.innerHTML = '<div class="skel"></div>';
    try { INST.items = await api('mods:installed', id); } catch (e) { INST.items = []; toast(e.message, 'err'); }
  }
  const q = INST.q.trim().toLowerCase();
  const items = INST.items.filter((m) => (INST.filter === 'all' || m.type === INST.filter) && (!q || m.title.toLowerCase().includes(q) || m.file.toLowerCase().includes(q)));
  const nUpd = Object.keys(INST.updates).length;
  const counts = (t) => INST.items.filter((m) => t === 'all' || m.type === t).length;
  body.innerHTML = `
    <div class="row" style="justify-content:space-between;margin-bottom:16px">
      <div class="seg">${Object.entries(CTYPES).map(([k, l]) => `<button class="${INST.filter === k ? 'on' : ''}" data-act="inst-filter" data-id="${k}">${l} <span class="cnt">${counts(k)}</span></button>`).join('')}</div>
      <div class="row"><div class="search">${icon('search', 16)}<input type="search" id="iq" placeholder="Inhalt durchsuchen …" value="${esc(INST.q)}"></div>
        <button class="btn" data-act="inst-check">${INST.checking ? spinner() : icon('refresh', 15)} Updates suchen</button>
        ${nUpd ? `<button class="btn pri" data-act="inst-update-all">${icon('download', 15)} ${nUpd} aktualisieren</button>` : ''}
        <button class="btn pri" data-act="inst-add">${icon('plus', 15)} Inhalt hinzufügen</button></div>
    </div>
    <div class="list tiles">${items.length ? items.map((m) => `
      <div class="card mrow" style="${m.enabled ? '' : 'opacity:.55'}">
        ${m.icon ? `<img src="${esc(m.icon)}" loading="lazy" alt="">` : `<div class="noimg">${icon('puzzle')}</div>`}
        <div class="info"><b>${esc(m.title)}</b><span>${esc(m.version || 'manuell hinzugefügt')}${m.auto ? ' · Abhängigkeit' : ''}</span></div>
        <span class="pill">${esc(CTYPES[m.type] || m.type)}</span>
        ${INST.updates[m.file] ? `<button class="btn sm pri" data-act="inst-update" data-id="${esc(m.projectId)}" data-type="${m.type}" title="Neue Version ${esc(INST.updates[m.file])}">${icon('download', 14)} ${esc(INST.updates[m.file])}</button>` : ''}
        ${m.type === 'mod' ? `<div class="sw ${m.enabled ? 'on' : ''}" data-act="inst-toggle" data-file="${esc(m.file)}" title="${m.enabled ? 'Deaktivieren' : 'Aktivieren'}"></div>` : ''}
        <button class="btn sm danger" data-act="inst-remove" data-file="${esc(m.file)}" data-type="${m.type}" title="Entfernen">${icon('trash', 15)}</button>
      </div>`).join('') : `<div class="empty">${icon('puzzle', 40)}<p>${INST.items.length ? 'Nichts gefunden.' : 'Noch nichts installiert. Mit „Inhalt hinzufügen“ findest du Mods, Shader und Resourcepacks.'}</p></div>`}</div>`;
  const iq = $('#iq');
  if (iq) iq.addEventListener('input', debounce((e) => { INST.q = e.target.value; renderInstBody(false).then(() => { const n = $('#iq'); if (n) { n.focus(); n.setSelectionRange(n.value.length, n.value.length); } }); }, 200));
}

const TYPES = { mod: 'Mods', modpack: 'Modpacks', resourcepack: 'Resourcepacks', shader: 'Shader' };
async function vMods() {
  const p = cur();
  if (!p) return `<div class="empty">Erstelle zuerst ein Profil.</div>`;
  return `
  <div class="head"><div><h1>Mods & Packs</h1><p class="sub">Installation direkt in das gewählte Profil – Abhängigkeiten werden automatisch geladen.</p></div>${profileSelect()}</div>
  <div class="row" style="justify-content:space-between;margin-bottom:16px">
    <div class="seg" id="tseg">${Object.entries(TYPES).map(([k, l]) => `<button class="${M.type === k ? 'on' : ''}" data-act="mtype" data-id="${k}">${l}</button>`).join('')}</div>
    ${M.type === 'modpack' ? '' : `<div class="seg"><button class="${M.tab === 'discover' ? 'on' : ''}" data-act="mtab" data-id="discover">Entdecken</button><button class="${M.tab === 'installed' ? 'on' : ''}" data-act="mtab" data-id="installed">Installiert</button></div>`}
  </div>
  <div id="mbody"></div>`;
}
async function afterMods() { await renderModBody(); }

async function renderModBody() {
  const body = $('#mbody');
  if (!body) return;
  const p = cur();
  if (M.tab === 'discover' || M.type === 'modpack') {
    body.innerHTML = `
      <div class="row" style="margin-bottom:14px">
        <div class="search">${icon('search', 16)}<input type="search" id="mq" placeholder="${TYPES[M.type]} durchsuchen …" value="${esc(M.q)}"></div>
        <select id="msort"><option value="relevance">Relevanz</option><option value="downloads">Beliebteste</option><option value="updated">Zuletzt aktualisiert</option><option value="newest">Neueste</option></select>
      </div>
      <div class="list tiles" id="results"></div>`;
    $('#msort').value = M.sort;
    $('#mq').addEventListener('input', debounce((e) => { M.q = e.target.value; searchMods(); }, 350));
    $('#msort').addEventListener('change', (e) => { M.sort = e.target.value; searchMods(); });
    await refreshInstalled();
    searchMods();
  } else {
    body.innerHTML = '<div class="list tiles" id="results"><div class="skel"></div></div>';
    await refreshInstalled();
    const items = M.installed.filter((m) => m.type === M.type);
    $('#results').innerHTML = (M.type === 'mod' ? `<div class="row" style="margin-bottom:6px"><button class="btn" data-act="update-all">${icon('refresh')} Alle aktualisieren</button><button class="btn" data-act="folder" data-id="${p.id}" data-sub="mods">${icon('folder')} Ordner</button></div>` : `<div class="row" style="margin-bottom:6px"><button class="btn" data-act="folder" data-id="${p.id}" data-sub="${M.type === 'shader' ? 'shaderpacks' : 'resourcepacks'}">${icon('folder')} Ordner</button></div>`) +
      (items.length ? items.map((m) => `
        <div class="card mrow" style="${m.enabled ? '' : 'opacity:.55'}">
          ${m.icon ? `<img src="${esc(m.icon)}" loading="lazy" alt="">` : `<div class="noimg">${icon('puzzle')}</div>`}
          <div class="info"><b>${esc(m.title)}</b><span>${esc(m.version || 'manuell hinzugefügt')}${m.auto ? ' · Abhängigkeit' : ''}</span></div>
          ${m.type === 'mod' ? `<div class="sw ${m.enabled ? 'on' : ''}" data-act="toggle-mod" data-file="${esc(m.file)}" title="${m.enabled ? 'Deaktivieren' : 'Aktivieren'}"></div>` : ''}
          <button class="btn sm danger" data-act="rm-mod" data-file="${esc(m.file)}" data-type="${m.type}">${icon('trash', 15)}</button>
        </div>`).join('') : `<div class="empty">${icon('puzzle', 40)}<p>Noch nichts installiert.</p></div>`);
  }
}

async function refreshInstalled() {
  try { M.installed = await api('mods:installed', cur().id); } catch { M.installed = []; }
}

let searchSeq = 0;
async function searchMods() {
  const box = $('#results');
  if (!box) return;
  const seq = ++searchSeq;
  box.style.minHeight = box.offsetHeight + 'px';
  box.innerHTML = '<div class="skel"></div><div class="skel"></div><div class="skel"></div><div class="skel"></div>';
  try {
    const r = await api('mods:search', cur().id, { query: M.q, type: M.type, sort: M.sort });
    if (seq !== searchSeq || !$('#results')) return;
    if (r.needsLoader) {
      box.innerHTML = `<div class="empty">${icon('puzzle', 40)}<p>Dieses Profil nutzt <b>Vanilla</b> – Mods brauchen Fabric oder Quilt.</p><br><button class="btn pri" data-act="edit-profile" data-id="${cur().id}">Profil anpassen</button></div>`;
      return;
    }
    M.results = r.hits;
    box.style.minHeight = '';
    let featured = '';
    if (M.type === 'mod' && !M.q.trim() && M.sort === 'relevance') {
      const f = await api('mods:featured', cur().id).catch(() => null);
      if (f && f.supported) {
        const vs = f.versions;
        featured = `<div class="card mrow feat">
          <img src="assets/logo-256.png" alt="">
          <div class="info"><b>${esc(f.name)} <span class="pill acc" style="display:inline-block;vertical-align:middle">Empfohlen</span></b><span>Minimap, Wegpunkte, Freunde &amp; Sprachchat, HUD, Zoom, Fullbright und AFK-Modus – das Aurora-Zubehör für ${esc(cur().name)}.</span><span style="font-size:12px">Version ${esc(f.version)} · Minecraft ${esc(vs.join(', '))}</span></div>
          <button class="btn sm ${f.installed ? '' : 'pri'}" data-act="install-featured" ${f.installed ? 'disabled' : ''}>${f.installed ? `${icon('check', 15)} Installiert` : `${icon('download', 15)} Installieren`}</button>
        </div>`;
      }
    }
    const ids = new Set(M.installed.map((m) => m.projectId));
    box.innerHTML = featured + (r.hits.length ? r.hits.map((h) => `
      <div class="card mrow lift">
        ${h.icon ? `<img src="${esc(h.icon)}" loading="lazy" alt="">` : `<div class="noimg">${icon('puzzle')}</div>`}
        <div class="info"><b>${esc(h.title)}</b><span>${esc(h.description)}</span><span style="font-size:12px">${esc(h.author)} · ${icon('download', 11)} ${Intl.NumberFormat('de', { notation: 'compact' }).format(h.downloads)}</span></div>
        <button class="btn sm ${ids.has(h.id) ? '' : 'pri'}" data-act="install" data-id="${h.id}" ${ids.has(h.id) ? 'disabled' : ''}>${ids.has(h.id) ? `${icon('check', 15)} Installiert` : `${icon('download', 15)} Installieren`}</button>
      </div>`).join('') : `<div class="empty">${icon('search', 40)}<p>Keine Treffer für ${esc(cur().mc)}${M.type === 'mod' ? ' / ' + esc(LOADERS[cur().loader]) : ''}.</p></div>`);
  } catch (e) {
    if (seq === searchSeq && $('#results')) $('#results').innerHTML = `<div class="empty">Suche fehlgeschlagen: ${esc(e.message)}</div>`;
  }
}

function debounce(fn, ms) { let t; return (...a) => { clearTimeout(t); t = setTimeout(() => fn(...a), ms); }; }

async function vOptimize() {
  const p = cur();
  if (!p) return `<div class="empty">Erstelle zuerst ein Profil.</div>`;
  return `
  <div class="head"><div><h1>FPS-Optimierung</h1><p class="sub">Mehr Frames, weniger Ruckler – ein Klick, drei Hebel: Mods, Videoeinstellungen und JVM.</p></div>${profileSelect()}</div>
  <div class="card score" id="score" style="margin-bottom:16px"></div>
  <div class="grid g3" id="presets">${Object.entries(OPT_PRESETS).map(([k, o]) => `
    <div class="card lift preset ${OP.preset === k ? 'on' : ''}" data-act="opreset" data-id="${k}">
      <span class="pill ${k === 'balanced' ? 'acc' : ''}" style="align-self:flex-start">${o.tag}</span>
      <div class="big">${o.title}</div><ul>${o.items.map((i) => `<li>${i}</li>`).join('')}</ul>
    </div>`).join('')}</div>
  <div class="row" style="margin:18px 0 6px"><button class="btn pri" id="oapply" data-act="oapply">${icon('bolt')} Optimierung anwenden</button>
    <span class="sub">${p.loader === 'vanilla' ? 'Hinweis: Das Profil wird dafür auf Fabric umgestellt.' : `Profil: ${esc(p.name)}`}</span></div>
  <div class="steps" id="osteps"></div>
  <div class="grid g2" style="margin-top:22px">
    <div class="card"><h2>${icon('settings')} Speicher & JVM</h2>
      <div class="kv"><span>Arbeitsspeicher</span><span class="row"><input type="range" id="oram" min="1024" max="${Math.max(4096, Math.floor(S.sys.ram / 2 ** 20 * .75 / 512) * 512)}" step="512" value="${p.ram}"><b id="oramv">${gb(p.ram)}</b></span></div>
      <div class="kv"><span>Empfehlung für dieses System</span><button class="btn sm" data-act="ram-rec">${gb(S.sys.recommendedRam)} setzen</button></div>
      <div class="kv"><span>Garbage Collector</span><select id="ojvm"><option value="performance">Performance (G1 optimiert)</option><option value="default">Standard</option><option value="lowmem">Sparsam (Serial)</option></select></div>
      <p class="sub" style="margin-top:8px;font-size:12.5px">Mehr RAM ist nicht immer schneller: 4–6 GB reichen für die meisten Setups.</p>
    </div>
    <div class="card"><h2>${icon('layers')} Videoeinstellungen</h2><div id="ovideo"></div>
      <div class="row" style="margin-top:12px"><button class="btn sm" data-act="vpreset" data-id="low">Niedrig</button><button class="btn sm" data-act="vpreset" data-id="balanced">Ausgewogen</button><button class="btn sm" data-act="vpreset" data-id="quality">Qualität</button></div>
    </div>
  </div>`;
}

async function afterOptimize() {
  const p = cur();
  if (!p) return;
  $('#ojvm').value = p.jvmPreset || 'performance';
  $('#oram').addEventListener('input', (e) => { $('#oramv').textContent = gb(+e.target.value); });
  $('#oram').addEventListener('change', (e) => saveProfilePatch({ ram: +e.target.value }));
  $('#ojvm').addEventListener('change', (e) => saveProfilePatch({ jvmPreset: e.target.value }));
  try { OP.opts = await api('opt:get', p.id); } catch { OP.opts = {}; }
  renderVideo();
  renderSteps();
  refreshScore();
}
async function refreshScore() { try { renderScore(await api('mods:installed', cur().id)); } catch { } }
async function saveProfilePatch(patch) {
  await guard(async () => { await api('profile:save', { ...cur(), ...patch }); await reload(); }, 'Gespeichert');
}
function renderVideo() {
  const o = OP.opts;
  const num = (k, d) => (o[k] !== undefined ? +o[k] : d);
  const slider = (k, label, min, max, d, fmt = (v) => v) => `<div class="kv"><span>${label}</span><span class="row"><input type="range" data-opt="${k}" min="${min}" max="${max}" value="${num(k, d)}"><b>${fmt(num(k, d))}</b></span></div>`;
  $('#ovideo').innerHTML =
    slider('renderDistance', 'Renderdistanz', 2, 32, 12, (v) => v + ' Chunks') +
    slider('simulationDistance', 'Simulationsdistanz', 5, 32, 12, (v) => v + ' Chunks') +
    slider('maxFps', 'Max. FPS', 30, 260, 260, (v) => (v >= 260 ? '∞' : v)) +
    `<div class="kv"><span>VSync</span><div class="sw ${o.enableVsync === 'true' ? 'on' : ''}" data-act="vsync"></div></div>` +
    `<div class="kv"><span>Grafik</span><select data-optsel="graphicsMode"><option value="0">Schnell</option><option value="1">Detailreich</option><option value="2">Fabelhaft</option></select></div>` +
    `<div class="kv"><span>Partikel</span><select data-optsel="particles"><option value="0">Alle</option><option value="1">Verringert</option><option value="2">Minimal</option></select></div>`;
  $$('[data-optsel]').forEach((s) => { s.value = o[s.dataset.optsel] ?? '0'; });
}
function renderSteps() {
  const box = $('#osteps');
  if (box) box.innerHTML = OP.steps.map((s) => `<span class="step ${s.status}" title="${esc(s.detail || '')}">${s.status === 'busy' ? spinner() : s.status === 'ok' ? icon('check', 14) : s.status === 'skip' ? '–' : ''} ${esc(s.slug)}</span>`).join('');
}

const lineCls = (l) => (/\b(ERROR|FATAL|Exception)\b|^\s+at /.test(l) ? 'e' : /\bWARN\b/.test(l) ? 'w' : l.startsWith('[Aurora]') || l.startsWith('────') ? 'a' : '');
function vConsole() {
  return `<div class="head"><div><h1>Konsole</h1><p class="sub">Live-Ausgabe von Minecraft und dem Launcher.</p></div>
    <div class="row"><button class="btn" data-act="copy-log">${icon('copy')} Kopieren</button><button class="btn" data-act="clear-log">${icon('trash')} Leeren</button>${S.game.state === 'running' ? `<button class="btn danger" data-act="play">${icon('stop')} Spiel beenden</button>` : ''}</div></div>
    <div class="console" id="con">${S.logs.map((l) => `<div class="l ${lineCls(l)}">${esc(l)}</div>`).join('') || '<span class="sub">Noch keine Ausgabe.</span>'}</div>`;
}

async function vWorlds() {
  const p = cur();
  if (!p) return `<div class="empty">Erstelle zuerst ein Profil.</div>`;
  const d = await api('worlds:list', p.id);
  const dt = (t) => new Date(t).toLocaleString('de', { dateStyle: 'medium', timeStyle: 'short' });
  return `
  <div class="head"><div><h1>Welten & Backups</h1><p class="sub">Sichere deine Welten und stelle sie jederzeit wieder her.</p></div><div class="row">${profileSelect()}<button class="btn" data-act="folder" data-id="${p.id}" data-sub="saves">${icon('folder')} Ordner</button></div></div>
  <h2>${icon('globe', 15)} Welten (${d.worlds.length})</h2>
  <div class="list">${d.worlds.map((w) => `<div class="card mrow lift"><div class="noimg">${icon('globe', 24)}</div><div class="info"><b>${esc(w.name)}</b><span>${fmtBytes(w.size)} · zuletzt gespielt ${dt(w.mtime)}</span></div><button class="btn sm pri" data-act="backup" data-name="${esc(w.name)}">${icon('download', 15)} Backup</button></div>`).join('') || `<div class="empty">${icon('globe', 40)}<p>Noch keine Welten in diesem Profil.</p></div>`}</div>
  <section><h2>${icon('copy', 15)} Backups (${d.backups.length})</h2>
  <div class="list">${d.backups.map((b) => `<div class="card mrow"><div class="noimg">${icon('download', 22)}</div><div class="info"><b>${esc(b.file.split('__')[0])}</b><span>${dt(b.mtime)} · ${fmtBytes(b.size)}</span></div><button class="btn sm" data-act="restore" data-file="${esc(b.file)}">${icon('refresh', 15)} Wiederherstellen</button><button class="btn sm danger" data-act="del-backup" data-file="${esc(b.file)}">${icon('trash', 15)}</button></div>`).join('') || '<p class="sub">Noch keine Backups.</p>'}</div></section>`;
}

async function vGallery() {
  const p = cur();
  if (!p) return `<div class="empty">Erstelle zuerst ein Profil.</div>`;
  const sh = await api('screens:list', p.id, 300);
  const clips = await api('clips:list').catch(() => []);
  const cs = await api('clips:status').catch(() => ({ enabled: false, key: '' }));
  const clipHtml = `<h2 style="margin-top:30px">${icon('play', 15)} Clips (${clips.length})</h2>
    ${S.settings.clips ? `<p class="sub" style="margin-bottom:12px">Drücke <b>${esc(cs.key)}</b> im Spiel, um die letzten 30–60 Sekunden zu speichern.</p>` : `<p class="sub" style="margin-bottom:12px">Clip-Aufnahme ist aus. Du kannst sie in den Einstellungen einschalten (Hotkey <b>${esc(cs.key)}</b>).</p>`}
    ${clips.length ? `<div class="shots">${clips.map((c) => `<div class="shot clip" data-act="clip-view" data-name="${esc(c.name)}" data-url="${esc(c.url)}"><video src="${c.url}#t=0.5" preload="metadata" muted></video><span>${new Date(c.time).toLocaleString('de')} · ${(c.size / 1048576).toFixed(1)} MB</span></div>`).join('')}</div>` : ''}`;
  return `
  <div class="head"><div><h1>Galerie</h1><p class="sub">${sh.length} Screenshots in „${esc(p.name)}“</p></div><div class="row">${profileSelect()}<button class="btn" data-act="folder" data-id="${p.id}" data-sub="screenshots">${icon('folder')} Ordner</button></div></div>
  ${sh.length ? `<div class="shots">${sh.map((x) => `<div class="shot" data-act="open-shot" data-name="${esc(x.name)}"><img src="${x.url}" loading="lazy" alt=""><span>${new Date(x.mtime).toLocaleString('de')}</span></div>`).join('')}</div>` : `<div class="empty">${icon('image', 44)}<p>Noch keine Screenshots – drücke <b>F2</b> im Spiel.</p></div>`}
  ${clipHtml}`;
}

const ccBadge = () => '<span class="cc-badge"><img src="assets/logo-64.png" alt=""><span><b>CUSTOM CLIENT</b><small>Kein offizielles Minecraft-Produkt</small></span></span>';
function vSettings() {
  const st = S.settings;
  return `
  <div class="head"><div><h1>Einstellungen</h1><p class="sub">Accounts, Design und Launcher-Verhalten.</p></div></div>
  <div class="grid g2">
    <div class="card"><h2>${icon('user', 15)} Accounts</h2>
      <div class="list" style="margin-bottom:14px">${S.accounts.map((a) => `
        <div class="card mrow" style="padding:10px 12px;${a.id === S.selectedAccount ? 'border-color:var(--a1)' : ''}">
          <div class="avatar" style="width:40px;height:40px">${esc(a.name[0].toUpperCase())}<img src="https://minotar.net/helm/${encodeURIComponent(a.name)}/64" alt=""></div>
          <div class="info"><b>${esc(a.name)}</b><span>${'Microsoft-Konto'}</span></div>
          ${a.id === S.selectedAccount ? '<span class="pill acc">Aktiv</span>' : `<button class="btn sm" data-act="acc-select" data-id="${a.id}">Wählen</button>`}
          <button class="btn sm ghost" data-act="acc-remove" data-id="${a.id}">${icon('x', 14)}</button>
        </div>`).join('') || '<p class="sub">Noch kein Account.</p>'}</div>
      <button class="btn pri" data-act="acc-ms" style="width:100%">Mit Microsoft anmelden</button>
    </div>
    <div class="card"><h2>${icon('star', 15)} Design</h2>
      <label class="f">Farbthema</label>
      <div class="swatches themes" id="themes">${Object.entries(THEMES).map(([k, [a, b]]) => `<i data-act="theme" data-id="${k}" class="${curTheme() === k ? 'on' : ''}" style="background:linear-gradient(120deg,${a},${b})" title="${k}"></i>`).join('')}</div>
      <label class="f" style="margin-top:20px">Skin auf der Startseite</label>
      <div class="row" style="flex-wrap:nowrap"><input type="text" id="skinname" placeholder="Minecraft-Name (leer = Account-Name)" value="${esc(lsGet('aurora-skin-name') || '')}" style="flex:1"><button class="btn" data-act="skin-name">OK</button></div>
      <div class="row" style="margin-top:8px"><label class="btn sm" style="cursor:pointer">PNG-Datei wählen<input type="file" id="skinfile" accept="image/png" hidden></label><button class="btn sm ghost" data-act="skin-reset">Zurücksetzen</button></div>
      <p class="sub" style="font-size:12px;margin-top:6px">Offline-Accounts haben keinen eigenen Skin. Hier wählst du, welcher Skin angezeigt wird.</p>
      <h2 style="margin-top:26px">${icon('settings', 15)} Launcher</h2>
      <div class="kv"><span>Beim Spielstart minimieren</span><div class="sw ${st.minimizeOnLaunch ? 'on' : ''}" data-act="set-min"></div></div>
      <div class="kv"><span>Standard-RAM neuer Profile</span><span class="row"><input type="range" id="defram" min="1024" max="16384" step="512" value="${st.defaultRam}"><b id="deframv">${gb(st.defaultRam)}</b></span></div>
      <div class="kv"><span>Aurora Boost Mod automatisch installieren</span><div class="sw ${st.autoInstallMod !== false ? 'on' : ''}" data-act="set-automod"></div></div>
      <div class="kv"><span>Startanimation</span><div class="sw ${lsGet('aurora-splash') === 'off' ? '' : 'on'}" data-act="set-splash"></div></div>
      <div class="kv"><span>Sound der Startanimation</span><div class="sw ${lsGet('aurora-splash-sound') === 'off' ? '' : 'on'}" data-act="set-splash-sound"></div></div>
      <div class="kv"><span>Discord-Status (zeigt „Aurora Client“ als Spiel)</span><div class="sw ${st.discord !== false ? 'on' : ''}" data-act="set-discord"></div></div>
      <div class="kv"><span>Clips aufnehmen (letzte 30–60 s per Hotkey, kostet FPS)</span><div class="sw ${st.clips ? 'on' : ''}" data-act="set-clips"></div></div>
      <div class="kv"><span>Freunde & Aurora-Logo (Verbindung zum Aurora Hub)</span><div class="sw ${st.hub !== false ? 'on' : ''}" data-act="set-hub"></div></div>
      <div class="kv"><span>Version ${esc(S.appVersion || '')}</span><button class="btn sm" data-act="check-update">${icon('refresh', 15)} Nach Updates suchen</button></div>
      <div class="kv"><span>Datenordner</span><button class="btn sm" data-act="open-data">${icon('folder', 15)} Öffnen</button></div>
      <div class="kv"><span>Aurora Client Rust Edition (Horizon)</span><span class="sub">by ItzPhenix</span></div>
      <div class="kv"><span></span>${ccBadge()}</div>
      <div class="legal" style="margin-top:14px">
        <p class="sub">Inoffizielles Fan-Projekt. Kein offizielles Minecraft-Produkt, nicht von Mojang oder Microsoft genehmigt und nicht mit ihnen verbunden. „Minecraft“ ist eine Marke von Mojang AB.</p>
        <p class="sub">Spieldateien, Bibliotheken, Ressourcen und die Java-Laufzeit lädt dein Rechner beim Start direkt von den Servern von Mojang und Microsoft. Aurora Client verteilt keine Minecraft-Dateien. Die Anmeldung läuft über den offiziellen Microsoft-Gerätecode, Aurora sieht dein Passwort nie.</p>
        <div class="links"><a class="btn sm" href="https://www.minecraft.net/eula" target="_blank">Minecraft-EULA</a><a class="btn sm" href="https://www.minecraft.net/usage-guidelines" target="_blank">Nutzungsrichtlinien</a><a class="btn sm" href="https://github.com/ItzPhenix/AuroraClient" target="_blank">Quellcode &amp; Lizenz (GPL-3.0)</a><button class="btn sm" data-act="licenses">Open-Source-Lizenzen</button></div>
      </div>
      <div class="kv"><span>System</span><span class="sub">${gb(Math.round(S.sys.ram / 2 ** 20))} RAM · ${S.sys.cpus} Threads</span></div>
    </div>
  </div>`;
}

function renderScore(inst) {
  const p = cur();
  const has = (...n) => inst.some((m) => m.type === 'mod' && m.enabled && n.some((x) => m.title.toLowerCase().includes(x)));
  const o = OP.opts;
  const checks = [
    ['Sodium (Render-Engine)', has('sodium'), 25],
    ['Lithium (Spiellogik)', has('lithium'), 15],
    ['FerriteCore / ModernFix (RAM)', has('ferritecore', 'modernfix'), 10],
    ['ImmediatelyFast / Entity Culling', has('immediatelyfast', 'entity culling'), 10],
    ['Optimierte JVM-Flags', p.jvmPreset === 'performance', 15],
    ['Sinnvoller RAM (3–8 GB)', p.ram >= 3072 && p.ram <= 8192, 10],
    ['VSync aus', o.enableVsync !== 'true', 5],
    ['Renderdistanz ≤ 16', +(o.renderDistance ?? 12) <= 16, 5],
    ['Grafik: Schnell', (o.graphicsMode ?? '0') === '0', 5],
  ];
  const score = checks.reduce((s, [, ok, w]) => s + (ok ? w : 0), 0);
  const C = 2 * Math.PI * 54;
  const el = $('#score');
  if (!el) return;
  el.innerHTML = `<div class="ring"><svg width="130" height="130" viewBox="0 0 130 130"><defs><linearGradient id="rg"><stop offset="0" stop-color="var(--a1)"/><stop offset="1" stop-color="var(--a2)"/></linearGradient></defs><circle class="bgc" cx="65" cy="65" r="54"/><circle class="fg" cx="65" cy="65" r="54" stroke-dasharray="${C}" stroke-dashoffset="${C}" id="ringfg"/></svg><b>${score}</b></div>
    <div style="flex:1"><h3 style="margin-bottom:2px">Performance-Score</h3><p class="sub" style="margin-bottom:14px">${score >= 85 ? 'Perfekt eingestellt – maximale Frames!' : score >= 55 ? 'Solide – da geht noch was.' : 'Viel Potenzial – wende ein Preset an.'}</p>
    <div class="checks">${checks.map(([l, ok]) => `<div class="chk ${ok ? 'ok' : ''}"><i>${ok ? icon('check', 12) : ''}</i>${l}</div>`).join('')}</div></div>`;
  requestAnimationFrame(() => requestAnimationFrame(() => { const r = $('#ringfg'); if (r) r.style.strokeDashoffset = C * (1 - score / 100); }));
}

function openShot(name) {
  const p = cur();
  api('screens:list', p.id, 500).then((list) => {
    const s = list.find((x) => x.name === name);
    if (!s) return;
    openModal(`<div class="lightbox"><img src="${s.url}" alt=""><div class="foot" style="justify-content:space-between"><span class="sub">${esc(s.name)}</span><span class="row"><button class="btn" data-act="shot-open" data-name="${esc(name)}">${icon('folder')} Öffnen</button><button class="btn" data-act="shot-send" data-name="${esc(name)}">${icon('send', 14)} An Freund</button><button class="btn danger" data-act="shot-del" data-name="${esc(name)}">${icon('trash')} Löschen</button><button class="btn pri" id="shot-x">Schließen</button></span></div></div>`);
    $('.dialog').classList.add('wide');
    $('#shot-x').onclick = closeModal;
  });
}

async function profileDialog(id) {
  if (!S.versions) S.versions = await guard(() => api('versions'));
  if (!S.versions) return;
  const p = id ? S.profiles.find((x) => x.id === id) : { name: '', mc: S.versions.latest.release, loader: 'fabric', ram: S.settings.defaultRam, jvmPreset: 'performance', jvmArgs: '', width: 0, height: 0, javaPath: '', color: COLORS[S.profiles.length % COLORS.length] };
  const st = { ...p };
  const fill = (snap) => {
    const list = S.versions.versions.filter((v) => v.type === 'release' || (snap && v.type === 'snapshot'));
    $('#pf-mc').innerHTML = list.map((v) => `<option value="${v.id}" ${v.id === st.mc ? 'selected' : ''}>${v.id}${v.type === 'snapshot' ? ' (Snapshot)' : ''}</option>`).join('');
  };
  openModal(`<h1>${id ? 'Profil bearbeiten' : 'Neues Profil'}</h1>
    <div class="field"><label class="f">Name</label><input type="text" id="pf-name" value="${esc(st.name)}" placeholder="z. B. Survival 1.21"></div>
    <div class="grid g2"><div class="field"><label class="f">Minecraft-Version</label><select id="pf-mc"></select></div>
      <div class="field"><label class="f">&nbsp;</label><label class="row sub" style="padding:9px 0"><input type="checkbox" id="pf-snap"> Snapshots anzeigen</label></div></div>
    <div class="field"><label class="f">Mod-Loader</label><div class="seg" id="pf-loader">${Object.entries(LOADERS).map(([k, l]) => `<button data-v="${k}" class="${st.loader === k ? 'on' : ''}">${l}</button>`).join('')}</div></div>
    <div class="field"><label class="f">Arbeitsspeicher: <b id="pf-ramv">${gb(st.ram)}</b></label><input type="range" id="pf-ram" min="1024" max="${Math.max(4096, Math.floor(S.sys.ram / 2 ** 20 * .75 / 512) * 512)}" step="512" value="${st.ram}"></div>
    <div class="grid g2"><div class="field"><label class="f">JVM-Profil</label><select id="pf-jvm"><option value="performance">Performance</option><option value="default">Standard</option><option value="lowmem">Sparsam</option></select></div>
      <div class="field"><label class="f">Fenstergröße (leer = Standard)</label><div class="row" style="flex-wrap:nowrap"><input type="number" id="pf-w" placeholder="Breite" value="${st.width || ''}"><input type="number" id="pf-h" placeholder="Höhe" value="${st.height || ''}"></div></div></div>
    <div class="field"><label class="f">Zusätzliche JVM-Argumente</label><input type="text" id="pf-args" value="${esc(st.jvmArgs)}" placeholder="-Dfoo=bar"></div>
    <div class="field"><label class="f">Eigener Java-Pfad (optional – sonst lädt Aurora Java automatisch)</label><input type="text" id="pf-java" value="${esc(st.javaPath)}" placeholder="C:\\Program Files\\Java\\…\\javaw.exe"></div>
    <div class="field"><label class="f">Farbe</label><div class="swatches" id="pf-colors">${COLORS.map((c) => `<i style="background:${c}" data-c="${c}" class="${st.color === c ? 'on' : ''}"></i>`).join('')}</div></div>
    <div class="foot"><button class="btn" id="pf-cancel">Abbrechen</button><button class="btn pri" id="pf-save">${id ? 'Speichern' : 'Erstellen'}</button></div>`);
  fill(false);
  $('#pf-jvm').value = st.jvmPreset;
  $('#pf-snap').onchange = (e) => fill(e.target.checked);
  $('#pf-ram').oninput = (e) => { $('#pf-ramv').textContent = gb(+e.target.value); };
  $('#pf-loader').onclick = (e) => { const b = e.target.closest('button'); if (!b) return; st.loader = b.dataset.v; $$('#pf-loader button').forEach((x) => x.classList.toggle('on', x === b)); };
  $('#pf-colors').onclick = (e) => { const i = e.target.closest('i'); if (!i) return; st.color = i.dataset.c; $$('#pf-colors i').forEach((x) => x.classList.toggle('on', x === i)); };
  $('#pf-cancel').onclick = closeModal;
  $('#pf-save').onclick = async () => {
    const out = { ...st, id: p.id, name: $('#pf-name').value.trim(), mc: $('#pf-mc').value, ram: +$('#pf-ram').value, jvmPreset: $('#pf-jvm').value, jvmArgs: $('#pf-args').value.trim(), width: +$('#pf-w').value || 0, height: +$('#pf-h').value || 0, javaPath: $('#pf-java').value.trim() };
    const nid = await guard(() => api('profile:save', out));
    if (!nid) return;
    if (!id) await api('profile:select', nid);
    closeModal();
    await reload();
    go(S.view);
  };
}

const UPD_STEPS = [['download', 'Update herunterladen'], ['verify', 'Prüfen und entpacken'], ['install', 'Dateien installieren'], ['restart', 'Aurora Client neu starten']];
function drawUpdate() {
  const u = S.updating; if (!u) return;
  const idx = UPD_STEPS.findIndex(([k]) => k === u.phase);
  const steps = UPD_STEPS.map(([k, label], i) => {
    const st = i < idx ? 'done' : i === idx ? 'now' : 'todo';
    const extra = k === 'download' && st === 'now' ? ` · ${u.pct}%` : '';
    return `<div class="ustep ${st}"><i>${st === 'done' ? icon('check', 14) : st === 'now' ? '<b class="spin"></b>' : ''}</i><span>${label}${extra}</span></div>`;
  }).join('');
  const pct = Math.round(((idx < 0 ? 0 : idx) + (u.phase === 'download' ? u.pct / 100 : 0)) / UPD_STEPS.length * 100);
  const ver = S.update?.latest?.version || '';
  const html = `<div class="updlg"><div class="mark" style="margin:0 auto 14px">${icon('download', 26)}</div><h1 style="text-align:center">Aurora Client wird aktualisiert</h1><p class="sub" style="text-align:center">${esc(S.appVersion || '')} → ${esc(ver)}</p>
    <div class="pbar on" style="margin:18px 0"><i style="width:${pct}%"></i></div><div class="usteps">${steps}</div>
    <p class="sub" style="text-align:center;margin-top:16px;font-size:12.5px">${u.phase === 'restart' ? 'Gleich geht es weiter …' : 'Bitte das Fenster nicht schließen. Danach startet alles von selbst neu.'}</p></div>`;
  const dlg = $('#modal .dialog');
  if (dlg && dlg.querySelector('.updlg')) dlg.innerHTML = html; else openModal(html);
}
function updateBanner() {
  const u = S.update;
  if (!u?.available) return '';
  const l = u.latest;
  const info = S.updating
    ? `<b>${S.updating.restart ? 'Starte neu …' : `Lade Update ${esc(l.version)} …`}</b><div class="pbar" id="upbar"><i style="width:${S.updating.pct}%"></i></div>`
    : `<b>Update ${esc(l.version)} verfügbar</b><span>${esc((l.changelog || [])[0] || 'Neue Version')}</span>`;
  return `<div class="update">${icon('download', 22)}<div class="info">${info}</div>${S.updating ? '' : `<button class="btn pri" data-act="do-update">Jetzt aktualisieren</button>`}</div>`;
}
async function checkUpdate(manual) {
  try {
    S.update = await api('update:check');
    if (S.update.available) {
      if (manual) toast(`Update ${S.update.latest.version} verfügbar`, 'ok');
      if (S.view === 'home' && $('#updatebox')) $('#updatebox').innerHTML = updateBanner();
    } else if (manual) toast('Du nutzt die neueste Version', 'ok');
  } catch (e) { if (manual) toast('Update-Prüfung fehlgeschlagen: ' + e.message, 'err'); }
}


function hubStatusPill() {
  const h = S.hub;
  if (h.status === 'online') return `<span class="pill good">${icon('check', 13)} Verbunden${h.verified ? '' : ' (ohne Microsoft-Konto)'}</span>`;
  if (h.status === 'connecting') return `<span class="pill">${spinner()} Verbinde</span>`;
  if (h.status === 'error') return `<span class="pill bad">${esc(h.error || 'Fehler')}</span>`;
  return `<span class="pill">Offline</span>`;
}
function friendActivity(f) {
  if (f.hosting) return `<span class="dot on"></span>Welt „${esc(f.hosting.world)}“ ist offen (${f.hosting.players}/${f.hosting.max})`;
  if (f.ingame) return `<span class="dot on"></span>Im Spiel${f.server ? ' auf ' + esc(f.server) : ''}`;
  if (f.online) return `<span class="dot on"></span>Im Launcher`;
  return `<span class="dot"></span>Offline`;
}
function friendsBody() {
  const h = S.hub;
  if (!account()) return `<div class="empty">${icon('user', 40)}<p>Lege unter Setup einen Account an, um Freunde zu nutzen.</p></div>`;
  if (S.settings.hub === false) return `<div class="empty">${icon('users', 40)}<p>Freunde sind in den Einstellungen ausgeschaltet.</p></div>`;
  const req = h.incoming.map((n) => `<div class="card mrow"><img class="fhead" src="https://minotar.net/helm/${encodeURIComponent(n)}/48" alt=""><div class="info"><b>${esc(n)}</b><span>möchte dein Freund sein</span></div><button class="btn sm pri" data-act="fr-accept" data-name="${esc(n)}">${icon('check', 15)} Annehmen</button><button class="btn sm" data-act="fr-decline" data-name="${esc(n)}">${icon('x', 15)}</button></div>`).join('');
  const list = h.friends.map((f) => {
    const joined = h.joined.find((j) => j.key === f.name.toLowerCase());
    return `<div class="card mrow lift"><div class="fwrap"><img class="fhead" src="https://minotar.net/helm/${encodeURIComponent(f.name)}/48" alt=""><i class="fdot ${f.online ? 'on' : ''}"></i></div>
      <div class="info"><b>${esc(f.name)}</b><span>${friendActivity(f)}</span></div>
      ${f.hosting ? `<button class="btn sm pri" data-act="fr-join" data-name="${esc(f.name)}">${icon('globe', 15)} Welt beitreten</button>` : ''}
      ${f.server && !f.hosting ? `<button class="btn sm" data-act="play" data-addr="${esc(f.server)}">${icon('play', 14)} Nachspielen</button>` : ''}
      ${joined ? `<span class="pill acc" title="Lokaler Eingang">127.0.0.1:${joined.port}</span>` : ''}
      ${f.online ? `<button class="btn sm" data-act="party-invite" data-name="${esc(f.name)}" title="In die Party einladen">${icon('users', 14)}</button>` : ''}
      <button class="btn sm ${f.unread ? 'pri' : ''}" data-act="fr-chat" data-name="${esc(f.name)}">${icon('chat', 15)} Chat${f.unread ? ` <b class="badge" style="position:static">${f.unread}</b>` : ''}</button>
      <button class="btn sm ghost" data-act="fr-remove" data-name="${esc(f.name)}" title="Entfernen">${icon('trash', 15)}</button></div>`;
  }).join('');
  return `${req ? `<h2>${icon('user', 15)} Anfragen (${h.incoming.length})</h2><div class="list">${req}</div>` : ''}
    <h2 style="margin-top:${req ? 26 : 0}px">${icon('users', 15)} Freunde (${h.friends.length})</h2>
    <div class="list">${list || `<div class="empty">${icon('users', 40)}<p>Noch keine Freunde. Gib oben einen Namen ein.</p></div>`}</div>
    ${h.outgoing.length ? `<p class="sub" style="margin-top:18px">Offene Anfragen: ${h.outgoing.map((n) => `<span class="pill">${esc(n)}</span>`).join(' ')}</p>` : ''}`;
}
async function vFriends() {
  try { S.hub = await api('hub:state'); } catch { }
  return `<div class="head"><div><h1>Freunde</h1><p class="sub">Spiele zusammen: Freunde sehen, wer online ist, und tritt ihren Welten bei, überall auf der Welt.</p></div><div class="row" id="frstatus">${hubStatusPill()}</div></div>
  <div class="card" style="margin-bottom:22px"><div class="row" style="flex-wrap:nowrap"><input type="text" id="friendname" placeholder="Spielername deines Freundes" maxlength="16" style="flex:1"><button class="btn pri" data-act="fr-add">${icon('plus', 16)} Anfrage senden</button></div>
  <p class="sub" style="font-size:12px;margin-top:8px">Dein Freund braucht den Aurora Client mit Freunde-Funktion. Offene Welten sehen nur deine Freunde. Im Chat kannst du Nachrichten, Screenshots, Clips und Modpacks schicken.</p></div>
  <div id="partybox">${partyHtml()}</div>
  <div id="frbody">${friendsBody()}</div>`;
}
function refreshFriends() {
  renderSide();
  if (S.view !== 'friends') return;
  const b = $('#frbody'); if (b) b.innerHTML = friendsBody();
  const st = $('#frstatus'); if (st) st.innerHTML = hubStatusPill();
  const pb = $('#partybox'); if (pb) pb.innerHTML = partyHtml();
}

function pickFriend(title, text) {
  return new Promise((resolve) => {
    const fl = (S.hub.friends || []).map((f) => `<button class="btn" style="width:100%;margin-bottom:8px;justify-content:flex-start" data-pick="${esc(f.name)}"><img class="fhead" style="width:24px;height:24px;border-radius:6px" src="https://minotar.net/helm/${encodeURIComponent(f.name)}/48" alt=""> ${esc(f.name)} <span class="sub">${f.online ? '· online' : ''}</span></button>`).join('');
    openModal(`<h1>${esc(title)}</h1><p class="sub">${esc(text)}</p><div style="margin-top:14px;max-height:50vh;overflow:auto">${fl || '<p class="sub">Du hast noch keine Freunde.</p>'}</div><div class="foot"><button class="btn" id="pf-c">Abbrechen</button></div>`);
    $('#pf-c').onclick = () => { closeModal(); resolve(null); };
    document.querySelectorAll('[data-pick]').forEach((b) => { b.onclick = () => { closeModal(); resolve(b.dataset.pick); }; });
  });
}

const ICE = { iceServers: [{ urls: ['stun:stun.l.google.com:19302', 'stun:stun1.l.google.com:19302'] }] };
const PARTY = { state: null, invite: null, voice: false, muted: false, deaf: false, stream: null, peers: new Map(), speaking: new Set(), ctx: null, timer: null };
const me = () => (account()?.name || S.hub?.name || '').toLowerCase();
function partyHtml() {
  const p = PARTY.state;
  const inv = PARTY.invite ? `<div class="card mrow" style="margin-bottom:12px;border-color:var(--a1)"><div class="info"><b>${esc(PARTY.invite.from)} lädt dich in eine Party ein</b><span>Sprachchat und gemeinsam spielen</span></div><button class="btn sm pri" data-act="party-accept">Annehmen</button><button class="btn sm" data-act="party-decline">Ablehnen</button></div>` : '';
  if (!p || !p.id) return `${inv}<div class="card" style="margin-bottom:22px"><div class="row" style="justify-content:space-between"><div><b>${icon('users', 16)} Party</b><div class="sub" style="font-size:12.5px;margin-top:4px">Spielt zusammen und redet per Sprachchat. Lade Freunde mit dem Personen-Symbol bei ihnen ein.</div></div><button class="btn pri" data-act="party-create">Party erstellen</button></div></div>`;
  const leader = (p.leader || '').toLowerCase() === me();
  const rows = p.members.map((m) => `<div class="pm ${PARTY.speaking.has(m.name.toLowerCase()) ? 'talk' : ''}" data-pm="${esc(m.name.toLowerCase())}"><img class="fhead" src="https://minotar.net/helm/${encodeURIComponent(m.name)}/48" alt=""><span>${esc(m.name)}${m.name === p.leader ? ' <small>Leiter</small>' : ''}</span>${m.voice ? `<span class="vstate">${m.voice.deaf ? `<i class="off" title="Ton aus">${icon('headphones-off', 15)}</i>` : ''}${m.voice.muted ? `<i class="off" title="Mikrofon aus">${icon('mic-off', 15)}</i>` : `<i class="on" title="Im Sprachchat">${icon('mic', 15)}</i>`}</span>` : ''}${leader && m.name.toLowerCase() !== me() ? `<button class="btn sm ghost" data-act="party-kick" data-name="${esc(m.name)}" title="Entfernen">${icon('x', 12)}</button>` : ''}</div>`).join('');
  return `${inv}<div class="card" style="margin-bottom:22px"><div class="row" style="justify-content:space-between;margin-bottom:12px"><b>${icon('users', 16)} Party (${p.members.length})</b>
    <div class="row">${PARTY.voice ? `<button class="btn sm vbtn ${PARTY.muted ? 'danger' : 'ok'}" data-act="party-mute" title="Mikrofon an/aus">${icon(PARTY.muted ? 'mic-off' : 'mic', 16)}<span>${PARTY.muted ? 'Stumm' : 'Mikro'}</span></button><button class="btn sm vbtn ${PARTY.deaf ? 'danger' : 'ok'}" data-act="party-deaf" title="Ton an/aus">${icon(PARTY.deaf ? 'headphones-off' : 'headphones', 16)}<span>${PARTY.deaf ? 'Ton aus' : 'Ton'}</span></button><button class="btn sm vbtn danger" data-act="party-voice" title="Sprachchat verlassen">${icon('phone-off', 16)}<span>Verlassen</span></button>` : `<button class="btn sm pri" data-act="party-voice">${icon('mic', 15)} Sprachchat beitreten</button>`}
    ${leader ? `<button class="btn sm" data-act="party-go">Alle rufen</button>` : ''}<button class="btn sm danger" data-act="party-leave">Verlassen</button></div></div>
    <div class="pmlist">${rows}</div></div>`;
}
function refreshParty() { const b = $('#partybox'); if (b) b.innerHTML = partyHtml(); }

const VOICE = { enc: null, reader: null, ctx: null, out: null, an: null, iv: null, dec: new Map(), lastVoice: 0, selfTalk: false, last: '' };
const voiceSupported = () => typeof AudioEncoder !== 'undefined' && typeof AudioDecoder !== 'undefined' && typeof MediaStreamTrackProcessor !== 'undefined';
function applyTalk() { document.querySelectorAll('.pm').forEach((el) => el.classList.toggle('talk', PARTY.speaking.has(el.dataset.pm))); }
function pushVoiceState() {
  const st = { active: PARTY.voice, muted: PARTY.muted, deaf: PARTY.deaf, speaking: VOICE.selfTalk && !PARTY.muted };
  const k = JSON.stringify(st);
  if (k === VOICE.last) return;
  VOICE.last = k;
  api('voice:state', st).catch(() => {});
}
function remoteDecoder(key) {
  let d = VOICE.dec.get(key);
  if (d) return d;
  d = { next: 0, last: 0, dec: null };
  d.dec = new AudioDecoder({
    output: (ad) => {
      try {
        const n = ad.numberOfFrames; const f = new Float32Array(n);
        ad.copyTo(f, { planeIndex: 0, format: 'f32-planar' });
        const buf = VOICE.ctx.createBuffer(1, n, 48000); buf.copyToChannel(f, 0);
        const src = VOICE.ctx.createBufferSource(); src.buffer = buf; src.connect(VOICE.out);
        const now = VOICE.ctx.currentTime;
        let t = d.next;
        if (t < now + 0.015 || t > now + 0.5) t = now + 0.07;
        src.start(t); d.next = t + n / 48000;
      } finally { ad.close(); }
    },
    error: () => VOICE.dec.delete(key),
  });
  d.dec.configure({ codec: 'opus', sampleRate: 48000, numberOfChannels: 1 });
  VOICE.dec.set(key, d);
  return d;
}
aurora.on('voice-frame', ({ name, data }) => {
  if (!PARTY.voice || !VOICE.ctx || PARTY.deaf) return;
  const key = String(name).toLowerCase();
  const d = remoteDecoder(key);
  d.last = Date.now();
  try { d.dec.decode(new EncodedAudioChunk({ type: 'key', timestamp: Math.round(performance.now() * 1000), data })); } catch { VOICE.dec.delete(key); }
  if (!PARTY.speaking.has(key)) { PARTY.speaking.add(key); applyTalk(); }
});
async function joinVoice() {
  if (!PARTY.state?.id) return;
  if (!voiceSupported()) return toast('Sprachchat wird von dieser Electron-Version nicht unterstützt.', 'err', 7000);
  try { PARTY.stream = await navigator.mediaDevices.getUserMedia({ audio: { channelCount: 1, sampleRate: 48000, echoCancellation: true, noiseSuppression: true, autoGainControl: true }, video: false }); }
  catch (e) { return toast('Mikrofon nicht verfügbar: ' + e.message, 'err', 7000); }
  PARTY.voice = true; PARTY.muted = false; PARTY.deaf = false;
  VOICE.ctx = new AudioContext({ sampleRate: 48000 });
  VOICE.ctx.resume().catch(() => {});
  VOICE.out = VOICE.ctx.createGain(); VOICE.out.connect(VOICE.ctx.destination);
  VOICE.an = VOICE.ctx.createAnalyser(); VOICE.an.fftSize = 512;
  VOICE.ctx.createMediaStreamSource(PARTY.stream).connect(VOICE.an);
  const buf = new Uint8Array(VOICE.an.fftSize);
  VOICE.iv = setInterval(() => {
    VOICE.an.getByteTimeDomainData(buf);
    let sum = 0; for (const v of buf) sum += (v - 128) ** 2;
    if (Math.sqrt(sum / buf.length) > 3) VOICE.lastVoice = Date.now();
    const talk = Date.now() - VOICE.lastVoice < 350;
    if (talk !== VOICE.selfTalk) { VOICE.selfTalk = talk; const k = me(); const show = talk && !PARTY.muted; if (show !== PARTY.speaking.has(k)) { show ? PARTY.speaking.add(k) : PARTY.speaking.delete(k); applyTalk(); } pushVoiceState(); }
    for (const [k, d] of VOICE.dec) if (Date.now() - d.last > 450 && PARTY.speaking.has(k)) { PARTY.speaking.delete(k); applyTalk(); }
  }, 40);
  VOICE.enc = new AudioEncoder({
    output: (chunk) => {
      if (PARTY.muted || Date.now() - VOICE.lastVoice > 450) return;
      const b = new Uint8Array(chunk.byteLength); chunk.copyTo(b);
      aurora.send('voice:frame', b);
    },
    error: (e) => toast('Sprachchat-Fehler: ' + e.message, 'err'),
  });
  VOICE.enc.configure({ codec: 'opus', sampleRate: 48000, numberOfChannels: 1, bitrate: 32000, opus: { frameDuration: 20000, application: 'voip', signal: 'voice' } });
  const proc = new MediaStreamTrackProcessor({ track: PARTY.stream.getAudioTracks()[0] });
  VOICE.reader = proc.readable.getReader();
  (async () => {
    try {
      for (;;) {
        const { value, done } = await VOICE.reader.read();
        if (done) break;
        try { if (VOICE.enc?.state === 'configured') VOICE.enc.encode(value); } finally { value.close(); }
      }
    } catch { }
  })();
  pushVoiceState();
  refreshParty();
}
function leaveVoice() {
  const was = PARTY.voice;
  PARTY.voice = false; PARTY.speaking.clear(); VOICE.selfTalk = false;
  clearInterval(VOICE.iv);
  try { VOICE.reader?.cancel(); } catch { }
  try { VOICE.enc?.close(); } catch { }
  for (const d of VOICE.dec.values()) { try { d.dec.close(); } catch { } }
  VOICE.dec.clear(); VOICE.enc = null; VOICE.reader = null;
  try { VOICE.ctx?.close(); } catch { }
  VOICE.ctx = null;
  PARTY.stream?.getTracks().forEach((t) => t.stop()); PARTY.stream = null;
  if (was) { PARTY.muted = false; PARTY.deaf = false; pushVoiceState(); }
  VOICE.last = '';
  refreshParty();
}
function setMuted(v) { PARTY.muted = v; if (v) { PARTY.speaking.delete(me()); applyTalk(); } pushVoiceState(); refreshParty(); }
function setDeaf(v) {
  PARTY.deaf = v;
  if (VOICE.out) VOICE.out.gain.value = v ? 0 : 1;
  if (v) { for (const d of VOICE.dec.values()) d.last = 0; PARTY.speaking.clear(); applyTalk(); }
  pushVoiceState(); refreshParty();
}
aurora.on('voice-cmd', (cmd) => {
  if (cmd === 'join') return PARTY.voice ? null : joinVoice();
  if (!PARTY.voice) return;
  if (cmd === 'leave') leaveVoice();
  else if (cmd === 'mute') setMuted(!PARTY.muted);
  else if (cmd === 'deaf') setDeaf(!PARTY.deaf);
});
aurora.on('party', (m) => {
  PARTY.state = m.id ? m : null;
  if (!m.id && PARTY.voice) leaveVoice();
  refreshParty();
});
aurora.on('party-invite', (m) => { PARTY.invite = m; toast(`${m.from} lädt dich in eine Party ein`, 'ok', 8000); refreshParty(); });
aurora.on('party-go', async (m) => {
  const what = m.server ? `auf den Server ${m.server}` : `in die Welt von ${m.host}`;
  const ok = await confirmDialog('Party ruft', `${esc(m.from)} möchte ${esc(what)}. Jetzt beitreten?`);
  if (!ok) return;
  if (m.server) return actions.play({ dataset: { addr: m.server } });
  const r = await guard(() => api('hub:join', m.host));
  if (r) actions.play({ dataset: { addr: r.address } });
});

async function settingsImportDialog(id, info) {
  const cur = S.profiles.find((x) => x.id === id);
  const warn = info.mc !== cur.mc ? `<p class="sub" style="color:var(--warn)">Das Profil stammt aus Minecraft ${esc(info.mc)} (${esc(info.name)}), diese Instanz ist ${esc(cur.mc)}. Einstellungen können dabei teilweise nicht passen.</p>` : '';
  let have = [];
  try { have = await api('mods:installed', id); } catch { }
  const haveIds = new Set(have.map((m) => m.projectId));
  const missing = (info.mods || []).filter((m) => !haveIds.has(m.projectId));
  openModal(`<h1>${esc(info.title || info.name)}</h1><p class="sub">Aus <b>${esc(info.name)}</b> (Minecraft ${esc(info.mc)}, ${esc(info.loader)}). Vorhandene Dateien werden als <code>.vor-import</code> gesichert.</p>${warn}
    <div class="col" style="gap:8px;margin-top:12px">${info.cats.map((c) => `<label class="chk"><input type="checkbox" data-cat="${c.id}" checked> <span>${esc(c.label)} <span class="sub">(${c.count})</span></span></label>`).join('')}
    ${missing.length ? `<label class="chk"><input type="checkbox" id="si-mods" checked> <span>${missing.length} fehlende Mods nachinstallieren <span class="sub">(${esc(missing.slice(0, 4).map((m) => m.title).join(', '))}${missing.length > 4 ? ' …' : ''})</span></span></label>` : ''}</div>
    <div class="foot"><button class="btn" id="si-c">Abbrechen</button><button class="btn pri" id="si-ok">${icon('download', 15)} Importieren</button></div>`);
  $('#si-c').onclick = closeModal;
  $('#si-ok').onclick = async () => {
    const cats = $$('input[data-cat]').filter((i) => i.checked).map((i) => i.dataset.cat);
    const wantMods = !!$('#si-mods')?.checked;
    if (!cats.length && !wantMods) return toast('Nichts ausgewählt', 'err');
    const btn = $('#si-ok'); btn.disabled = true; btn.innerHTML = `${spinner()} Importiere …`;
    const r = cats.length ? await guard(() => api('settings:import', id, info.file, cats)) : { files: 0 };
    if (!r) { closeModal(); return; }
    let failed = 0;
    if (wantMods) {
      let i = 0;
      for (const m of missing) {
        btn.innerHTML = `${spinner()} Mod ${++i}/${missing.length} …`;
        try { await api('mods:install', id, m.projectId, 'mod'); } catch { failed++; }
      }
    }
    closeModal();
    toast(`${r.files} Dateien übernommen${wantMods ? `, ${missing.length - failed} Mods installiert${failed ? ` (${failed} nicht verfügbar)` : ''}` : ''}`, 'ok', 6000);
    if (S.view === 'instance') go('instance');
  };
}

const hubBase = () => String(S.hub?.url || '').replace(/^ws/, 'http').replace(/\/+$/, '');
function chatMsg(m, me) {
  const mine = m.from.toLowerCase() === me.toLowerCase();
  const t = new Date(m.ts).toLocaleTimeString('de-DE', { hour: '2-digit', minute: '2-digit' });
  let body;
  if (m.type === 'share' && m.kind === 'screenshot') body = `<img class="chatimg" src="${hubBase()}/files/${esc(m.file)}" data-act="chat-img" alt="Screenshot">`;
  else if (m.type === 'share' && m.kind === 'clip') body = `<video class="chatimg" controls preload="metadata" src="${hubBase()}/files/${esc(m.file)}"></video><div class="sub" style="font-size:11px">${esc(m.name)} · ${(m.size / 1048576).toFixed(1)} MB</div>`;
  else if (m.type === 'share' && m.kind === 'modpack') {
    const n = (m.pack?.items || []).length;
    body = `<div class="packcard">${icon('puzzle', 18)}<div><b>${esc(m.name)}</b><span>Minecraft ${esc(m.pack?.mc || '?')} · ${esc(m.pack?.loader || '?')} · ${n} Mods</span></div>${mine ? '' : `<button class="btn sm pri" data-act="chat-import" data-idx="${S.chat.messages.indexOf(m)}">Importieren</button>`}</div>`;
  } else body = esc(m.text || '').replace(/\n/g, '<br>');
  return `<div class="cm ${mine ? 'me' : ''}"><div class="cb">${body}</div><span class="ct">${t}</span></div>`;
}
function chatHtml() {
  const c = S.chat;
  const f = S.hub.friends.find((x) => x.name === c.with);
  const me = S.hub.name || '';
  return `<div class="chat"><div class="chead"><div class="fwrap"><img class="fhead" src="https://minotar.net/helm/${encodeURIComponent(c.with)}/48" alt=""><i class="fdot ${f?.online ? 'on' : ''}"></i></div>
    <div class="info"><b>${esc(c.with)}</b><span>${f ? friendActivity(f) : ''}</span></div><button class="btn sm ghost" data-act="chat-close">${icon('x', 16)}</button></div>
    <div class="cbody" id="cbody">${c.messages.map((m) => chatMsg(m, me)).join('') || '<p class="sub" style="text-align:center;margin-top:30px">Noch keine Nachrichten. Sag Hallo!</p>'}</div>
    <div class="cfoot"><div class="row" style="margin-bottom:8px;gap:6px"><button class="btn sm" data-act="chat-shot">${icon('image', 14)} Screenshot</button><button class="btn sm" data-act="chat-clip">${icon('play', 14)} Clip</button><button class="btn sm" data-act="chat-pack">${icon('puzzle', 14)} Modpack</button></div>
    <div class="row" style="flex-wrap:nowrap"><input type="text" id="chatin" maxlength="500" placeholder="Nachricht schreiben …" style="flex:1"><button class="btn pri" data-act="chat-send">${icon('send', 15)}</button></div></div></div>`;
}
function drawChat(keepInput) {
  if (!S.chat) return;
  const v = keepInput && $('#chatin') ? $('#chatin').value : '';
  openModal(chatHtml());
  const body = $('#cbody'); if (body) body.scrollTop = body.scrollHeight;
  const inp = $('#chatin'); if (inp) { inp.value = v; inp.focus(); inp.addEventListener('keydown', (e) => { if (e.key === 'Enter') actions['chat-send'](); }); }
}
async function openChat(name) {
  S.chat = { with: name, messages: [] };
  drawChat();
  try { S.chat.messages = await api('hub:dm-history', name); } catch (e) { toast(e.message, 'err'); }
  drawChat();
  api('hub:dm-read', name).catch(() => {});
}

const actions = {
  nav: (el) => go(el.dataset.id),
  'fr-add': async () => {
    const inp = $('#friendname'); const n = inp.value.trim();
    if (!n) return;
    await guard(() => api('hub:friend', 'add', n), `Anfrage an ${n} gesendet`);
    inp.value = '';
  },
  'set-splash': () => { lsSet('aurora-splash', lsGet('aurora-splash') === 'off' ? 'on' : 'off'); go('settings'); },
  'set-splash-sound': () => { lsSet('aurora-splash-sound', lsGet('aurora-splash-sound') === 'off' ? 'on' : 'off'); go('settings'); },
  'set-discord': async () => { await api('settings:save', { discord: S.settings.discord === false }); await reload(); go('settings'); },
  'set-clips': async () => { await api('settings:save', { clips: !S.settings.clips }); await reload(); go('settings'); toast(S.settings.clips ? 'Clips an: gilt ab dem nächsten Spielstart' : 'Clips aus', 'ok'); },
  'shot-send': async (el) => {
    const to = await pickFriend('Screenshot senden', 'An welchen Freund?');
    if (!to) return;
    const ok = await guard(() => api('hub:share-shot', to, cur().id, el.dataset.name), `Screenshot an ${to} gesendet`);
    void ok;
  },
  'clip-view': (el) => {
    const name = el.dataset.name;
    openModal(`<div class="lightbox"><video src="${el.dataset.url}" controls autoplay style="max-width:100%;max-height:70vh;border-radius:14px;display:block;margin:0 auto"></video><div class="foot" style="justify-content:space-between"><span class="sub">${esc(name)}</span><span class="row"><button class="btn" data-act="clip-folder" data-name="${esc(name)}">${icon('folder')} Ordner</button><button class="btn" data-act="clip-send" data-name="${esc(name)}">${icon('send', 14)} An Freund</button><button class="btn danger" data-act="clip-del" data-name="${esc(name)}">${icon('trash')} Löschen</button><button class="btn pri" id="clip-x">Schließen</button></span></div></div>`);
    $('.dialog').classList.add('wide');
    $('#clip-x').onclick = closeModal;
  },
  'clip-folder': (el) => api('clips:open', el.dataset.name),
  'clip-del': async (el) => { await guard(() => api('clips:delete', el.dataset.name)); closeModal(); go(S.view); },
  'clip-send': async (el) => {
    const to = await pickFriend('Clip senden', 'An welchen Freund? (max. 80 MB)');
    if (!to) return;
    toast('Clip wird hochgeladen …', 'ok');
    await guard(() => api('clips:share', to, el.dataset.name), `Clip an ${to} gesendet`);
  },
  'party-create': () => guard(() => api('party:op', 'create')),
  'party-invite': (el) => guard(() => api('party:op', 'invite', { name: el.dataset.name })),
  'party-accept': async () => { PARTY.invite = null; await guard(() => api('party:op', 'accept')); refreshParty(); },
  'party-decline': async () => { PARTY.invite = null; await guard(() => api('party:op', 'decline')); refreshParty(); },
  'party-leave': async () => { if (PARTY.voice) leaveVoice(); await guard(() => api('party:op', 'leave')); },
  'party-kick': (el) => guard(() => api('party:op', 'kick', { name: el.dataset.name })),
  'party-voice': () => (PARTY.voice ? leaveVoice() : joinVoice()),
  'party-mute': () => setMuted(!PARTY.muted),
  'party-deaf': () => setDeaf(!PARTY.deaf),
  'party-go': async () => {
    const srv = S.servers?.[0]?.address || 'mc.irgendwas.net';
    const ok = await confirmDialog('Alle rufen?', `Deine Party wird aufgefordert, ${esc(srv)} beizutreten.`);
    if (ok) guard(() => api('party:op', 'go', { server: srv }), 'Party gerufen');
  },
  'fr-chat': (el) => openChat(el.dataset.name),
  'chat-close': () => { S.chat = null; closeModal(); },
  'chat-send': async () => {
    const inp = $('#chatin'); const t = inp.value.trim();
    if (!t || !S.chat) return;
    inp.value = '';
    await guard(() => api('hub:dm-send', S.chat.with, t));
  },
  'chat-shot': () => guard(() => api('hub:share-file', S.chat.with, 'screenshot', ''), null),
  'chat-clip': () => guard(() => api('hub:share-file', S.chat.with, 'clip', ''), null),
  'chat-pack': () => {
    const to = S.chat.with;
    const opts = S.profiles.map((p) => `<button class="btn" style="width:100%;margin-bottom:8px" data-act="chat-pack-go" data-id="${p.id}">${esc(p.name)} <span class="sub">· ${esc(pLabel(p))}</span></button>`).join('');
    openModal(`<h1>Modpack teilen</h1><p class="sub">Welches Profil soll ${esc(to)} bekommen? Es werden nur die Mods aus Modrinth geteilt, keine Welten oder Einstellungen.</p><div style="margin-top:14px">${opts}</div><div class="foot"><button class="btn" data-act="chat-back">Zurück</button></div>`);
  },
  'chat-pack-go': async (el) => { const ok = await guard(() => api('hub:share-pack', S.chat.with, el.dataset.id), 'Modpack gesendet'); if (ok !== undefined || true) drawChat(); },
  'chat-back': () => drawChat(),
  'chat-img': (el) => openModal(`<div class="lightbox"><img src="${el.src}" alt=""><div class="foot"><button class="btn pri" data-act="chat-back">Zurück</button></div></div>`),
  'chat-import': async (el) => {
    const m = S.chat.messages[+el.dataset.idx];
    if (!m?.pack) return;
    const ok = await confirmDialog('Modpack importieren?', `„${esc(m.name)}“ (${(m.pack.items || []).length} Mods, Minecraft ${esc(m.pack.mc)}) wird als neues Profil angelegt. Die Mods kommen von Modrinth.`);
    if (!ok) return;
    toast('Modpack wird installiert …', 'ok');
    const r = await guard(() => api('hub:import-pack', m.pack));
    if (!r) return;
    await reload();
    toast(`Profil angelegt: ${r.installed} Mods installiert${r.failed.length ? `, ${r.failed.length} fehlgeschlagen` : ''}`, r.failed.length ? 'err' : 'ok', 8000);
    r.failed.slice(0, 3).forEach((f) => toast(f, 'err', 8000));
    S.chat = null; closeModal(); go('profiles');
  },
  'fr-accept': (el) => guard(() => api('hub:friend', 'accept', el.dataset.name)),
  'fr-decline': (el) => guard(() => api('hub:friend', 'decline', el.dataset.name)),
  'fr-remove': async (el) => {
    const r = await confirmDialog('Freund entfernen?', `${esc(el.dataset.name)} wird aus deiner Freundesliste entfernt.`, { danger: true });
    if (r) guard(() => api('hub:friend', 'remove', el.dataset.name));
  },
  'fr-join': async (el) => {
    const r = await guard(() => api('hub:join', el.dataset.name));
    if (!r) return;
    if (S.game.state === 'running') {
      try { await navigator.clipboard.writeText(r.address); } catch { }
      return toast(`Spiel läuft schon: füge den Server ${r.address} hinzu (in die Zwischenablage kopiert)`, 'ok', 9000);
    }
    actions.play({ dataset: { addr: r.address } });
  },
  'set-hub': async () => { await api('settings:save', { hub: S.settings.hub === false }); await reload(); go('settings'); },
  'new-profile': () => profileDialog(),
  'edit-profile': (el) => profileDialog(el.dataset.id),
  'skin-file': () => $('#skinpick').click(),
  'skin-user': () => {
    openModal(`<h1>Skin von Spielername</h1><p class="sub">Lädt den aktuellen Skin dieses Minecraft-Spielers.</p><div class="field" style="margin-top:14px"><input type="text" id="skuser" maxlength="16" placeholder="Spielername"></div><div class="foot"><button class="btn" id="sku-c">Abbrechen</button><button class="btn pri" id="sku-ok">Laden</button></div>`);
    $('#sku-c').onclick = closeModal;
    $('#sku-ok').onclick = async () => { const n = $('#skuser').value.trim(); if (!n) return; const ok = await guard(() => api('skins:add-user', n), 'Skin hinzugefügt'); if (ok !== undefined) { closeModal(); go('skins'); } };
  },
  'skin-use': async (el) => { const r = await guard(() => api('skins:use', el.dataset.id)); if (r) { toast(r, 'ok', 6000); go('skins'); } },
  'skin-del': async (el) => { const r = await confirmDialog('Skin löschen?', 'Der Skin wird aus deiner Bibliothek entfernt.', { danger: true }); if (!r) return; await guard(() => api('skins:delete', el.dataset.id)); go('skins'); },
  'skin-model': async (el) => { const s = SK.list.find((x) => x.id === el.dataset.id); await guard(() => api('skins:model', s.id, s.model === 'slim' ? 'classic' : 'slim')); go('skins'); },
  'skinlib-reset': async () => { await guard(() => api('skins:reset'), 'Standard-Skin'); go('skins'); },
  'import-open': async () => { IMP.q = ''; IMP.busy = 'Suche Instanzen …'; impDraw(); try { IMP.list = await api('import:detect'); } catch (e) { toast(e.message, 'err'); IMP.list = []; } IMP.busy = null; impDraw(); },
  'import-close': () => closeModal(),
  'import-go': async (el) => {
    const e = IMP.list.find((x) => x.id === +el.dataset.id);
    IMP.busy = `Importiere „${e.name}“ …`; impDraw();
    try { await impDone(await api('import:run', e.id)); } catch (err) { IMP.busy = null; impDraw(); toast('Import fehlgeschlagen: ' + err.message, 'err', 8000); }
  },
  'import-folder': async () => {
    try {
      const e = await api('import:folder'); if (!e) return;
      IMP.list.unshift(e); IMP.q = ''; impDraw();
    } catch (err) { toast(err.message, 'err', 7000); }
  },
  'import-mrpack': async () => {
    IMP.busy = 'Modpack-Datei wählen …'; impDraw();
    try { const r = await api('import:mrpack'); if (!r) { IMP.busy = null; impDraw(); return; } await impDone(r); } catch (err) { IMP.busy = null; impDraw(); toast('Import fehlgeschlagen: ' + err.message, 'err', 8000); }
  },
  'open-instance': async (el) => { await api('profile:select', el.dataset.id); await reload(); INST.id = el.dataset.id; INST.tab = 'content'; INST.items = []; INST.updates = {}; INST.q = ''; INST.filter = 'all'; go('instance'); },
  'inst-tab': (el) => { INST.tab = el.dataset.id; go('instance'); },
  'inst-filter': (el) => { INST.filter = el.dataset.id; renderInstBody(false); },
  'inst-play': async (el) => { await api('profile:select', el.dataset.id); await reload(); actions.play(); },
  'inst-add': () => { M.type = INST.filter === 'all' ? 'mod' : INST.filter; M.tab = 'discover'; go('mods'); },
  'inst-toggle': async (el) => { await guard(() => api('mods:toggle', INST.id, el.dataset.file)); renderInstBody(true); },
  'inst-remove': async (el) => {
    const r = await confirmDialog('Entfernen?', 'Die Datei wird aus der Instanz gelöscht.', { danger: true });
    if (!r) return;
    await guard(() => api('mods:remove', INST.id, el.dataset.type, el.dataset.file), 'Entfernt');
    delete INST.updates[el.dataset.file]; renderInstBody(true);
  },
  'inst-check': async () => {
    if (INST.checking) return;
    INST.checking = true; renderInstBody(false);
    try { INST.updates = await api('mods:checkUpdates', INST.id); toast(Object.keys(INST.updates).length ? `${Object.keys(INST.updates).length} Update(s) verfügbar` : 'Alles aktuell', 'ok'); }
    catch (e) { toast('Update-Prüfung fehlgeschlagen: ' + e.message, 'err'); }
    INST.checking = false; renderInstBody(false);
  },
  'inst-update': async (el) => {
    await guard(() => api('mods:install', INST.id, el.dataset.id, el.dataset.type), 'Aktualisiert');
    INST.updates = await api('mods:checkUpdates', INST.id).catch(() => INST.updates); renderInstBody(true);
  },
  'inst-update-all': async () => {
    const r = await guard(() => api('mods:updateAll', INST.id));
    if (r) toast(r.updated ? `${r.updated} aktualisiert` : 'Alles aktuell', 'ok');
    INST.updates = {}; renderInstBody(true);
  },
  'inst-backup': async (el) => { await guard(() => api('worlds:backup', INST.id, el.dataset.name), 'Backup erstellt'); },
  'select-profile': async (el) => { await api('profile:select', el.dataset.id); await reload(); go('profiles'); },
  'pick-profile': async (el) => { await api('profile:select', el.value); await reload(); go(S.view); },
  'dup-profile': async (el) => { await guard(() => api('profile:duplicate', el.dataset.id), 'Profil dupliziert'); await reload(); go('profiles'); },
  'del-profile': async (el) => {
    const p = S.profiles.find((x) => x.id === el.dataset.id);
    const r = await confirmDialog('Profil löschen?', `„${esc(p.name)}“ wird entfernt.`, { danger: true, extra: '<label class="row" style="margin-top:12px"><input type="checkbox" id="cx"> Auch Welten, Mods und Einstellungen löschen</label>' });
    if (!r) return;
    await guard(() => api('profile:delete', p.id, r.checked));
    await reload(); go('profiles');
  },
  folder: (el) => guard(() => api('profile:folder', el.dataset.id, el.dataset.sub || '')),
  'open-data': () => api('open-path'),
  licenses: () => api('open-licenses'),
  play: async (el) => {
    const server = el?.dataset?.addr || '';
    if (S.game.state === 'running') return api('game:stop');
    if (S.game.state === 'installing') return;
    const p = cur();
    if (!account()) {
      openModal(`<h1>Anmelden</h1><p class="sub">Aurora Client benötigt ein Microsoft-Konto mit gekauftem Minecraft Java Edition.</p><div class="foot"><button class="btn" id="fn-c">Abbrechen</button><button class="btn pri" id="fn-ms">Mit Microsoft anmelden</button></div>`);
      $('#fn-c').onclick = closeModal;
      $('#fn-ms').onclick = async () => { closeModal(); actions['acc-ms'](); };
      return;
    }
    if (!S.settings.eulaOk) {
      const agreed = await new Promise((res) => {
        openModal(`<h1>Bevor es losgeht</h1><p class="sub">Aurora Client ist ein inoffizieller Launcher und kein Produkt von Mojang oder Microsoft. Mit dem Start bestätigst du:</p><ul class="legal-list"><li>Du besitzt Minecraft: Java Edition mit dem angemeldeten Microsoft-Konto.</li><li>Du akzeptierst die <a href="https://www.minecraft.net/eula" target="_blank">Minecraft-EULA</a> und die <a href="https://www.minecraft.net/usage-guidelines" target="_blank">Nutzungsrichtlinien</a>.</li><li>Das Spiel wird beim Start von den Servern von Mojang geladen, Aurora Client enthält keine Minecraft-Dateien.</li></ul><div class="foot"><button class="btn" id="eu-n">Abbrechen</button><button class="btn pri" id="eu-y">Akzeptieren &amp; weiter</button></div>`);
        $('#eu-n').onclick = () => { closeModal(); res(false); };
        $('#eu-y').onclick = () => { closeModal(); res(true); };
      });
      if (!agreed) return;
      await guard(() => api('settings:save', { eulaOk: true }));
      S.settings.eulaOk = true;
    }
    S.game = { state: 'installing', stage: 'Bereite vor', pct: 0 };
    updatePlay();
    const ok = await guard(() => api('game:launch', p.id, server));
    if (ok === undefined && S.game.state !== 'running') { S.game = { state: 'idle', stage: '', pct: 0 }; updatePlay(); }
  },
  mtype: (el) => { M.type = el.dataset.id; go('mods'); },
  mtab: (el) => { M.tab = el.dataset.id; go('mods'); },
  install: async (el) => {
    const id = el.dataset.id;
    el.disabled = true;
    el.innerHTML = `${spinner()} Lädt …`;
    if (M.type === 'modpack') {
      const pid = await guard(() => api('mods:installPack', id));
      if (pid) { toast('Modpack installiert – neues Profil angelegt', 'ok'); await reload(); go('home'); } else searchMods();
      return;
    }
    const r = await guard(() => api('mods:install', cur().id, id, M.type));
    if (r) {
      toast(`${r.installed.join(', ')} installiert`, 'ok');
      r.warnings.forEach((w) => toast(w, 'err', 7000));
    }
    await refreshInstalled();
    if (r && document.body.contains(el)) { el.className = 'btn sm'; el.disabled = true; el.innerHTML = `${icon('check', 15)} Installiert`; }
    else if (document.body.contains(el)) { el.disabled = false; el.className = 'btn sm pri'; el.innerHTML = `${icon('download', 15)} Installieren`; }
  },
  'install-featured': async (el) => {
    el.disabled = true; el.innerHTML = `${spinner()} Lädt …`;
    const ok = await guard(() => api('mods:install-featured', cur().id));
    await refreshInstalled();
    if (ok && document.body.contains(el)) { el.className = 'btn sm'; el.innerHTML = `${icon('check', 15)} Installiert`; toast('Aurora Boost installiert', 'ok'); }
  },
  'toggle-mod': async (el) => { await guard(() => api('mods:toggle', cur().id, el.dataset.file)); renderModBody(); },
  'rm-mod': async (el) => { await guard(() => api('mods:remove', cur().id, el.dataset.type, el.dataset.file), 'Entfernt'); renderModBody(); },
  'update-all': async (el) => {
    el.disabled = true; el.innerHTML = `${spinner()} Prüfe …`;
    const r = await guard(() => api('mods:updateAll', cur().id));
    if (r) { toast(r.updated ? `${r.updated} Mod(s) aktualisiert` : 'Alles aktuell', 'ok'); r.warnings.forEach((w) => toast(w, 'err', 7000)); }
    renderModBody();
  },
  opreset: (el) => { OP.preset = el.dataset.id; $$('#presets .preset').forEach((c) => c.classList.toggle('on', c === el)); },
  oapply: async (el) => {
    if (OP.running) return;
    const p = cur();
    const pr = OPT_PRESETS[OP.preset];
    if (pr.mods !== 'none' && p.loader === 'vanilla') {
      await api('profile:save', { ...p, loader: 'fabric' });
      await reload();
    }
    OP.running = true; OP.steps = [];
    el.disabled = true; el.innerHTML = `${spinner()} Optimiere …`;
    const r = await guard(() => api('opt:apply', p.id, { mods: pr.mods, options: pr.options, jvm: true }));
    OP.running = false;
    el.disabled = false; el.innerHTML = `${icon('bolt')} Optimierung anwenden`;
    if (r) {
      const ok = r.filter((x) => x.ok).length;
      toast(pr.mods === 'none' ? 'Einstellungen optimiert' : `${ok}/${r.length} Mods installiert · Einstellungen & JVM optimiert`, 'ok');
      await reload();
      OP.opts = await api('opt:get', p.id); renderVideo(); refreshScore();
    }
  },
  'ram-rec': async () => { await saveProfilePatch({ ram: S.sys.recommendedRam }); go('optimize'); },
  vpreset: async (el) => { OP.opts = await guard(() => api('opt:presetOptions', cur().id, el.dataset.id), 'Videoeinstellungen angewendet') || OP.opts; renderVideo(); },
  vsync: async () => { const v = OP.opts.enableVsync === 'true' ? 'false' : 'true'; OP.opts.enableVsync = v; await api('opt:set', cur().id, { enableVsync: v }); renderVideo(); },
  join: (el) => actions.play(el),
  'add-server': () => {
    openModal(`<h1>Server hinzufügen</h1><div class="field"><label class="f">Name</label><input type="text" id="sv-n" placeholder="Mein Server"></div><div class="field"><label class="f">Adresse</label><input type="text" id="sv-a" placeholder="mc.example.net"></div><div class="foot"><button class="btn" id="sv-c">Abbrechen</button><button class="btn pri" id="sv-ok">Hinzufügen</button></div>`);
    $('#sv-c').onclick = closeModal;
    $('#sv-ok').onclick = async () => { if (await guard(async () => { await api('servers:add', $('#sv-n').value, $('#sv-a').value); return true; })) { closeModal(); await reload(); go('home'); } };
  },
  'del-server': async (el) => { await api('servers:remove', el.dataset.id); await reload(); go('home'); },
  backup: async (el) => { el.disabled = true; el.innerHTML = `${spinner()} Sichere …`; await guard(() => api('worlds:backup', cur().id, el.dataset.name), 'Backup erstellt'); go('worlds'); },
  restore: async (el) => {
    const r = await confirmDialog('Backup wiederherstellen?', 'Die aktuelle Welt wird nicht gelöscht, sondern umbenannt (…_vor_wiederherstellung).');
    if (r) { await guard(() => api('worlds:restore', cur().id, el.dataset.file), 'Wiederhergestellt'); go('worlds'); }
  },
  'del-backup': async (el) => { await guard(() => api('worlds:deleteBackup', cur().id, el.dataset.file)); go('worlds'); },
  'open-shot': (el) => openShot(el.dataset.name),
  'shot-open': (el) => api('screens:open', cur().id, el.dataset.name),
  'shot-del': async (el) => { await guard(() => api('screens:delete', cur().id, el.dataset.name)); closeModal(); go(S.view); },
  theme: (el) => { applyTheme(el.dataset.id); $$('#themes i').forEach((i) => i.classList.toggle('on', i === el)); },
  'copy-log': () => { navigator.clipboard.writeText(S.logs.join('\n')); toast('Log kopiert', 'ok'); },
  'clear-log': () => { S.logs = []; go('console'); },
  'acc-select': async (el) => { await api('account:select', el.dataset.id); await reload(); go('settings'); },
  'acc-remove': async (el) => { await api('account:remove', el.dataset.id); await reload(); go('settings'); },
  'settings-export': async (el) => {
    const id = el.dataset.id;
    const sum = await guard(() => api('settings:summary', id));
    if (!sum) return;
    const cur = S.profiles.find((x) => x.id === id);
    openModal(`<h1>Einstellungen speichern</h1><p class="sub">Das Einstellungsprofil landet in deiner Bibliothek und ist danach in jeder Instanz über „Importieren“ schnell auswählbar.</p>
      <div class="field" style="margin-top:12px"><input type="text" id="sx-name" maxlength="50" value="${esc(cur?.name || 'Einstellungen')}" placeholder="Name des Einstellungsprofils"></div>
      <div class="col" style="gap:8px;margin-top:12px">${sum.map((c) => `<label class="chk"><input type="checkbox" data-cat="${c.id}" ${c.count ? 'checked' : 'disabled'}> <span>${esc(c.label)} <span class="sub">(${c.count} ${c.count === 1 ? 'Datei' : 'Dateien'})</span></span></label>`).join('')}
      <label class="chk"><input type="checkbox" id="sx-mods" checked> <span>Liste der installierten Mods mitgeben <span class="sub">(zum Nachinstallieren beim Import)</span></span></label>
      <label class="chk"><input type="checkbox" id="sx-file"> <span>Zusätzlich als Datei exportieren <span class="sub">(zum Weitergeben an andere)</span></span></label></div>
      <div class="foot"><button class="btn" id="sx-c">Abbrechen</button><button class="btn pri" id="sx-ok">${icon('upload', 15)} Speichern</button></div>`);
    $('#sx-c').onclick = closeModal;
    $('#sx-ok').onclick = async () => {
      const cats = $$('input[data-cat]').filter((i) => i.checked).map((i) => i.dataset.cat);
      const name = $('#sx-name').value.trim();
      if (!name) return toast('Bitte einen Namen eingeben', 'err');
      if (!cats.length) return toast('Bitte mindestens eine Kategorie wählen', 'err');
      const withFile = $('#sx-file').checked;
      const r = await guard(() => api('sprofile:save', id, cats, $('#sx-mods').checked, name));
      if (!r) return;
      if (withFile) await guard(() => api('settings:export', id, cats, $('#sx-mods').checked));
      closeModal();
      toast(`„${name}“ gespeichert (${r.files} Dateien)`, 'ok');
    };
  },
  'settings-import': async (el) => {
    const id = el.dataset.id;
    const lib = await guard(() => api('settings:library'));
    if (!lib) return;
    const cur = S.profiles.find((x) => x.id === id);
    const items = lib.map((p) => `<div class="card mrow lift" style="padding:10px 14px;cursor:pointer" data-act="settings-pick" data-id="${id}" data-file="${esc(p.file)}">
        <div class="noimg" style="width:40px;height:40px">${icon('layers', 20)}</div>
        <div class="info"><b>${esc(p.title)}</b><span>${esc(p.name)} · Minecraft ${esc(p.mc)} · ${p.files} Dateien${p.mods ? ' · ' + p.mods + ' Mods' : ''}</span></div>
        <button class="btn sm danger" data-act="settings-remove" data-id="${id}" data-file="${esc(p.file)}" title="Aus der Bibliothek löschen">${icon('trash', 14)}</button></div>`).join('');
    openModal(`<h1>Einstellungen importieren</h1><p class="sub">Wähle ein gespeichertes Einstellungsprofil für <b>${esc(cur?.name || '')}</b>.</p>
      <div class="list" style="margin-top:12px;max-height:340px;overflow:auto">${items || `<div class="empty" style="padding:24px 10px">${icon('layers', 32)}<p>Noch keine gespeicherten Profile. Speichere zuerst die Einstellungen einer Instanz über „Einstellungen exportieren“.</p></div>`}</div>
      <div class="foot"><button class="btn" id="si-open">${icon('folder', 15)} Bibliothek-Ordner</button><button class="btn" id="si-file">${icon('download', 15)} Datei wählen …</button><button class="btn" id="si-c">Schließen</button></div>`);
    $('#si-c').onclick = closeModal;
    $('#si-open').onclick = () => api('settings:open-library');
    $('#si-file').onclick = async () => {
      const info = await guard(() => api('settings:pick'));
      if (info) settingsImportDialog(id, info);
    };
  },
  'settings-pick': async (el) => {
    const info = await guard(() => api('settings:inspect', el.dataset.file));
    if (info) settingsImportDialog(el.dataset.id, info);
  },
  'settings-remove': async (el) => {
    if (!(await confirmDialog('Profil löschen', 'Dieses Einstellungsprofil aus der Bibliothek löschen?'))) return;
    await guard(() => api('settings:remove', el.dataset.file));
    actions['settings-import']({ dataset: { id: el.dataset.id } });
  },
  'acc-ms': async () => {
    openModal(`<h1>Microsoft-Anmeldung</h1><p class="sub" id="msinfo">${spinner()} Ein Anmeldefenster wird geöffnet – melde dich dort mit deinem Microsoft-Konto an …</p><div class="foot"><button class="btn" id="mscl">Schließen</button></div>`);
    $('#mscl').onclick = closeModal;
    await guard(() => api('account:msLogin'));
    closeModal();
    await reload();
    if (S.view === 'settings') go('settings');
  },
  'skin-name': () => { lsSet('aurora-skin-name', $('#skinname').value.trim()); lsSet('aurora-skin-file', ''); toast('Skin gesetzt', 'ok'); },
  'skin-reset': () => { lsSet('aurora-skin-name', ''); lsSet('aurora-skin-file', ''); go('settings'); toast('Skin zurückgesetzt', 'ok'); },
  'check-update': () => checkUpdate(true),
  'do-update': async () => {
    S.updating = { phase: 'download', pct: 0 };
    drawUpdate();
    const r = await guard(() => api('update:install'));
    if (r === undefined) { S.updating = null; closeModal(); if ($('#updatebox')) $('#updatebox').innerHTML = updateBanner(); }
  },
  'set-automod': async () => { await api('settings:save', { autoInstallMod: S.settings.autoInstallMod === false }); await reload(); go('settings'); },
  'set-min': async () => { await api('settings:save', { minimizeOnLaunch: !S.settings.minimizeOnLaunch }); await reload(); go('settings'); },
};

document.addEventListener('click', (e) => {
  const el = e.target.closest('[data-act]');
  if (!el || el.tagName === 'SELECT') return;
  const inner = e.target.closest('button[data-act]');
  if (inner && inner !== el) return;
  actions[el.dataset.act]?.(el, e);
});
document.addEventListener('change', async (e) => {
  if (e.target.id === 'skinpick' && e.target.files[0]) {
    const f = e.target.files[0]; e.target.value = '';
    try { const url = await readSkinFile(f); await guard(() => api('skins:add', f.name.replace(/\.png$/i, ''), url, 'classic'), 'Skin hinzugefügt'); go('skins'); } catch (err) { toast(err.message, 'err', 6000); }
    return;
  }
  if (e.target.id === 'skinfile' && e.target.files[0]) {
    const f = e.target.files[0];
    if (f.size > 200000) return toast('Datei zu groß (max. 200 KB)', 'err');
    const r = new FileReader();
    r.onload = () => { lsSet('aurora-skin-file', r.result); toast('Skin gesetzt', 'ok'); };
    r.readAsDataURL(f);
  }
  if (e.target.matches('select[data-act]')) actions[e.target.dataset.act]?.(e.target, e);
  if (e.target.id === 'defram') api('settings:save', { defaultRam: +e.target.value }).then(reload);
  if (e.target.dataset.optsel) { OP.opts[e.target.dataset.optsel] = e.target.value; api('opt:set', cur().id, { [e.target.dataset.optsel]: e.target.value }); }
  if (e.target.dataset.opt) api('opt:set', cur().id, { [e.target.dataset.opt]: e.target.value });
});
document.addEventListener('input', (e) => {
  if (e.target.id === 'defram') $('#deframv').textContent = gb(+e.target.value);
  if (e.target.dataset.opt) {
    const v = +e.target.value;
    e.target.nextElementSibling.textContent = e.target.dataset.opt === 'maxFps' && v >= 260 ? '∞' : e.target.dataset.opt.includes('Distance') ? v + ' Chunks' : v;
  }
});
$('#modal').addEventListener('mousedown', (e) => { if (e.target.id === 'modal') closeModal(); });
document.addEventListener('keydown', (e) => { if (e.key === 'Escape') closeModal(); });
window.addEventListener('error', (e) => { if (e.target?.tagName === 'IMG') e.target.style.visibility = 'hidden'; }, true);

aurora.on('hub', (h) => { S.hub = h; refreshFriends(); });
aurora.on('import-progress', ({ text, done, total }) => { const m = $('#impmsg'); if (m) m.textContent = text; const b = $('#impbar'); if (b) b.style.width = (total ? Math.round(done / total * 100) : 0) + '%'; });
aurora.on('hub-toast', (t) => toast(t, 'ok', 6000));
aurora.on('toast-main', (t) => toast(t, 'err', 6000));
aurora.on('clip-saved', (n) => { toast('Clip gespeichert: ' + n, 'ok', 6000); if (S.view === 'gallery') go('gallery'); });
aurora.on('hub-dm', ({ with: w, message }) => {
  const me = (S.hub.name || '').toLowerCase();
  if (S.chat && S.chat.with === w) {
    S.chat.messages.push(message); drawChat(true);
    if (message.from.toLowerCase() !== me) api('hub:dm-read', w).catch(() => {});
  } else if (message.from.toLowerCase() !== me) {
    const what = message.type === 'share' ? { screenshot: 'einen Screenshot', clip: 'einen Clip', modpack: 'ein Modpack' }[message.kind] + ' geschickt' : message.text.slice(0, 80);
    toast(`${message.from}: ${what}`, 'ok', 6000);
  }
});
aurora.on('progress', ({ stage, done, total }) => {
  S.game.stage = stage;
  S.game.pct = total ? Math.round((done / total) * 100) : 0;
  updatePlay();
});
aurora.on('game-state', ({ state, code }) => {
  const was = S.game.state;
  S.game = { state, stage: '', pct: 0 };
  S.running = state === 'running';
  updatePlay();
  if (state === 'idle' && was === 'running') {
    if (code && code !== 0) toast(`Spiel mit Code ${code} beendet – Details in der Konsole`, 'err', 8000);
    reload().then(() => { if (S.view === 'home') go('home'); });
  }
  if (S.view === 'console') go('console');
});
aurora.on('log', (line) => {
  S.logs.push(line);
  if (S.logs.length > 4000) S.logs.splice(0, 500);
  const c = $('#con');
  if (c) {
    const stick = c.scrollTop + c.clientHeight >= c.scrollHeight - 40;
    const d = document.createElement('div');
    d.className = `l ${lineCls(line)}`;
    d.textContent = line;
    c.append(d);
    if (stick) c.scrollTop = c.scrollHeight;
  }
});
aurora.on('opt-progress', (s) => {
  const i = OP.steps.findIndex((x) => x.slug === s.slug);
  if (i >= 0) OP.steps[i] = s; else OP.steps.push(s);
  renderSteps();
});
aurora.on('update-progress', ({ done, total, phase }) => {
  if (!S.updating) return;
  if (phase) { S.updating.phase = phase; if (phase !== 'download') S.updating.pct = 100; }
  else S.updating.pct = total ? Math.round((done / total) * 100) : 0;
  drawUpdate();
});

aurora.on('ms-code', ({ code, url }) => {
  openModal(`<h1>Microsoft-Anmeldung</h1><p class="sub">Öffne <b>${esc(url)}</b> und gib diesen Code ein:</p><br><div class="code">${esc(code)}</div><p class="sub" style="margin-top:14px">${spinner()} Warte auf Anmeldung …</p><div class="foot"><button class="btn" id="mscl">Abbrechen</button></div>`);
  $('#mscl').onclick = closeModal;
  navigator.clipboard.writeText(code).catch(() => {});
});

document.addEventListener('click', (e) => {
  const a = e.target.closest && e.target.closest('a[target=_blank]');
  if (a) { e.preventDefault(); api('open-url', a.href).catch(() => {}); }
});

(async () => {
  applyTheme(curTheme());
  try { await reload(); } catch (e) { toast(e.message, 'err'); }
  try { S.appVersion = await api('app:version'); } catch { }
  go('home');
  checkUpdate(false);
})();


(() => {
  const open = { menu: null, owner: null };
  const closeMenu = () => { if (open.menu) { open.menu.remove(); open.menu = null; open.owner?.classList.remove('open'); open.owner = null; } };
  const label = (sel) => sel.selectedOptions[0]?.textContent || '';
  function enhance(sel) {
    if (sel.dataset.dd || sel.multiple) return;
    sel.dataset.dd = '1';
    sel.classList.add('dd-native');
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'dd';
    btn.style.cssText = sel.getAttribute('style') || '';
    btn.innerHTML = '<span class="ddl"></span><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="m6 9 6 6 6-6"/></svg>';
    sel.after(btn);
    const sync = () => { const t = label(sel); const l = btn.firstChild; if (l.textContent !== t) l.textContent = t; btn.disabled = sel.disabled; };
    sync();
    sel._ddSync = sync;
    sel.addEventListener('change', sync);
    new MutationObserver(sync).observe(sel, { childList: true, subtree: true, attributes: true, characterData: true });
    btn.addEventListener('click', (e) => {
      e.stopPropagation();
      if (open.owner === btn) return closeMenu();
      closeMenu();
      const r = btn.getBoundingClientRect();
      const menu = document.createElement('div');
      menu.className = 'ddmenu';
      menu.style.minWidth = r.width + 'px';
      for (const o of sel.options) {
        const it = document.createElement('div');
        it.className = 'ddi' + (o.selected ? ' on' : '');
        it.textContent = o.textContent;
        it.addEventListener('click', (ev) => {
          ev.stopPropagation();
          sel.value = o.value;
          sel.dispatchEvent(new Event('change', { bubbles: true }));
          sync();
          closeMenu();
        });
        menu.appendChild(it);
      }
      document.body.appendChild(menu);
      const h = menu.offsetHeight;
      const below = window.innerHeight - r.bottom;
      menu.style.left = Math.max(8, Math.min(r.left, window.innerWidth - menu.offsetWidth - 8)) + 'px';
      menu.style.top = (below >= Math.min(h, 220) + 8 ? r.bottom + 6 : Math.max(8, r.top - h - 6)) + 'px';
      menu.style.maxHeight = Math.max(120, Math.min(320, window.innerHeight - 24)) + 'px';
      btn.classList.add('open');
      open.menu = menu; open.owner = btn;
    });
  }
  const scan = () => { if (open.owner && !open.owner.isConnected) closeMenu(); document.querySelectorAll('select').forEach(enhance); document.querySelectorAll('select.dd-native').forEach((s) => s._ddSync?.()); };
  new MutationObserver(scan).observe(document.body, { childList: true, subtree: true });
  document.addEventListener('click', closeMenu);
  document.addEventListener('keydown', (e) => { if (e.key === 'Escape') closeMenu(); });
  window.addEventListener('blur', closeMenu);
  setInterval(() => document.querySelectorAll('select.dd-native').forEach((s) => s._ddSync?.()), 400);
  scan();
})();
