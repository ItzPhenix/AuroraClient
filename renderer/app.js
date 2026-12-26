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
  wrench: '<path d="M14.7 6.3a4 4 0 005 5L21 13l-8 8a2.8 2.8 0 01-4-4l8-8z"/><path d="M14.7 6.3l2-2"/>',
  power: '<path d="M12 3v9"/><path d="M6.4 6.4a8 8 0 1011.2 0"/>',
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
  more: '<circle cx="5" cy="12" r="1.3"/><circle cx="12" cy="12" r="1.3"/><circle cx="19" cy="12" r="1.3"/>',
  edit: '<path d="M4 20h4L19 9l-4-4L4 16z"/>',
  user: '<circle cx="12" cy="8" r="4"/><path d="M4 21c0-4 4-6 8-6s8 2 8 6"/>',
  loader: '<path d="M12 3a9 9 0 019 9" />',
  globe: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 010 18M12 3a14 14 0 000 18"/>',
  image: '<rect x="3" y="4" width="18" height="16" rx="2"/><circle cx="9" cy="10" r="2"/><path d="M21 16l-5-5-8 8"/>',
  server: '<rect x="3" y="4" width="18" height="7" rx="2"/><rect x="3" y="13" width="18" height="7" rx="2"/><path d="M7 7.5h.01M7 16.5h.01"/>',
  chat: '<path d="M21 12a8 8 0 01-11.6 7.1L4 20l1-4.6A8 8 0 1121 12z"/>',
  send: '<path d="M22 2L11 13M22 2l-7 20-4-9-9-4 20-7z"/>',
  users: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c0-3.6 3-5.5 6.5-5.5s6.5 1.9 6.5 5.5"/><path d="M16 4.6a3.5 3.5 0 010 6.8M18 14.8c2.2.6 3.5 2.3 3.5 5.2"/>',
  crown: '<path d="M3 8l4.5 4L12 5l4.5 7L21 8l-2 11H5z"/>',
  diamond: '<path d="M6 4h12l4 6-10 11L2 10z"/><path d="M2 10h20M9 4l-2 6 5 11 5-11-2-6"/>',
  flame: '<path d="M12 22c4 0 7-2.7 7-7 0-3-2-5-3.5-7-.5 2-1.5 3-3 3.5C13 8 12 5 10 2 8 5 5 8 5 15c0 4.300 3 7 7 7z"/>',
  shield: '<path d="M12 3l8 3v6c0 5-3.500 8-8 9-4.500-1-8-4-8-9V6z"/>',
  rocket: '<path d="M14 4c3-1 6-1 6-1s0 3-1 6l-6 6-4-4z"/><path d="M8 12l-4 1 2 3M12 16l-1 4-3-2M7 17l-3 3"/><circle cx="15" cy="9" r="1.500"/>',
  heart: '<path d="M12 20s-8-5-8-11a4.500 4.500 0 018-2.700A4.500 4.500 0 0120 9c0 6-8 11-8 11z"/>',
  cloud: '<path d="M7 18.500a4.500 4.500 0 01-.6-8.960A6 6 0 0118 9.500a4.500 4.500 0 01-.5 9z"/>',
  cloudup: '<path d="M7 18.500a4.500 4.500 0 01-.6-8.960A6 6 0 0118 9.500a4.500 4.500 0 01-.5 9"/><path d="M12 20v-8M9 14.500l3-3 3 3"/>',
  aplus: '<path d="M10.5 4l2.1 6.2 6.2 2.1-6.2 2.1-2.1 6.2-2.1-6.2L2.2 12.3l6.2-2.1z"/><path d="M19 2.5v4.5M16.75 4.75h4.5"/>',
  star: '<path d="M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z"/>',
};
const icon = (n, s = 18) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${ICON[n]}</svg>`;
const spinner = () => `<span class="spin" style="display:inline-flex">${icon('loader')}</span>`;

const COLORS = ['#8b5cf6', '#22d3ee', '#f472b6', '#34d399', '#fbbf24', '#fb7185', '#60a5fa'];
const LOADERS = { vanilla: 'Vanilla', fabric: 'Fabric', quilt: 'Quilt', forge: 'Forge', neoforge: 'NeoForge', horizon: 'Horizon' };
const HORIZON_UI = false;
const OPT_PRESETS = {
  balanced: { title: Tx('Ausgewogen'), tag: Tx('Empfohlen'), mods: 'balanced', options: 'balanced', items: ['Sodium, Lithium, FerriteCore & Co.', Tx('Ausgewogene Videoeinstellungen'), Tx('Optimierte JVM-Flags')] },
  max: { title: Tx('Maximale FPS'), tag: 'Turbo', mods: 'max', options: 'low', items: [Tx('Alles aus „Ausgewogen“ + C2ME, ScalableLux, Krypton …'), Tx('Chunks & Licht auf allen CPU-Kernen'), Tx('Minimale Renderdistanz & Partikel'), Tx('Optimierte JVM-Flags')] },
  settings: { title: Tx('Nur Einstellungen'), tag: Tx('Ohne Mods'), mods: 'none', options: 'balanced', items: [Tx('Keine Mods nötig (auch Vanilla)'), Tx('Ausgewogene Videoeinstellungen'), Tx('Optimierte JVM-Flags')] },
};

const S = {
  profiles: [], servers: [], selectedProfile: null, accounts: [], selectedAccount: null, settings: {}, sys: {},
  hub: { status: 'offline', friends: [], incoming: [], outgoing: [], joined: [] },
  view: 'home', games: {}, logs: [], versions: null,
};
const gameOf = (id) => { if (!id) return { state: 'idle', stage: '', pct: 0 }; return S.games[id] || (S.games[id] = { state: 'idle', stage: '', pct: 0 }); };
const anyGame = (state = 'running') => Object.values(S.games).some((g) => g.state === state);
const syncGames = (map) => {
  for (const id of new Set([...Object.keys(S.games), ...Object.keys(map || {})])) {
    const want = (map || {})[id] || 'idle';
    if (gameOf(id).state !== want) S.games[id] = { state: want, stage: '', pct: 0 };
  }
};
Object.defineProperty(S, 'game', { get: () => gameOf(cur()?.id), set: (v) => { const p = cur(); if (p) S.games[p.id] = v; } });
const M = { type: 'mod', tab: 'discover', q: '', sort: 'relevance', cat: '', results: [], total: 0, loading: false, installed: [], busy: new Set(), error: '' };
const OP = { preset: 'balanced', running: false, steps: [], opts: {} };

const cur = () => S.profiles.find((p) => p.id === S.selectedProfile) || S.profiles[0];
const account = () => S.accounts.find((a) => a.id === S.selectedAccount);
const pLabel = (p) => `${LOADERS[p.loader] || p.loader} ${p.mc}`;
const gb = (mb) => (mb / 1024).toFixed(mb % 1024 ? 1 : 0).replace('.', Tx.lang === 'en' ? '.' : ',') + ' GB';
function ago(ts) {
  if (!ts) return Tx('noch nie gespielt');
  const m = Math.round((Date.now() - ts) / 60000);
  if (m < 1) return Tx('gerade eben');
  if (m < 60) return Tx`vor ${m} Min.`;
  if (m < 1440) return Tx`vor ${Math.round(m / 60)} Std.`;
  return Tx`vor ${Math.round(m / 1440)} Tagen`;
}

function toast(msg, type = 'info', ms = 4200) {
  const t = document.createElement('div');
  t.className = `toast ${type}`;
  t.innerHTML = `<span>${esc(msg)}</span>`;
  $('#toasts').append(t);
  setTimeout(() => { t.classList.add('out'); setTimeout(() => t.remove(), 320); }, ms);
}
const openModal = (html) => { const swap = window.Motion.clearGhosts() || $('#modal').classList.contains('open'); $('#modal').innerHTML = `<div class="dialog${swap ? ' swapped' : ''}">${html}</div>`; $('#modal').classList.add('open'); };
const closeModal = () => { S.chat = null; window.Motion.leaveModal($('#modal')); $('#modal').classList.remove('open'); $('#modal').innerHTML = ''; };
async function guard(fn, okMsg) {
  try { const r = await fn(); if (okMsg) toast(okMsg, 'ok'); return r; }
  catch (e) { toast(e.message, 'err', 7000); return undefined; }
}
async function reload() {
  const st = await api('state');
  const games = st.games; delete st.games;
  Object.assign(S, st);
  if (games) { syncGames(games); try { updatePlay(); } catch {  } }
  renderSide();
}
function confirmDialog(title, text, { danger = false, extra = '' } = {}) {
  return new Promise((res) => {
    openModal(Tx`<h1>${esc(title)}</h1><p class="sub">${text}</p>${extra}<div class="foot"><button class="btn" id="cn">Abbrechen</button><button class="btn ${danger ? 'danger' : 'pri'}" id="cy">Bestätigen</button></div>`);
    $('#cn').onclick = () => { closeModal(); res(null); };
    $('#cy').onclick = () => { const chk = $('#cx'); const r = { checked: chk ? chk.checked : false }; closeModal(); res(r); };
  });
}

const THEMES = { aurora: ['#8b5cf6', '#22d3ee'], sunset: ['#f97316', '#ec4899'], forest: ['#22c55e', '#14b8a6'], ocean: ['#3b82f6', '#06b6d4'], rose: ['#f43f5e', '#a855f7'], gold: ['#f59e0b', '#ef4444'] };
const PLUS_THEMES = { nebula: ['#c026d3', '#6366f1'], inferno: ['#ef4444', '#facc15'], glacier: ['#38bdf8', '#e0f2fe'], toxic: ['#a3e635', '#16a34a'], midnight: ['#6366f1', '#0ea5e9'] };
Object.assign(THEMES, PLUS_THEMES);
const isPlus = () => !!COSM.eco?.premium?.active;
const seasonTheme = () => ([11, 0, 1].includes(new Date().getMonth()) ? 'glacier' : 'aurora');
const themeOf = (name) => (name === 'auto' ? seasonTheme() : name);
function applyTheme(name) {
  if ((PLUS_THEMES[name] || name === 'custom') && !isPlus() && COSM.eco) name = 'aurora';
  const n = themeOf(name);
  const t = window.CustomBg?.accent() || window.EventPacks?.accent?.() || (n === 'custom' ? [lsGet('aurora-custom-a1') || '#8b5cf6', lsGet('aurora-custom-a2') || '#22d3ee'] : (THEMES[n] || THEMES.aurora));
  document.documentElement.style.setProperty('--a1', t[0]);
  document.documentElement.style.setProperty('--a2', t[1]);
  try { if (name === 'auto') localStorage.removeItem('aurora-theme'); else localStorage.setItem('aurora-theme', name); } catch {  }
}
try { if (!localStorage.getItem('aurora-theme-v2')) { if (localStorage.getItem('aurora-theme') === 'aurora') localStorage.removeItem('aurora-theme'); localStorage.setItem('aurora-theme-v2', '1'); } } catch {  }
const curTheme = () => { try { return localStorage.getItem('aurora-theme') || 'auto'; } catch { return 'auto'; } };

ICON.calendar = window.AdventCalendar.icon;
const NAV_LAST = {};
function navGroups() {
  const views = (l) => l.filter(Boolean);
  const g = [
    { id: 'home', label: 'Start', icon: 'home', views: views([['home', 'Start'], window.AdventCalendar.available() && ['calendar', Tx('Advent')], ['stats', Tx('Statistik')], ['gallery', Tx('Galerie')]]) },
    { id: 'play', label: Tx('Profile'), icon: 'layers', views: [['profiles', Tx('Profile')], ['worlds', Tx('Welten')], ['console', Tx('Konsole')]], also: ['instance'] },
    { id: 'mods', label: 'Mods', icon: 'puzzle', views: [['mods', 'Mods']] },
    { id: 'boost', label: 'Boost', icon: 'bolt', views: [['optimize', 'Boost']] },
    { id: 'social', label: Tx('Freunde'), icon: 'users', views: [['friends', Tx('Freunde')], ['servers', 'Server']] },
    { id: 'style', label: 'Cosmetics', icon: 'star', views: [['cosmetics', 'Cosmetics']] },
    { id: 'skins', label: 'Skins', icon: 'user', views: [['skins', 'Skins']] },
    isPlus() && { id: 'plus', label: 'Aurora +', icon: 'aplus', views: [['plus', 'Aurora +'], ['cloud', 'Cloud']] },
    { id: 'settings', label: 'Setup', icon: 'settings', views: [['settings', 'Setup']] },
  ];
  return g.filter(Boolean);
}
const groupOf = (view) => navGroups().find((g) => g.views.some(([v]) => v === view) || g.also?.includes(view));
function navBadge(view) {
  if (view === 'calendar') return window.AdventCalendar.count();
  if (view === 'friends') return (S.hub?.incoming?.length || 0) + (S.hub?.friends || []).reduce((a, f) => a + (f.unread || 0), 0);
  return 0;
}
function subnavHtml(view) {
  const g = groupOf(view); if (!g || g.views.length < 2) return '';
  const cur0 = view === 'instance' ? 'profiles' : view;
  return `<div class="subnav">${g.views.map(([id, label]) => { const n = navBadge(id); return `<button class="${id === cur0 ? 'on' : ''}" data-act="nav" data-id="${id}">${esc(label)}${n ? `<i class="badge">${n}</i>` : ''}</button>`; }).join('')}</div>`;
}
let sideKey = '';
function renderSide(soft = false) {
  const a = account();
  const groups = navGroups();
  const key = JSON.stringify([a?.name, groups.map((g) => [g.id, g.label, g.icon, g.views.reduce((n, [v]) => n + navBadge(v), 0)])]);
  if (soft && key === sideKey) {
    const on = groupOf(S.view)?.id;
    $$('#side .nav').forEach((n) => n.classList.toggle('on', n.dataset.id === on));
    return;
  }
  sideKey = key;
  $('#side').innerHTML = `
    <img class="logo-mark" src="assets/logo.png" alt="Aurora">
    ${groups.map((g, ix) => { const n = g.views.reduce((a, [v]) => a + navBadge(v), 0); const on = groupOf(S.view)?.id === g.id; return `<div style="--i:${ix}" class="nav ${on ? 'on' : ''}" data-act="navg" data-id="${g.id}">${icon(g.icon, 22)}<span>${g.label}</span>${n ? `<i class="badge">${n}</i>` : ''}</div>`; }).join('')}
    <div class="spacer"></div>
    <div class="avatar${a ? '' : ' none'}" data-act="acc-menu" title="${esc(a?.name || Tx('Kein Account'))}">${a ? esc(a.name[0].toUpperCase()) : icon('user', 18)}${a ? `<img src="https://minotar.net/helm/${encodeURIComponent(a.name)}/64" alt="">` : ''}</div>`;
  window.EventPacks?.afterSide();
  fitRail();
}
function fitRail() {
  const r = $('#side'); const last = r?.lastElementChild; if (!last) return;
  r.classList.add('measure'); r.classList.remove('scroll');
  const fits = (v) => { r.style.setProperty('--rs', v.toFixed(3)); return last.offsetTop + last.offsetHeight + parseFloat(getComputedStyle(r).paddingBottom) <= r.clientHeight + 1; };
  if (!fits(1)) {
    let lo = 0; let hi = 1;
    if (!fits(0)) r.classList.add('scroll');
    else { for (let i = 0; i < 8; i++) { const m = (lo + hi) / 2; if (fits(m)) lo = m; else hi = m; } fits(lo); }
  }
  void r.offsetHeight; r.classList.remove('measure');
}
new ResizeObserver(() => fitRail()).observe($('#side'));
[400, 1500, 4000].forEach((ms) => setTimeout(fitRail, ms));

const VIEWS = { stats: vStats, servers: () => window.ServerBrowser.view(), cloud: () => window.AuroraCloud.view(), calendar: () => window.AdventCalendar.view(), plus: vPlus, cosmetics: vCosmetics, skins: vSkins, instance: vInstance, home: vHome, profiles: vProfiles, mods: vMods, friends: vFriends, optimize: vOptimize, worlds: vWorlds, gallery: vGallery, console: vConsole, settings: vSettings };

let lastView = null;
const cleanOn = (k) => (k === 'calm' ? lsGet('aurora-clean-calm') === 'on' : lsGet('aurora-clean-' + k) !== 'off');
const lightMode = () => lsGet('aurora-mode') === 'light';
let sentMode = '';
function applyMode() {
  const mode = lightMode() ? 'light' : 'dark';
  document.documentElement.classList.toggle('light', mode === 'light');
  if (mode !== sentMode) { sentMode = mode; api('ui:mode', mode).catch(() => { sentMode = ''; }); }
}
function applyClean() { applyMode(); for (const k of ['thin', 'calm'])document.documentElement.classList.toggle(k, cleanOn(k)); window.Sizing?.apply(); }

let goSeq = 0;
async function go(view, fresh = false) {
  applyClean();
  document.documentElement.dataset.view = view;
  const same = !fresh && lastView === view;
  const g0 = lastView && groupOf(lastView), g1 = groupOf(view);
  const sub = !same && !!g0 && !!g1 && g0.id === g1.id;
  lastView = view;
  S.view = view;
  if (view !== 'home') window.HomeGrid?.leave();
  renderSide(true);
  const v = $('#view');
  const top = v.scrollTop;
  const seq = ++goSeq;
  const html = await VIEWS[view]();
  if (seq !== goSeq) return;
  const grp = groupOf(view); if (grp) NAV_LAST[grp.id] = view === 'instance' ? 'profiles' : view;
  v.innerHTML = `<div class="view${same ? ' still' : ''}${sub ? ' sub' : ''}">${subnavHtml(view)}${html}</div>`;
  v.scrollTop = same ? top : 0;
  if (view === 'mods') afterMods();
  if (view === 'friends') afterFriends();
  if (view === 'instance') afterInstance();
  if (view === 'skins') afterSkins();
  if (view === 'cosmetics') afterCosmetics();
  if (view === 'calendar') window.AdventCalendar.after();
  if (view === 'cloud') window.AuroraCloud.after();
  if (view === 'stats') afterStats();
  if (view === 'servers') window.ServerBrowser.after();
  if (view === 'optimize') afterOptimize();
  if (view === 'console') { const c = $('#con'); if (c) c.scrollTop = c.scrollHeight; }
  $('#hbg')?.classList.toggle('show', view === 'home');
  updatePlay();
  window.EventPacks?.afterRender(view);
}

function playLabel() {
  const g = S.game;
  const p = cur();
  const sub = p ? `${esc(p.name)} · ${esc(pLabel(p))}` : '';
  if (g.state === 'running') return Tx`<i class="pico">${icon('stop', 20)}</i><span class="ptxt"><b>Beenden</b><em>Minecraft läuft</em></span>`;
  if (g.state === 'installing') return Tx`<i class="pico">${spinner()}</i><span class="ptxt"><b>Startet …</b><em>${Math.round(g.pct || 0)} %${g.stage ? ' · ' + esc(g.stage) : ''}</em></span>`;
  return Tx`<i class="pico">${icon('play', 20)}</i><span class="ptxt"><b>Spielen</b><em>${sub}</em></span>`;
}
function armStop(el, fn) {
  if (!el) return fn();
  if (el.dataset.arm && Date.now() - Number(el.dataset.arm) < 4000) { delete el.dataset.arm; el.classList.remove('arm'); return fn(); }
  el.dataset.arm = String(Date.now());
  el.classList.add('arm');
  const pin = el.querySelector('.pin') || el.querySelector('span') || el;
  const old = pin.innerHTML;
  pin.textContent = Tx('Nochmal klicken zum Beenden');
  setTimeout(() => { if (!el.dataset.arm) return; delete el.dataset.arm; el.classList.remove('arm'); if (el.isConnected) pin.innerHTML = old; }, 4000);
}

function updatePlay() {
  const b = $('#playbtn');
  if (!b) return;
  b.className = `btn pri play ${S.game.state === 'running' ? 'run' : ''} ${S.game.state === 'installing' ? 'busy' : ''}`;
  b.innerHTML = `<div class="fill" style="width:${S.game.state === 'installing' ? S.game.pct : 0}%"></div><div class="pin">${playLabel()}</div>`;
  updateLaunchFx();
}

const LFX_STEPS = ['Version', Tx('Bibliotheken'), 'Assets', 'Mods', 'Start'];
const lfxStep = (stage) => {
  const t = String(stage || '').toLowerCase();
  if (/starte/.test(t)) return 4;
  if (/aurora|mod|shader/.test(t)) return 3;
  if (/asset/.test(t)) return 2;
  if (/bibliothek|librar/.test(t)) return 1;
  return 0;
};
let lfxTimer = null;
function updateLaunchFx() {
  const box = $('#lfx');
  if (!box) { if (lfxTimer) { clearInterval(lfxTimer); lfxTimer = null; } return; }
  const g = S.game;
  const busy = g.state === 'installing'; const run = g.state === 'running';
  box.classList.toggle('on', busy || run);
  box.classList.toggle('run', run);
  if (busy) {
    g.step = Math.max(g.step || 0, lfxStep(g.stage));
    g.overall = Math.max(g.overall || 0, g.step * 20 + (g.pct || 0) * 0.2);
    const pct = Math.max(0, Math.min(99, Math.round(g.overall)));
    $('#lfx-pct').innerHTML = `${pct}<small>%</small>`;
    $('#lfx-stage').textContent = g.stage || Tx('Bereite vor');
    $('#lfx-sub').textContent = g.total ? `${g.done || 0} / ${g.total}` : '';
    const f = $('#lfx-fill'); f.style.width = Math.max(pct, 3) + '%'; f.classList.toggle('ind', pct === 0);
    document.querySelectorAll('#lfx-steps .lfx-step').forEach((n) => { const i = +n.dataset.i; n.classList.toggle('done', i < g.step); n.classList.toggle('cur', i === g.step); });
  } else if (run) {
    if (!g.startedAt) g.startedAt = Date.now();
    $('#lfx-pct').innerHTML = '100<small>%</small>';
    $('#lfx-stage').textContent = Tx('Minecraft läuft');
    $('#lfx-sub').textContent = '';
    $('#lfx-fill').style.width = '100%'; $('#lfx-fill').classList.remove('ind');
    document.querySelectorAll('#lfx-steps .lfx-step').forEach((n) => { n.classList.add('done'); n.classList.remove('cur'); });
    const tick = () => { const m = Math.floor((Date.now() - g.startedAt) / 60000); const sec = Math.floor(((Date.now() - g.startedAt) % 60000) / 1000); const t = $('#lfx-time'); if (t) t.textContent = Tx`Spielzeit ${m}:${String(sec).padStart(2, '0')}`; };
    tick();
    if (!lfxTimer) lfxTimer = setInterval(tick, 1000);
  } else {
    g.step = 0; g.overall = 0; g.startedAt = 0;
    if (lfxTimer) { clearInterval(lfxTimer); lfxTimer = null; }
  }
}

const ICON_PRESETS = ['puzzle', 'bolt', 'globe', 'star', 'server', 'users', 'image', 'wrench', 'terminal', 'chat'];
const PLUS_ICONS = ['crown', 'diamond', 'flame', 'shield', 'rocket', 'heart'];
function profGlyph(p, size = 22) {
  const ic = p.icon || '';
  if (ic.startsWith('data:image/')) return `<img src="${esc(ic)}" alt="">`;
  if (ic.startsWith('p:') && ICON_PRESETS.includes(ic.slice(2))) return icon(ic.slice(2), size);
  if (ic.startsWith('p:') && PLUS_ICONS.includes(ic.slice(2)) && isPlus()) return icon(ic.slice(2), size);
  return esc((p.name || '?')[0].toUpperCase());
}
function pickIconImage() {
  return new Promise((resolve) => {
    const inp = document.createElement('input');
    inp.type = 'file'; inp.accept = 'image/png,image/jpeg,image/webp,image/gif';
    inp.onchange = () => {
      const f = inp.files?.[0];
      if (!f) return resolve(null);
      const url = URL.createObjectURL(f);
      const img = new Image();
      img.onload = () => {
        const cv = document.createElement('canvas'); cv.width = cv.height = 128;
        const s = Math.min(img.width, img.height);
        cv.getContext('2d').drawImage(img, (img.width - s) / 2, (img.height - s) / 2, s, s, 0, 0, 128, 128);
        URL.revokeObjectURL(url);
        resolve(cv.toDataURL('image/png'));
      };
      img.onerror = () => { URL.revokeObjectURL(url); resolve(null); };
      img.src = url;
    };
    inp.click();
  });
}
function profileSelect(id = 'psel') {
  return `<select id="${id}" data-act="pick-profile" style="min-width:200px">${(window.Profiles?.ordered() || S.profiles).map((p) => `<option value="${p.id}" ${p.id === cur()?.id ? 'selected' : ''} data-sub="${esc(pLabel(p))}">${esc(p.name)}</option>`).join('')}</select>`;
}

function fmtTime(ms) {
  if (!ms) return Tx('0 Min.');
  const h = ms / 3600000;
  return h < 1 ? Math.max(1, Math.round(ms / 60000)) + Tx(' Min.') : h.toFixed(h < 10 ? 1 : 0).replace('.', Tx.lang === 'en' ? '.' : ',') + Tx(' Std.');
}
const lsGet = (k) => { try { return localStorage.getItem(k); } catch { return null; } };
const lsSet = (k, v) => { try { if (v) localStorage.setItem(k, v); else localStorage.removeItem(k); } catch {  } };
async function dcOverlayStatus() {
  const el = $('#dc-ov-status');
  if (!el) return;
  try {
    const s = await api('discord:overlay-status');
    el.textContent = !s.discordRunning ? Tx('Discord läuft nicht.') : !s.linked ? Tx('Noch nicht verbunden.') : s.connected ? (s.channel ? Tx`Verbunden · ${s.channel} (${s.members})` : Tx('Verbunden · in keinem Sprachkanal')) : Tx('Verknüpft, warte auf Discord …');
  } catch { el.textContent = Tx('Status nicht verfügbar.'); }
}
function greet() { const h = new Date().getHours(); return h < 5 ? Tx('Nachtschicht') : h < 11 ? Tx('Guten Morgen') : h < 18 ? Tx('Hallo') : Tx('Guten Abend'); }
const fmtBytes = (n) => (n > 2 ** 30 ? (n / 2 ** 30).toFixed(1) + ' GB' : Math.max(1, Math.round(n / 2 ** 20)) + ' MB').replace('.', Tx.lang === 'en' ? '.' : ',');

const HOME_LAYOUTS = { hero: Tx('Bühne'), bento: Tx('Kacheln'), minimal: Tx('Minimal'), custom: Tx('Eigene') };
const homeLayout = () => (HOME_LAYOUTS[S.settings.homeLayout] ? S.settings.homeLayout : 'minimal');
async function vHome() {
  const p = cur();
  if (!p) return Tx`<div class="empty">${icon('layers', 44)}<h1>Willkommen bei Aurora</h1><p>Erstelle dein erstes Profil, um loszulegen.</p><br><button class="btn pri" data-act="new-profile">${icon('plus')} Profil erstellen</button></div>`;
  let mods = 0;
  try { mods = (await api('mods:installed', p.id)).filter((m) => m.type === 'mod' && m.enabled).length; } catch {  }
  const a = account();
  setTimeout(homeAsync, 30);
  const smp = S.servers.find((x) => x.pinned);
  const L = homeLayout();
  const who = esc(a?.name || Tx('Spieler'));
  const lfx = Tx`<div class="lfx" id="lfx"><div class="lfx-in">
        <div class="lfx-top"><div class="lfx-pct" id="lfx-pct">0<small>%</small></div><div class="lfx-stage"><b id="lfx-stage">Bereite vor</b><span id="lfx-sub"></span></div><div class="lfx-live" id="lfx-live"><i></i><span id="lfx-time">Minecraft läuft</span></div></div>
        <div class="lfx-bar"><i id="lfx-fill"></i></div>
        <div class="lfx-steps" id="lfx-steps">${LFX_STEPS.map((t, i) => `<div class="lfx-step" data-i="${i}"><i></i><span>${t}</span></div>`).join('')}</div>
      </div></div>`;
  const play = `<button id="playbtn" data-act="play"></button>`;
  const join = smp ? `<button class="btn" data-act="join" data-addr="${esc(smp.address)}">${icon('server', 17)} ${esc(smp.name)}</button>` : '';
  const edit = Tx`<button class="btn ghost" data-act="edit-profile" data-id="${p.id}">${icon('edit')} Bearbeiten</button>`;
  const pills = Tx`<div class="row hpills"><span class="pill acc">${esc(pLabel(p))}</span><span class="pill">zuletzt ${ago(p.lastPlayed)}</span></div>`;
  const title = `<h1 class="row hname"><span class="ptile">${profGlyph(p, 22)}</span>${esc(p.name)}</h1>`;
  const stats = Tx`<div class="hst"><b>${fmtTime(p.playtime)}</b><span>Spielzeit</span></div><div class="hst"><b>${gb(p.ram)}</b><span>Arbeitsspeicher</span></div><div class="hst"><b>${mods}</b><span>Aktive Mods</span></div>`;
  const servers = Tx`<div class="hcard hsrv"><h2>${icon('server', 15)} Server<span class="hc-act"><button class="btn sm ghost" data-act="server-packs" title="Server-Pakete">${icon('star', 14)}</button><button class="btn sm ghost" data-act="add-server" title="Hinzufügen">${icon('plus', 14)}</button></span></h2>
      <div id="servers">${S.servers.map((s) => `<div class="srv" id="srv-${s.id}"><div class="ico">${icon('server', 20)}</div><div class="info"><b>${esc(s.name)}</b><span><i class="dot"></i>${esc(s.address)}</span></div></div>`).join('') || Tx('<p class="sub">Noch keine Server drin. Füg einfach deinen Lieblingsserver hinzu.</p>')}</div></div>`;
  const shots = Tx`<div class="hcard"><h2>${icon('image', 15)} Letzte Screenshots<span class="hc-act"><button class="btn sm ghost" data-act="nav" data-id="gallery">${Tx('Alle')}</button></span></h2><div id="homeshots" class="sub">Lade …</div></div>`;
  const news = Tx`<section class="hnews"><h2>${icon('star', 15)} Neuigkeiten von Mojang</h2><div class="grid gp" id="news"><div class="skel"></div><div class="skel"></div><div class="skel"></div></div></section>`;
  const skin = '<div class="m3box"><canvas id="home3d" width="520" height="700"></canvas></div>';
  if (L === 'custom') return window.HomeGrid.render({ p, who, skin, play, join, edit, pills, title, stats, servers, shots, lfx });
  if (L === 'bento') return Tx`<div id="updatebox">${updateBanner()}</div>
  <div class="home hb" style="--c:${p.color}">
    <div class="hcard hb-skin">${skin}<div class="hb-who"><span class="eyebrow">${greet()}</span><b>${who}</b></div></div>
    <div class="hero hb-play"><div><span class="eyebrow">${Tx('Profil')}</span>${title}${pills}<div class="row hrow">${play}${profileSelect()}</div><div class="row hrow2">${join}${edit}</div>${lfx}</div></div>
    <div class="hcard hb-stats">${stats}</div>
    <div class="hb-srv">${servers}</div>
    <div class="hb-shots">${shots}</div>
  </div>
  ${news}`;
  if (L === 'minimal') return Tx`<div id="updatebox">${updateBanner()}</div>
  <div class="home hm" style="--c:${p.color}">
    <div class="hm-stage">${skin}<div class="hm-who"><span class="eyebrow">${greet()}</span><b>${who}</b></div></div>
    <div class="hero hm-dock"><div class="hm-info">${title}${pills}</div><div class="row hm-btns">${profileSelect()}${edit}${play}</div><div class="hm-lfx">${lfx}</div></div>
  </div>`;
  return Tx`<div id="updatebox">${updateBanner()}</div>
  <div class="home hh" style="--c:${p.color}">
    <div class="hh-stage">${skin}<div class="hh-who"><span class="eyebrow">${greet()}</span><b>${who}</b></div></div>
    <div class="hero hh-play"><div><span class="eyebrow">${Tx('Profil')}</span>${title}${pills}<div class="row hrow">${play}${profileSelect()}</div><div class="row hrow2">${join}${edit}</div>${lfx}</div><div class="hh-stats">${stats}</div></div>
  </div>
  <div class="hh-cards">${servers}${shots}</div>
  ${news}`;
}

let homePv = null;
async function homeModel() {
  const cv = $('#home3d');
  if (!cv || !window.Model3D) return;
  const fitCv = () => { const r = cv.getBoundingClientRect(); const d = Math.min(2, window.devicePixelRatio || 1); if (r.width < 40 || r.height < 40) return; const w = Math.round(r.width * d), h = Math.round(r.height * d); if (cv.width !== w || cv.height !== h) { cv.width = w; cv.height = h; } };
  fitCv();
  new ResizeObserver(() => { if (cv.isConnected) fitCv(); }).observe(cv);
  const pv = Model3D.player(cv, { zoom: homeLayout() === 'minimal' ? 1.05 : 1, feet: 16, shrink: homeLayout() === 'minimal' ? 0.9 : 0.7, top: 0.5, bottom: 0.15, grab: cv.parentElement, clip: () => 6 - cv.getBoundingClientRect().top - ($('#view')?.scrollTop || 0) });
  homePv = pv;
  pv.st.yaw = -24;
  let cosm = {};
  try { cosm = await api('cosmetics:get'); } catch {  }
  const { img: skinImg, slim } = await cosSkin();
  if (homePv !== pv || !cv.isConnected) return;
  const anim = cosm.cape ? (await capeAnims())[cosm.cape] || null : null;
  const cape = cosm.cape ? await cosImg2(`assets/cosmetics/cape/${cosm.cape}${anim ? '_anim' : ''}.png`) : null;
  const mods = { wing: m3Model('wing3', cosm.wing3), hat: m3Model('hat', cosm.hat), pet: m3Model('pet', cosm.pet), aura: m3Model('aura', cosm.aura), back: m3Model('back', cosm.back), face: m3Model('face', cosm.face) };
  try { pv.set({ flap: cosm.flap ?? 100, wingId: cosm.wing3, skin: skinImg, slim, cape, capeAnim: anim, capeId: cosm.cape, ...mods }); } catch { pv.set({ skin: skinImg, slim }); }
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
    } catch {  }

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
  homeModel().catch(() => {});
  if (homeLayout() === 'custom') window.HomeGrid.after();
  api('screens:list', p.id, 1).then((sh) => { const im = $('#hbg-img'); if (im && sh[0]) { im.onload = () => $('#hbg')?.classList.add('on'); im.src = sh[0].url; } }).catch(() => {});
  for (const s of S.servers) {
    api('servers:status', s.address).then((st) => {
      const el = $(`#srv-${s.id}`);
      if (!el) return;
      el.innerHTML = Tx`${st.icon ? `<img class="ico" src="${esc(st.icon)}" alt="">` : `<div class="ico">${icon('server', 20)}</div>`}
        <div class="info"><b>${esc(s.name)}</b><span><i class="dot ${st.online ? 'on' : 'off'}"></i>${st.online ? Tx`${st.players?.online ?? '?'} / ${st.players?.max ?? '?'} Spieler · ${esc(st.version || '')}` : Tx('Offline oder nicht erreichbar')}</span></div>
        <button class="btn sm" data-act="join" data-addr="${esc(s.address)}" ${st.online ? '' : 'disabled'}>${icon('play', 14)} Beitreten</button>
        ${s.pinned ? Tx('<span class="pill acc">Standard</span>') : `<button class="btn sm ghost" data-act="del-server" data-id="${s.id}">${icon('x', 14)}</button>`}`;
    });
  }
  api('screens:list', p.id, homeLayout() === 'custom' ? 12 : 4).then((sh) => {
    const el = $('#homeshots');
    if (el) el.innerHTML = sh.length ? `<div class="grid g2 hshots">${sh.map((x) => `<div class="shot" data-act="open-shot" data-name="${esc(x.name)}"><img src="${x.url}" loading="lazy" alt=""></div>`).join('')}</div>` : Tx('Noch keine Screenshots. Drück im Spiel einfach F2.');
  }).catch(() => {});
  api('news').then((n) => {
    const el = $('#news');
    if (!el) return;
    el.innerHTML = n.map((x) => `<div class="card news lift"><div class="imgw">${x.image ? `<img src="${esc(x.image)}" loading="lazy" alt="">` : ''}</div><div class="nb"><span class="pill ${x.type === 'release' ? 'acc' : ''}">${esc(x.type)}</span><h3 style="margin-top:8px">${esc(x.title)}</h3><p>${esc(x.text)}</p></div></div>`).join('');
  }).catch(() => { const el = $('#news'); if (el) el.innerHTML = Tx('<p class="sub">Keine Verbindung zu den Mojang-News.</p>'); });
}

function vProfiles() { return window.Profiles.view(); }

const ST = { range: 30, data: null };
const dur = (ms) => { const m = Math.round(ms / 60000); if (m < 60) return Tx`${m} Min.`; const h = Math.floor(m / 60); return h < 100 ? Tx`${h} Std. ${m % 60} Min.` : Tx`${h} Std.`; };
const dayKey = (t) => { const d = new Date(t); return `${d.getFullYear()}-${d.getMonth()}-${d.getDate()}`; };
function perDay(sessions) {
  const m = new Map();
  for (const x of sessions) {
    let s = x.s;
    while (s < x.e) { const d = new Date(s); const next = new Date(d.getFullYear(), d.getMonth(), d.getDate() + 1).getTime(); const e = Math.min(x.e, next); m.set(dayKey(s), (m.get(dayKey(s)) || 0) + (e - s)); s = e; }
  }
  return m;
}
async function vStats() {
  ST.data = await api('stats:get').catch(() => ({ sessions: [], profiles: [] }));
  const { sessions, profiles } = ST.data; const legacy = ST.data.legacy || [];
  const byId = new Map(profiles.map((p) => [p.id, p]));
  const total = profiles.reduce((a, p) => a + p.playtime, 0);
  const days = perDay(sessions);
  const today = new Date(); const t0 = new Date(today.getFullYear(), today.getMonth(), today.getDate()).getTime();
  const monday = t0 - ((today.getDay() + 6) % 7) * 86400000;
  const week = sessions.reduce((a, x) => a + Math.max(0, x.e - Math.max(x.s, monday)), 0);
  let streak = 0; for (let k = days.has(dayKey(t0)) ? 0 : 1; days.has(dayKey(t0 - k * 86400000)); k++) streak++;
  const longest = sessions.reduce((a, x) => Math.max(a, x.e - x.s), 0);
  const tile = (v, l, sub = '') => `<div class="card st-tile"><b>${v}</b><span>${l}</span>${sub ? `<i>${sub}</i>` : ''}</div>`;
  const top = profiles.filter((p) => p.playtime > 0).sort((a, b) => b.playtime - a.playtime).slice(0, 8);
  const maxP = top[0]?.playtime || 1;
  const bars = top.map((p) => `<div class="st-prow"><span class="st-pn">${esc(p.name)}<i>${esc(p.mc)}</i></span><div class="st-pbar"><i style="width:${Math.max(1.5, (p.playtime / maxP) * 100).toFixed(1)}%"></i></div><b>${dur(p.playtime)}</b></div>`).join('');
  const srv = new Map(); for (const x of sessions) if (x.srv) srv.set(x.srv, (srv.get(x.srv) || 0) + (x.e - x.s));
  const srvHtml = [...srv].sort((a, b) => b[1] - a[1]).slice(0, 6).map(([n, ms]) => `<div class="st-row"><span>${icon('server', 15)} ${esc(n)}</span><b>${dur(ms)}</b></div>`).join('');
  const recent = sessions.slice(-12).reverse().map((x) => `<div class="st-row"><span>${esc(byId.get(x.p)?.name || x.p)}${x.srv ? ` <i class="sub">· ${esc(x.srv)}</i>` : ''}</span><span class="sub">${new Date(x.s).toLocaleString(Tx.locale, { dateStyle: 'medium', timeStyle: 'short' })}</span><b>${dur(x.e - x.s)}</b></div>`).join('');
  return Tx`<div class="head"><div><h1>Statistik</h1><p class="sub">Deine Spielzeit mit dem Aurora Client. Gezählt wird ab dem Start bis zum Beenden des Spiels.</p></div></div>
    <div class="st-tiles">${tile(dur(total), Tx('Gesamt'))}${tile(dur(week), Tx('Diese Woche'))}${tile(streak ? Tx`${streak} ${streak === 1 ? Tx('Tag') : Tx('Tage')}` : '–', Tx('Serie'), Tx('Tage in Folge gespielt'))}${tile(longest ? dur(longest) : '–', Tx('Längste Sitzung'))}${tile(String(sessions.length), Tx('Sitzungen'))}</div>
    <div class="card" style="margin-top:16px"><div class="row" style="justify-content:space-between"><h2>Spielzeit pro Tag</h2><div class="seg" id="st-range">${[7, 30, 90].map((n) => `<button class="${ST.range === n ? 'on' : ''}" data-act="st-range" data-id="${n}">${Tx`${n} Tage`}</button>`).join('')}</div></div>
      <div id="st-chart" class="st-chart"></div>${!sessions.length ? Tx`<p class="sub">Der Tagesverlauf füllt sich ab jetzt mit jeder Sitzung.${legacy.length ? ' Die Gesamtzeiten deiner Profile sind schon da.' : ''}</p>` : ''}</div>
    <div class="grid g2" style="margin-top:16px">
      <div class="card"><h2>Profile</h2>${bars || Tx('<p class="sub">Noch keine Spielzeit.</p>')}</div>
      <div><div class="card"><h2>Server</h2>${srvHtml || Tx('<p class="sub">Erscheint, wenn du Server direkt aus dem Launcher startest.</p>')}</div>
        <div class="card" style="margin-top:16px"><h2>Letzte Sitzungen</h2>${recent || Tx('<p class="sub">Noch keine Sitzungen.</p>')}</div></div>
    </div>`;
}
function drawStatsChart() {
  const box = $('#st-chart'); if (!box || !ST.data) return;
  const n = ST.range; const days = perDay(ST.data.sessions);
  const now = new Date(); const t0 = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
  const vals = Array.from({ length: n }, (_, i) => { const t = t0 - (n - 1 - i) * 86400000; return { t, m: Math.round((days.get(dayKey(t)) || 0) / 60000) }; });
  const W = box.clientWidth || 900, H = 220, L = 40, B = 24, T = 10;
  const max = Math.max(60, ...vals.map((v) => v.m)); const step = max > 600 ? 240 : max > 240 ? 120 : 60; const top = Math.ceil(max / step) * step;
  const bw = (W - L - 4) / n; const gap = Math.min(6, bw * 0.28);
  const y = (m) => T + (H - T - B) * (1 - m / top);
  let g = '';
  for (let v = 0; v <= top; v += step) g += `<line x1="${L}" x2="${W}" y1="${y(v)}" y2="${y(v)}" class="st-grid"/><text x="${L - 6}" y="${y(v) + 4}" class="st-ax" text-anchor="end">${v / 60}h</text>`;
  const lab = n <= 7 ? 1 : n <= 30 ? 5 : 15;
  vals.forEach((v, i) => {
    const x = L + i * bw + gap / 2; const h = Math.max(0, y(0) - y(v.m)); const w = Math.max(1, bw - gap);
    if (v.m) g += `<path class="st-bar" d="M${x},${y(0)} v${-Math.max(0, h - 4)} q0,-4 4,-4 h${Math.max(0, w - 8)} q4,0 4,4 v${Math.max(0, h - 4)} z"/>`;
    g += `<rect x="${L + i * bw}" y="${T}" width="${bw}" height="${H - T - B}" fill="transparent" data-i="${i}" class="st-hit"/>`;
    if ((n - 1 - i) % lab === 0) g += `<text x="${x + w / 2}" y="${H - 6}" class="st-ax" text-anchor="middle">${new Date(v.t).toLocaleDateString(Tx.locale, { day: 'numeric', month: 'numeric' })}</text>`;
  });
  box.innerHTML = `<svg width="${W}" height="${H}" viewBox="0 0 ${W} ${H}" role="img" aria-label="${Tx('Spielzeit pro Tag')}">${g}</svg><div class="st-tip" hidden></div>`;
  const tip = box.querySelector('.st-tip');
  box.querySelectorAll('.st-hit').forEach((r) => {
    r.onmouseenter = () => { const v = vals[+r.dataset.i]; tip.hidden = false; tip.innerHTML = `<b>${v.m ? dur(v.m * 60000) : Tx('Nicht gespielt')}</b><span>${new Date(v.t).toLocaleDateString(Tx.locale, { weekday: 'long', day: 'numeric', month: 'long' })}</span>`; const bx = +r.getAttribute('x') + bw / 2; tip.style.left = `${Math.min(W - 160, Math.max(0, bx - 80))}px`; tip.style.top = `${Math.max(0, y(v.m) - 54)}px`; r.classList.add('on'); };
    r.onmouseleave = () => { tip.hidden = true; r.classList.remove('on'); };
  });
}
function afterStats() { drawStatsChart(); }

const COSM = {
  capes: [['', Tx('Keiner')], ['aurora', 'Aurora'], ['flame', Tx('Flamme')], ['ocean', Tx('Ozean')], ['forest', Tx('Wald')], ['sakura', 'Sakura'], ['gold', 'Gold'], ['void', Tx('Leere')], ['galaxy', Tx('Galaxie')], ['rainbow', Tx('Regenbogen')], ['lava', 'Lava'], ['frost', 'Frost'], ['sunset', Tx('Sonnenuntergang')], ['matrix', 'Matrix'], ['neon', 'Neon'], ['toxic', Tx('Toxisch')], ['candy', Tx('Zuckerwatte')], ['carbon', 'Carbon'], ['royal', Tx('Königlich')], ['ember', Tx('Glut')], ['midnight', Tx('Mitternacht')], ['cherry', Tx('Kirsche')], ['emerald', Tx('Smaragd')], ['steel', Tx('Stahl')], ['pixel', 'Pixel'], ['monster', 'Monster Energy'], ['spezi', 'Paulaner Spezi'], ['advent2026', 'Advent 2026'], ['crafti08', 'Crafti 08'], ['storm', Tx('Gewitter')], ['honey', Tx('Honig')], ['alpen', Tx('Alpenglühen')], ['koi', 'Koi'], ['synthwave', 'Synthwave'], ['scales', Tx('Drachenschuppen')], ['eclipse', Tx('Sonnenfinsternis')], ['holo', Tx('Hologramm')],
    ['celestial', Tx('Himmelsthron')], ['abyss', Tx('Abgrund')], ['solar', Tx('Sonnenschmiede')], ['borealis', Tx('Polarlicht')], ['nebula', Tx('Nebel')], ['starfall', Tx('Sternschnuppen')], ['thunder', Tx('Gewitterfront')], ['cascade', Tx('Wasserfall')], ['circuit', Tx('Platine')], ['glitch', 'Glitch'], ['blossom', Tx('Blütenregen')], ['lavalamp', Tx('Lavalampe')], ['tempest', Tx('Sturmgott')], ['shogun', Tx('Shogun')], ['hyperspace', Tx('Hyperraum')], ['inferno', Tx('Inferno')], ['koipond', Tx('Koiteich')], ['prism', Tx('Prisma')], ['frostking', Tx('Frostkönig')], ['cosmos', Tx('Kosmos')], ['dragonfire', Tx('Drachenfeuer')], ['deepsea', Tx('Tiefsee')], ['chrono', Tx('Chronos')], ['grove', Tx('Hain')], ['sugarland', Tx('Zuckerreich')], ['pharaoh', Tx('Pharao')], ['shadowclan', Tx('Schattenklan')], ['rainbowsky', Tx('Regenbogenhimmel')], ['bloodmoon', Tx('Blutmond')], ['reactor', Tx('Reaktor')], ['soulking', Tx('Seelenkönig')], ['moonlight', Tx('Mondlicht')], ['bladestorm', Tx('Klingensturm')], ['eventhorizon', Tx('Ereignishorizont')], ['greatwave', Tx('Große Welle')], ['arcade', Tx('Spielhalle')]],
  badges: ['pro', 'legend', 'builder', 'pvp', 'dev', 'vip', 'mvp', 'king', 'ninja', 'sniper', 'speed', 'ghost', 'elite', 'fire', 'ice', 'champ'],
  badgeNames: { pro: 'Pro', legend: Tx('Legende'), builder: 'Builder', pvp: 'PvP', dev: 'Dev', vip: 'VIP', mvp: 'MVP', king: 'King', ninja: 'Ninja', sniper: 'Sniper', speed: 'Speed', ghost: 'Ghost', elite: 'Elite', fire: 'Fire', ice: 'Ice', champ: 'Champ' },
  colors: [['', Tx('Standard'), '#ECECF4'], ['violet', Tx('Violett'), '#A78BFA'], ['cyan', 'Cyan', '#22D3EE'], ['gold', 'Gold', '#FACC15'], ['red', Tx('Rot'), '#F87171'], ['green', Tx('Grün'), '#4ADE80'], ['pink', 'Pink', '#F472B6'], ['white', Tx('Weiß'), '#FFFFFF'], ['orange', 'Orange', '#FB923C'], ['mint', Tx('Minze'), '#5EEAD4']],
  gradients: { rainbow: [Tx('Regenbogen'), ['#ef4444', '#facc15', '#22c55e', '#06b6d4', '#a855f7']], auroragrad: [Tx('Aurora-Verlauf'), ['#8b5cf6', '#22d3ee']], sunfire: [Tx('Feuerglut'), ['#facc15', '#ef4444']], oceanwave: [Tx('Meereswelle'), ['#0ea5e9', '#99f6e4']], goldshine: [Tx('Goldglanz'), ['#b45309', '#fef08a']], candyflow: [Tx('Bonbon-Verlauf'), ['#f472b6', '#7dd3fc']], nightfall: [Tx('Abenddämmerung'), ['#6366f1', '#f0abfc']], lavaflow: [Tx('Lavastrom'), ['#dc2626', '#fdba74']] },
  wings: [['', Tx('Keine')], ['angel', Tx('Engel'), ['#ffffff', '#bfdfff']], ['dragon', Tx('Drache'), ['#a0141e', '#30102a']], ['butterfly', Tx('Schmetterling'), ['#ff78c8', '#50c8ff']], ['phoenix', Tx('Phönix'), ['#ff3a00', '#ffd23a']], ['aurora', 'Aurora', ['#8b5cf6', '#22d3ee']], ['ender', 'Ender', ['#b43cff', '#ff6eff']], ['bat', Tx('Fledermaus'), ['#3c2850', '#8c64b4']]],
  halos: [['', Tx('Keiner')], ['gold', 'Gold', ['#ffd23c']], ['ice', Tx('Eis'), ['#aae6ff']], ['fire', Tx('Feuer'), ['#ff4a00', '#ffc83c']], ['pink', 'Pink', ['#ff78c8']], ['aurora', 'Aurora', ['#8b5cf6', '#22d3ee']], ['toxic', Tx('Toxisch'), ['#84ff2e', '#3a9d0a']], ['void', Tx('Leere'), ['#c084fc', '#3b0a78', '#3b0a78']], ['rainbow', Tx('Regenbogen'), ['#ff5a5a', '#ffd23c', '#5aff8c', '#5ac8ff', '#b45aff']]],
  trails: [['', Tx('Keine')], ['flame', Tx('Flammen'), '🔥'], ['hearts', Tx('Herzen'), '💖'], ['notes', Tx('Noten'), '🎵'], ['snow', Tx('Schnee'), '❄️'], ['stardust', Tx('Sternenstaub'), '✨'], ['enchant', Tx('Zauber'), '🔮'], ['soul', Tx('Seelenfeuer'), '💠'], ['magic', Tx('Magie'), '🪄'], ['cherry', Tx('Kirschblüten'), '🌸'], ['spark', Tx('Funken'), '⚡'], ['bubbles', Tx('Blasen'), '🫧'], ['glow', Tx('Glühen'), '🌟']],
  cur: { cape: '', title: '', color: '', wings: '', halo: '', trail: '', wing3: '', hat: '', pet: '', aura: '', back: '', face: '', flap: 100 }, imgs: {},
};
function drawWingIcon(cv, id) {
  const g = cv.getContext('2d'); g.clearRect(0, 0, cv.width, cv.height);
  const e = COSM.wings.find((w) => w[0] === id); if (!e || !e[2]) { g.strokeStyle = 'rgba(255,255,255,.25)'; g.lineWidth = 2; g.beginPath(); g.moveTo(14, 14); g.lineTo(cv.width - 14, cv.height - 14); g.moveTo(cv.width - 14, 14); g.lineTo(14, cv.height - 14); g.stroke(); return; }
  const [c0, c1] = e[2];
  const W = cv.width; const H = cv.height; const cx = W / 2; const sy = H * 0.62;
  const grad = (x0, y0, x1, y1) => { const gr = g.createLinearGradient(x0, y0, x1, y1); gr.addColorStop(0, c0); gr.addColorStop(1, c1); return gr; };
  g.lineCap = 'round'; g.shadowColor = c1; g.shadowBlur = 6;
  const dot = (x, y, r, col) => { g.fillStyle = col; g.beginPath(); g.arc(x, y, r, 0, Math.PI * 2); g.fill(); };
  for (const s of [-1, 1]) {
    if (['angel', 'phoenix', 'aurora', 'ender'].includes(id)) {
      const deg = [24, 37, 50, 63, 76, 89, 102]; const len = [1.2, 1.32, 1.28, 1.14, 0.98, 0.8, 0.6];
      deg.forEach((d, k) => { const a = (d * Math.PI) / 180; const L = len[k] * W * 0.36; g.strokeStyle = grad(cx + s * 6, sy, cx + s * (6 + L * Math.cos(a)), sy - L * Math.sin(a)); g.lineWidth = 3; g.beginPath(); g.moveTo(cx + s * 6, sy); g.quadraticCurveTo(cx + s * (6 + L * 0.6 * Math.cos(a)), sy - L * 0.7 * Math.sin(a) + 4, cx + s * (6 + L * Math.cos(a)), sy - L * Math.sin(a)); g.stroke(); });
    } else if (id === 'dragon' || id === 'bat') {
      const tips = [[0.95, -0.75], [1.25, -0.25], [1.0, 0.35]].map(([a, b]) => [cx + s * (a * W * 0.36), sy + b * H * 0.5]);
      g.strokeStyle = grad(cx, sy, cx + s * W * 0.4, sy); g.lineWidth = 3;
      tips.forEach(([x, y]) => { g.beginPath(); g.moveTo(cx + s * 6, sy); g.lineTo(x, y); g.stroke(); });
      g.fillStyle = c0 + '55';
      g.beginPath(); g.moveTo(cx + s * 6, sy); tips.forEach(([x, y], i) => { if (i) { const [px, py] = tips[i - 1]; g.quadraticCurveTo(cx + s * (Math.abs((x + px) / 2 - cx) * 0.62), (y + py) / 2 - 2, x, y); } else g.lineTo(x, y); }); g.closePath(); g.fill();
    } else {
      [[0.55, -0.35, 0.34, 0.3, c0], [0.4, 0.3, 0.24, 0.22, c1]].forEach(([a, b, rx, ry, col]) => { g.strokeStyle = col; g.lineWidth = 3; g.beginPath(); g.ellipse(cx + s * a * W * 0.5, sy + b * H * 0.5, rx * W * 0.5, ry * H * 0.5, 0, 0, Math.PI * 2); g.stroke(); dot(cx + s * a * W * 0.5, sy + b * H * 0.5, 2.2, '#fff'); });
    }
  }
  g.shadowBlur = 0; dot(cx, sy, 4, '#e8dcc8');
}
function drawHaloIcon(cv, id) {
  const g = cv.getContext('2d'); g.clearRect(0, 0, cv.width, cv.height);
  const e = COSM.halos.find((h) => h[0] === id); if (!e || !e[2]) { g.strokeStyle = 'rgba(255,255,255,.25)'; g.lineWidth = 2; g.beginPath(); g.moveTo(12, 12); g.lineTo(cv.width - 12, cv.height - 12); g.moveTo(cv.width - 12, 12); g.lineTo(12, cv.height - 12); g.stroke(); return; }
  const cols = e[2]; const cx = cv.width / 2; const cy = cv.height / 2 + 6;
  g.shadowColor = cols[0]; g.shadowBlur = 8;
  for (let i = 0; i < 14; i++) { const a = (i / 14) * Math.PI * 2; g.fillStyle = cols[i % cols.length]; g.beginPath(); g.arc(cx + Math.cos(a) * 22, cy + Math.sin(a) * 8, 2.6, 0, Math.PI * 2); g.fill(); }
  g.shadowBlur = 0; g.fillStyle = '#d4b48c'; g.fillRect(cx - 7, cy + 4, 14, 12);
}
const gradCss = (id) => `background:linear-gradient(90deg,${COSM.gradients[id][1].join(',')},${COSM.gradients[id][1][0]});background-size:200% 100%;-webkit-background-clip:text;background-clip:text;color:transparent;animation:cosflow 3s linear infinite`;
function cosImg2(src) {
  const k = 'c:' + src;
  if (COSM.imgs[k]) return COSM.imgs[k];
  COSM.imgs[k] = new Promise((res) => { const i = new Image(); i.crossOrigin = 'anonymous'; i.onload = () => res(i); i.onerror = () => res(null); i.src = src; });
  return COSM.imgs[k];
}
function cosImg(src) {
  if (COSM.imgs[src]) return COSM.imgs[src];
  COSM.imgs[src] = new Promise((res) => { const i = new Image(); i.onload = () => res(i); i.onerror = () => res(null); i.src = src; });
  return COSM.imgs[src];
}
async function drawCape(cv, id) {
  const g = cv.getContext('2d'); g.clearRect(0, 0, cv.width, cv.height); g.imageSmoothingEnabled = false;
  if (!id) { g.fillStyle = 'rgba(255,255,255,.06)'; g.fillRect(0, 0, cv.width, cv.height); g.strokeStyle = 'rgba(255,255,255,.25)'; g.lineWidth = 2; g.beginPath(); g.moveTo(10, 10); g.lineTo(cv.width - 10, cv.height - 10); g.moveTo(cv.width - 10, 10); g.lineTo(10, cv.height - 10); g.stroke(); return; }
  const img = await cosImg(`assets/cosmetics/cape/${id}.png`);
  if (!img) return;
  const k = img.naturalWidth / 64;
  g.drawImage(img, k, k, 10 * k, 16 * k, 0, 0, cv.width, cv.height);
}
async function drawBadge(cv, id, scale) {
  const img = await cosImg('assets/cosmetics/badges.png');
  const idx = COSM.badges.indexOf(id);
  if (!img || idx < 0) return;
  const t = document.createElement('canvas'); t.width = img.naturalWidth; t.height = 8;
  const c = t.getContext('2d'); c.drawImage(img, 0, idx * 8, img.naturalWidth, 8, 0, 0, img.naturalWidth, 8);
  const d = c.getImageData(0, 0, t.width, 8).data;
  let w = 0;
  for (let x = 0; x < t.width; x++) for (let y = 0; y < 8; y++) if (d[(y * t.width + x) * 4 + 3] > 0) w = x + 1;
  cv.width = w * scale; cv.height = 8 * scale;
  const g = cv.getContext('2d'); g.imageSmoothingEnabled = false; g.clearRect(0, 0, cv.width, cv.height);
  g.drawImage(t, 0, 0, w, 8, 0, 0, w * scale, 8 * scale);
}
async function drawCosPreview(cv, skinUrl, slim, capeId) {
  const img = await cosImg(skinUrl);
  const g = cv.getContext('2d'); g.clearRect(0, 0, cv.width, cv.height); g.imageSmoothingEnabled = false;
  if (!img) return;
  const sc = 8; const aw = slim ? 3 : 4;
  const part = (sx, sy, sw, sh, dx, dy, ox) => g.drawImage(img, sx, sy, sw, sh, (ox + dx) * sc, dy * sc, sw * sc, sh * sc);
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
  if (capeId) {
    const cape = await cosImg(`assets/cosmetics/cape/${capeId}.png`);
    if (cape) { const k = cape.naturalWidth / 64; g.drawImage(cape, k, k, 10 * k, 16 * k, (18 + 3) * sc, 8 * sc, 10 * sc, 16 * sc); }
  }
}

const RAR = { common: [Tx('Gewöhnlich'), '#9ca3af'], rare: [Tx('Selten'), '#38bdf8'], epic: [Tx('Episch'), '#a855f7'], legendary: [Tx('Legendär'), '#f59e0b'], mythic: [Tx('Mythisch'), '#f43f5e'], divine: [Tx('Göttlich'), '#fde047'], exclusive: [Tx('Exklusiv'), '#fde68a'] };
const COS_PERSONAL = new Set(['title:dev', 'cape:crafti08']);
const COS_CODE_ONLY = new Set(['cape:advent2026']);
const coinIcon = (n = 14) => `<svg width="${n}" height="${n}" viewBox="0 0 24 24" style="vertical-align:-2px"><circle cx="12" cy="12" r="10" fill="#f59e0b"/><circle cx="12" cy="12" r="7.2" fill="none" stroke="#fde68a" stroke-width="1.6"/><path d="M8.5 16 12 7.5 15.5 16M9.8 13.4h4.4" fill="none" stroke="#fde68a" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/></svg>`;
const fmtCoins = (n) => Number(n).toLocaleString(Tx.locale);
const cosPlusOnly = (k, v) => (k === 'title' && !!v && v !== 'dev') || (k === 'color' && v === 'custom');
function cosItem(k, v) {
  const e = COSM.eco; if (!e || !v) return null;
  if (k === 'color' && v === 'custom') return { r: 'epic', p: null, owned: !!e.premium?.active, plusLock: !e.premium?.active, free: true };
  const c = e.catalog[`${k}:${v}`]; if (!c) return null;
  const plusLock = cosPlusOnly(k, v) && !e.premium?.active;
  return { r: c.r, p: c.p, owned: !plusLock && e.owned.includes(`${k}:${v}`), plusLock };
}
function cosDecorate() {
  document.querySelectorAll('[data-act="cos-pick"]').forEach((el) => {
    el.querySelectorAll('.cos-tag').forEach((t) => t.remove());
    el.style.setProperty('--rc', '');
    el.classList.remove('locked', 'r-common', 'r-rare', 'r-epic', 'r-legendary', 'r-mythic', 'r-divine', 'r-exclusive');
    const code = COS_CODE_ONLY.has(`${el.dataset.k}:${el.dataset.v}`);
    const it = cosItem(el.dataset.k, el.dataset.v) || (code ? { r: 'exclusive', p: null, owned: false } : null); if (!it) return;
    el.classList.add('r-' + it.r);
    if (RAR[it.r]) el.style.setProperty('--rc', RAR[it.r][1]);
    if (!it.owned) el.classList.add('locked');
    if ((it.r === 'common' || it.free) && it.owned) return;
    const t = document.createElement('em'); t.className = 'cos-tag';
    t.innerHTML = it.plusLock ? `${icon('aplus', 11)} Aurora+` : it.owned ? RAR[it.r][0] : code ? `${icon('star', 11)} Code` : `${coinIcon(11)} ${fmtCoins(it.p)}`;
    el.appendChild(t);
    if (!it.owned && RAR[it.r]) { const r = document.createElement('em'); r.className = 'cos-tag cos-rar'; r.textContent = RAR[it.r][0]; el.appendChild(r); }
  });
  const b = $('#cos-bal'); if (b && COSM.eco) b.innerHTML = `${coinIcon(18)} <b>${fmtCoins(COSM.eco.coins)}</b>`;
}
function cosPlusDialog() {
  openModal(Tx`<h1>Nur mit Aurora+</h1><p class="sub">Badges, Namens-Schriftarten, eigene Verlaufsfarben, Statustext, Plus-Stern und Kill-Effekte gehören zu Aurora+. Bereits gekaufte Badges bleiben dir erhalten und sind mit Plus wieder nutzbar.</p>
    <div class="foot"><button class="btn" id="cpl-c">Schließen</button><button class="btn pri" id="cpl-y">Code einlösen</button></div>`);
  $('#cpl-c').onclick = closeModal;
  $('#cpl-y').onclick = () => { closeModal(); cosRedeemDialog(); };
}
const NAME_FONTS = [['', Tx('Standard')], ['pixel', 'Arcade'], ['script', Tx('Schreibschrift')], ['scifi', 'Sci-Fi'], ['comic', 'Comic'], ['medieval', Tx('Mittelalter')], ['round', Tx('Rund')], ['elegant', Tx('Elegant')], ['horror', Tx('Grusel')]];
const KILL_FX = [['', Tx('Keiner'), '—'], ['firework', Tx('Feuerwerk'), '🎆'], ['lightning', Tx('Blitz'), '⚡'], ['souls', Tx('Seelen'), '👻'], ['hearts', Tx('Herzen'), '💖'], ['confetti', Tx('Konfetti'), '🎉'], ['frost', 'Frost', '❄️']];
function cosPlusSection() {
  const on = isPlus(); const c = COSM.cur;
  const chip = (k, id, label, style = '') => `<button class="cos-chip ${(c[k] || '') === id ? 'on' : ''}" data-act="cos-style" data-k="${k}" data-v="${id}"${style}>${label}</button>`;
  const name = esc(account()?.name || 'Steve');
  return `<h2 style="margin-top:20px">${Tx('Namensstil')} <span class="pill acc" style="vertical-align:middle">Aurora+</span></h2>
    <p class="sub" style="margin:-4px 0 10px">${on ? Tx('Andere Aurora-Spieler sehen deinen Stil über dem Kopf, in der Tab-Liste und im Chat.') : Tx('Mit Aurora+ freigeschaltet.')}</p>
    <div class="card cos-style ${on ? '' : 'locked'}">
      <label class="sub">${Tx('Schrift')}</label><div class="cos-chips">${NAME_FONTS.map(([id, l]) => `<button class="cos-chip font ${(c.font || '') === id ? 'on' : ''}" data-act="cos-style" data-k="font" data-v="${id}"><b class="${id ? 'nf-' + id : ''}">${name}</b><small>${l}</small></button>`).join('')}</div>
      <label class="sub">${Tx('Eigene Verlaufsfarbe')}</label><div class="cos-chips"><input type="color" data-cos="c1" value="#${esc(c.c1 || 'A78BFA')}"><input type="color" data-cos="c2" value="#${esc(c.c2 || '22D3EE')}"><button class="cos-chip ${c.color === 'custom' ? 'on' : ''}" data-act="cos-pick" data-k="color" data-v="custom">${Tx('Als Namensfarbe nutzen')}</button></div>
      <label class="sub">${Tx('Statustext unter deinem Namen')}</label><input type="text" data-cos="status" maxlength="32" value="${esc(c.status || '')}" placeholder="${Tx('z. B. Baue gerade eine Burg')}">
      <label class="sub">${Tx('Kill-Effekt')}</label><div class="cos-chips">${KILL_FX.map(([id, l, em]) => chip('killfx', id, `${em} ${l}`)).join('')}</div>
      <label class="sub">${Tx('Plus-Stern vor dem Namen')}</label><div class="cos-chips">${[[true, Tx('An')], [false, Tx('Aus')]].map(([v, l]) => `<button class="cos-chip ${(c.star !== false) === v ? 'on' : ''}" data-act="cos-style" data-k="star" data-v="${v}">${l}</button>`).join('')}</div>
    </div>`;
}
async function cosStyleSet(k, v) {
  if (!isPlus()) return cosPlusDialog();
  COSM.cur = { ...COSM.cur, [k]: v };
  COSM.cur = await api('cosmetics:set', COSM.cur).catch(() => COSM.cur);
  cosRefreshPreview();
}
document.addEventListener('change', (e) => { const el = e.target.closest?.('[data-cos]'); if (el) cosStyleSet(el.dataset.cos, el.type === 'color' ? el.value.slice(1) : el.value); });
function cosCodeDialog(el) {
  openModal(Tx`<h1>${esc(el.querySelector('span')?.textContent || el.dataset.v)}</h1><p class="sub"><b style="color:${RAR.exclusive[1]}">${RAR.exclusive[0]}</b> · nicht kaufbar</p>
    <div style="display:grid;place-items:center;margin:16px 0"><canvas id="cc-cv" width="150" height="240" style="border-radius:10px;box-shadow:0 14px 34px rgba(0,0,0,.5)"></canvas></div>
    <p class="sub">Dieses Cape gibt es nur mit einem Code. Den Code bekommst du auf dem <b>Discord-Server</b>; einlösen kannst du ihn unter <b>Setup → Codes</b>. Danach gehört es dir dauerhaft, auch nach dem Event.</p>
    <div class="foot"><button class="btn" id="cc-x">Schließen</button>${dcBtn(Tx('Discord-Server beitreten'), '')}</div>`);
  drawCape($('#cc-cv'), el.dataset.v);
  $('#cc-x').onclick = closeModal;
}
function cosBuyDialog(el) {
  const it = cosItem(el.dataset.k, el.dataset.v); if (!it) return;
  const name = el.querySelector('span')?.textContent || el.title || el.dataset.v;
  const miss = it.p - COSM.eco.coins; const [rn, rc] = RAR[it.r];
  openModal(Tx`<h1>${esc(name)}</h1><p class="sub"><b style="color:${rc}">${rn}</b> · ${coinIcon(13)} ${fmtCoins(it.p)} AuroraCoins</p>
    <p class="sub" style="margin-top:10px">Dein Guthaben: ${coinIcon(13)} <b>${fmtCoins(COSM.eco.coins)}</b>${miss > 0 ? Tx`. Dir fehlen noch <b>${fmtCoins(miss)}</b>. Coins bekommst du über Quests und Events.` : ''}</p>
    <div class="foot">${FIT_SLOTS.includes(el.dataset.k) || el.dataset.k === 'emote' ? Tx`<button class="btn" id="cb-t">Anprobieren</button>` : ''}<button class="btn" id="cb-c">${miss > 0 ? Tx('Schließen') : Tx('Abbrechen')}</button>${miss > 0 ? Tx`<button class="btn pri" id="cb-q">Zu den Quests</button>` : Tx`<button class="btn pri" id="cb-y">Kaufen für ${fmtCoins(it.p)}</button>`}</div>`);
  $('#cb-c').onclick = closeModal;
  if ($('#cb-t')) $('#cb-t').onclick = () => { closeModal(); if (el.dataset.k === 'emote') cosPlayEmote(el.dataset.v); else fitTry(name, { [el.dataset.k]: el.dataset.v }, true); };
  if ($('#cb-q')) $('#cb-q').onclick = () => { closeModal(); cosTab('quests'); };
  if ($('#cb-y')) $('#cb-y').onclick = async () => { closeModal(); await guard(() => api('coins:buy', el.dataset.k, el.dataset.v)); };
}
async function cosWebCodeDialog() {
  let r;
  try { r = await api('web:code'); } catch (e) { return toast(e.message, 'err'); }
  const url = 'irgendwas.net/auroraclient/store/';
  openModal(Tx`<h1>Website-Code</h1><p class="sub">Gib diesen Code auf ${url} ein. Dort kannst du Cosmetics mit deinen AuroraCoins kaufen. Der Code gilt 10 Minuten und nur einmal.</p>
    <p id="wc-code" style="font-size:44px;font-weight:700;letter-spacing:.18em;text-align:center;margin:22px 0 4px;font-variant-numeric:tabular-nums">${esc(r.code.slice(0, 3))} ${esc(r.code.slice(3))}</p>
    <p class="sub" id="wc-left" style="text-align:center"></p>
    <div class="foot"><button class="btn" id="wc-copy">Kopieren</button><button class="btn pri" id="wc-open">Store öffnen</button></div>`);
  const left = $('#wc-left');
  const tick = () => {
    if (!left || !left.isConnected) return clearInterval(iv);
    const s = Math.max(0, Math.round((r.exp - Date.now()) / 1000));
    left.textContent = s ? Tx`Läuft ab in ${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}` : Tx('Abgelaufen. Hol dir einen neuen Code.');
  };
  const iv = setInterval(tick, 1000); tick();
  $('#wc-copy').onclick = () => { navigator.clipboard?.writeText(r.code); toast(Tx('Kopiert'), 'ok'); };
  $('#wc-open').onclick = () => { closeModal(); aurora.openExternal ? aurora.openExternal('https://' + url) : window.open('https://' + url); };
}
function cosRedeemDialog() {
  openModal(Tx`<h1>Code einlösen</h1><p class="sub">Codes für Capes, Aurora+ oder AuroraCoins. Jeder Code gilt pro Konto nur einmal.</p>
    <input type="text" id="cr-in" placeholder="XXXXX-XXXX-XXXX" maxlength="40" autocomplete="off" spellcheck="false" style="width:100%;margin-top:14px;text-transform:uppercase;font-size:15px;letter-spacing:.04em">
    <div class="foot"><button class="btn" id="cr-c">Abbrechen</button><button class="btn pri" id="cr-y">Einlösen</button></div>`);
  const inp = $('#cr-in');
  const go = async () => {
    const v = inp.value.trim();
    if (!v) { inp.focus(); return toast(Tx('Bitte einen Code eingeben.')); }
    closeModal();
    await guard(() => api('code:redeem', v));
  };
  $('#cr-c').onclick = closeModal;
  $('#cr-y').onclick = go;
  inp.onkeydown = (e) => { if (e.key === 'Enter') go(); };
  setTimeout(() => inp.focus(), 50);
}
function codeTextDialog(text) {
  openModal(`<p style="font-size:26px;font-weight:700;text-align:center;white-space:pre-wrap;overflow-wrap:anywhere;margin:22px 0">${esc(text)}</p>
    <div class="foot"><button class="btn pri" id="ct-x">OK</button></div>`);
  $('#ct-x').onclick = closeModal;
}
function cosTab(t) {
  COSM.tab = t;
  document.querySelectorAll('.cos-tabs button').forEach((b) => b.classList.toggle('on', b.dataset.tab === t));
  const lay = $('.cos-layout'), q = $('#cos-quests');
  if (lay) lay.style.display = t === 'shop' ? '' : 'none';
  if (q) { q.style.display = t === 'quests' ? '' : 'none'; cosRenderQuests(); }
}
function cosRenderQuests() {
  const box = $('#cos-quests'); if (!box) return;
  const e = COSM.eco;
  if (!e) { box.innerHTML = Tx`<div class="card" style="padding:18px"><p class="sub">Der Aurora Hub ist nicht verbunden. Melde dich an, dann erscheinen hier deine Quests.</p></div>`; return; }
  const row = (q) => {
    const pct = Math.round((q.progress / q.goal) * 100);
    const prog = q.goal >= 60 && (q.id.includes('play') || q.id.includes('smp')) ? Tx`${Math.floor(q.progress / 60)} / ${Math.floor(q.goal / 60)} Std.` : `${q.progress} / ${q.goal}`;
    return `<div class="card cos-quest ${q.claimed ? 'done' : ''}"><div class="qi"><div class="t">${esc(q.title)}</div><div class="sub">${esc(q.desc)}</div><div class="pbar on"><i style="width:${pct}%"></i></div><div class="sub" style="font-size:11px">${prog}</div></div>
      <div class="qr">${q.item ? `<div class="sub" style="font-size:11px;margin-bottom:4px">🎁 ${esc(itemName(q.item))}</div>` : ''}${q.claimed ? Tx('<span class="sub">Abgeholt ✓</span>') : q.done ? `<button class="btn pri sm" data-act="coins-claim" data-id="${q.id}">${coinIcon(12)} +${fmtCoins(q.reward)}</button>` : `<span class="qw">${coinIcon(13)} ${fmtCoins(q.reward)}</span>`}</div></div>`;
  };
  const sec = (title, per) => `<h2 style="margin-top:20px">${title}</h2><div class="cos-qgrid">${e.quests.filter((q) => q.per === per).map(row).join('')}</div>`;
  const ev = e.events.length ? `<h2 style="margin-top:20px">Events</h2><div class="cos-qgrid">${e.events.map((v) => `<div class="card cos-quest ${v.claimed ? 'done' : ''}"><div class="qi"><div class="t">${esc(v.title)}</div><div class="sub">${esc(v.desc)}</div><div class="sub" style="font-size:11px">${v.active ? Tx('Läuft bis ') : Tx('Startet am ')}${new Date(v.active ? v.end : v.start).toLocaleString(Tx.locale, { dateStyle: 'medium', timeStyle: 'short' })}</div></div>
      <div class="qr">${v.claimed ? Tx('<span class="sub">Abgeholt ✓</span>') : v.active ? `<button class="btn pri sm" data-act="coins-claim" data-id="ev:${v.id}">${coinIcon(12)} +${fmtCoins(v.coins)}</button>` : `<span class="qw">${coinIcon(13)} ${fmtCoins(v.coins)}</span>`}</div></div>`).join('')}</div>` : '';
  box.innerHTML = `<div class="card cos-qhead"><div>${coinIcon(26)} <b style="font-size:22px">${fmtCoins(e.coins)}</b> <span class="sub">AuroraCoins</span></div><div class="sub">${[e.weekend ? Tx('<b>Wochenend-Bonus:</b> Quest-Belohnungen zählen doppelt.') : '', e.premium?.active ? Tx('<b>Aurora+:</b> +50 % Coins') : '', Tx('Spielzeit zählt nur, wenn du mit Aurora Boost im Spiel bist.'), Tx('AuroraSMP-Quests zählen nur auf mc.irgendwas.net.')].filter(Boolean).join('<br>')}</div></div>${ev}${sec(Tx('Täglich'), 'd')}${sec(Tx('Wöchentlich'), 'w')}${sec(Tx('Erfolge'), 'a')}`;
}
const fmtDate = (ms) => new Date(ms).toLocaleDateString(Tx.locale, { day: '2-digit', month: 'long', year: 'numeric' });
async function vPlus() {
  COSM.eco = (await api('coins:refresh').catch(() => null)) || COSM.eco || null;
  const pr = COSM.eco?.premium;
  if (!pr?.active) return Tx`<div class="empty">${icon('aplus', 44)}<h1>Aurora+</h1><p>Aurora+ ist nicht aktiv. Einen Code kannst du unter „Setup“ einlösen.</p></div>`;
  const left = Math.max(0, Math.ceil((pr.until - Date.now()) / 86400000));
  const perks = [
    ['star', Tx('+50 % AuroraCoins'), Tx('Alle Quest-Belohnungen zählen anderthalbfach, am Wochenende zusammen mit dem Wochenend-Bonus.')],
    ['check', Tx('Plus-Quests'), Tx('Zusätzlicher Tagesbonus (+30) und Wochenbonus (+150) unter „Quests & Events“.')],
    ['star', Tx('Cosmetics bis „Episch“'), Tx('Alle Capes, Titel, Farben, Flügel, Hüte und Spuren der Stufen Gewöhnlich, Selten und Episch sind nutzbar.')],
    ['crown', Tx('Badges nur für Plus'), Tx('Pro, VIP, Legende und alle anderen Badges neben deinem Namen.')],
    ['aplus', Tx('Eigener Namensstil'), Tx('Acht Schriftarten, eigene Verlaufsfarben, Plus-Stern, Statustext und Kill-Effekte.')],
    ['coins', Tx('15 % Rabatt im Shop'), Tx('Auf alle Legendären und Mythischen Cosmetics.')],
    ['crown', Tx('Exklusive Instanz-Symbole'), Tx('Krone, Diamant, Flamme, Schild, Rakete und Herz.')],
    ['cloud', Tx('AuroraCloud'), Tx('Welten und Launcher-Daten in der Cloud sichern, dazu 10 GB zusätzlicher Cloud-Speicher. Freiwillig, unter „Cloud“.')],
    ['bolt', Tx('Farbthemen und eigene Farben'), Tx('Fünf Themen und freie Wahl der beiden Akzentfarben des Launchers.')],
  ];
  const c1 = lsGet('aurora-custom-a1') || '#8b5cf6'; const c2 = lsGet('aurora-custom-a2') || '#22d3ee';
  return Tx`<div class="head"><div><h1>Aurora+</h1><p class="sub keep">Aktiv bis ${fmtDate(pr.until)} · noch ${left} ${left === 1 ? Tx('Tag') : Tx('Tage')}</p></div></div>
  <div class="grid g2">${perks.map(([ic, t, d]) => `<div class="card plus-perk"><div class="pk">${icon(ic === 'coins' ? 'star' : ic, 18)}</div><div><b>${t}</b><p class="sub" style="margin:4px 0 0">${d}</p></div></div>`).join('')}</div>
  <div class="card" style="margin-top:16px"><h2>Eigene Akzentfarben</h2>
    <div class="row" style="flex-wrap:nowrap;gap:14px"><label class="sub">Farbe 1 <input type="color" id="cc1" value="${esc(c1)}"></label><label class="sub">Farbe 2 <input type="color" id="cc2" value="${esc(c2)}"></label><button class="btn sm" data-act="custom-theme">Übernehmen</button><button class="btn sm ghost" data-act="custom-theme-reset">Zurücksetzen</button></div></div>
  <div class="card" style="margin-top:16px"><h2>Weiteren Code einlösen</h2>${redeemRow()}</div>`;
}
const redeemRow = () => Tx`<div class="row" style="flex-wrap:nowrap"><input type="text" id="code-in" placeholder="Code (Cape, Aurora+ oder AuroraCoins)" style="flex:1;text-transform:uppercase" maxlength="40"><button class="btn pri" data-act="code-redeem">Einlösen</button></div><p class="sub" style="font-size:12px;margin-top:8px">Jeden Code kannst du pro Konto nur einmal einlösen. Capes findest du danach unter Cosmetics. Du musst beim Hub angemeldet sein.</p>`;
async function vCosmetics() {
  COSM.cur = await api('cosmetics:get').catch(() => COSM.cur);
  COSM.eco = (await api('coins:refresh').catch(() => null)) || COSM.eco || null;
  COSM.tab = 'shop'; COSM.try = null;
  FIT.list = await api('outfits:get').catch(() => []);
  const a = account();
  const capes = COSM.capes.filter(([c]) => !COS_PERSONAL.has('cape:' + c) || cosItem('cape', c)?.owned).map(([id, label]) => `<div class="card lift cos-card ${COSM.cur.cape === id ? 'on' : ''}" data-act="cos-pick" data-k="cape" data-v="${id}"><canvas class="cos-cape" data-cape="${id}" width="60" height="96"></canvas><span>${esc(label)}</span></div>`).join('');
  const badges = [['', Tx('Keins')], ...COSM.badges.filter((b) => !COS_PERSONAL.has('title:' + b) || cosItem('title', b)?.owned).map((b) => [b, COSM.badgeNames[b]])].map(([id, label]) => `<div class="card lift cos-card wide ${COSM.cur.title === id ? 'on' : ''}" data-act="cos-pick" data-k="title" data-v="${id}">${id ? `<canvas class="cos-badge" data-badge="${id}"></canvas>` : '<i class="sub">—</i>'}<span>${esc(label)}</span></div>`).join('');
  const card = (k, id, label, inner) => `<div class="card lift cos-card wide ${COSM.cur[k] === id ? 'on' : ''}" data-act="cos-pick" data-k="${k}" data-v="${id}">${inner}<span>${esc(label)}</span></div>`;
  const wingsHtml = COSM.wings.map(([id, label]) => card('wings', id, label, `<canvas class="cos-wing" data-wing="${id}" width="96" height="64"></canvas>`)).join('');
  const m3 = (k) => ['', ...Object.keys(COS3D.models[m3Slot(k) + 's'] || {})].map((id) => card(k, id, id ? m3Name(k, id) : Tx('Keine'), id ? `<canvas class="cos-m3" data-m3="${m3Slot(k)}:${id}" width="288" height="216"></canvas>` : '<i class="sub">—</i>')).join('');
  const wing3Html = m3('wing3'), hatHtml = m3('hat');
  const halosHtml = COSM.halos.map(([id, label]) => card('halo', id, label, `<canvas class="cos-halo" data-halo="${id}" width="96" height="64"></canvas>`)).join('');
  const trailsHtml = COSM.trails.map(([id, label]) => card('trail', id, label, id ? `<div class="cos-em">${icon('bolt', 24)}</div>` : '<i class="sub">—</i>')).join('');
  const colors = [...COSM.colors, ...Object.entries(COSM.gradients).map(([id, [label]]) => [id, label, null])].map(([id, label, hex]) => `<div class="cos-sw ${COSM.cur.color === id ? 'on' : ''}" data-act="cos-pick" data-k="color" data-v="${id}" title="${esc(label)}"><i style="background:${hex || `linear-gradient(135deg,${COSM.gradients[id][1].join(',')})`}"></i><span>${esc(label)}</span></div>`).join('');
  const emIcon = (k) => `<div class="cos-em">${icon(k, 26)}</div>`;
  const sec = (id, title, sub, body, cls = 'cos-grid') => `<section class="st-sec" data-cat="${id}"${(COSM.cat || 'cape') === id ? '' : ' hidden'}><div class="st-sh"><h2>${title}</h2>${sub ? `<p class="sub">${sub}</p>` : ''}</div><div class="${cls}">${body}</div></section>`;
  const cats = [['outfit', 'Outfits'], ['cape', Tx('Umhänge')], ['wing3', Tx('Flügel')], ['hat', Tx('Hüte')], ...COS_NEW.map(([k, t]) => [k, t]), ['emote', 'Emotes'], ['title', 'Badges'], ['fx', Tx('Effekte')], ['name', Tx('Name')]];
  return Tx`<div class="head st-head"><div><h1>Store</h1><p class="sub">Cosmetics, Emotes und Namensstile. Bezahlt wird mit AuroraCoins aus Quests und Events, die Auswahl gilt sofort auch im laufenden Spiel.</p></div>
      <div class="row st-acts"><button class="btn ghost sm" data-act="cos-redeem">${icon('aplus', 15)} ${Tx('Code einlösen')}</button><button class="btn ghost sm" data-act="cos-webcode">${icon('globe', 15)} ${Tx('Website-Code')}</button><div class="cos-bal" id="cos-bal">${COSM.eco ? `${coinIcon(18)} <b>${fmtCoins(COSM.eco.coins)}</b>` : ''}</div></div></div>
    <div class="seg cos-tabs"><button class="on" data-tab="shop" data-act="cos-tab">Sammlung &amp; Shop</button><button data-tab="quests" data-act="cos-tab">Quests &amp; Events</button></div>
    <div id="cos-quests" style="display:none"></div>
    <div class="cos-layout st">
      <aside class="card cos-prev"><canvas id="cos-player" width="600" height="800"></canvas>
        <div class="cos-ely">${[['', Tx('Umhang')], ['stand', 'Elytra'], ['fly', Tx('Gleiten')]].map(([id, l]) => `<button class="${(COSM.ely || '') === id ? 'on' : ''}" data-act="cos-ely" data-v="${id}">${l}</button>`).join('')}</div>
        <label class="cos-flap" id="cos-flap" style="display:none"><span>Phönix: Schlagstärke</span><input type="range" min="0" max="150" step="5" value="${COSM.cur.flap ?? 100}"><b>${COSM.cur.flap ?? 100} %</b></label>
        <div class="cos-name" id="cos-name"></div><div class="cos-try" id="cos-try" hidden></div><div class="sub st-hint">Ziehen zum Drehen · Doppelklick = zurücksetzen</div></aside>
      <div class="cos-pick st-main" id="st-main">
        <div class="st-bar">
          <div class="st-cats" id="st-cats">${cats.map(([id, l]) => `<button class="${(COSM.cat || 'cape') === id ? 'on' : ''}" data-act="st-cat" data-id="${id}">${esc(l)}</button>`).join('')}</div>
          <div class="st-tools"><div class="search st-q">${icon('search', 15)}<input type="search" id="st-q" placeholder="${Tx('Suchen …')}"></div><div class="seg st-own" id="st-own">${[['', Tx('Alle')], ['mine', Tx('Im Besitz')], ['shop', Tx('Kaufbar')]].map(([id, l]) => `<button class="${(COSM.own || '') === id ? 'on' : ''}" data-act="st-own" data-id="${id}">${l}</button>`).join('')}</div></div>
        </div>
        ${fitSection()}
        ${sec('cape', Tx('Umhänge'), '', capes)}
        ${sec('wing3', Tx('3D-Flügel'), Tx('Werden mit Elytra zur Elytra.'), wing3Html)}
        ${sec('hat', Tx('Hüte'), '', hatHtml)}
        ${COS_NEW.map(([k, title, sub]) => sec(k, title, sub, m3(k))).join('')}
        ${sec('emote', 'Emotes', Tx('Im Spiel mit der Taste H (Emote-Rad). Andere Aurora-Spieler sehen sie. Klick = Vorschau.'), Object.entries(EMOTES).map(([id, [label]]) => `<div class="card lift cos-card wide" data-act="cos-pick" data-k="emote" data-v="${id}">${emIcon('play')}<span>${esc(label)}</span></div>`).join(''))}
        ${sec('title', 'Badges', Tx('Nur mit Aurora+ sichtbar. Gekaufte Badges bleiben dir erhalten.'), badges)}
        <section class="st-sec" data-cat="fx"${(COSM.cat || 'cape') === 'fx' ? '' : ' hidden'}>
          <div class="st-sh"><h2>${Tx('Partikel-Flügel')}</h2></div><div class="cos-grid">${wingsHtml}</div>
          <div class="st-sh"><h2>${Tx('Heiligenschein')}</h2></div><div class="cos-grid">${halosHtml}</div>
          <div class="st-sh"><h2>${Tx('Spur')}</h2></div><div class="cos-grid">${trailsHtml}</div>
        </section>
        <section class="st-sec" data-cat="name"${(COSM.cat || 'cape') === 'name' ? '' : ' hidden'}>
          <div class="st-sh"><h2>${Tx('Namensfarbe')}</h2></div><div class="cos-colors">${colors}</div>
          ${cosPlusSection()}
        </section>
        <div class="empty st-none" id="st-none" hidden>${icon('search', 32)}<p>${Tx('Nichts gefunden.')}</p></div>
        ${a ? '' : Tx('<p class="sub" style="margin-top:14px">Tipp: Melde dich an, damit deine Cosmetics mit deinem Namen angezeigt werden.</p>')}
      </div></div>`;
}
function stFilter() {
  const main = $('#st-main');
  if (!main) return;
  const q = ($('#st-q')?.value || '').trim().toLowerCase();
  const own = COSM.own || '';
  const all = !!q;
  let shown = 0;
  for (const sec of main.querySelectorAll('.st-sec')) {
    sec.hidden = !all && sec.dataset.cat !== (COSM.cat || 'cape');
    if (sec.hidden) continue;
    let n = 0;
    for (const c of sec.querySelectorAll('.cos-card, .cos-sw')) {
      const name = (c.querySelector('span')?.textContent || c.title || '').toLowerCase();
      const ok = (!q || name.includes(q)) && (!own || (own === 'mine' ? !c.classList.contains('locked') : c.classList.contains('locked')));
      c.hidden = !ok;
      if (ok) n++;
    }
    if (all && !n) sec.hidden = true;
    shown += n;
  }
  if (!all && (COSM.cat || 'cape') === 'outfit') { shown = 1; fitDrawAll(); }
  $('#st-none').hidden = shown > 0;
}
async function cosSkin() {
  const lib = await api('skins:list').then((r) => r.skins.find((x) => x.id === r.active) || null).catch(() => null);
  let url = null; try { url = localStorage.getItem('aurora-skin-file'); } catch {  }
  const src = url || lib?.dataUrl || `https://minotar.net/skin/${encodeURIComponent(account()?.name || 'Steve')}`;
  return { img: await cosImg2(src) || await cosImg2('assets/steve.png'), slim: lib?.model === 'slim' };
}
async function cosRefreshPreview() {
  const cur = COSM.try?.look || COSM.cur;
  const name = account()?.name || 'Steve';
  const nm = $('#cos-name');
  if (nm) {
    const plus = isPlus();
    const own = plus && cur.color === 'custom';
    const grad = own ? `background:linear-gradient(90deg,#${cur.c1},#${cur.c2});-webkit-background-clip:text;background-clip:text;color:transparent` : COSM.gradients[cur.color] ? gradCss(cur.color) : '';
    const col = COSM.colors.find((c) => c[0] === cur.color)?.[2] || '#ECECF4';
    const title = plus || cur.title === 'dev' ? cur.title : '';
    nm.innerHTML = `${title ? '<canvas id="cos-nb" style="vertical-align:middle;margin-right:8px"></canvas>' : ''}${plus && cur.star !== false ? '<span style="color:#facc15;margin-right:6px">✦</span>' : ''}<b class="${plus && cur.font ? 'nf-' + cur.font : ''}" style="${grad || `color:${col}`}">${esc(name)}</b>${plus && cur.status ? `<div class="sub" style="color:#c4b5fd;font-size:12px;margin-top:4px;flex-basis:100%">${esc(cur.status)}</div>` : ''}`;
    if (title) drawBadge($('#cos-nb'), title, 3);
    document.querySelectorAll('.cos-chip[data-k="font"]').forEach((n) => n.classList.toggle('on', n.dataset.v === (cur.font || '')));
    document.querySelectorAll('.cos-chip[data-k="killfx"]').forEach((n) => n.classList.toggle('on', n.dataset.v === (cur.killfx || '')));
    document.querySelectorAll('.cos-chip[data-k="star"]').forEach((n) => n.classList.toggle('on', n.dataset.v === String(cur.star !== false)));
    document.querySelectorAll('.cos-chip[data-k="color"]').forEach((n) => n.classList.toggle('on', cur.color === 'custom'));
  }
  const cv = $('#cos-player');
  if (!cv) return;
  const fl = $('#cos-flap'); if (fl) fl.style.display = cur.wing3 === 'phoenix' || cur.wings === 'phoenix' ? '' : 'none';
  if (!COSM.pv || COSM.pvCv !== cv) { COSM.pv = Model3D.player(cv, { shrink: 0.7 }); COSM.pvCv = cv; }
  const { img: skin, slim } = await cosSkin();
  const anim = (await capeAnims())[cur.cape] || null;
  const cape = cur.cape ? await cosImg2(`assets/cosmetics/cape/${cur.cape}${anim ? '_anim' : ''}.png`) : null;
  const mods = { wing: m3Model('wing3', cur.wing3), hat: m3Model('hat', cur.hat), pet: m3Model('pet', cur.pet), aura: m3Model('aura', cur.aura), back: m3Model('back', cur.back), face: m3Model('face', cur.face) };
  try { COSM.pv.set({ flap: cur.flap ?? 100, wingId: cur.wing3, skin, slim, cape, capeAnim: anim, capeId: cur.cape, elytra: COSM.ely || false, ...mods }); }
  catch (e) {  COSM.pv.set({ skin: null, cape: null, ...mods }); }
}
let capeAnimP = null;
const capeAnims = () => (capeAnimP ||= fetch('assets/cosmetics/cape_anim.json').then((r) => r.json()).catch(() => ({})));
const m3Slot = (k) => (k === 'wing3' ? 'wing' : k);
const m3Model = (k, id) => (id ? COS3D.models[m3Slot(k) + 's']?.[id] || null : null);
const m3Name = (k, id) => Tx(COS3D.names[`${m3Slot(k)}:${id}`] || COS3D.names[id] || id);
const EMOTES = { wave: [Tx('Winken'), '👋'], clap: [Tx('Klatschen'), '👏'], bow: [Tx('Verbeugen'), '🙇'], point: [Tx('Zeigen'), '👉'], shrug: [Tx('Achselzucken'), '🤷'], salute: [Tx('Salutieren'), '🫡'], cheer: [Tx('Jubeln'), '🙌'], facepalm: ['Facepalm', '🤦'], thinking: [Tx('Nachdenken'), '🤔'], heart: [Tx('Herz'), '🫶'], dab: ['Dab', '💥'], zombie: ['Zombie', '🧟'], robot: [Tx('Roboter'), '🤖'], floss: ['Floss', '🕺'], dance: [Tx('Tanzen'), '💃'], airguitar: [Tx('Luftgitarre'), '🎸'], victory: [Tx('Siegerfaust'), '✊'], kneel: [Tx('Knien'), '🧎'] , backflip: [Tx('Rückwärtssalto'), '🤸'], levitate: [Tx('Schweben'), '🧘'], headspin: [Tx('Headspin'), '🌀'], griddy: [Tx('Griddy'), '🏈'], pushups: [Tx('Liegestütze'), '💪'], sit: [Tx('Hinsetzen'), '🪑'], laugh: [Tx('Auslachen'), '😂'], sixseven: [Tx('Six Seven'), '🤷'], sleep: [Tx('Schlafen'), '😴']};
let emoteDataP = null;
const emoteData = () => (emoteDataP ||= fetch('assets/cosmetics/emotes.json').then((r) => r.json()).catch(() => ({})));
async function cosPlayEmote(id) {
  const d = (await emoteData())[id]; if (!d || !COSM.pv) return;
  COSM.pv.set({ emote: d });
  document.querySelectorAll('[data-act="cos-pick"][data-k="emote"]').forEach((n) => n.classList.toggle('on', n.dataset.v === id));
  COSM.pv.st.onEmoteEnd = () => document.querySelectorAll('[data-act="cos-pick"][data-k="emote"]').forEach((n) => n.classList.remove('on'));
}
const COS_NEW = [
  ['pet', Tx('Begleiter'), Tx('Schweben neben deiner Schulter und folgen dir überallhin.')],
  ['aura', Tx('Auren'), Tx('Leuchtende Effekte rund um deinen ganzen Körper.')],
  ['back', Tx('Rückenteile'), Tx('Waffen, Rucksäcke und mehr auf dem Rücken. Mit Umhang rücken sie ein Stück nach hinten.')],
  ['face', Tx('Gesicht & Masken'), Tx('Brillen, Masken und Bärte. Mit Helm werden sie ausgeblendet.')],
];
function drawModel(cv, slot, id, skin) {
  const f = cv.width / 96;
  const m = COS3D.models[slot + 's']?.[id];
  const sk = { skin: skin?.img, slim: skin?.slim };
  const o = {
    wing: { yaw: 158, pitch: 9, scale: 1.14 * f, cx: 48 * f, cy: 36 * f, flap: 8 },
    hat: { yaw: 28, pitch: 13, scale: 2.7 * f, cx: 48 * f, cy: 60 * f },
    face: { yaw: 24, pitch: 6, scale: 3.1 * f, cx: 48 * f, cy: 56 * f },
    pet: { yaw: 30, pitch: 8, scale: 5.2 * f, focus: [12.5, -6.5, 2.5], dummy: false, t: 1.2 },
    aura: { yaw: 24, pitch: 16, scale: 1.75 * f, focus: [0, 8, 0], full: true, t: 1.4 },
    back: { yaw: 150, pitch: 8, scale: 1.75 * f, focus: [0, 6, 2], full: true, t: 1.0 },
  }[slot];
  Model3D.draw(cv, m, { ...o, ...sk });
}
async function draw3dCards() {
  const skin = await cosSkin();
  const list = [...document.querySelectorAll('canvas.cos-m3')];
  const step = () => {
    for (const c of list.splice(0, 4)) { const [slot, id] = c.dataset.m3.split(':'); if (c.isConnected) drawModel(c, slot, id, skin); }
    if (list.length) requestAnimationFrame(step);
  };
  step();
}
function afterCosmetics() {
  draw3dCards();
  document.querySelectorAll('canvas.cos-cape').forEach((c) => drawCape(c, c.dataset.cape));
  document.querySelectorAll('canvas.cos-badge').forEach((c) => drawBadge(c, c.dataset.badge, 3));
  document.querySelectorAll('canvas.cos-wing').forEach((c) => drawWingIcon(c, c.dataset.wing));
  document.querySelectorAll('canvas.cos-halo').forEach((c) => drawHaloIcon(c, c.dataset.halo));
  const fl = $('#cos-flap');
  if (fl) {
    const r = fl.querySelector('input'); const save = debounce(() => guard(async () => { COSM.cur = await api('cosmetics:set', COSM.cur); }), 350);
    r.oninput = () => { COSM.cur.flap = Number(r.value); fl.querySelector('b').textContent = `${r.value} %`; COSM.pv?.set({ flap: COSM.cur.flap }); save(); };
  }
  cosDecorate();
  cosRefreshPreview();
  $('#st-q')?.addEventListener('input', debounce(stFilter, 120));
  stFilter();
}

const SK = { list: [], active: null };
async function vSkins() {
  const r = await api('skins:list').catch(() => ({ skins: [], active: null }));
  SK.list = r.skins; SK.active = r.active;
  const a = account();
  return Tx`<div class="head"><div><h1>Skins</h1><p class="sub keep">${a ? (a.type === 'msa' ? Tx('Dein Skin wird bei Mojang hochgeladen und ist für alle sichtbar.') : Tx('Melde dich mit Microsoft an.')) : Tx('Lege zuerst einen Account an.')}</p></div>
    <div class="row"><input type="file" id="skinpick" accept="image/png" hidden><button class="btn" data-act="skin-file">${icon('image', 15)} PNG hinzufügen</button><button class="btn pri" data-act="skin-user">${icon('user', 15)} Von Spielername</button></div></div>
    ${SK.list.length ? `<div class="grid gp" style="grid-template-columns:repeat(auto-fill,minmax(200px,1fr))">${SK.list.map((s) => Tx`
      <div class="card lift skcard ${SK.active === s.id ? 'sel' : ''}">
        <canvas class="skprev" data-skin="${s.id}" width="360" height="480" title="Ziehen zum Drehen"></canvas>
        <div class="t" style="margin-top:8px">${esc(s.name)}</div>
        <div class="row" style="justify-content:space-between;margin-top:6px"><span class="pill ${s.model === 'slim' ? 'acc' : ''}" data-act="skin-model" data-id="${s.id}" style="cursor:pointer" title="Modell wechseln">${s.model === 'slim' ? 'Slim (Alex)' : 'Classic (Steve)'}</span>${SK.active === s.id ? Tx('<span class="pill acc">Aktiv</span>') : ''}</div>
        <div class="row" style="margin-top:10px"><button class="btn sm pri" data-act="skin-use" data-id="${s.id}" ${a ? '' : 'disabled'}>Verwenden</button><button class="btn sm ghost" data-act="skin-del" data-id="${s.id}" title="Löschen">${icon('trash', 14)}</button></div>
      </div>`).join('')}</div>` : Tx`<div class="empty">${icon('user', 44)}<p>Noch keine Skins. Füge eine PNG-Datei (64×64) hinzu oder lade den Skin eines Spielers.</p></div>`}
    ${SK.active ? Tx`<div class="row" style="margin-top:16px"><button class="btn" data-act="skinlib-reset">Standard-Skin wiederherstellen</button></div>` : ''}`;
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
function afterSkins() {
  document.querySelectorAll('canvas.skprev').forEach((c) => {
    const s = SK.list.find((x) => x.id === c.dataset.skin); if (!s?.dataUrl) return;
    const img = new Image();
    img.onload = () => { const pv = Model3D.player(c, { lazy: true, zoom: 1.6 }); pv.st.yaw = -30; pv.set({ skin: img, slim: s.model === 'slim' }); };
    img.src = s.dataUrl;
  });
}
function readSkinFile(file) {
  return new Promise((resolve, reject) => {
    const fr = new FileReader();
    fr.onerror = () => reject(new Error(Tx('Datei nicht lesbar')));
    fr.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error(Tx('Das ist keine gültige PNG-Datei')));
      img.onload = () => {
        if (img.width !== 64 || (img.height !== 64 && img.height !== 32)) return reject(new Error(Tx`Der Skin muss 64×64 groß sein (ist ${img.width}×${img.height})`));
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
        <div class="card mrow" style="padding:10px 14px;${e.supported ? '' : 'opacity:.5'}"><div class="info"><b>${esc(e.name)}</b><span>${esc(e.mc || '?')} · ${esc(e.loader)}${e.loaderVersion ? ' ' + esc(e.loaderVersion) : ''}${e.note ? ' · ' + esc(e.note) : ''}</span></div>
        ${e.supported ? Tx`<button class="btn sm pri" data-act="import-go" data-id="${e.id}">Importieren</button>` : Tx('<span class="pill">nicht möglich</span>')}</div>`).join('')}</div>`).join('') || Tx('<p class="sub">Keine Treffer.</p>')
    : Tx`<div class="empty">${icon('download', 40)}<p>Keine Instanzen anderer Launcher gefunden. Du kannst einen Ordner oder eine .mrpack-Datei wählen.</p></div>`;
  return Tx`<h1>Instanzen importieren</h1><p class="sub">Modrinth App, Prism/MultiMC, CurseForge, Minecraft-Launcher und ATLauncher werden automatisch gefunden. Die Dateien werden kopiert, deine Originale bleiben unverändert. Aurora unterstützt Vanilla, Fabric, Quilt, Forge und NeoForge.</p>
    <div class="row" style="margin:14px 0"><div class="search" style="flex:1">${icon('search', 16)}<input type="search" id="impq" placeholder="Suchen …" value="${esc(IMP.q)}"></div><button class="btn" data-act="import-folder">${icon('folder', 15)} Ordner wählen</button><button class="btn" data-act="import-mrpack">${icon('puzzle', 15)} .mrpack</button></div>
    <div style="max-height:52vh;overflow:auto;padding-right:6px" id="implist">${body}</div>
    <div class="foot"><button class="btn" data-act="import-close" ${IMP.busy ? 'disabled' : ''}>Schließen</button></div>`;
}
function impDraw() { const dlg = $('#modal .dialog'); if (dlg && dlg.querySelector('#implist, #impmsg')) dlg.innerHTML = impHtml(); else openModal(impHtml()); const q = $('#impq'); if (q) q.addEventListener('input', debounce((e) => { IMP.q = e.target.value; impDraw(); const n = $('#impq'); if (n) { n.focus(); n.setSelectionRange(n.value.length, n.value.length); } }, 150)); $('.dialog')?.classList.add('wide'); }
async function impDone(r) {
  IMP.busy = null; closeModal(); await reload();
  toast(Tx`Importiert: ${r.copied} Ordner/Dateien kopiert${r.identified ? Tx`, ${r.identified} Inhalte bei Modrinth erkannt` : ''}`, 'ok', 7000);
  instOpen(r.id);
}

const INST = { id: null, tab: 'mod', show: 'all', q: '', items: [], updates: {}, checking: false, sel: new Set(), nWorlds: 0, nTime: 0 };
const ITABS = { mod: ['puzzle', 'Mods'], resourcepack: ['image', Tx('Resourcepacks')], shader: ['star', Tx('Shader')], worlds: ['globe', Tx('Welten')], time: ['history', Tx('Zeitmaschine')] };
const instProfile = () => S.profiles.find((x) => x.id === INST.id);
function instOpen(id, tab = 'mod') {
  Object.assign(INST, { id, tab, show: 'all', q: '', items: [], updates: {}, nWorlds: 0 });
  INST.sel.clear();
  go('instance', true);
}
const instCount = (t) => (t === 'worlds' ? INST.nWorlds : t === 'time' ? INST.nTime : INST.items.filter((m) => m.type === t).length);
const instActive = () => INST.items.filter((m) => m.type === 'mod' && m.enabled).length;

async function vInstance() {
  const p = instProfile() || cur();
  if (!p) return Tx`<div class="empty">Profil nicht gefunden.</div>`;
  if (INST.id !== p.id) { INST.id = p.id; INST.updates = {}; INST.sel.clear(); }
  try { INST.items = await api('mods:installed', p.id); } catch (e) { INST.items = []; toast(e.message, 'err'); }
  try { INST.nWorlds = (await api('worlds:names', p.id)).length; } catch { INST.nWorlds = 0; }
  try { INST.nTime = await api('time:count', p.id); } catch { INST.nTime = 0; }
  const modded = p.loader !== 'vanilla';
  return Tx`
  <div class="ip-hero" style="--pc:${p.color}">
    <button class="ip-back" data-act="nav" data-id="profiles" title="Zurück zu den Profilen">${icon('chevron', 18)}</button>
    <div class="itile ip-ico" style="--c:${p.color}">${profGlyph(p, 32)}</div>
    <div class="ip-title"><h1>${esc(p.name)}</h1>
      <div class="ip-meta"><span class="pill acc">${esc(pLabel(p))}</span><span>${gb(p.ram)} RAM</span><span>${p.lastPlayed ? Tx`Zuletzt gespielt ${ago(p.lastPlayed)}` : Tx('Noch nie gespielt')}</span>${modded ? Tx`<span id="ip-on">${instActive()} von ${instCount('mod')} Mods aktiv</span>` : ''}</div></div>
    <div class="ip-act">
      <button class="btn ghost ip-ib" data-act="edit-profile" data-id="${p.id}" title="Profil bearbeiten">${icon('edit', 17)}</button>
      <button class="btn ghost ip-ib" data-act="folder" data-id="${p.id}" title="Ordner öffnen">${icon('folder', 17)}</button>
      <button class="btn ghost ip-ib" data-act="inst-more" data-id="${p.id}" title="Weitere Aktionen">${icon('more', 17)}</button>
      <button class="btn pri ip-play" data-act="inst-play" data-id="${p.id}">${icon('play', 16)} Spielen</button>
    </div>
  </div>
  <div class="ip-stats" id="ip-stats">${instStatsHtml(p, modded)}</div>
  <div class="ip-tabs" id="ip-tabs">${instTabsHtml()}</div>
  <div id="ibody" class="ip-body" data-drop="${Tx('Dateien hier ablegen (.jar, .zip)')}"></div>`;
}
function instStatsHtml(p, modded) {
  const stat = (ic, label, value, sub = '') => `<div class="ip-stat"><div class="ip-si">${icon(ic, 18)}</div><div><b>${value}</b><span>${label}</span>${sub ? `<small>${sub}</small>` : ''}</div></div>`;
  return [
    modded ? stat('puzzle', Tx('Mods aktiv'), `${instActive()}<i>/${instCount('mod')}</i>`) : stat('puzzle', Tx('Mods'), '–', Tx('Vanilla')),
    stat('image', Tx('Resourcepacks'), instCount('resourcepack')),
    stat('star', Tx('Shader'), instCount('shader')),
    stat('globe', Tx('Welten'), INST.nWorlds),
    stat('play', Tx('Zuletzt gespielt'), p.lastPlayed ? ago(p.lastPlayed) : '–'),
    stat('layers', Tx('Arbeitsspeicher'), gb(p.ram)),
  ].join('');
}
function instTabsHtml() {
  return Object.entries(ITABS).map(([k, [ic, l]]) => `<button class="${INST.tab === k ? 'on' : ''}" data-act="inst-tab" data-id="${k}">${icon(ic, 15)}${l}<span>${instCount(k)}</span></button>`).join('');
}
function instRefreshHead() {
  const t = $('#ip-tabs'); if (t) t.innerHTML = instTabsHtml();
  const st = $('#ip-stats'); const pr = instProfile(); if (st && pr) st.innerHTML = instStatsHtml(pr, pr.loader !== 'vanilla');
  const on = $('#ip-on'); if (on) on.textContent = Tx`${instActive()} von ${instCount('mod')} Mods aktiv`;
}
async function afterInstance() {
  const body = $('#ibody');
  if (body) instDropZone(body);
  await renderInstBody(false);
}

function instDropZone(body) {
  let depth = 0;
  const has = (e) => [...(e.dataTransfer?.types || [])].includes('Files');
  body.addEventListener('dragenter', (e) => { if (!has(e) || !TYPES[INST.tab]) return; e.preventDefault(); depth++; body.classList.add('drop'); });
  body.addEventListener('dragover', (e) => { if (has(e) && TYPES[INST.tab]) e.preventDefault(); });
  body.addEventListener('dragleave', () => { if (--depth <= 0) { depth = 0; body.classList.remove('drop'); } });
  body.addEventListener('drop', async (e) => {
    if (!has(e) || !TYPES[INST.tab]) return;
    e.preventDefault(); depth = 0; body.classList.remove('drop');
    const paths = [...e.dataTransfer.files].map((f) => aurora.pathFor(f)).filter(Boolean);
    if (paths.length) await instImport(paths);
  });
}
async function instImport(paths) {
  const r = await importModFiles(INST.id, paths);
  if (!r || !r.imported.length) return;
  if (!r.imported.some((i) => i.type === INST.tab)) INST.tab = r.imported[0].type;
  await renderInstBody(true);
}

async function renderInstBody(reload) {
  const body = $('#ibody');
  if (!body) return;
  const p = instProfile();
  if (!p) return;
  if (INST.tab === 'worlds') return renderInstWorlds(body, p);
  if (INST.tab === 'time') return window.TimeMachine.render(body, p);
  if (reload) {
    try { INST.items = await api('mods:installed', p.id); } catch (e) { INST.items = []; toast(e.message, 'err'); }
  }
  instRefreshHead();
  const t = INST.tab;
  const isMod = t === 'mod';
  const all = INST.items.filter((m) => m.type === t);
  for (const f of [...INST.sel]) if (!all.some((m) => m.file === f)) INST.sel.delete(f);
  const upd = (m) => INST.updates[m.file];
  const nUpd = all.filter(upd).length;
  if (INST.show === 'upd' && !nUpd) INST.show = 'all';
  const q = INST.q.trim().toLowerCase();
  const shown = all.filter((m) => (INST.show === 'all' || (INST.show === 'on' ? m.enabled : INST.show === 'off' ? !m.enabled : !!upd(m)))
    && (!q || m.title.toLowerCase().includes(q) || m.file.toLowerCase().includes(q)));
  const shows = [['all', Tx('Alle')], ...(isMod ? [['on', Tx('Aktiv')], ['off', Tx('Deaktiviert')]] : []), ...(nUpd ? [['upd', Tx`Updates (${nUpd})`]] : [])];
  const noun = ITABS[t][1];
  const tools = Tx`<div class="ip-tools">
      <div class="search ip-search">${icon('search', 16)}<input type="search" id="iq" placeholder="${noun} durchsuchen …" value="${esc(INST.q)}"></div>
      ${shows.length > 1 ? `<div class="seg ip-seg">${shows.map(([k, l]) => `<button class="${INST.show === k ? 'on' : ''}" data-act="inst-show" data-id="${k}">${l}</button>`).join('')}</div>` : ''}
      <div class="ip-tools-r">
        <button class="btn" data-act="inst-check" title="Bei Modrinth nach neuen Versionen suchen">${INST.checking ? spinner() : icon('refresh', 15)} Updates prüfen</button>
        ${nUpd ? Tx`<button class="btn pri" data-act="inst-update-all">${icon('download', 15)} Alle aktualisieren</button>` : ''}
        <button class="btn" data-act="inst-import" title="Eigene .jar- oder .zip-Dateien hinzufügen (oder einfach hierher ziehen)">${icon('upload', 15)} Datei</button>
        <button class="btn pri" data-act="inst-add">${icon('plus', 15)} Hinzufügen</button>
      </div></div>`;
  if (isMod && p.loader === 'vanilla') {
    body.innerHTML = Tx`<div class="ip-empty">${icon('puzzle', 40)}<b>Dieses Profil ist Vanilla</b><p>Für Mods braucht das Profil einen Mod-Loader wie Fabric, Quilt, Forge oder NeoForge. Du kannst ihn beim Bearbeiten umstellen.</p><button class="btn" data-act="edit-profile" data-id="${p.id}">${icon('edit', 15)} Profil bearbeiten</button></div>`;
    return;
  }
  const nSel = INST.sel.size;
  const bulk = nSel ? Tx`<div class="ip-bulk"><b>${nSel} ausgewählt</b>
      ${isMod ? Tx`<button class="btn sm" data-act="inst-bulk" data-op="on">${icon('check', 14)} Aktivieren</button><button class="btn sm" data-act="inst-bulk" data-op="off">${icon('power', 14)} Deaktivieren</button>` : ''}
      <button class="btn sm danger" data-act="inst-bulk" data-op="rm">${icon('trash', 14)} Entfernen</button>
      <button class="btn sm ghost" data-act="inst-bulk" data-op="clear" title="Auswahl aufheben">${icon('x', 14)}</button></div>` : '';
  const allSel = shown.length > 0 && shown.every((m) => INST.sel.has(m.file));
  const row = (m) => {
    const tags = m.auto ? [Tx('Abhängigkeit')] : [];
    return `<div class="ip-row${m.enabled ? '' : ' off'}${INST.sel.has(m.file) ? ' sel' : ''}">
      <label class="ip-ck"><input type="checkbox" data-act="inst-sel" data-file="${esc(m.file)}"${INST.sel.has(m.file) ? ' checked' : ''}></label>
      ${m.icon ? `<img src="${esc(m.icon)}" loading="lazy" alt="">` : `<div class="noimg">${icon(ITABS[t][0], 18)}</div>`}
      <div class="ip-info"><b title="${esc(m.file)}">${esc(m.title)}</b><span>${esc(m.version || Tx('Version unbekannt'))}${tags.map((x) => `<i class="ip-tag">${x}</i>`).join('')}${isMod && !m.enabled ? `<i class="ip-tag">${Tx('Deaktiviert')}</i>` : ''}</span></div>
      <div class="ip-ra">
        <div class="ip-hov">
          ${m.projectId ? Tx`<button class="btn sm ghost" data-act="inst-versions" data-id="${esc(m.projectId)}" data-type="${m.type}" data-title="${esc(m.title)}" title="Version wechseln">${icon('layers', 15)}</button><button class="btn sm ghost" data-act="inst-modrinth" data-id="${esc(m.projectId)}" title="Details ansehen">${icon('globe', 15)}</button>` : ''}
          <button class="btn sm ghost rm" data-act="inst-remove" data-file="${esc(m.file)}" data-type="${m.type}" title="${Tx('Entfernen')}">${icon('trash', 15)}</button>
        </div>
        ${upd(m) ? Tx`<button class="btn sm pri ip-upd" data-act="inst-update" data-id="${esc(m.projectId)}" data-type="${m.type}" title="Auf Version ${esc(upd(m))} aktualisieren">${icon('download', 13)} ${esc(upd(m))}</button>` : ''}
        ${isMod ? `<div class="sw ${m.enabled ? 'on' : ''}" data-act="inst-toggle" data-file="${esc(m.file)}" title="${m.enabled ? Tx('Deaktivieren') : Tx('Aktivieren')}"></div>` : ''}
      </div></div>`;
  };
  const empties = { mod: Tx('Noch keine Mods. Such welche über „Hinzufügen“ oder zieh .jar-Dateien hierher.'), resourcepack: Tx('Noch keine Resourcepacks. Such welche über „Hinzufügen“ oder zieh .zip-Dateien hierher.'), shader: Tx('Noch keine Shader. Such welche über „Hinzufügen“ oder zieh .zip-Dateien hierher.') };
  const list = !all.length
    ? `<div class="ip-empty">${icon(ITABS[t][0], 40)}<p>${empties[t]}</p></div>`
    : !shown.length
      ? `<div class="ip-empty sm"><p>${Tx('Nichts gefunden.')}</p></div>`
      : Tx`<div class="ip-list">
        <div class="ip-lh"><label class="ip-ck"><input type="checkbox" data-act="inst-selall"${allSel ? ' checked' : ''} title="Alle auswählen"></label><span>Name</span><span class="r">${shown.length === all.length ? Tx`${all.length} insgesamt` : Tx`${shown.length} von ${all.length}`}</span></div>
        ${shown.map(row).join('')}</div>
        <p class="ip-hint">${Tx('Tipp: Du kannst .jar- und .zip-Dateien einfach auf diese Liste ziehen.')}</p>`;
  body.innerHTML = tools + bulk + list;
  const iq = $('#iq');
  if (iq) iq.addEventListener('input', debounce((e) => { INST.q = e.target.value; renderInstBody(false).then(() => { const n = $('#iq'); if (n) { n.focus(); n.setSelectionRange(n.value.length, n.value.length); } }); }, 200));
}

async function renderInstWorlds(body, p) {
  body.innerHTML = '<div class="skel"></div>';
  let d;
  try { d = await api('worlds:list', p.id); } catch (e) { body.innerHTML = `<div class="ip-empty"><p>${esc(e.message)}</p></div>`; return; }
  if (INST.tab !== 'worlds') return;
  INST.nWorlds = d.worlds.length; instRefreshHead();
  const dt = (t) => new Date(t).toLocaleString(Tx.locale, { dateStyle: 'medium', timeStyle: 'short' });
  const tools = Tx`<div class="ip-tools"><span class="sub">${d.backups.length ? Tx`${d.backups.length} Backups gespeichert` : Tx('Noch keine Backups')}</span>
    <div class="ip-tools-r"><button class="btn" data-act="folder" data-id="${p.id}" data-sub="saves">${icon('folder', 15)} Ordner</button><button class="btn" data-act="nav" data-id="worlds">${icon('copy', 15)} Backups verwalten</button></div></div>`;
  body.innerHTML = tools + (d.worlds.length ? `<div class="ip-list">${d.worlds.map((w) => Tx`<div class="ip-row" data-act="world-info" data-id="${p.id}" data-name="${esc(w.name)}" tabindex="0">
      ${w.icon ? `<img class="px" src="${w.icon}" alt="">` : `<div class="noimg">${icon('globe', 18)}</div>`}
      <div class="ip-info"><b>${esc(w.name)}</b><span>${fmtBytes(w.size)} · zuletzt gespielt ${dt(w.mtime)}</span></div>
      <div class="ip-ra"><div class="ip-hov"><button class="btn sm ghost" data-act="sc-world" data-id="${p.id}" data-name="${esc(w.name)}" title="Verknüpfung auf dem Desktop">${icon('desktop', 15)}</button><button class="btn sm ghost" data-act="folder" data-id="${p.id}" data-sub="${esc('saves/' + w.name)}" title="Ordner öffnen">${icon('folder', 15)}</button></div>
        <button class="btn sm" data-act="inst-backup" data-name="${esc(w.name)}">${icon('download', 14)} Backup</button></div></div>`).join('')}</div>`
    : Tx`<div class="ip-empty">${icon('globe', 40)}<p>Noch keine Welten in diesem Profil. Sie erscheinen hier, sobald du im Spiel eine erstellst.</p></div>`);
}

function popMenu(anchor, items) {
  const again = POP.anchor === anchor && $('#popmenu');
  closePop();
  if (again) return;
  POP.anchor = anchor;
  const m = document.createElement('div');
  m.className = 'popmenu'; m.id = 'popmenu';
  m.innerHTML = items.map((it) => (it === '-' ? '<hr>' : `<button data-act="${it.act}" ${Object.entries(it.data || {}).map(([k, v]) => `data-${k}="${esc(v)}"`).join(' ')}>${icon(it.icon, 17)}<span>${it.label}${it.sub ? `<small>${it.sub}</small>` : ''}</span></button>`)).join('');
  document.body.append(m);
  const r = anchor.getBoundingClientRect();
  m.style.top = Math.max(8, r.bottom + 8 + m.offsetHeight <= innerHeight - 8 ? r.bottom + 8 : r.top - m.offsetHeight - 8) + 'px';
  m.style.left = Math.max(8, Math.min(r.right - m.offsetWidth, innerWidth - m.offsetWidth - 8)) + 'px';
  setTimeout(() => { document.addEventListener('click', closePop, { once: true }); addEventListener('keydown', popKey); }, 0);
}
const POP = { anchor: null };
function accountMenu(anchor) {
  const again = POP.anchor === anchor && $('#popmenu');
  closePop();
  if (again) return;
  POP.anchor = anchor;
  const m = document.createElement('div');
  m.className = 'popmenu accpop'; m.id = 'popmenu';
  m.innerHTML = `${S.accounts.map((a) => `<button class="acc-row ${a.id === S.selectedAccount ? 'on' : ''}" data-act="acc-select" data-id="${esc(a.id)}"><i class="avatar">${esc(a.name[0].toUpperCase())}<img src="https://minotar.net/helm/${encodeURIComponent(a.name)}/64" alt=""></i><span>${esc(a.name)}</span>${a.id === S.selectedAccount ? icon('check', 15) : ''}</button>`).join('')}
    <button class="acc-row add" data-act="acc-ms"><i class="accpop-ic">${icon('plus', 15)}</i><span>${Tx('Konto hinzufügen')}</span></button><hr>${quickSettings(true)}<hr>
    <button class="acc-more" data-act="acc-advanced">${icon('settings', 16)}<span>${Tx('Erweiterte Optionen')}</span><em>›</em></button>`;
  document.body.append(m);
  const r = anchor.getBoundingClientRect();
  m.style.left = Math.max(8, Math.min(r.right + 12, innerWidth - m.offsetWidth - 8)) + 'px';
  m.style.top = Math.max(8, Math.min(r.bottom - m.offsetHeight, innerHeight - m.offsetHeight - 8)) + 'px';
  setTimeout(() => { document.addEventListener('click', closePop, { once: true }); addEventListener('keydown', popKey); }, 0);
}
function popKey(e) { if (e.key === 'Escape') closePop(); }
function closePop(e) { if (e?.target?.closest?.('.accpop .quickset')) { document.addEventListener('click', closePop, { once: true }); return; } window.Motion.leaveMenu($('#popmenu')); POP.anchor = null; document.removeEventListener('click', closePop); removeEventListener('keydown', popKey); }

const TYPES = { mod: 'Mods', modpack: 'Modpacks', resourcepack: Tx('Resourcepacks'), shader: Tx('Shader') };
async function vMods() {
  const p = cur();
  if (!p) return Tx`<div class="empty">Erstelle zuerst ein Profil.</div>`;
  return Tx`
  <div class="head"><div><h1>Mods & Packs</h1><p class="sub">Mods landen direkt in deinem gewählten Profil. Was sie zum Laufen brauchen, lädt Aurora gleich mit.</p></div>${profileSelect()}</div>
  <div class="row" style="justify-content:space-between;margin-bottom:16px">
    <div class="seg" id="tseg">${Object.entries(TYPES).map(([k, l]) => `<button class="${M.type === k ? 'on' : ''}" data-act="mtype" data-id="${k}">${l}</button>`).join('')}</div>
    ${M.type === 'modpack' ? '' : Tx`<div class="seg"><button class="${M.tab === 'discover' ? 'on' : ''}" data-act="mtab" data-id="discover">Entdecken</button><button class="${M.tab === 'installed' ? 'on' : ''}" data-act="mtab" data-id="installed">Installiert</button></div>`}
  </div>
  <div id="mbody"></div>`;
}
async function afterMods() { await renderModBody(); }

async function renderModBody() {
  const body = $('#mbody');
  if (!body) return;
  const p = cur();
  if (M.tab === 'discover' || M.type === 'modpack') {
    body.innerHTML = Tx`
      <div class="row" style="margin-bottom:14px">
        <div class="search">${icon('search', 16)}<input type="search" id="mq" placeholder="${TYPES[M.type]} durchsuchen …" value="${esc(M.q)}"></div>
        ${modCats()}
        <select id="msort"><option value="relevance">Relevanz</option><option value="downloads">Beliebteste</option><option value="updated">Zuletzt aktualisiert</option><option value="newest">Neueste</option></select>
      </div>
      <div class="list mlist" id="results"></div>`;
    $('#msort').value = M.sort;
    $('#mcat')?.addEventListener('change', (e) => { M.cat = e.target.value; searchMods(); });
    $('#mq').addEventListener('input', debounce((e) => { M.q = e.target.value; searchMods(); }, 350));
    $('#msort').addEventListener('change', (e) => { M.sort = e.target.value; searchMods(); });
    await refreshInstalled();
    searchMods();
  } else {
    body.innerHTML = '<div class="list tiles" id="results"><div class="skel"></div></div>';
    await refreshInstalled();
    const items = M.installed.filter((m) => m.type === M.type);
    $('#results').innerHTML = (M.type === 'mod' ? Tx`<div class="row" style="margin-bottom:6px"><button class="btn" data-act="update-all">${icon('refresh')} Alle aktualisieren</button><button class="btn" data-act="mods-import">${icon('plus')} Datei importieren</button><button class="btn" data-act="folder" data-id="${p.id}" data-sub="mods">${icon('folder')} Ordner</button></div>` : Tx`<div class="row" style="margin-bottom:6px"><button class="btn" data-act="mods-import">${icon('plus')} Datei importieren</button><button class="btn" data-act="folder" data-id="${p.id}" data-sub="${M.type === 'shader' ? 'shaderpacks' : 'resourcepacks'}">${icon('folder')} Ordner</button></div>`) +
      (items.length ? items.map((m) => `
        <div class="card mrow${m.projectId ? ' mlink' : ''}" style="${m.enabled ? '' : 'opacity:.55'}"${m.projectId ? ` data-act="mod-open" data-id="${esc(m.projectId)}"` : ''}>
          ${m.icon ? `<img src="${esc(m.icon)}" loading="lazy" alt="">` : `<div class="noimg">${icon('puzzle')}</div>`}
          <div class="info"><b>${esc(m.title)}</b><span>${esc(m.version || Tx('manuell hinzugefügt'))}${m.auto ? Tx(' · Abhängigkeit') : ''}</span></div>
          ${m.type === 'mod' ? `<div class="sw ${m.enabled ? 'on' : ''}" data-act="toggle-mod" data-file="${esc(m.file)}" title="${m.enabled ? Tx('Deaktivieren') : Tx('Aktivieren')}"></div>` : ''}
          <button class="btn sm danger" data-act="rm-mod" data-file="${esc(m.file)}" data-type="${m.type}">${icon('trash', 15)}</button>
        </div>`).join('') : Tx`<div class="empty">${icon('puzzle', 40)}<p>Noch nichts installiert.</p></div>`);
  }
}

async function importModFiles(pid, paths = null) {
  let r;
  try { r = paths ? await api('mods:importPaths', pid, paths) : await api('mods:import', pid); } catch (e) { toast(e.message, 'err'); return null; }
  if (!r) return null;
  if (r.imported.length) toast(r.imported.length === 1 ? Tx('1 Datei importiert') : Tx`${r.imported.length} Dateien importiert`, 'ok');
  if (r.skipped.length) toast(r.skipped.map((s) => s.name + ': ' + s.reason).join('\n'), 'err', 8000);
  return r;
}

async function refreshInstalled() {
  try { M.installed = await api('mods:installed', cur().id); } catch { M.installed = []; }
}

let searchSeq = 0;
let searchMore = null;
const MOD_CATS = {
  mod: { adventure: Tx('Abenteuer'), decoration: Tx('Deko'), economy: Tx('Wirtschaft'), equipment: Tx('Ausrüstung'), food: Tx('Essen'), 'game-mechanics': Tx('Spielmechanik'), library: Tx('Bibliothek'), magic: Tx('Magie'), management: Tx('Verwaltung'), minigame: Tx('Minispiel'), mobs: Tx('Mobs'), optimization: Tx('Optimierung'), social: Tx('Sozial'), storage: Tx('Lager'), technology: Tx('Technik'), transportation: Tx('Transport'), utility: Tx('Werkzeuge'), worldgen: Tx('Weltgenerierung') },
  modpack: { adventure: Tx('Abenteuer'), challenging: Tx('Herausfordernd'), combat: Tx('Kampf'), 'kitchen-sink': '', lightweight: Tx('Leichtgewichtig'), magic: Tx('Magie'), multiplayer: Tx('Mehrspieler'), optimization: Tx('Optimierung'), quests: Tx('Quests'), technology: Tx('Technik') },
  resourcepack: { decoration: Tx('Deko'), equipment: Tx('Ausrüstung'), fonts: Tx('Schriften'), gui: 'GUI', realistic: Tx('Realistisch'), simplistic: Tx('Schlicht'), themed: Tx('Thematisch'), tweaks: Tx('Anpassungen'), 'vanilla-like': Tx('Vanilla-artig') },
  shader: { atmosphere: Tx('Atmosphäre'), bloom: 'Bloom', cartoon: Tx('Cartoon'), fantasy: Tx('Fantasy'), realistic: Tx('Realistisch'), reflections: Tx('Spiegelungen'), shadows: Tx('Schatten'), 'semi-realistic': Tx('Halbrealistisch'), 'vanilla-like': Tx('Vanilla-artig') },
};
const modCats = () => { const c = MOD_CATS[M.type]; return c ? `<select id="mcat">${[['', Tx('Alle Kategorien')], ...Object.entries(c).filter(([, l]) => l)].map(([k, l]) => `<option value="${k}" ${M.cat === k ? 'selected' : ''}>${esc(l)}</option>`).join('')}</select>` : ''; };
const LOADER_CATS = new Set(['fabric', 'forge', 'neoforge', 'quilt', 'iris', 'optifine', 'canvas', 'vanilla', 'minecraft', 'datapack']);
const nfmt = (n) => Intl.NumberFormat(Tx.locale, { notation: 'compact', maximumFractionDigits: 1 }).format(n || 0);
const modCard = (h, ids) => {
  const cats = (h.categories || []).filter((c) => !LOADER_CATS.has(c)).slice(0, 4);
  const lbl = (c) => MOD_CATS[M.type]?.[c] || MOD_CATS.mod[c] || c.replace(/-/g, ' ');
  const inst = ids.has(h.id);
  const tint = h.color != null ? '#' + (h.color >>> 0).toString(16).padStart(6, '0').slice(-6) : '';
  return `
      <div class="card mrow mitem lift${h.gallery ? ' hasban' : ''}" data-act="mod-open" data-id="${h.id}"${tint ? ` style="--mc:${tint}"` : ''}>
        ${h.gallery ? `<div class="mban"><img src="${esc(h.gallery)}" loading="lazy" alt="" onerror="this.parentNode.remove()"></div>` : ''}
        <div class="mic">${h.icon ? `<img src="${esc(h.icon)}" loading="lazy" alt="">` : `<div class="noimg">${icon('puzzle', 30)}</div>`}</div>
        <div class="mmain">
          <div class="mtitle"><b>${esc(h.title)}</b><span class="mby">${Tx`von ${esc(h.author)}`}</span></div>
          <p class="mdesc">${esc(h.description)}</p>
          ${cats.length ? `<div class="mtags">${cats.map((c) => `<span class="mtag" data-act="mcat" data-id="${esc(c)}">${icon('layers', 12)} ${esc(lbl(c))}</span>`).join('')}</div>` : ''}
        </div>
        <div class="mside">
          <div class="mstat"><b>${icon('download', 15)} ${nfmt(h.downloads)}</b><span>${Tx('Downloads')}</span></div>
          <div class="mstat"><b>${icon('heart', 15)} ${nfmt(h.follows)}</b><span>${Tx('Follower')}</span></div>
          ${h.updated ? `<div class="mupd" title="${new Date(h.updated).toLocaleString(Tx.locale)}">${icon('refresh', 13)} ${ago(h.updated)}</div>` : ''}
          <button class="btn sm ${inst ? '' : 'pri'}" data-act="install" data-id="${h.id}" ${inst ? 'disabled' : ''}>${inst ? Tx`${icon('check', 15)} Installiert` : Tx`${icon('download', 15)} Installieren`}</button>
        </div>
      </div>`;
};
async function searchMods() {
  const box = $('#results');
  if (!box) return;
  const seq = ++searchSeq;
  searchMore?.disconnect(); searchMore = null; $('#more')?.remove();
  box.style.minHeight = box.offsetHeight + 'px';
  box.innerHTML = '<div class="skel"></div><div class="skel"></div><div class="skel"></div><div class="skel"></div>';
  try {
    const r = await api('mods:search', cur().id, { query: M.q, type: M.type, sort: M.sort, category: M.cat });
    if (seq !== searchSeq || !$('#results')) return;
    if (r.needsLoader) {
      box.innerHTML = Tx`<div class="empty">${icon('puzzle', 40)}<p>Dieses Profil läuft mit <b>Vanilla</b>. Für Mods brauchst du Fabric oder Quilt.</p><br><button class="btn pri" data-act="edit-profile" data-id="${cur().id}">Profil anpassen</button></div>`;
      return;
    }
    M.results = r.hits; M.total = r.total; M.offset = r.hits.length;
    box.style.minHeight = '';
    let featured = '';
    if (M.type === 'mod' && !M.q.trim() && M.sort === 'relevance' && !M.cat) {
      const f = await api('mods:featured', cur().id).catch(() => null);
      if (seq !== searchSeq) return;
      if (f && f.supported) {
        const vs = f.versions;
        featured = Tx`<div class="card mrow feat">
          <img src="assets/logo-256.png" alt="">
          <div class="info"><b>${esc(f.name)} <span class="pill acc" style="display:inline-block;vertical-align:middle">Empfohlen</span></b><span>Minimap, Wegpunkte, Freunde, Sprachchat, HUD, Zoom, Fullbright und AFK-Modus. Alles, was Aurora für ${esc(cur().name)} mitbringt.</span><span style="font-size:12px">Version ${esc(f.version)} · Minecraft ${esc(vs.join(', '))}</span></div>
          <button class="btn sm ${f.installed ? '' : 'pri'}" data-act="install-featured" ${f.installed ? 'disabled' : ''}>${f.installed ? Tx`${icon('check', 15)} Installiert` : Tx`${icon('download', 15)} Installieren`}</button>
        </div>`;
      }
    }
    const ids = new Set(M.installed.map((m) => m.projectId));
    box.innerHTML = featured + (r.hits.length ? r.hits.map((h) => modCard(h, ids)).join('') : Tx`<div class="empty">${icon('search', 40)}<p>Keine Treffer für ${esc(cur().mc)}${M.type === 'mod' ? ' / ' + esc(LOADERS[cur().loader]) : ''}.</p></div>`);
    watchMore(seq);
  } catch (e) {
    if (seq === searchSeq && $('#results')) $('#results').innerHTML = Tx`<div class="empty">Suche fehlgeschlagen: ${esc(e.message)}</div>`;
  }
}
function watchMore(seq) {
  const box = $('#results');
  if (!box || M.offset >= M.total) return;
  box.insertAdjacentHTML('afterend', '<div id="more" class="more"></div>');
  searchMore = new IntersectionObserver((es) => { if (es.some((e) => e.isIntersecting)) loadMore(seq); }, { root: $('#view'), rootMargin: '900px 0px' });
  searchMore.observe($('#more'));
}
async function loadMore(seq) {
  const more = $('#more');
  if (!more || M.loading === seq || seq !== searchSeq) return;
  M.loading = seq;
  more.innerHTML = spinner();
  let failed = false;
  try {
    const r = await api('mods:search', cur().id, { query: M.q, type: M.type, sort: M.sort, category: M.cat, offset: M.offset });
    if (seq !== searchSeq || !$('#results')) return;
    M.offset += r.hits.length; M.total = r.hits.length ? r.total : M.offset;
    const have = new Set(M.results.map((h) => h.id));
    const fresh = r.hits.filter((h) => !have.has(h.id));
    M.results.push(...fresh);
    const ids = new Set(M.installed.map((m) => m.projectId));
    $('#results').insertAdjacentHTML('beforeend', fresh.map((h) => modCard(h, ids)).join(''));
  } catch { failed = true; } finally { if (M.loading === seq) M.loading = false; }
  if (seq !== searchSeq || !more.isConnected) return;
  if (failed) { more.innerHTML = Tx`<button class="btn" data-act="mods-more">Erneut laden</button>`; return; }
  more.innerHTML = '';
  if (M.offset >= M.total) { searchMore?.disconnect(); searchMore = null; more.remove(); return; }
  searchMore?.unobserve(more); searchMore?.observe(more);
}

function debounce(fn, ms) { let t; return (...a) => { clearTimeout(t); t = setTimeout(() => fn(...a), ms); }; }

const presetText = (k) => [OPT_PRESETS[k].tag, ...OPT_PRESETS[k].items].join(' · ');

async function vOptimize() {
  const p = cur();
  if (!p) return Tx`<div class="empty">Erstelle zuerst ein Profil.</div>`;
  if (OP.profile !== p.id) {
    OP.profile = p.id;
    const o = await api('opt:get', p.id).catch(() => ({}));
    const low = o.renderDistance === '6' && o.particles === '2' && o.mipmapLevels === '0' && o.biomeBlendRadius === '0' && o.maxFps === '260';
    OP.preset = OPT_PRESETS[p.gfxPreset?.card] ? p.gfxPreset.card : low ? 'max' : 'balanced';
  }
  return Tx`
  <div class="head"><div><h1>FPS-Optimierung</h1><p class="sub">Mehr FPS und weniger Ruckler mit einem Klick. Aurora kümmert sich um Mods, Videoeinstellungen und Java-Speicher.</p></div>${profileSelect()}</div>
  <div class="card score" id="score" style="margin-bottom:16px"></div>
  <div class="seg" id="presets">${Object.entries(OPT_PRESETS).map(([k, o]) => `<button class="${OP.preset === k ? 'on' : ''}" data-act="opreset" data-id="${k}">${o.title}</button>`).join('')}</div>
  <p class="sub" id="preset-desc">${presetText(OP.preset)}</p>
  <div class="row" style="margin:18px 0 6px"><button class="btn pri" id="oapply" data-act="oapply">${icon('bolt')} Optimierung anwenden</button>
    <span class="sub">${p.loader === 'vanilla' ? Tx('Hinweis: Das Profil wird dafür auf Fabric umgestellt.') : Tx`Profil: ${esc(p.name)}`}</span></div>
  <div class="steps" id="osteps"></div>
  <details class="adv" id="oadv" ${OP.adv ? 'open' : ''}><summary class="btn">${icon('settings', 15)} Erweitert</summary>
  <div class="grid g2">
    <div class="card"><h2>${icon('settings')} Speicher & JVM</h2>
      <div class="kv"><span>Arbeitsspeicher</span><span class="row"><input type="range" id="oram" min="1024" max="${Math.max(4096, Math.floor(S.sys.ram / 2 ** 20 * .75 / 512) * 512)}" step="512" value="${p.ram}"><b id="oramv">${gb(p.ram)}</b></span></div>
      <div class="kv"><span>Empfehlung für dieses System</span><button class="btn sm" data-act="ram-rec">${gb(S.sys.recommendedRam)} setzen</button></div>
      <div class="kv"><span>Garbage Collector</span><select id="ojvm"><option value="performance">Performance (G1 optimiert)</option><option value="default">Standard</option><option value="lowmem">Sparsam (Serial)</option></select></div>
      <p class="sub" style="margin-top:8px;font-size:12.5px">Mehr RAM heißt nicht automatisch mehr Tempo. Für die meisten reichen 4 bis 6 GB.</p>
    </div>
    <div class="card"><h2>${icon('layers')} Videoeinstellungen</h2><div id="ovideo"></div>
      <div class="row" style="margin-top:12px"><button class="btn sm" data-act="vpreset" data-id="low">Niedrig</button><button class="btn sm" data-act="vpreset" data-id="balanced">Ausgewogen</button><button class="btn sm" data-act="vpreset" data-id="quality">Qualität</button></div>
    </div>
  </div></details>`;
}

async function afterOptimize() {
  const p = cur();
  if (!p) return;
  $('#ojvm').value = p.jvmPreset || 'performance';
  $('#oadv').addEventListener('toggle', (e) => { OP.adv = e.target.open; });
  $('#oram').addEventListener('input', (e) => { $('#oramv').textContent = gb(+e.target.value); });
  $('#oram').addEventListener('change', (e) => saveProfilePatch({ ram: +e.target.value }));
  $('#ojvm').addEventListener('change', (e) => saveProfilePatch({ jvmPreset: e.target.value }));
  try { OP.opts = await api('opt:get', p.id); } catch { OP.opts = {}; }
  renderVideo();
  renderSteps();
  refreshScore();
}
async function refreshScore() { try { renderScore(await api('mods:installed', cur().id)); } catch {  } }
async function saveProfilePatch(patch) {
  await guard(async () => { await api('profile:save', { ...cur(), ...patch }); await reload(); }, Tx('Gespeichert'));
}
function renderVideo() {
  const o = OP.opts;
  const num = (k, d) => (o[k] !== undefined ? +o[k] : d);
  const slider = (k, label, min, max, d, fmt = (v) => v) => `<div class="kv"><span>${label}</span><span class="row"><input type="range" data-opt="${k}" min="${min}" max="${max}" value="${num(k, d)}"><b>${fmt(num(k, d))}</b></span></div>`;
  $('#ovideo').innerHTML =
    slider('renderDistance', Tx('Renderdistanz'), 2, 32, 12, (v) => v + ' Chunks') +
    slider('simulationDistance', Tx('Simulationsdistanz'), 5, 32, 12, (v) => v + ' Chunks') +
    slider('maxFps', 'Max. FPS', 30, 260, 260, (v) => (v >= 260 ? '∞' : v)) +
    `<div class="kv"><span>VSync</span><div class="sw ${o.enableVsync === 'true' ? 'on' : ''}" data-act="vsync"></div></div>` +
    Tx`<div class="kv"><span>Grafik</span><select data-optsel="graphicsMode"><option value="0">Schnell</option><option value="1">Detailreich</option><option value="2">Fabelhaft</option></select></div>` +
    Tx`<div class="kv"><span>Partikel</span><select data-optsel="particles"><option value="0">Alle</option><option value="1">Verringert</option><option value="2">Minimal</option></select></div>`;
  $$('[data-optsel]').forEach((s) => { s.value = o[s.dataset.optsel] ?? '0'; });
}
function renderSteps() {
  const box = $('#osteps');
  if (box) box.innerHTML = OP.steps.map((s) => `<span class="step ${s.status}" title="${esc(s.detail || '')}">${s.status === 'busy' ? spinner() : s.status === 'ok' ? icon('check', 14) : s.status === 'skip' ? '–' : ''} ${esc(s.slug)}</span>`).join('');
}

const lineCls = (l) => (/\b(ERROR|FATAL|Exception)\b|^\s+at /.test(l) ? 'e' : /\bWARN\b/.test(l) ? 'w' : l.startsWith('[Aurora]') || l.startsWith('────') ? 'a' : '');
function vConsole() {
  return Tx`<div class="head"><div><h1>Konsole</h1><p class="sub">Live-Ausgabe von Minecraft und dem Launcher.</p></div>
    <div class="row"><button class="btn" data-act="console-win">${icon('layers', 15)} Vollbild</button><button class="btn" data-act="crash-doc">${icon('wrench', 15)} Crash-Doktor</button><button class="btn" data-act="copy-log">${icon('copy')} Kopieren</button><button class="btn" data-act="clear-log">${icon('trash')} Leeren</button>${S.game.state === 'running' ? Tx`<button class="btn danger" data-act="play">${icon('stop')} Spiel beenden</button>` : ''}</div></div>
    <div class="console" id="con">${S.logs.map((l) => `<div class="l ${lineCls(l)}">${esc(l)}</div>`).join('') || Tx('<span class="sub">Noch keine Ausgabe.</span>')}</div>`;
}

async function vWorlds() {
  const p = cur();
  if (!p) return Tx`<div class="empty">Erstelle zuerst ein Profil.</div>`;
  const d = await api('worlds:list', p.id);
  const dt = (t) => new Date(t).toLocaleString(Tx.locale, { dateStyle: 'medium', timeStyle: 'short' });
  return Tx`
  <div class="head"><div><h1>Welten & Backups</h1><p class="sub">Sichere deine Welten und stelle sie jederzeit wieder her.</p></div><div class="row">${profileSelect()}<button class="btn" data-act="folder" data-id="${p.id}" data-sub="saves">${icon('folder')} Ordner</button></div></div>
  <h2>${icon('globe', 15)} Welten (${d.worlds.length})</h2>
  <div class="list">${d.worlds.map((w) => Tx`<div class="card mrow lift" data-act="world-info" data-id="${p.id}" data-name="${esc(w.name)}" tabindex="0"><div class="noimg">${icon('globe', 24)}</div><div class="info"><b>${esc(w.name)}</b><span>${fmtBytes(w.size)} · zuletzt gespielt ${dt(w.mtime)}</span></div><button class="btn sm ghost" data-act="sc-world" data-id="${p.id}" data-name="${esc(w.name)}" title="Verknüpfung auf dem Desktop">${icon('desktop', 15)}</button><button class="btn sm pri" data-act="backup" data-name="${esc(w.name)}">${icon('download', 15)} Backup</button></div>`).join('') || Tx`<div class="empty">${icon('globe', 40)}<p>Noch keine Welten in diesem Profil.</p></div>`}</div>
  <section><h2>${icon('copy', 15)} Backups (${d.backups.length})</h2>
  <div class="list">${d.backups.map((b) => Tx`<div class="card mrow"><div class="noimg">${icon('download', 22)}</div><div class="info"><b>${esc(b.file.split('__')[0])}</b><span>${dt(b.mtime)} · ${fmtBytes(b.size)}</span></div><button class="btn sm" data-act="restore" data-file="${esc(b.file)}">${icon('refresh', 15)} Wiederherstellen</button><button class="btn sm danger" data-act="del-backup" data-file="${esc(b.file)}">${icon('trash', 15)}</button></div>`).join('') || Tx('<p class="sub">Noch keine Backups.</p>')}</div></section>`;
}

const G = { tab: lsGet('aurora-gal-tab') || 'shots', sort: lsGet('aurora-gal-sort') || 'new', size: lsGet('aurora-gal-size') || 'm', q: '', shots: [], clips: [], view: [] };
const G_SIZES = { s: 170, m: 240, l: 360 };
const fmtClock = (ms) => new Date(ms).toLocaleTimeString(Tx.locale, { hour: '2-digit', minute: '2-digit' });
function dayLabel(ms) {
  const d = new Date(ms); const t = new Date(); t.setHours(0, 0, 0, 0);
  const diff = Math.round((t - new Date(d.getFullYear(), d.getMonth(), d.getDate())) / 86400000);
  if (diff === 0) return Tx('Heute');
  if (diff === 1) return Tx('Gestern');
  return d.toLocaleDateString(Tx.locale, { weekday: 'long', day: 'numeric', month: 'long', year: diff > 300 ? 'numeric' : undefined });
}
async function vGallery() {
  const p = cur();
  if (!p) return Tx`<div class="empty">Erstelle zuerst ein Profil.</div>`;
  const [sh, clips, cs] = await Promise.all([api('screens:list', p.id, 1000).catch(() => []), api('clips:list').catch(() => []), api('clips:status').catch(() => ({ enabled: false, key: '' }))]);
  G.shots = sh; G.clips = clips; G.clipStatus = cs;
  const total = sh.reduce((a, x) => a + (x.size || 0), 0) + clips.reduce((a, x) => a + (x.size || 0), 0);
  const newest = Math.max(sh[0]?.mtime || 0, clips[0]?.time || 0);
  setTimeout(drawGallery, 0);
  return Tx`
  <div class="head"><div><h1>Galerie</h1><p class="sub">Deine Screenshots und Clips aus „${esc(p.name)}“.</p></div><div class="row">${profileSelect()}<button class="btn" data-act="folder" data-id="${p.id}" data-sub="screenshots">${icon('folder')} Ordner</button></div></div>
  <div class="gal-stats">
    <div class="gstat">${icon('image', 18)}<div><b>${sh.length}</b><span>Screenshots</span></div></div>
    <div class="gstat">${icon('play', 18)}<div><b>${clips.length}</b><span>Clips</span></div></div>
    <div class="gstat">${icon('download', 18)}<div><b>${total ? fmtBytes(total) : '0 MB'}</b><span>Speicher</span></div></div>
    <div class="gstat">${icon('refresh', 18)}<div><b>${newest ? ago(newest).replace('vor ', '') : '–'}</b><span>Letztes Bild</span></div></div>
  </div>
  <div class="gal-bar">
    <div class="seg" id="gtabs"><button data-act="gal-tab" data-id="shots" class="${G.tab === 'shots' ? 'on' : ''}">Screenshots<span class="cnt">${sh.length}</span></button><button data-act="gal-tab" data-id="clips" class="${G.tab === 'clips' ? 'on' : ''}">Clips<span class="cnt">${clips.length}</span></button></div>
    <div class="search" style="max-width:340px">${icon('search', 16)}<input type="search" id="gq" placeholder="Nach Datum oder Name suchen …" value="${esc(G.q)}"></div>
    <div class="spacer"></div>
    <select id="gsort" data-act="gal-sort"><option value="new" ${G.sort === 'new' ? 'selected' : ''}>Neueste zuerst</option><option value="old" ${G.sort === 'old' ? 'selected' : ''}>Älteste zuerst</option><option value="big" ${G.sort === 'big' ? 'selected' : ''}>Größte zuerst</option></select>
    <div class="seg" id="gsize"><button data-act="gal-size" data-id="s" class="${G.size === 's' ? 'on' : ''}" title="Klein">S</button><button data-act="gal-size" data-id="m" class="${G.size === 'm' ? 'on' : ''}" title="Mittel">M</button><button data-act="gal-size" data-id="l" class="${G.size === 'l' ? 'on' : ''}" title="Groß">L</button></div>
  </div>
  <div id="gbody"></div>`;
}
function drawGallery() {
  const box = $('#gbody'); if (!box) return;
  const isClip = G.tab === 'clips';
  const q = G.q.trim().toLowerCase();
  const tm = (x) => (isClip ? x.time : x.mtime);
  let list = (isClip ? G.clips : G.shots).filter((x) => !q || x.name.toLowerCase().includes(q) || new Date(tm(x)).toLocaleString(Tx.locale, { dateStyle: 'full', timeStyle: 'short' }).toLowerCase().includes(q) || dayLabel(tm(x)).toLowerCase().includes(q));
  list = [...list].sort((a, b) => (G.sort === 'old' ? tm(a) - tm(b) : G.sort === 'big' ? (b.size || 0) - (a.size || 0) : tm(b) - tm(a)));
  G.view = list;
  if (!list.length) {
    const none = isClip
      ? `<div class="empty">${icon('play', 44)}<h3>${q ? Tx('Nichts gefunden') : Tx('Noch keine Clips')}</h3><p>${q ? Tx('Probier einen anderen Suchbegriff.') : S.settings.clips ? Tx`Drück im Spiel <b>${esc(G.clipStatus?.key || '')}</b>, um die letzten 30 bis 60 Sekunden zu speichern.` : Tx`Clip-Aufnahme ist aus. Du kannst sie unter Setup → Launcher einschalten (Hotkey <b>${esc(G.clipStatus?.key || '')}</b>).`}</p></div>`
      : `<div class="empty">${icon('image', 44)}<h3>${q ? Tx('Nichts gefunden') : Tx('Noch keine Screenshots')}</h3><p>${q ? Tx('Probier einen anderen Suchbegriff.') : Tx('Drück im Spiel einfach <b>F2</b>, dann erscheint dein Bild hier.')}</p></div>`;
    box.innerHTML = none; return;
  }
  if (!box.dataset.l) { box.dataset.l = '1'; box.addEventListener('load', (e) => { if (e.target.tagName === 'IMG') e.target.classList.add('in'); }, true); }
  const card = (x, i) => isClip
    ? `<div class="gcard clip" data-act="clip-view" data-name="${esc(x.name)}" data-url="${esc(x.url)}"><video src="${x.url}#t=0.5" preload="metadata" muted></video><i class="gplay">${icon('play', 22)}</i><div class="gov"><span>${fmtClock(x.time)}</span><em>${(x.size / 1048576).toFixed(1).replace('.', Tx.lang === 'en' ? '.' : ',')} MB</em></div></div>`
    : Tx`<div class="gcard" data-act="open-shot" data-name="${esc(x.name)}" data-i="${i}"><img src="${x.url}" loading="lazy" decoding="async" alt=""><div class="gov"><span>${fmtClock(x.mtime)}</span><em>${x.size ? fmtBytes(x.size) : ''}</em></div><div class="gq"><button class="gb" data-act="shot-edit" data-name="${esc(x.name)}" title="Bearbeiten">${icon('edit', 14)}</button><button class="gb" data-act="shot-send" data-name="${esc(x.name)}" title="An Freund senden">${icon('send', 14)}</button><button class="gb bad" data-act="shot-del" data-name="${esc(x.name)}" title="Löschen">${icon('trash', 14)}</button></div></div>`;
  const groups = []; let last = '';
  list.forEach((x, i) => { const k = G.sort === 'big' ? Tx('Nach Größe') : dayLabel(tm(x)); if (k !== last) { groups.push({ k, items: [] }); last = k; } groups[groups.length - 1].items.push(card(x, i)); });
  box.innerHTML = `<div style="--gmin:${G_SIZES[G.size]}px">${groups.map((g) => `<div class="gday"><h2>${esc(g.k)} <em>${g.items.length}</em></h2><div class="gal-grid">${g.items.join('')}</div></div>`).join('')}</div>`;
  box.querySelectorAll('img').forEach((im) => { if (im.complete) im.classList.add('in'); });
}

const DISCORD_URL = 'https://discord.gg/MWWBrPbUb3';
const DC_SVG = (n = 18) => `<svg width="${n}" height="${n}" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M20.3 4.400A19.800 19.800 0 0015.400 2.900l-.6 1.300a18.300 18.300 0 00-5.500 0l-.6-1.300a19.700 19.700 0 00-5 1.500C.5 9-.3 13.600.1 18.100a19.900 19.900 0 006 3l1.300-2a13 13 0 01-1.900-.9l.4-.3a14.200 14.200 0 0012.200 0l.4.3c-.6.4-1.300.7-1.900.9l1.200 2a19.800 19.800 0 006.100-3c.5-5.200-.8-9.700-3.600-13.700zM8 15.300c-1.200 0-2.200-1.100-2.200-2.400s1-2.400 2.200-2.400 2.200 1.100 2.200 2.400-1 2.400-2.200 2.400zm8 0c-1.200 0-2.200-1.100-2.200-2.400s.9-2.400 2.200-2.400 2.200 1.100 2.200 2.400-.9 2.400-2.200 2.400z"/></svg>`;
const dcBtn = (label = Tx('Server beitreten'), cls = 'sm') => `<button class="btn dc ${cls}" data-act="discord-join">${DC_SVG(16)} ${label}</button>`;
const DC_DAY = 86400000;
const dcState = () => { try { return JSON.parse(lsGet('aurora-dc')) || {}; } catch { return {}; } };
const dcSave = (p) => lsSet('aurora-dc', JSON.stringify({ ...dcState(), ...p }));
function dcNudge() {
  const st = dcState();
  if (st.joined || st.off || document.hidden || $('#dc-nudge')) return;
  if ((st.starts || 0) < 2 || Date.now() < (st.next || 0)) return;
  if ($('#modal').classList.contains('open') || anyGame() || anyGame('installing') || S.updating) return;
  dcSave({ next: Date.now() + 4 * DC_DAY });
  const n = document.createElement('div'); n.id = 'dc-nudge'; n.setAttribute('role', 'status');
  n.innerHTML = Tx`<button class="dc-x" data-dc="later" title="Schließen">${icon('x', 14)}</button><div class="dc-ic">${DC_SVG(26)}</div>
    <div class="dc-t"><b>Komm auf unseren Discord-Server!</b><p>Neuigkeiten, Hilfe, Codes und andere Aurora-Spieler.</p>
    <div class="row">${dcBtn(Tx('Jetzt beitreten'))}<button class="btn sm ghost" data-dc="later">Später</button></div><button class="dc-never" data-dc="never">Nicht mehr anzeigen</button></div>`;
  const close = () => { n.classList.add('out'); setTimeout(() => n.remove(), 300); };
  n.addEventListener('click', (e) => {
    const a = e.target.closest('[data-dc]')?.dataset.dc;
    if (a === 'later') { dcSave({ next: Date.now() + 7 * DC_DAY }); close(); }
    if (a === 'never') { dcSave({ off: true }); close(); toast(Tx('Alles klar. Den Server findest du weiterhin unter Setup → Hilfe & Kontakt.'), 'ok'); }
  });
  document.body.append(n);
  setTimeout(close, 45000);
}

const SET = { tab: 'account' };
const THEME_NAMES = { aurora: 'Aurora', sunset: Tx('Sonnenuntergang'), forest: Tx('Wald'), ocean: Tx('Ozean'), rose: 'Rose', gold: 'Gold', nebula: 'Nebula', inferno: 'Inferno', glacier: Tx('Gletscher'), toxic: 'Toxic', midnight: Tx('Mitternacht') };
const SET_TABS = [['account', Tx('Konto'), 'user'], ['look', Tx('Darstellung'), 'star'], ['lang', Tx('Sprache'), 'globe'], ['launcher', 'Launcher', 'settings'], ['online', Tx('Aufnahme & Online'), 'globe'], ['creator', Tx('Creator-Modus'), 'play'], ['codes', 'Codes', 'aplus'], ['help', Tx('Hilfe & Kontakt'), 'chat'], ['about', Tx('Über Aurora'), 'shield']];
const SKY_TIMES = () => [['auto', Tx('Automatisch')], ['morning', Tx('Morgen')], ['noon', Tx('Mittag')], ['sunset', Tx('Sonnenuntergang')], ['dusk', Tx('Dämmerung')], ['night', Tx('Nacht')], ['cycle', Tx('Zeitraffer')]];
const SKY_CLOUDS = () => [['clear', Tx('Klar')], ['few', Tx('Wenige')], ['normal', Tx('Normal')], ['many', Tx('Viele')]];
const SYNC_CATS = [['minecraft', Tx('Minecraft-Optionen & Tasten')], ['boost', 'Aurora Boost'], ['servers', Tx('Serverliste')], ['shaders', Tx('Shader-Optionen')], ['mods', Tx('Mod-Konfigs')]];
const syncCatsOf = (st) => (Array.isArray(st.syncCats) ? st.syncCats : ['minecraft', 'boost', 'servers']);
const srow = (title, desc, ctrl, extra = '') => `<div class="srow ${extra}"><div class="si"><b>${title}</b>${desc ? `<span>${desc}</span>` : ''}</div><div class="sc">${ctrl}</div></div>`;
const sswitch = (act, on) => `<div class="sw ${on ? 'on' : ''}" data-act="${act}"></div>`;
function setSection(tab) {
  const st = S.settings; const sm = st.stream || {};
  if (tab === 'account') return Tx`<div class="scard"><h2>${icon('user', 15)} Accounts</h2>
      <div class="list" style="margin-bottom:16px">${S.accounts.map((a) => Tx`
        <div class="acct ${a.id === S.selectedAccount ? 'on' : ''}">
          <div class="avatar" style="width:44px;height:44px">${esc(a.name[0].toUpperCase())}<img src="https://minotar.net/helm/${encodeURIComponent(a.name)}/64" alt=""></div>
          <div class="info"><b>${esc(a.name)}</b><span>Microsoft-Konto</span></div>
          ${a.id === S.selectedAccount ? Tx('<span class="pill acc">Aktiv</span>') : Tx`<button class="btn sm" data-act="acc-select" data-id="${a.id}">Wählen</button>`}
          <button class="btn sm ghost" data-act="acc-remove" data-id="${a.id}" title="Entfernen">${icon('x', 14)}</button>
        </div>`).join('') || Tx`<div class="sempty">${icon('user', 30)}<p>Noch kein Account angemeldet.</p></div>`}</div>
      <button class="btn pri" data-act="acc-ms" style="width:100%">${icon('plus', 16)} Mit Microsoft anmelden</button></div>`;
  if (tab === 'look') {
    const evp = window.EventPacks?.available?.();
    return Tx`${evp ? Tx`<div class="scard ev-note"><h2>${icon('star', 15)} Event-Design</h2>
      ${srow(Tx`${esc(evp.title)} ist aktiv`, Tx`Solange das Event läuft, trägt der Launcher sein Festtagsdesign (bis ${new Date(evp.end).toLocaleDateString(Tx.locale, { day: 'numeric', month: 'long' })}). Danach kehrt er automatisch zu deinem Farbthema zurück.`, sswitch('ev-toggle', window.EventPacks.enabled()))}${window.EventPacks.enabled() ? '<div data-evdeko></div>' : ''}</div>` : Tx`<div class="scard"><h2>${icon('star', 15)} Event-Designs</h2>
      ${srow(Tx('Event-Designs anzeigen'), Tx('Bei Events (z. B. Advent) bekommt der Launcher zeitweise ein eigenes Design. Hier kannst du das dauerhaft ausschalten.'), sswitch('ev-toggle', window.EventPacks?.enabled?.() !== false))}</div>`}
    <div class="scard"><h2>${icon('layers', 15)} Startseite</h2>
      <p class="sub" style="margin-bottom:12px;font-size:13px">${Tx('Wie die Startseite aufgebaut ist. Alle Varianten nutzen deinen letzten Screenshot als Hintergrund.')}</p>
      <div class="hl-pick">${Object.entries(HOME_LAYOUTS).map(([k, l]) => `<button class="hl-opt ${homeLayout() === k ? 'on' : ''}" data-act="home-layout" data-id="${k}">${k === 'custom' ? window.HomeGrid?.mini() || '' : `<span class="hl-mini hl-${k}"><i></i><i></i><i></i><i></i></span>`}<b>${l}</b></button>`).join('')}</div>
      ${srow(Tx('Startseite anpassen'), Tx('Bausteine verschieben, in der Größe ändern, aus- und einblenden.'), `<button class="btn sm" data-act="home-edit">${icon('edit', 14)} ${Tx('Anpassen')}</button>`)}</div>
    ${window.Sizing?.card() || ''}
    <div class="scard"><h2>${icon('image', 15)} ${Tx('Hintergrund & Glas')}</h2>
      ${window.CustomBg?.rows() || ''}
      ${window.CustomBg?.hasSky() ? srow(Tx('Tageszeit'), `${Tx('Automatisch folgt der Himmel deiner Uhrzeit, mit echten Sonnenauf- und -untergangszeiten. Zeitraffer zeigt einen ganzen Tag in sechs Minuten.')}<span class="row" style="flex-wrap:wrap;gap:6px;margin-top:10px">${SKY_TIMES().map(([id, label]) => `<button class="chip ${window.WinterBg.time() === id ? 'on' : ''}" data-act="sky-time" data-id="${id}">${label}</button>`).join('')}</span>`, '') + srow(Tx('Wolken'), `<span class="row" style="flex-wrap:wrap;gap:6px;margin-top:4px">${SKY_CLOUDS().map(([id, label]) => `<button class="chip ${window.WinterBg.clouds() === id ? 'on' : ''}" data-act="sky-clouds" data-id="${id}">${label}</button>`).join('')}</span>`, '') : ''}
      ${srow(Tx('Hintergrund weichzeichnen'), Tx('Auf allen Seiten außer Start wird der Hintergrund weichgezeichnet und abgedunkelt.'), sswitch('set-calm', cleanOn('calm')))}
      ${srow(Tx('Liquid Glass'), Tx('Knöpfe, Karten und Leisten brechen das Licht wie echtes Glas, mit hellem Rand und leichtem Farbsaum an den Kanten.'), sswitch('set-lg', window.LiquidGlass?.enabled?.()))}</div>
    <div class="scard"><h2>${icon('layers', 15)} Ruhigeres Design (Test)</h2>
      ${srow(Tx('Feinere Ränder'), Tx('Dünnere, schwächere Rahmen um Karten, Knöpfe und Leisten.'), sswitch('set-thin', cleanOn('thin')))}</div>
    <div class="scard"><h2>${icon('star', 15)} Farbthema</h2>
      <div class="swatches themes big" id="themes">${Object.entries(THEMES).map(([k, [a, b]]) => `<i data-act="theme" data-id="${k}" class="${themeOf(curTheme()) === k ? 'on' : ''} ${PLUS_THEMES[k] ? 'plus' : ''}" style="background:linear-gradient(120deg,${a},${b})" title="${THEME_NAMES[k] || k}${PLUS_THEMES[k] ? ' (Aurora+)' : ''}"><em>${THEME_NAMES[k] || k}</em>${PLUS_THEMES[k] ? `<s>${icon('aplus', 11)}</s>` : ''}</i>`).join('')}</div></div>
    <div class="scard"><h2>${icon('user', 15)} Skin auf der Startseite</h2>
      <p class="sub" style="margin-bottom:12px;font-size:13px">Offline-Accounts haben keinen eigenen Skin. Hier wählst du, welcher Skin auf der Startseite angezeigt wird.</p>
      <div class="row" style="flex-wrap:nowrap"><input type="text" id="skinname" placeholder="Minecraft-Name (leer = Account-Name)" value="${esc(lsGet('aurora-skin-name') || '')}" style="flex:1"><button class="btn" data-act="skin-name">Übernehmen</button></div>
      <div class="row" style="margin-top:10px"><label class="btn sm" style="cursor:pointer">${icon('upload', 14)} PNG-Datei wählen<input type="file" id="skinfile" accept="image/png" hidden></label><button class="btn sm ghost" data-act="skin-reset">Zurücksetzen</button></div></div>
    <div class="scard"><h2>${icon('bolt', 15)} Start</h2>
      ${srow(Tx('Startanimation'), Tx('Die kurze Animation beim Öffnen des Launchers.'), sswitch('set-splash', lsGet('aurora-splash') !== 'off'))}
      ${srow(Tx('Sound der Startanimation'), Tx('Spielt einen Klang zur Animation.'), sswitch('set-splash-sound', lsGet('aurora-splash-sound') !== 'off'))}</div>`;
  }
  if (tab === 'lang') {
    const cur = st.lang || 'auto';
    const opt = (v, flag, name, sub) => `<button class="lang-opt ${cur === v ? 'on' : ''}" data-act="set-lang" data-id="${v}"><em>${flag}</em><span><b>${name}</b><i>${sub}</i></span>${cur === v ? icon('check', 18) : ''}</button>`;
    const now = Tx.lang === 'en' ? 'English' : 'Deutsch';
    return `<div class="scard"><h2>${icon('globe', 15)} ${Tx.lang === 'en' ? 'Language' : 'Sprache'}</h2>
      <p class="sub" style="margin-bottom:12px;font-size:13px">${Tx('Gilt für den Launcher und für Meldungen vom Aurora Hub. Im Spiel richtet sich Aurora Boost nach der Minecraft-Sprache.')}</p>
      <div class="lang-list">${opt('auto', icon('globe', 18), Tx('Automatisch'), Tx`Nach dem Land deiner IP-Adresse${st.langCountry ? ` (${esc(st.langCountry)})` : ''} · aktuell ${now}`)}${opt('de', 'DE', 'Deutsch', 'German')}${opt('en', 'EN', 'English', 'Englisch')}</div>
      <p class="sub" style="margin-top:12px;font-size:12px">${Tx('Für die automatische Erkennung fragt Aurora beim Start nur das Land deiner Verbindung ab (Cloudflare). Wählst du eine feste Sprache, entfällt die Abfrage.')}</p></div>`;
  }
  if (tab === 'launcher') setTimeout(dcOverlayStatus, 30);
  if (tab === 'launcher') return Tx`<div class="scard"><h2>${icon('settings', 15)} Verhalten</h2>
      ${srow(Tx('Beim Spielstart minimieren'), Tx('Der Launcher geht in die Taskleiste, sobald Minecraft startet.'), sswitch('set-min', st.minimizeOnLaunch))}
      ${srow(Tx('Zeitmaschine'), Tx('Sichert Mods, Packs und deren Einstellungen automatisch, bevor sich ein Profil ändert. Zurück geht es im Profil unter „Zeitmaschine“.'), sswitch('set-time', st.timeMachine !== false))}
      ${srow(Tx('Neben der Uhr weiterlaufen'), Tx('Beim Schließen bleibt Aurora als Symbol neben der Uhr. Per Rechtsklick startest oder beendest du Spiele und siehst, welche Freunde online sind.'), sswitch('set-tray', st.tray ?? S.sys?.platform !== 'linux'))}
      ${srow(Tx('Konsole beim Start'), Tx('Öffnet beim Spielstart die Konsole als große Glas-Karte im Launcher.'), sswitch('set-conwin', st.consoleWindow !== false))}
      ${srow(Tx('Aurora Boost automatisch installieren'), Tx('Neue Profile bekommen den Mod mit HUD, Minimap und Cosmetics.'), sswitch('set-automod', st.autoInstallMod !== false))}
      ${srow(Tx('Einstellungen für alle Profile'), Tx('Was du in einem Profil einstellst, übernehmen beim nächsten Start alle anderen Profile auch.'), sswitch('set-sync', st.syncSettings === true))}
      ${st.syncSettings === true ? srow(Tx('Was wird geteilt?'), `${Tx('Mod-Konfigs passen nicht immer zwischen verschiedenen Minecraft-Versionen.')}<span class="row" style="flex-wrap:wrap;gap:6px;margin-top:10px">${SYNC_CATS.map(([id, label]) => `<button class="chip ${syncCatsOf(st).includes(id) ? 'on' : ''}" data-act="set-synccat" data-id="${id}">${label}</button>`).join('')}</span>`, '') : ''}
      ${srow(Tx('Performance-Mods für neue Profile'), Tx('Neue Fabric- und Quilt-Profile bekommen beim ersten Start automatisch Sodium, Lithium und weitere FPS-Mods.'), sswitch('set-autoperf', st.autoPerf !== false))}
      ${srow(Tx('Discord-Status'), Tx('Zeigt „Aurora Client“ als gespieltes Spiel an.'), sswitch('set-discord', st.discord !== false))}
      ${srow(Tx('Aktivität verbergen'), Tx('Freunde und Discord sehen nicht, was du spielst oder auf welchem Server du bist. Geöffnete Welten sind dann ebenfalls für Freunde unsichtbar.'), sswitch('set-hide', !!st.hideActivity))}</div>
    <div class="scard"><h2>${icon('chat', 15)} Discord-Overlay</h2>
      ${srow(Tx('Discord-Overlay im Spiel'), Tx('Zeigt im Spiel, wer mit dir im Discord-Sprachkanal ist und wer gerade spricht. Ein- und ausblenden mit einer eigenen Taste.'), sswitch('set-dcoverlay', st.discordOverlay !== false))}
      <div class="srow"><div class="si"><b>${Tx('Verbindung')}</b><span id="dc-ov-status">${Tx('Prüfe …')}</span></div><div class="sc"><span class="row" style="flex-wrap:nowrap"><button class="btn sm" data-act="dc-connect">${icon('chat', 14)} ${Tx('Verbinden')}</button><button class="btn sm ghost" data-act="dc-disconnect">${Tx('Trennen')}</button></span></div></div>
      <p class="sub" style="font-size:12px;margin-top:6px">${Tx('Klick auf Verbinden und bestätige die Anfrage in Discord. Dafür musst du mit dem Aurora Hub verbunden sein.')}</p></div>
    <div class="scard"><h2>${icon('bolt', 15)} Arbeitsspeicher</h2>
      ${srow(Tx('Standard-RAM neuer Profile'), Tx('Gilt nur für neu erstellte Profile.'), `<span class="row" style="flex-wrap:nowrap"><input type="range" id="defram" min="1024" max="16384" step="512" value="${st.defaultRam}" style="width:190px"><b id="deframv" class="ramv">${gb(st.defaultRam)}</b></span>`)}</div>
    <div class="scard"><h2>${icon('refresh', 15)} Updates & Daten</h2>
      ${srow(`Version ${esc(S.appVersion || '')}`, Tx('Aurora sucht beim Start automatisch nach Updates.'), Tx`<button class="btn sm" data-act="check-update">${icon('refresh', 15)} Jetzt suchen</button>`)}
      ${srow(Tx('Datenordner'), Tx('Profile, Mods, Screenshots und Einstellungen.'), Tx`<button class="btn sm" data-act="open-data">${icon('folder', 15)} Öffnen</button>`)}</div>`;
  if (tab === 'online') return `<div class="scard"><h2>${icon('globe', 15)} Online</h2>
      ${srow(Tx('Freunde & Aurora-Logo'), Tx('Verbindung zum Aurora Hub: Freunde, Sprachchat, Cosmetics und AuroraCoins.'), sswitch('set-hub', st.hub !== false))}</div>
    <div class="scard"><h2>${icon('play', 15)} Clips</h2>
      ${srow(Tx('Clips aufnehmen'), Tx('Speichert per Hotkey die letzten 30 bis 60 Sekunden. Das kostet etwas FPS.'), sswitch('set-clips', st.clips))}</div>`;
  if (tab === 'creator') return Tx`<div class="scard"><h2>${icon('play', 15)} Creator-Modus (Twitch)</h2>
      <p class="sub" style="margin-bottom:14px;font-size:13px">Dein Stream-Chat steuert das Spiel: Zuschauer schreiben Befehle (<code>!chickens 5</code>, <code>!shake</code>, <code>!spin</code>, <code>!rain</code>, <code>!speed</code> …) oder stimmen mit 1, 2 oder 3 ab. Mit <code>!holo Text</code> erscheint eine Chat-Nachricht als Hologramm. Aurora liest nur mit, ohne Login. Welt-Effekte wie Hühner oder Wetter gibt es nur in deiner eigenen Welt, nicht auf fremden Servern.</p>
      ${srow(Tx('Creator-Modus aktiv'), Tx('Gilt im Spiel sofort.'), sswitch('stream-toggle', sm.enabled))}
      ${srow(Tx('Twitch-Kanal'), Tx('Der Kanal, dessen Chat mitgelesen wird.'), Tx`<input type="text" id="st-ch" placeholder="dein_kanalname" value="${esc(sm.channel || '')}" style="width:220px">`)}
      ${srow(Tx('Modus'), Tx('Befehle direkt ausführen oder per Abstimmung entscheiden.'), Tx`<div class="seg"><button class="${sm.mode === 'vote' ? '' : 'on'}" data-act="stream-mode" data-id="commands">Befehle</button><button class="${sm.mode === 'vote' ? 'on' : ''}" data-act="stream-mode" data-id="vote">Abstimmung</button></div>`)}
      ${srow(Tx('Pause pro Befehl'), Tx('In Sekunden.'), `<input type="number" id="st-cd" min="3" max="300" value="${sm.cooldown || 15}" style="width:90px">`)}
      ${srow(Tx('Abstimmung alle'), Tx('In Sekunden.'), `<input type="number" id="st-iv" min="15" max="600" value="${sm.interval || 45}" style="width:90px">`)}</div>`;
  if (tab === 'help') return Tx`<div class="scard"><h2>${icon('chat', 15)} Kontakt</h2>
      <p class="sub" style="margin-bottom:6px;font-size:13px">Fehler gefunden, Idee, Frage oder etwas kaputt? Schreib mir direkt, ich antworte so schnell ich kann.</p>
      ${srow(Tx('Discord-Server'), Tx('Neuigkeiten, Hilfe, Codes und andere Aurora-Spieler.'), dcBtn())}
      ${srow('Discord', Tx('Schick mir eine Direktnachricht.'), Tx`<b class="mono">ItzPhenix</b><button class="btn sm" data-act="copy-text" data-text="ItzPhenix">${icon('copy', 14)} Kopieren</button>`)}
      ${srow(Tx('E-Mail'), Tx('Am besten mit Beschreibung und, falls vorhanden, dem Log.'), Tx`<b class="mono">itzphenix@irgendwas.net</b><button class="btn sm" data-act="copy-text" data-text="itzphenix@irgendwas.net">${icon('copy', 14)} Kopieren</button><button class="btn sm pri" data-act="open-mail">${icon('send', 14)} Mail schreiben</button>`)}</div>
    <div class="scard"><h2>${icon('wrench', 15)} Bei Problemen</h2>
      ${srow(Tx('Daten für die Fehlersuche'), Tx`Version ${esc(S.appVersion || '?')} · ${esc(String(S.sys?.cpus || '?'))} Threads · ${gb(Math.round((S.sys?.ram || 0) / 2 ** 20))} RAM. Häufig hilft es, wenn du diese Zeile mitschickst.`, Tx`<button class="btn sm" data-act="copy-text" data-text="${esc(Tx`Aurora Client ${S.appVersion || '?'} · ${S.sys?.cpus || '?'} Threads · ${gb(Math.round((S.sys?.ram || 0) / 2 ** 20))} RAM`)}">${icon('copy', 14)} Kopieren</button>`)}
      ${srow(Tx('Datenordner öffnen'), Tx('Dort liegen Profile, Logs und Crash-Berichte der Instanzen.'), Tx`<button class="btn sm" data-act="open-data">${icon('folder', 15)} Öffnen</button>`)}
      ${srow(Tx('Spiel stürzt ab?'), Tx('Der Crash-Doktor erkennt häufige Ursachen automatisch und bietet nach einem Absturz eine Lösung an.'), '')}</div>
    <div class="scard"><h2>${DC_SVG(15)} Hinweise</h2>
      ${srow(Tx('An den Discord-Server erinnern'), Tx('Zeigt ab und zu einen kleinen Hinweis, solange du noch nicht beigetreten bist.'), sswitch('dc-toggle', !dcState().off))}</div>`;
  if (tab === 'codes') return Tx`<div class="scard"><h2>${icon('aplus', 15)} Code einlösen</h2>${redeemRow()}</div>
    <div class="scard">${srow(Tx('Du suchst einen Code?'), Tx('Codes, zum Beispiel für exklusive Capes, gibt es auf unserem Discord-Server.'), dcBtn())}</div>`;
  return `<div class="scard about"><img src="assets/logo.png" alt=""><div><h3>Aurora Client</h3><p class="sub">Version ${esc(S.appVersion || '')} · by ItzPhenix</p><p style="margin-top:10px">${ccBadge()}</p></div></div>
    <div class="scard legal"><h2>${Tx('Rechtliches')}</h2>
      <p class="sub">${Tx('Aurora Client ist ein inoffizielles Fan-Projekt von ItzPhenix. Kein offizielles Minecraft-Produkt, nicht von Mojang oder Microsoft genehmigt und nicht mit ihnen verbunden. „Minecraft“ ist eine Marke von Mojang AB.')}</p>
      <p class="sub">${Tx('Spieldateien, Bibliotheken und Ressourcen lädt dein Rechner beim Start direkt von den Servern von Mojang und Microsoft. Aurora Client verteilt keine Minecraft-Dateien. Du brauchst Minecraft: Java Edition auf deinem Microsoft-Konto.')}</p>
      <div class="links"><a class="btn sm" href="https://www.minecraft.net/eula" target="_blank">${Tx('Minecraft-EULA')}</a><a class="btn sm" href="https://www.minecraft.net/usage-guidelines" target="_blank">${Tx('Nutzungsrichtlinien')}</a><a class="btn sm" href="https://github.com/ItzPhenix/AuroraClient" target="_blank">${Tx('Quellcode & Lizenz (GPL-3.0)')}</a></div></div>
    <div class="scard"><h2>${icon('server', 15)} System</h2>
      ${srow(Tx('Arbeitsspeicher'), Tx('Gesamter Rechner-RAM.'), `<b>${gb(Math.round(S.sys.ram / 2 ** 20))}</b>`)}
      ${srow(Tx('Prozessor'), Tx('Verfügbare Threads.'), Tx`<b>${S.sys.cpus} Threads</b>`)}</div>`;
}
const ccBadge = () => `<span class="cc-badge"><img src="assets/logo-64.png" alt=""><span><b>CUSTOM CLIENT</b><small>${Tx('Kein offizielles Minecraft-Produkt')}</small></span></span>`;
const MODE_SVG = (d) => `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${d}</svg>`;
const MOON_SVG = MODE_SVG('<path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z"/>');
const SUN_SVG = MODE_SVG('<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/>');
function quickSettings(labels = false) {
  const lang = S.settings.lang || 'auto';
  const tgl = (cls, act, value, opts) => `<div class="tgl ${cls}" style="--n:${opts.length};--i:${Math.max(0, opts.findIndex((o) => o[0] === value))}">${opts.map(([id, inner, title]) => `<button class="${id === value ? 'on' : ''}" data-act="${act}" data-id="${id}" title="${title}" aria-label="${title}">${inner}</button>`).join('')}</div>`;
  const row = (label, ctrl) => (labels ? `<div class="qs-row"><span>${label}</span>${ctrl}</div>` : ctrl);
  return `<div class="quickset">
    ${row(Tx('Design'), tgl('qs-mode', 'set-mode', lightMode() ? 'light' : 'dark', [['dark', MOON_SVG, Tx('Dunkles Design')], ['light', SUN_SVG, Tx('Helles Design')]]))}
    ${row(Tx('Sprache'), tgl('qs-lang', 'set-lang', lang, [['auto', 'Auto', Tx('Automatisch')], ['de', 'DE', 'Deutsch'], ['en', 'EN', 'English']]))}
  </div>`;
}
function vSettings() {
  return Tx`
  <div class="head"><div><h1>Einstellungen</h1><p class="sub">Accounts, Design und Launcher-Verhalten.</p></div>${quickSettings()}</div>
  <div class="set-layout">
    <nav class="set-nav">${SET_TABS.map(([id, label, ic]) => `<button class="${SET.tab === id ? 'on' : ''}" data-act="set-tab" data-id="${id}">${icon(ic, 18)}<span>${label}</span></button>`).join('')}</nav>
    <div class="set-body" id="setbody">${setSection(SET.tab)}</div>
  </div>`;
}

function renderScore(inst) {
  const p = cur();
  const has = (...n) => inst.some((m) => m.type === 'mod' && m.enabled && n.some((x) => m.title.toLowerCase().includes(x)));
  const o = OP.opts;
  const checks = [
    [Tx('Sodium (Render-Engine)'), has('sodium'), 25],
    [Tx('Lithium (Spiellogik)'), has('lithium'), 15],
    ['FerriteCore / ModernFix (RAM)', has('ferritecore', 'modernfix'), 10],
    ['ImmediatelyFast / Entity Culling', has('immediatelyfast', 'entity culling'), 10],
    [Tx('Optimierte JVM-Flags'), p.jvmPreset === 'performance', 15],
    [Tx('Sinnvoller RAM (3 bis 8 GB)'), p.ram >= 3072 && p.ram <= 8192, 10],
    [Tx('VSync aus'), o.enableVsync !== 'true', 5],
    [Tx('Renderdistanz ≤ 16'), +(o.renderDistance ?? 12) <= 16, 5],
    [Tx('Grafik: Schnell'), (o.graphicsMode ?? '0') === '0', 5],
  ];
  const score = checks.reduce((s, [, ok, w]) => s + (ok ? w : 0), 0);
  const C = 2 * Math.PI * 54;
  const el = $('#score');
  if (!el) return;
  el.innerHTML = Tx`<div class="ring"><svg width="130" height="130" viewBox="0 0 130 130"><defs><linearGradient id="rg"><stop offset="0" stop-color="var(--a1)"/><stop offset="1" stop-color="var(--a2)"/></linearGradient></defs><circle class="bgc" cx="65" cy="65" r="54"/><circle class="fg" cx="65" cy="65" r="54" stroke-dasharray="${C}" stroke-dashoffset="${C}" id="ringfg"/></svg><b>${score}</b></div>
    <div style="flex:1"><h3 style="margin-bottom:2px">Performance-Score</h3><p class="sub" style="margin-bottom:14px">${score >= 85 ? Tx('Perfekt eingestellt, mehr geht nicht.') : score >= 55 ? Tx('Solide, aber da ist noch Luft nach oben.') : Tx('Da geht noch viel. Probier mal ein Preset.')}</p>
    <div class="checks">${checks.map(([l, ok]) => `<div class="chk ${ok ? 'ok' : ''}"><i>${ok ? icon('check', 12) : ''}</i>${l}</div>`).join('')}</div></div>`;
  requestAnimationFrame(() => requestAnimationFrame(() => { const r = $('#ringfg'); if (r) r.style.strokeDashoffset = C * (1 - score / 100); }));
}

let LB = { i: 0 };
function lightboxHtml() {
  const list = G.view; const s = list[LB.i]; if (!s) return '';
  const nm = esc(s.name);
  return Tx`<div class="lightbox lb2"><div class="lb-stage"><button class="lb-nav l" data-act="lb-prev" ${LB.i <= 0 ? 'disabled' : ''}>${icon('chevron', 22)}</button><img src="${s.url}" alt=""><button class="lb-nav r" data-act="lb-next" ${LB.i >= list.length - 1 ? 'disabled' : ''}>${icon('chevron', 22)}</button></div>
    <div class="lb-info"><div><b>${new Date(s.mtime).toLocaleString(Tx.locale, { dateStyle: 'full', timeStyle: 'short' })}</b><span class="sub">${nm}${s.size ? ' · ' + fmtBytes(s.size) : ''} · ${LB.i + 1} / ${list.length}</span></div>
    <span class="row"><button class="btn sm" data-act="shot-edit" data-name="${nm}">${icon('edit', 14)} Bearbeiten</button><button class="btn sm" data-act="shot-copy" data-name="${nm}">${icon('copy', 14)} Kopieren</button><button class="btn sm" data-act="shot-open" data-name="${nm}">${icon('folder', 14)} Öffnen</button><button class="btn sm" data-act="shot-send" data-name="${nm}">${icon('send', 14)} An Freund</button>${isPlus() ? `<button class="btn sm" data-act="cloud-link" data-pid="${esc(cur().id)}" data-name="${nm}" title="${Tx('Öffentlicher Link über die AuroraCloud')}">${icon('cloud', 14)} ${Tx('Link')}</button>` : ''}<button class="btn sm danger" data-act="shot-del" data-name="${nm}">${icon('trash', 14)} Löschen</button><button class="btn sm pri" id="shot-x">Schließen</button></span></div></div>`;
}
function lbRedraw() {
  const d = $('#modal .dialog'); if (!d || !d.querySelector('.lb2')) return;
  d.innerHTML = lightboxHtml(); $('#shot-x').onclick = closeModal;
}
function lbStep(n) { const to = LB.i + n; if (to < 0 || to >= G.view.length) return; LB.i = to; lbRedraw(); }
async function openShot(name) {
  if (!G.view.some((x) => x.name === name)) { G.view = await api('screens:list', cur().id, 1000).catch(() => []); }
  LB.i = Math.max(0, G.view.findIndex((x) => x.name === name));
  if (!G.view.length) return;
  openModal(lightboxHtml());
  $('.dialog').classList.add('wide', 'lbd');
  $('#shot-x').onclick = closeModal;
}
document.addEventListener('keydown', (e) => { if (!$('#modal .lb2')) return; if (e.key === 'ArrowLeft') lbStep(-1); else if (e.key === 'ArrowRight') lbStep(1); });

async function profileDialog(id) {
  if (!S.versions) S.versions = await guard(() => api('versions'));
  if (!S.versions) return;
  const p = id ? S.profiles.find((x) => x.id === id) : { name: '', mc: S.versions.latest.release, loader: 'fabric', ram: S.settings.defaultRam, jvmPreset: 'performance', jvmArgs: '', width: 0, height: 0, javaPath: '', color: COLORS[S.profiles.length % COLORS.length] };
  const st = { ...p };
  const fill = (snap) => {
    const list = S.versions.versions.filter((v) => v.type === 'release' || (snap && v.type === 'snapshot'));
    $('#pf-mc').innerHTML = list.map((v) => `<option value="${v.id}" ${v.id === st.mc ? 'selected' : ''}>${v.id}${v.type === 'snapshot' ? ' (Snapshot)' : ''}</option>`).join('');
  };
  const maxRam = Math.max(4096, Math.floor(S.sys.ram / 2 ** 20 * .75 / 512) * 512);
  openModal(Tx`<div class="pfx" style="--c:${st.color}">
    <aside class="pfx-side">
      <div class="pfx-prev"><span class="ptile pfx-tile" id="pf-tile"></span><b id="pf-pname">${esc(st.name || Tx('Neues Profil'))}</b><span class="sub" id="pf-psum"></span></div>
      <nav class="pfx-nav" id="pf-nav"><button data-s="pfs-general" class="on">${icon('layers', 16)} Allgemein</button><button data-s="pfs-perf">${icon('bolt', 16)} Leistung</button><button data-s="pfs-window">${icon('image', 16)} Fenster</button><button data-s="pfs-look">${icon('star', 16)} Aussehen</button></nav>
      <div class="pfx-foot"><button class="btn" id="pf-cancel">Abbrechen</button><button class="btn pri" id="pf-save">${id ? Tx('Speichern') : Tx('Erstellen')}</button></div>
    </aside>
    <div class="pfx-main" id="pf-main">
      <div class="pfx-head"><h1>${id ? Tx('Profil bearbeiten') : Tx('Neues Profil')}</h1><button class="btn ghost sm pfx-x" id="pf-x">${icon('x', 16)}</button></div>
      <section class="pfx-sec" id="pfs-general"><h2>Allgemein</h2>
        <div class="field"><label class="f">Name</label><input type="text" id="pf-name" value="${esc(st.name)}" placeholder="z. B. Survival 1.21"></div>
        <div class="grid g2"><div class="field"><label class="f">Minecraft-Version</label><select id="pf-mc"></select></div>
          <div class="field"><label class="f">&nbsp;</label><label class="row sub" style="padding:9px 0"><input type="checkbox" id="pf-snap"> Snapshots anzeigen</label></div></div>
        <div class="field"><label class="f">Mod-Loader</label><div class="seg" id="pf-loader">${Object.entries(LOADERS).filter(([k]) => HORIZON_UI || k !== 'horizon' || st.loader === 'horizon').map(([k, l]) => `<button data-v="${k}" class="${st.loader === k ? 'on' : ''}">${l}</button>`).join('')}</div></div>
        <div class="field" id="pf-hznote" style="display:none"><p class="sub">${Tx('Horizon ist ein eigenständiges Minecraft in Rust (Open Source, MIT) und läuft nur mit Minecraft 26.3. Java-Mods von Fabric, Forge oder NeoForge laufen darin nicht. Es ist kein offizielles Minecraft-Produkt und nicht von Mojang oder Microsoft genehmigt. Du brauchst Minecraft: Java Edition auf deinem Microsoft-Konto, die Dateien holt dein Rechner direkt von Mojang.')}</p></div>
        <div class="field" id="pf-lvf"><label class="f">Loader-Version</label><select id="pf-lv"><option value="">Automatisch (empfohlen)</option></select></div>
      </section>
      <section class="pfx-sec" id="pfs-perf"><h2>Leistung</h2>
        <div class="field"><label class="f">Arbeitsspeicher: <b id="pf-ramv">${gb(st.ram)}</b></label><input type="range" id="pf-ram" min="1024" max="${maxRam}" step="512" value="${st.ram}"></div>
        <div class="grid g2"><div class="field"><label class="f">JVM-Profil</label><select id="pf-jvm"><option value="performance">Performance</option><option value="default">Standard</option><option value="lowmem">Sparsam</option></select></div>
          <div class="field"><label class="f">Java-Version</label><select id="pf-jmode"><option value="">Automatisch (schnellste passende)</option><option value="mojang">Standard von Mojang</option></select></div></div>
        <div class="field"><label class="f">Eigener Java-Pfad (kannst du leer lassen, dann lädt Aurora Java selbst)</label><input type="text" id="pf-java" value="${esc(st.javaPath)}" placeholder="C:\\Program Files\\Java\\…\\javaw.exe"></div>
        <div class="field"><label class="f">Zusätzliche JVM-Argumente</label><input type="text" id="pf-args" value="${esc(st.jvmArgs)}" placeholder="-Dfoo=bar"></div>
      </section>
      <section class="pfx-sec" id="pfs-window"><h2>Fenster</h2>
        <div class="field"><label class="f">Fenstergröße (leer = Standard)</label><div class="row" style="flex-wrap:nowrap;max-width:420px"><input type="number" id="pf-w" placeholder="Breite" value="${st.width || ''}"><input type="number" id="pf-h" placeholder="Höhe" value="${st.height || ''}"></div></div>
      </section>
      <section class="pfx-sec" id="pfs-look"><h2>Aussehen</h2>
        <div class="field"><label class="f">Symbol</label><div class="ipick" id="pf-icons"></div></div>
        <div class="field"><label class="f">Farbe</label><div class="swatches" id="pf-colors">${COLORS.map((c) => `<i style="background:${c}" data-c="${c}" class="${st.color === c ? 'on' : ''}"></i>`).join('')}</div></div>
      </section>
    </div>
  </div>`);
  $('#modal .dialog').classList.add('sheet');
  $('#pf-jmode').value = st.javaMode === 'mojang' ? 'mojang' : '';
  const summary = () => {
    $('#pf-pname').textContent = $('#pf-name').value.trim() || Tx('Neues Profil');
    $('#pf-psum').textContent = `${LOADERS[st.loader] || st.loader} ${$('#pf-mc').value || st.mc} · ${gb(+$('#pf-ram').value)}`;
    $('#pf-tile').innerHTML = profGlyph({ ...st, name: $('#pf-name').value.trim() || '?' }, 34);
    $('.pfx').style.setProperty('--c', st.color);
  };
  $('#pf-x').onclick = closeModal;
  $('#pf-nav').onclick = (e) => { const b = e.target.closest('button'); if (!b) return; $(`#${b.dataset.s}`)?.scrollIntoView({ behavior: 'smooth', block: 'start' }); };
  $('#pf-main').addEventListener('scroll', () => {
    const top = $('#pf-main').getBoundingClientRect().top + 90;
    let curS = 'pfs-general';
    for (const sec of $$('.pfx-sec')) if (sec.getBoundingClientRect().top <= top) curS = sec.id;
    $$('#pf-nav button').forEach((x) => x.classList.toggle('on', x.dataset.s === curS));
  });
  $('#pf-main').addEventListener('input', summary);
  $('#pf-main').addEventListener('click', () => setTimeout(summary, 0));
  fill(false);
  let lvToken = 0;
  const refreshLv = async () => {
    const sel = $('#pf-lv');
    const token = ++lvToken;
    const loader = st.loader;
    const mc = $('#pf-mc').value;
    const hz = loader === 'horizon';
    $('#pf-hznote').style.display = hz ? '' : 'none';
    $('#pf-mc').disabled = hz;
    if (hz) { if (![...$('#pf-mc').options].some((o) => o.value === '26.3')) { const o = document.createElement('option'); o.value = '26.3'; o.textContent = '26.3'; $('#pf-mc').append(o); } $('#pf-mc').value = '26.3'; st.mc = '26.3'; }
    $('#pf-lvf').style.display = loader === 'vanilla' || hz ? 'none' : '';
    if (loader === 'vanilla' || hz) { st.loaderVersion = null; return; }
    const keep = st.loaderVersion || '';
    sel.innerHTML = Tx('<option value="">Automatisch (empfohlen)</option>') + (keep ? `<option value="${esc(keep)}" selected>${esc(keep)}</option>` : '');
    sel.disabled = true;
    let list = [];
    try { list = await api('loader-versions', loader, mc); } catch (e) { list = []; }
    if (token !== lvToken) return;
    sel.innerHTML = Tx('<option value="">Automatisch (empfohlen)</option>') + (keep && !list.some((v) => v.version === keep) ? `<option value="${esc(keep)}">${esc(keep)}</option>` : '')
      + list.map((v) => `<option value="${esc(v.version)}">${esc(v.version)}${v.recommended ? Tx(' (empfohlen)') : v.stable === false ? ' (Beta)' : ''}</option>`).join('');
    sel.value = keep;
    sel.disabled = false;
    if (sel.value !== keep) { sel.value = ''; st.loaderVersion = null; }
  };
  $('#pf-lv').onchange = (e) => { st.loaderVersion = e.target.value || null; };
  $('#pf-mc').onchange = () => { st.loaderVersion = null; refreshLv(); };
  refreshLv();
  $('#pf-jvm').value = st.jvmPreset;
  $('#pf-snap').onchange = (e) => fill(e.target.checked);
  $('#pf-ram').oninput = (e) => { $('#pf-ramv').textContent = gb(+e.target.value); };
  $('#pf-loader').onclick = (e) => { const b = e.target.closest('button'); if (!b) return; st.loader = b.dataset.v; st.loaderVersion = null; $$('#pf-loader button').forEach((x) => x.classList.toggle('on', x === b)); refreshLv(); };
  $('#pf-colors').onclick = (e) => { const i = e.target.closest('i'); if (!i) return; st.color = i.dataset.c; $$('#pf-colors i').forEach((x) => x.classList.toggle('on', x === i)); };
  const drawIcons = () => {
    const none = !st.icon;
    $('#pf-icons').innerHTML = Tx`<div class="io ${none ? 'on' : ''}" data-i="" title="Anfangsbuchstabe">${esc((($('#pf-name')?.value || st.name || '?')[0] || '?').toUpperCase())}</div>`
      + ICON_PRESETS.map((n) => `<div class="io ${st.icon === 'p:' + n ? 'on' : ''}" data-i="p:${n}">${icon(n, 22)}</div>`).join('')
      + PLUS_ICONS.map((n) => `<div class="io plus ${st.icon === 'p:' + n ? 'on' : ''}" data-i="p:${n}" title="Aurora+">${icon(n, 22)}</div>`).join('')
      + (st.icon?.startsWith('data:') ? `<div class="io on" data-i="${esc(st.icon)}"><img src="${esc(st.icon)}" alt=""></div>` : '')
      + Tx`<button class="btn sm" id="pf-iconup">${icon('image', 15)} Eigenes Bild …</button>`;
    $('#pf-iconup').onclick = async () => { const d = await pickIconImage(); if (d) { st.icon = d; drawIcons(); } };
  };
  drawIcons();
  $('#pf-icons').onclick = (e) => { const o = e.target.closest('.io'); if (!o) return; if (o.classList.contains('plus') && !isPlus()) return toast(Tx('Dieses Symbol gibt es nur mit Aurora+.')); st.icon = o.dataset.i; drawIcons(); };
  $('#pf-name').oninput = () => { if (!st.icon) drawIcons(); };
  $('#pf-cancel').onclick = closeModal;
  summary();
  $('#pf-save').onclick = async () => {
    const out = { ...st, loaderVersion: st.loader === 'vanilla' || st.loader === 'horizon' ? null : ($('#pf-lv').value || null), id: p.id, name: $('#pf-name').value.trim(), mc: $('#pf-mc').value, ram: +$('#pf-ram').value, jvmPreset: $('#pf-jvm').value, jvmArgs: $('#pf-args').value.trim(), width: +$('#pf-w').value || 0, height: +$('#pf-h').value || 0, javaPath: $('#pf-java').value.trim(), javaMode: $('#pf-jmode').value || '' };
    const nid = await guard(() => api('profile:save', out));
    if (!nid) return;
    if (!id) await api('profile:select', nid);
    closeModal();
    await reload();
    go(S.view);
  };
}

const UPD_STEPS = [['download', Tx('Update herunterladen')], ['verify', Tx('Prüfen und entpacken')], ['install', Tx('Dateien installieren')], ['restart', Tx('Aurora Client neu starten')]];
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
  const html = Tx`<div class="updlg"><div class="mark" style="margin:0 auto 14px">${icon('download', 26)}</div><h1 style="text-align:center">Aurora Client wird aktualisiert</h1><p class="sub" style="text-align:center">${esc(S.appVersion || '')} → ${esc(ver)}</p>
    <div class="pbar on" style="margin:18px 0"><i style="width:${pct}%"></i></div><div class="usteps">${steps}</div>
    <p class="sub" style="text-align:center;margin-top:16px;font-size:12.5px">${u.phase === 'restart' ? Tx('Gleich geht es weiter …') : Tx('Bitte das Fenster nicht schließen. Danach startet alles von selbst neu.')}</p></div>`;
  const dlg = $('#modal .dialog');
  if (dlg && dlg.querySelector('.updlg')) dlg.innerHTML = html; else openModal(html);
}
function updateBanner() {
  const u = S.update;
  if (!u?.available) return '';
  const l = u.latest;
  const info = S.updating
    ? `<b>${S.updating.restart ? Tx('Starte neu …') : Tx`Lade Update ${esc(l.version)} …`}</b><div class="pbar" id="upbar"><i style="width:${S.updating.pct}%"></i></div>`
    : Tx`<b>Update ${esc(l.version)} verfügbar</b><span>${esc(((Tx.lang === 'en' && l.changelog_en) || l.changelog || [])[0] || Tx('Neue Version'))}</span>`;
  return `<div class="update">${icon('download', 22)}<div class="info">${info}</div>${S.updating ? '' : Tx`<button class="btn pri" data-act="do-update">Jetzt aktualisieren</button>`}</div>`;
}
async function checkUpdate(manual) {
  try {
    S.update = await api('update:check');
    if (S.update.available) {
      if (manual) toast(Tx`Update ${S.update.latest.version} verfügbar`, 'ok');
      if (S.view === 'home' && $('#updatebox')) $('#updatebox').innerHTML = updateBanner();
    } else if (manual) toast(Tx('Du nutzt die neueste Version'), 'ok');
  } catch (e) { if (manual) toast(Tx('Update-Prüfung fehlgeschlagen: ') + e.message, 'err'); }
}


function hubStatusPill() {
  const h = S.hub;
  if (h.status === 'online') return Tx`<span class="pill good">${icon('check', 13)} Verbunden${h.verified ? '' : Tx(' (ohne Microsoft-Konto)')}</span>`;
  if (h.status === 'connecting') return Tx`<span class="pill">${spinner()} Verbinde</span>`;
  if (h.status === 'error') return `<span class="pill bad">${esc(h.error || Tx('Fehler'))}</span>`;
  return `<span class="pill">Offline</span>`;
}
function friendActivity(f) {
  if (f.hosting) return Tx`<span class="dot on"></span>Welt „${esc(f.hosting.world)}“ ist offen (${f.hosting.players}/${f.hosting.max})`;
  if (f.ingame) return Tx`<span class="dot on"></span>Im Spiel${f.server ? Tx(' auf ') + esc(f.server) : ''}`;
  if (f.online) return Tx`<span class="dot on"></span>Im Launcher`;
  return `<span class="dot"></span>Offline`;
}
const FR = { q: '' };
const frHead = (name, size = 48) => `<img class="fhead" src="https://minotar.net/helm/${encodeURIComponent(name)}/${size}" alt="">`;
const frReady = () => !!account() && S.settings.hub !== false;
const frRank = (f) => (f.hosting ? 0 : f.ingame ? 1 : f.online ? 2 : 3);
function friendRow(f) {
  const joined = S.hub.joined.find((j) => j.key === f.name.toLowerCase());
  const state = f.hosting || f.ingame ? 'play' : f.online ? 'on' : '';
  return Tx`<div class="fr-row ${f.online ? '' : 'off'}"><div class="fwrap">${frHead(f.name)}<i class="fdot ${state}"></i></div>
    <div class="info"><b>${esc(f.name)}</b><span>${friendActivity(f)}</span></div>
    ${joined ? Tx`<span class="pill acc" title="Lokaler Eingang">127.0.0.1:${joined.port}</span>` : ''}
    ${f.hosting ? Tx`<button class="btn sm pri" data-act="fr-join" data-name="${esc(f.name)}">${icon('globe', 15)} Welt beitreten</button>` : ''}
    ${f.server && !f.hosting ? Tx`<button class="btn sm" data-act="play" data-addr="${esc(f.server)}">${icon('play', 14)} Nachspielen</button>` : ''}
    <button class="btn sm fr-icon ${f.unread ? 'pri' : 'ghost'}" data-act="fr-chat" data-name="${esc(f.name)}" title="Chat">${icon('chat', 16)}${f.unread ? `<b class="badge">${f.unread}</b>` : ''}</button>
    <button class="btn sm fr-icon ghost" data-act="fr-more" data-name="${esc(f.name)}" title="Weitere Aktionen">⋯</button></div>`;
}
function friendsBody() {
  const h = S.hub;
  if (!account()) return Tx`<div class="empty">${icon('user', 40)}<p>Lege unter Setup einen Account an, um Freunde zu nutzen.</p></div>`;
  if (S.settings.hub === false) return Tx`<div class="empty">${icon('users', 40)}<p>Freunde sind in den Einstellungen ausgeschaltet.</p></div>`;
  const req = h.incoming.map((n) => Tx`<div class="fr-row">${frHead(n)}<div class="info"><b>${esc(n)}</b><span>möchte dein Freund sein</span></div><button class="btn sm pri" data-act="fr-accept" data-name="${esc(n)}">${icon('check', 15)} Annehmen</button><button class="btn sm fr-icon ghost" data-act="fr-decline" data-name="${esc(n)}" title="Ablehnen">${icon('x', 15)}</button></div>`).join('');
  const q = FR.q.trim().toLowerCase();
  const all = h.friends.filter((f) => !q || f.name.toLowerCase().includes(q)).sort((a, b) => frRank(a) - frRank(b) || a.name.localeCompare(b.name));
  const group = (title, list) => (list.length ? `<h2>${title} <span class="fr-count">${list.length}</span></h2><div class="card fr-list">${list.map(friendRow).join('')}</div>` : '');
  const empty = h.friends.length ? Tx`<div class="empty">${icon('search', 40)}<p>Kein Freund passt zur Suche.</p></div>` : Tx`<div class="empty">${icon('users', 40)}<p>Noch keine Freunde. Gib oben einen Namen ein.</p></div>`;
  return `${req ? `<h2>${Tx('Anfragen')} <span class="fr-count">${h.incoming.length}</span></h2><div class="card fr-list">${req}</div>` : ''}
    ${group('Online', all.filter((f) => f.online))}${group('Offline', all.filter((f) => !f.online))}${all.length ? '' : empty}
    ${h.outgoing.length ? Tx`<p class="sub keep fr-out">Offene Anfragen: ${h.outgoing.map((n) => `<span class="pill">${esc(n)}</span>`).join(' ')}</p>` : ''}`;
}
async function vFriends() {
  try { S.hub = await api('hub:state'); } catch {  }
  return Tx`<div class="head"><div><h1>Freunde</h1></div><div class="row" id="frstatus">${hubStatusPill()}</div></div>
  <div class="fr-layout">
    <div class="fr-main">
      <div class="fr-tools">
        <div class="search">${icon('search', 16)}<input type="search" id="frsearch" placeholder="Freunde durchsuchen …" value="${esc(FR.q)}"></div>
        <div class="fr-add"><input type="text" id="friendname" placeholder="Spielername hinzufügen" maxlength="16"><button class="btn pri" data-act="fr-add" title="Anfrage senden">${icon('plus', 16)}</button></div>
      </div>
      <div id="frbody">${friendsBody()}</div>
    </div>
    <aside class="fr-side"><div id="partybox">${partyHtml()}</div></aside>
  </div>`;
}
function afterFriends() {
  $('#frsearch')?.addEventListener('input', (e) => { FR.q = e.target.value; $('#frbody').innerHTML = friendsBody(); });
  $('#friendname')?.addEventListener('keydown', (e) => { if (e.key === 'Enter') actions['fr-add'](); });
  loadMics();
}
function refreshFriends() {
  renderSide();
  window.HomeGrid?.friends();
  if (S.view !== 'friends') return;
  const b = $('#frbody'); if (b) b.innerHTML = friendsBody();
  const st = $('#frstatus'); if (st) st.innerHTML = hubStatusPill();
  refreshParty();
}

function pickFriend(title, text) {
  return new Promise((resolve) => {
    const fl = (S.hub.friends || []).map((f) => `<button class="btn" style="width:100%;margin-bottom:8px;justify-content:flex-start" data-pick="${esc(f.name)}"><img class="fhead" style="width:24px;height:24px;border-radius:6px" src="https://minotar.net/helm/${encodeURIComponent(f.name)}/48" alt=""> ${esc(f.name)} <span class="sub">${f.online ? '· online' : ''}</span></button>`).join('');
    openModal(Tx`<h1>${esc(title)}</h1><p class="sub">${esc(text)}</p><div style="margin-top:14px;max-height:50vh;overflow:auto">${fl || Tx('<p class="sub">Du hast noch keine Freunde.</p>')}</div><div class="foot"><button class="btn" id="pf-c">Abbrechen</button></div>`);
    $('#pf-c').onclick = () => { closeModal(); resolve(null); };
    document.querySelectorAll('[data-pick]').forEach((b) => { b.onclick = () => { closeModal(); resolve(b.dataset.pick); }; });
  });
}

const ICE = { iceServers: [{ urls: ['stun:stun.l.google.com:19302', 'stun:stun1.l.google.com:19302'] }] };
const PARTY = { state: null, invite: null, voice: false, muted: false, deaf: false, stream: null, peers: new Map(), speaking: new Set(), ctx: null, timer: null };
const me = () => (account()?.name || S.hub?.name || '').toLowerCase();
const MICS = { list: [] };
const volumeOf = (key) => { const v = Number(lsGet('aurora-vol-' + key) ?? 100); return Number.isFinite(v) ? v : 100; };
async function loadMics() {
  try { MICS.list = (await navigator.mediaDevices.enumerateDevices()).filter((d) => d.kind === 'audioinput' && d.deviceId && d.deviceId !== 'default' && d.deviceId !== 'communications' && d.label); } catch { MICS.list = []; }
  refreshParty();
}
function partyHtml() {
  const p = PARTY.state;
  if (!frReady()) return '';
  const inv = PARTY.invite ? Tx`<div class="card fr-side-card fr-invite"><b>${esc(PARTY.invite.from)} lädt dich in eine Party ein</b><p class="sub keep fr-hint">Sprachchat und gemeinsam spielen</p><div class="fr-bar"><button class="btn sm pri" data-act="party-accept">Annehmen</button><button class="btn sm" data-act="party-decline">Ablehnen</button></div></div>` : '';
  if (!p || !p.id) return Tx`${inv}<div class="card fr-side-card fr-empty"><div class="fr-mark">${icon('users', 26)}</div><b>Party &amp; Sprachchat</b><p class="sub keep fr-hint">Redet miteinander und geht zusammen auf einen Server oder in eine Welt.</p><button class="btn pri" data-act="party-create">${icon('plus', 15)} Party erstellen</button></div>`;
  const leader = (p.leader || '').toLowerCase() === me();
  const rows = p.members.map((m) => {
    const key = m.name.toLowerCase();
    const self = key === me();
    const state = m.voice ? (m.voice.deaf ? Tx('Ton aus') : m.voice.muted ? Tx('Stumm') : Tx('Im Sprachchat')) : Tx('Nicht im Sprachchat');
    const mic = m.voice ? `<span class="vstate">${m.voice.deaf ? `<i class="off">${icon('headphones-off', 15)}</i>` : ''}<i class="${m.voice.muted ? 'off' : 'on'}">${icon(m.voice.muted ? 'mic-off' : 'mic', 15)}</i></span>` : '';
    const vol = PARTY.voice && m.voice && !self ? `<input type="range" class="pm-vol" data-vol="${esc(key)}" min="0" max="200" step="5" value="${volumeOf(key)}" title="${Tx('Lautstärke')}">` : '';
    return `<div class="pm ${m.voice ? '' : 'idle'}" data-pm="${esc(key)}">${frHead(m.name)}<div class="info"><b>${esc(m.name)}${m.name === p.leader ? ` <small>${Tx('Leiter')}</small>` : ''}</b><span>${state}</span></div>${mic}${leader && !self ? `<button class="btn sm ghost fr-icon" data-act="party-kick" data-name="${esc(m.name)}" title="${Tx('Entfernen')}">${icon('x', 12)}</button>` : ''}${vol}</div>`;
  }).join('');
  const voice = PARTY.voice ? Tx`<div class="fr-voice on">
      <div class="fr-vhead"><i></i><b>Sprachchat verbunden</b></div>
      <div class="fr-level"><i id="fr-level"></i></div>
      <div class="fr-controls"><button class="fr-ctl ${PARTY.muted ? 'off' : ''}" data-act="party-mute" title="Mikrofon an/aus">${icon(PARTY.muted ? 'mic-off' : 'mic', 19)}</button><button class="fr-ctl ${PARTY.deaf ? 'off' : ''}" data-act="party-deaf" title="Ton an/aus">${icon(PARTY.deaf ? 'headphones-off' : 'headphones', 19)}</button><button class="fr-ctl hang" data-act="party-voice" title="Sprachchat verlassen">${icon('phone-off', 19)}</button></div>
    </div>` : Tx`<div class="fr-voice"><button class="btn pri" data-act="party-voice">${icon('mic', 15)} Sprachchat beitreten</button></div>`;
  const chosen = lsGet('aurora-mic') || '';
  const mics = MICS.list.length ? `<label class="fr-mic">${icon('mic', 14)}<select id="fr-mic"><option value="">${Tx('Standardmikrofon')}</option>${MICS.list.map((d) => `<option value="${esc(d.deviceId)}" ${d.deviceId === chosen ? 'selected' : ''}>${esc(d.label)}</option>`).join('')}</select></label>` : '';
  return Tx`${inv}<div class="card fr-side-card"><h2>${icon('users', 15)} Party <span class="fr-count">${p.members.length}</span></h2>
    ${voice}${mics}
    <div class="pmlist">${rows}</div>
    <div class="fr-bar"><button class="btn sm" data-act="party-add">${icon('plus', 14)} Einladen</button>${leader ? Tx`<button class="btn sm" data-act="party-go">Alle rufen</button>` : ''}<button class="btn sm ghost fr-leave" data-act="party-leave">Party verlassen</button></div></div>`;
}
let partyLast = '';
function refreshParty() {
  const b = $('#partybox');
  if (!b) return;
  const next = partyHtml();
  if (next !== partyLast || !b.children.length) { b.innerHTML = next; partyLast = next; }
  applyTalk();
}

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
  d = { next: 0, last: 0, dec: null, gain: VOICE.ctx.createGain() };
  d.gain.gain.value = volumeOf(key) / 100;
  d.gain.connect(VOICE.out);
  d.dec = new AudioDecoder({
    output: (ad) => {
      try {
        const n = ad.numberOfFrames; const f = new Float32Array(n);
        ad.copyTo(f, { planeIndex: 0, format: 'f32-planar' });
        const buf = VOICE.ctx.createBuffer(1, n, 48000); buf.copyToChannel(f, 0);
        const src = VOICE.ctx.createBufferSource(); src.buffer = buf; src.connect(d.gain);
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
  if (!PARTY.state?.id || PARTY.voice || PARTY.joining) return;
  if (!voiceSupported()) return toast(Tx('Sprachchat wird von dieser Electron-Version nicht unterstützt.'), 'err', 7000);
  const audio = { channelCount: 1, sampleRate: 48000, echoCancellation: true, noiseSuppression: true, autoGainControl: true };
  const chosen = lsGet('aurora-mic');
  const grab = (extra) => navigator.mediaDevices.getUserMedia({ audio: { ...audio, ...extra }, video: false });
  PARTY.joining = true;
  try { PARTY.stream = chosen ? await grab({ deviceId: { exact: chosen } }).catch(() => grab({})) : await grab({}); }
  catch (e) { return toast(Tx('Mikrofon nicht verfügbar: ') + e.message, 'err', 7000); }
  finally { PARTY.joining = false; }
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
    const rms = Math.sqrt(sum / buf.length);
    if (rms > 3) VOICE.lastVoice = Date.now();
    const bar = $('#fr-level'); if (bar) bar.style.width = (PARTY.muted ? 0 : Math.min(100, rms * 4)) + '%';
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
    error: (e) => toast(Tx('Sprachchat-Fehler: ') + e.message, 'err'),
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
    } catch {  }
  })();
  pushVoiceState();
  refreshParty();
  loadMics();
}
function leaveVoice() {
  const was = PARTY.voice;
  PARTY.voice = false; PARTY.speaking.clear(); VOICE.selfTalk = false;
  clearInterval(VOICE.iv);
  try { VOICE.reader?.cancel(); } catch {  }
  try { VOICE.enc?.close(); } catch {  }
  for (const d of VOICE.dec.values()) { try { d.dec.close(); } catch {  } }
  VOICE.dec.clear(); VOICE.enc = null; VOICE.reader = null;
  try { VOICE.ctx?.close(); } catch {  }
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
aurora.on('party-invite', (m) => { PARTY.invite = m; toast(Tx`${m.from} lädt dich in eine Party ein`, 'ok', 8000); refreshParty(); });
aurora.on('party-go', async (m) => {
  const what = m.server ? Tx`auf den Server ${m.server}` : Tx`in die Welt von ${m.host}`;
  const ok = await confirmDialog(Tx('Party ruft'), Tx`${esc(m.from)} möchte ${esc(what)}. Jetzt beitreten?`);
  if (!ok) return;
  if (m.server) return actions.play({ dataset: { addr: m.server } });
  coopJoin(m.host);
});

const DOC = { pid: null, d: null };
function crashDialog(pid, name, d, report, code) {
  DOC.pid = pid; DOC.d = d; DOC.report = report;
  const acts = (d?.actions || []).map((a, i) => `<button class="btn ${i === 0 ? 'pri' : ''}" style="width:100%;justify-content:flex-start;margin-top:8px" data-doc="${i}">${icon(a.type === 'disable' ? 'power' : a.type === 'folder' ? 'folder' : 'download', 15)} ${esc(a.label)}</button>`).join('');
  openModal(Tx`<h1>${icon('wrench', 20)} Crash-Doktor</h1>
    <p class="sub">${esc(name || '')}${code != null ? Tx` · beendet mit Code ${code}` : ''}</p>
    ${d ? `<div class="card" style="margin:14px 0"><b style="font-size:15px">${esc(d.title)}</b><p class="sub" style="margin-top:6px">${esc(d.text)}</p></div>${acts}`
        : Tx`<div class="card" style="margin:14px 0"><b>Keine bekannte Ursache gefunden</b><p class="sub" style="margin-top:6px">Der Absturz passt zu keinem bekannten Fehlerbild. Tipp: Mods testweise deaktivieren oder den Bericht an den Mod-Autor schicken.</p></div>`}
    <div class="foot">${report ? Tx`<button class="btn" id="doc-rep">${icon('folder', 14)} Bericht zeigen</button>` : ''}<button class="btn" id="doc-x">Schließen</button></div>`);
  $('#doc-x').onclick = closeModal;
  window.ModFinder?.offer(pid);
  window.TimeMachine?.offer(pid);
  if ($('#doc-rep')) $('#doc-rep').onclick = () => api('crash:fix', pid, { type: 'report', file: report });
  for (const b of document.querySelectorAll('[data-doc]')) b.onclick = async () => {
    const a = d.actions[+b.dataset.doc];
    b.disabled = true; b.innerHTML = Tx`${spinner()} Moment …`;
    const r = await guard(() => api('crash:fix', pid, a), null);
    if (r === undefined) { b.disabled = false; b.innerHTML = esc(a.label); return; }
    toast(r || Tx('Erledigt'), 'ok');
    if (a.type === 'folder') return;
    await reload();
    closeModal();
    toast(Tx('Behoben. Starte das Spiel einfach nochmal.'), 'ok', 5000);
  };
}
aurora.on('crash-diagnosis', ({ profileId, profileName, diagnosis, report, code }) => crashDialog(profileId, profileName, diagnosis, report, code));

async function streamSave(patch) {
  const cur = { ...(S.settings.stream || {}), enabled: (S.settings.stream || {}).enabled, ...patch };
  if ($('#st-ch')) { cur.channel = $('#st-ch').value; cur.cooldown = +$('#st-cd').value; cur.interval = +$('#st-iv').value; }
  const r = await guard(() => api('stream:set', cur));
  if (r) S.settings.stream = r;
}

async function coopJoin(host) {
  openModal(Tx`<h1>Welt von ${esc(host)}</h1><p class="sub" id="pk-text">Prüfe Modpack des Hosts …</p><div class="pbar on" style="margin-top:14px"><i id="pk-bar" style="width:4%"></i></div><p class="sub" id="pk-pct" style="margin-top:8px">&nbsp;</p>`);
  const r = await api('coop:join', host).catch((e) => { closeModal(); toast(e.message || String(e), 'err', 8000); return null; });
  if (!r) return;
  closeModal();
  await reload();
  if (r.synced && r.profileName) toast(Tx`Modpack abgeglichen (${r.profileName}): ${r.installed} neu, ${r.removed || 0} entfernt${r.failed?.length ? ', ' + r.failed.length + Tx(' fehlgeschlagen') : ''}`, r.failed?.length ? 'err' : 'ok', 7000);
  (r.failed || []).slice(0, 3).forEach((f) => toast(f, 'err', 9000));
  actions.play({ dataset: { addr: r.address } });
}
async function repairInstance(id) {
  if (anyGame() || anyGame('installing')) return toast(Tx('Beende zuerst das Spiel.'), 'err');
  if (repairInstance.busy) return toast(Tx('Gerade wird eine Instanz repariert.'), 'err');
  repairInstance.busy = true;
  openModal(Tx`<h1>Instanz reparieren</h1><p class="sub" id="pk-text">Prüfe Dateien …</p><div class="pbar on" style="margin-top:14px"><i id="pk-bar" style="width:4%"></i></div><p class="sub" id="pk-pct" style="margin-top:8px">&nbsp;</p><p class="sub" style="margin-top:10px">Welten und Einstellungen bleiben unverändert.</p>`);
  let r = null;
  try { r = await api('instance:repair', id); }
  catch (e) { closeModal(); toast(Tx('Reparatur fehlgeschlagen: ') + e.message, 'err', 9000); }
  repairInstance.busy = false;
  if (!r) return;
  const fixed = r.missing + r.broken;
  const list = (title, items) => items.length ? `<p class="sub" style="color:var(--warn);margin-top:12px">${title}</p><div class="sub" style="max-height:24vh;overflow:auto">${items.map((x) => `<div>${esc(x)}</div>`).join('')}</div>` : '';
  openModal(Tx`<h1>Reparatur fertig</h1><p class="sub">${r.checked} Dateien geprüft.</p><p>${fixed ? Tx`${fixed} neu geladen (${r.missing} fehlten, ${r.broken} waren kaputt).` : r.failed.length || r.damaged.length ? Tx('Nichts neu geladen.') : Tx('Alles in Ordnung.')}</p>${list(Tx('Nicht reparierbar:'), r.failed)}${list(Tx('Beschädigte Mod-Dateien ohne bekannte Quelle, bitte selbst ersetzen:'), r.damaged)}<div class="foot"><button class="btn pri" id="rp-c">Schließen</button></div>`);
  $('#rp-c').onclick = closeModal;
  if (S.view === 'instance') renderInstBody(true);
}
aurora.on('pack-progress', ({ title, text, done, total, finished }) => {
  const b = $('#pk-bar'); if (!b) return;
  const pct = finished ? 100 : total ? Math.max(4, Math.round(done / total * 100)) : 4;
  b.style.width = pct + '%';
  const t = $('#pk-text'); if (t) t.textContent = finished ? Tx('Fertig, das Spiel startet gleich …') : `${title || 'Modpack'}: ${text || ''}`;
  const c = $('#pk-pct'); if (c) c.textContent = total ? Tx`${done} / ${total} Dateien · ${pct} %` : '';
});

async function settingsImportDialog(id, info) {
  const cur = S.profiles.find((x) => x.id === id);
  const warn = info.mc !== cur.mc ? Tx`<p class="sub" style="color:var(--warn)">Das Profil stammt aus Minecraft ${esc(info.mc)} (${esc(info.name)}), diese Instanz ist ${esc(cur.mc)}. Einstellungen können dabei teilweise nicht passen.</p>` : '';
  let have = [];
  try { have = await api('mods:installed', id); } catch {  }
  const haveIds = new Set(have.map((m) => m.projectId));
  const missing = (info.mods || []).filter((m) => !haveIds.has(m.projectId));
  openModal(Tx`<h1>${esc(info.title || info.name)}</h1><p class="sub">Aus <b>${esc(info.name)}</b> (Minecraft ${esc(info.mc)}, ${esc(info.loader)}). Vorhandene Dateien werden als <code>.vor-import</code> gesichert.</p>${warn}
    <div class="col" style="gap:8px;margin-top:12px">${info.cats.map((c) => `<label class="chk"><input type="checkbox" data-cat="${c.id}" checked> <span>${esc(c.label)} <span class="sub">(${c.count})</span></span></label>`).join('')}
    ${missing.length ? Tx`<label class="chk"><input type="checkbox" id="si-mods" checked> <span>${missing.length} fehlende Mods nachinstallieren <span class="sub">(${esc(missing.slice(0, 4).map((m) => m.title).join(', '))}${missing.length > 4 ? ' …' : ''})</span></span></label>` : ''}</div>
    <div class="foot"><button class="btn" id="si-c">Abbrechen</button><button class="btn pri" id="si-ok">${icon('download', 15)} Importieren</button></div>`);
  $('#si-c').onclick = closeModal;
  $('#si-ok').onclick = async () => {
    const cats = $$('input[data-cat]').filter((i) => i.checked).map((i) => i.dataset.cat);
    const wantMods = !!$('#si-mods')?.checked;
    if (!cats.length && !wantMods) return toast(Tx('Nichts ausgewählt'), 'err');
    const btn = $('#si-ok'); btn.disabled = true; btn.innerHTML = Tx`${spinner()} Importiere …`;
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
    toast(Tx`${r.files} Dateien übernommen${wantMods ? Tx`, ${missing.length - failed} Mods installiert${failed ? Tx` (${failed} nicht verfügbar)` : ''}` : ''}`, 'ok', 6000);
    if (S.view === 'instance') go('instance');
  };
}

const hubBase = () => String(S.hub?.url || '').replace(/^ws/, 'http').replace(/\/+$/, '');
function chatMsg(m, me) {
  const mine = m.from.toLowerCase() === me.toLowerCase();
  const t = new Date(m.ts).toLocaleTimeString(Tx.locale, { hour: '2-digit', minute: '2-digit' });
  let body;
  if (m.type === 'share' && m.kind === 'screenshot') body = `<img class="chatimg" src="${hubBase()}/files/${esc(m.file)}" data-act="chat-img" alt="Screenshot">`;
  else if (m.type === 'share' && m.kind === 'clip') body = `<video class="chatimg" controls preload="metadata" src="${hubBase()}/files/${esc(m.file)}"></video><div class="sub" style="font-size:11px">${esc(m.name)} · ${(m.size / 1048576).toFixed(1)} MB</div>`;
  else if (m.type === 'share' && m.kind === 'modpack') {
    const n = (m.pack?.items || []).length;
    body = Tx`<div class="packcard">${icon('puzzle', 18)}<div><b>${esc(m.name)}</b><span>Minecraft ${esc(m.pack?.mc || '?')} · ${esc(m.pack?.loader || '?')} · ${n} Dateien${(m.pack?.items || []).some((x) => x.custom) ? Tx` (${m.pack.items.filter((x) => x.custom).length} eigene)` : ''}</span></div>${mine ? '' : Tx`<button class="btn sm pri" data-act="chat-import" data-idx="${S.chat.messages.indexOf(m)}">Importieren</button>`}</div>`;
  } else body = esc(m.text || '').replace(/\n/g, '<br>');
  return `<div class="cm ${mine ? 'me' : ''}"><div class="cb">${body}</div><span class="ct">${t}</span></div>`;
}
function chatHtml() {
  const c = S.chat;
  const f = S.hub.friends.find((x) => x.name === c.with);
  const me = S.hub.name || '';
  return Tx`<div class="chat"><div class="chead"><div class="fwrap"><img class="fhead" src="https://minotar.net/helm/${encodeURIComponent(c.with)}/48" alt=""><i class="fdot ${f?.online ? 'on' : ''}"></i></div>
    <div class="info"><b>${esc(c.with)}</b><span>${f ? friendActivity(f) : ''}</span></div><button class="btn sm ghost" data-act="chat-close">${icon('x', 16)}</button></div>
    <div class="cbody" id="cbody">${c.messages.map((m) => chatMsg(m, me)).join('') || Tx('<p class="sub" style="text-align:center;margin-top:30px">Noch keine Nachrichten. Sag Hallo!</p>')}</div>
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
  nav: (el) => go(el.dataset.id, true),
  navg: (el) => { const g = navGroups().find((x) => x.id === el.dataset.id); if (!g) return; const last = NAV_LAST[g.id]; go(g.views.some(([v]) => v === last) ? last : g.views[0][0], true); },
  'fr-add': async () => {
    const inp = $('#friendname'); const n = inp.value.trim();
    if (!n) return;
    await guard(() => api('hub:friend', 'add', n), Tx`Anfrage an ${n} gesendet`);
    inp.value = '';
  },
  'set-splash': () => { lsSet('aurora-splash', lsGet('aurora-splash') === 'off' ? 'on' : 'off'); go('settings'); },
  'set-splash-sound': () => { lsSet('aurora-splash-sound', lsGet('aurora-splash-sound') === 'off' ? 'on' : 'off'); go('settings'); },
  'set-sync': async () => {
    const on = S.settings.syncSettings !== true;
    await api('settings:save', { syncSettings: on });
    if (on) {
      const r = await guard(() => api('sync:now'));
      if (r) toast(r.skipped.length ? Tx`Einstellungen auf ${r.profiles} Profile übertragen, laufende folgen nach dem Beenden: ${r.skipped.join(', ')}` : Tx`Einstellungen auf ${r.profiles} Profile übertragen`, 'ok', 6000);
    }
    await reload(); go('settings');
  },
  'set-synccat': async (el) => {
    const list = syncCatsOf(S.settings);
    const next = list.includes(el.dataset.id) ? list.filter((c) => c !== el.dataset.id) : [...list, el.dataset.id];
    await api('settings:save', { syncCats: next });
    if (next.length > list.length) await guard(() => api('sync:now', el.dataset.id));
    await reload(); go('settings');
  },
  'set-hide': async () => { await api('settings:save', { hideActivity: !S.settings.hideActivity }); await reload(); go('settings'); },
  'set-discord': async () => { await api('settings:save', { discord: S.settings.discord === false }); await reload(); go('settings'); },
  'set-clips': async () => { await api('settings:save', { clips: !S.settings.clips }); await reload(); go('settings'); toast(S.settings.clips ? Tx('Clips an: gilt ab dem nächsten Spielstart') : Tx('Clips aus'), 'ok'); },
  'shot-send': async (el) => {
    const to = await pickFriend(Tx('Screenshot senden'), Tx('An welchen Freund?'));
    if (!to) return;
    const ok = await guard(() => api('hub:share-shot', to, cur().id, el.dataset.name), Tx`Screenshot an ${to} gesendet`);
    void ok;
  },
  'clip-view': (el) => {
    const name = el.dataset.name;
    openModal(Tx`<div class="lightbox"><video src="${el.dataset.url}" controls autoplay style="max-width:100%;max-height:70vh;border-radius:14px;display:block;margin:0 auto"></video><div class="foot" style="justify-content:space-between"><span class="sub">${esc(name)}</span><span class="row"><button class="btn" data-act="clip-folder" data-name="${esc(name)}">${icon('folder')} Ordner</button><button class="btn" data-act="clip-send" data-name="${esc(name)}">${icon('send', 14)} An Freund</button>${isPlus() ? `<button class="btn" data-act="cloud-link" data-pid="" data-name="${esc(name)}">${icon('cloud', 14)} ${Tx('Link')}</button>` : ''}<button class="btn danger" data-act="clip-del" data-name="${esc(name)}">${icon('trash')} Löschen</button><button class="btn pri" id="clip-x">Schließen</button></span></div></div>`);
    $('.dialog').classList.add('wide');
    $('#clip-x').onclick = closeModal;
  },
  'clip-folder': (el) => api('clips:open', el.dataset.name),
  'clip-del': async (el) => { await guard(() => api('clips:delete', el.dataset.name)); closeModal(); go(S.view); },
  'clip-send': async (el) => {
    const to = await pickFriend(Tx('Clip senden'), Tx('An welchen Freund? (max. 80 MB)'));
    if (!to) return;
    toast(Tx('Clip wird hochgeladen …'), 'ok');
    await guard(() => api('clips:share', to, el.dataset.name), Tx`Clip an ${to} gesendet`);
  },
  'party-create': () => guard(() => api('party:op', 'create')),
  'party-add': async () => {
    const to = await pickFriend(Tx('In die Party einladen'), Tx('An welchen Freund?'));
    if (to) guard(() => api('party:op', 'invite', { name: to }), Tx`Einladung an ${to} gesendet`);
  },
  'fr-more': (el) => {
    const f = (S.hub.friends || []).find((x) => x.name === el.dataset.name);
    if (!f) return;
    const data = { name: f.name };
    popMenu(el, [
      ...(f.online ? [{ act: 'party-invite', data, icon: 'users', label: Tx('In die Party einladen') }] : []),
      { act: 'fr-remove', data, icon: 'trash', label: Tx('Freund entfernen') },
    ]);
  },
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
    const ok = await confirmDialog(Tx('Alle rufen?'), Tx`Deine Party wird aufgefordert, ${esc(srv)} beizutreten.`);
    if (ok) guard(() => api('party:op', 'go', { server: srv }), Tx('Party gerufen'));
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
    openModal(Tx`<h1>Modpack teilen</h1><p class="sub">Welches Profil soll ${esc(to)} bekommen? Es werden nur die Mods aus Modrinth geteilt, keine Welten oder Einstellungen.</p><div style="margin-top:14px">${opts}</div><div class="foot"><button class="btn" data-act="chat-back">Zurück</button></div>`);
  },
  'chat-pack-go': async (el) => { const ok = await guard(() => api('hub:share-pack', S.chat.with, el.dataset.id), Tx('Modpack gesendet')); if (ok !== undefined || true) drawChat(); },
  'crash-doc': async () => {
    const p = cur(); if (!p) return;
    const r = await guard(() => api('crash:analyze', p.id));
    if (r) crashDialog(p.id, p.name, r.diagnosis, r.report, null);
  },
  'stream-toggle': async (el) => { await streamSave({ enabled: !(S.settings.stream || {}).enabled }); el.classList.toggle('on', !!(S.settings.stream || {}).enabled); toast((S.settings.stream || {}).enabled ? ((S.settings.stream || {}).channel ? Tx('Creator-Modus ist an und gilt im Spiel sofort.') : Tx('Trage noch deinen Twitch-Kanal ein')) : Tx('Creator-Modus aus'), 'ok'); },
  'stream-mode': async (el) => { await streamSave({ mode: el.dataset.id }); go('settings'); },
  'chat-back': () => drawChat(),
  'chat-img': (el) => openModal(Tx`<div class="lightbox"><img src="${el.src}" alt=""><div class="foot"><button class="btn pri" data-act="chat-back">Zurück</button></div></div>`),
  'chat-import': async (el) => {
    const m = S.chat.messages[+el.dataset.idx];
    if (!m?.pack) return;
    const ok = await confirmDialog(Tx('Modpack importieren?'), Tx`„${esc(m.name)}“ (${(m.pack.items || []).length} Mods, Minecraft ${esc(m.pack.mc)}) wird als neues Profil angelegt. ${(m.pack.items || []).some((x) => x.custom) ? Tx`<br><br><b>Achtung:</b> ${m.pack.items.filter((x) => x.custom).length} Dateien kommen nicht von Modrinth, sondern direkt von ${esc(S.chat.with || Tx('deinem Freund'))} (${m.pack.items.filter((x) => x.custom).map((x) => esc(x.file)).slice(0, 5).join(', ')}). Importiere sie nur, wenn du ihm vertraust.` : Tx('Die Mods kommen von Modrinth.')}`);
    if (!ok) return;
    openModal(Tx`<h1>${esc(m.name)}</h1><p class="sub" id="pk-text">Modpack wird installiert …</p><div class="pbar on" style="margin-top:14px"><i id="pk-bar" style="width:4%"></i></div><p class="sub" id="pk-pct" style="margin-top:8px">&nbsp;</p>`);
    const r = await guard(() => api('hub:import-pack', m.pack));
    closeModal();
    if (!r) return;
    await reload();
    toast(Tx`Profil angelegt: ${r.installed} Mods installiert${r.failed.length ? Tx`, ${r.failed.length} fehlgeschlagen` : ''}`, r.failed.length ? 'err' : 'ok', 8000);
    r.failed.slice(0, 3).forEach((f) => toast(f, 'err', 8000));
    S.chat = null; closeModal(); go('profiles');
  },
  'fr-accept': (el) => guard(() => api('hub:friend', 'accept', el.dataset.name)),
  'fr-decline': (el) => guard(() => api('hub:friend', 'decline', el.dataset.name)),
  'fr-remove': async (el) => {
    const r = await confirmDialog(Tx('Freund entfernen?'), Tx`${esc(el.dataset.name)} wird aus deiner Freundesliste entfernt.`, { danger: true });
    if (r) guard(() => api('hub:friend', 'remove', el.dataset.name));
  },
  'fr-join': async (el) => {
    if (!anyGame()) return coopJoin(el.dataset.name);
    const r = await guard(() => api('hub:join', el.dataset.name));
    if (!r) return;
    if (anyGame()) {
      try { await navigator.clipboard.writeText(r.address); } catch {  }
      return toast(Tx`Spiel läuft schon: füge den Server ${r.address} hinzu (in die Zwischenablage kopiert)`, 'ok', 9000);
    }
    actions.play({ dataset: { addr: r.address } });
  },
  'set-hub': async () => { await api('settings:save', { hub: S.settings.hub === false }); await reload(); go('settings'); },
  'new-profile': () => profileDialog(),
  'edit-profile': (el) => profileDialog(el.dataset.id),
  'cos-ely': (el) => { COSM.ely = el.dataset.v; document.querySelectorAll('.cos-ely button').forEach((b) => b.classList.toggle('on', b === el)); if (COSM.pv) { COSM.pv.set({ elytra: COSM.ely || false }); if (COSM.ely && Math.cos((COSM.pv.st.yaw * Math.PI) / 180) > 0) COSM.pv.st.yaw = 205; } },
  'cos-tab': (el) => cosTab(el.dataset.tab),
  'st-cat': (el) => { COSM.cat = el.dataset.id; $$('#st-cats button').forEach((x) => x.classList.toggle('on', x === el)); const q = $('#st-q'); if (q) q.value = ''; stFilter(); $('#st-main')?.scrollIntoView({ block: 'nearest' }); },
  'st-own': (el) => { COSM.own = el.dataset.id; $$('#st-own button').forEach((x) => x.classList.toggle('on', x === el)); stFilter(); },
  'cos-redeem': () => cosRedeemDialog(),
  'cos-webcode': () => cosWebCodeDialog(),
  'cos-style': (el) => cosStyleSet(el.dataset.k, el.dataset.k === 'star' ? el.dataset.v === 'true' : el.dataset.v),
  'code-redeem': async () => { const v = $('#code-in')?.value.trim(); if (!v) return toast(Tx('Bitte einen Code eingeben.')); await guard(() => api('code:redeem', v)); const i = $('#code-in'); if (i) i.value = ''; },
  'custom-theme': () => { window.CustomBg?.release(); lsSet('aurora-custom-a1', $('#cc1').value); lsSet('aurora-custom-a2', $('#cc2').value); applyTheme('custom'); toast(Tx('Farben übernommen.'), 'ok'); },
  'custom-theme-reset': () => { window.CustomBg?.release(); applyTheme('auto'); toast(Tx('Zurückgesetzt.'), 'ok'); },
  'cal-open': (el) => window.AdventCalendar.click(el),
  'coins-claim': async (el) => { await guard(() => api('coins:claim', el.dataset.id)); },
  'cos-pick': async (el) => {
    const it = cosItem(el.dataset.k, el.dataset.v);
    if (COS_CODE_ONLY.has(`${el.dataset.k}:${el.dataset.v}`) && !it?.owned) return cosCodeDialog(el);
    if (it?.plusLock || (el.dataset.k === 'color' && el.dataset.v === 'custom' && !isPlus())) return cosPlusDialog();
    if (it && !it.owned) return cosBuyDialog(el);
    if (el.dataset.k === 'emote') { cosPlayEmote(el.dataset.v); return; }
    fitTryEnd();
    COSM.cur = { ...COSM.cur, [el.dataset.k]: el.dataset.v };
    COSM.cur = await api('cosmetics:set', COSM.cur).catch(() => COSM.cur);
    document.querySelectorAll(`[data-act="cos-pick"][data-k="${el.dataset.k}"]`).forEach((n) => n.classList.toggle('on', n.dataset.v === el.dataset.v));
    fitMark();
    cosRefreshPreview();
  },
  'skin-file': () => $('#skinpick').click(),
  'skin-user': () => {
    openModal(Tx`<h1>Skin von Spielername</h1><p class="sub">Lädt den aktuellen Skin dieses Minecraft-Spielers.</p><div class="field" style="margin-top:14px"><input type="text" id="skuser" maxlength="16" placeholder="Spielername"></div><div class="foot"><button class="btn" id="sku-c">Abbrechen</button><button class="btn pri" id="sku-ok">Laden</button></div>`);
    $('#sku-c').onclick = closeModal;
    $('#sku-ok').onclick = async () => { const n = $('#skuser').value.trim(); if (!n) return; const ok = await guard(() => api('skins:add-user', n), Tx('Skin hinzugefügt')); if (ok !== undefined) { closeModal(); go('skins'); } };
  },
  'skin-use': async (el) => { const r = await guard(() => api('skins:use', el.dataset.id)); if (r) { toast(r, 'ok', 6000); go('skins'); } },
  'skin-del': async (el) => { const r = await confirmDialog(Tx('Skin löschen?'), Tx('Der Skin wird aus deiner Bibliothek entfernt.'), { danger: true }); if (!r) return; await guard(() => api('skins:delete', el.dataset.id)); go('skins'); },
  'skin-model': async (el) => { const s = SK.list.find((x) => x.id === el.dataset.id); await guard(() => api('skins:model', s.id, s.model === 'slim' ? 'classic' : 'slim')); go('skins'); },
  'skinlib-reset': async () => { await guard(() => api('skins:reset'), Tx('Standard-Skin')); go('skins'); },
  'import-open': async () => { IMP.q = ''; IMP.busy = Tx('Suche Instanzen …'); impDraw(); try { IMP.list = await api('import:detect'); } catch (e) { toast(e.message, 'err'); IMP.list = []; } IMP.busy = null; impDraw(); },
  'import-close': () => closeModal(),
  'import-go': async (el) => {
    const e = IMP.list.find((x) => x.id === +el.dataset.id);
    IMP.busy = Tx`Importiere „${e.name}“ …`; impDraw();
    try { await impDone(await api('import:run', e.id)); } catch (err) { IMP.busy = null; impDraw(); toast(Tx('Import fehlgeschlagen: ') + err.message, 'err', 8000); }
  },
  'import-folder': async () => {
    try {
      const e = await api('import:folder'); if (!e) return;
      IMP.list.unshift(e); IMP.q = ''; impDraw();
    } catch (err) { toast(err.message, 'err', 7000); }
  },
  'import-mrpack': async () => {
    IMP.busy = Tx('Modpack-Datei wählen …'); impDraw();
    try { const r = await api('import:mrpack'); if (!r) { IMP.busy = null; impDraw(); return; } await impDone(r); } catch (err) { IMP.busy = null; impDraw(); toast(Tx('Import fehlgeschlagen: ') + err.message, 'err', 8000); }
  },
  'open-instance': async (el) => { await api('profile:select', el.dataset.id); await reload(); instOpen(el.dataset.id); },
  'inst-tab': (el) => { if (INST.tab === el.dataset.id) return; INST.tab = el.dataset.id; INST.show = 'all'; INST.q = ''; INST.sel.clear(); renderInstBody(false); },
  'inst-show': (el) => { INST.show = el.dataset.id; renderInstBody(false); },
  'inst-sel': (el) => { const f = el.dataset.file; if (INST.sel.has(f)) INST.sel.delete(f); else INST.sel.add(f); renderInstBody(false); },
  'inst-selall': () => {
    const q = INST.q.trim().toLowerCase();
    const vis = [...document.querySelectorAll('#ibody [data-act="inst-sel"]')].map((x) => x.dataset.file);
    const all = vis.length && vis.every((f) => INST.sel.has(f));
    for (const f of vis) { if (all) INST.sel.delete(f); else INST.sel.add(f); }
    void q; renderInstBody(false);
  },
  'inst-bulk': async (el) => {
    const op = el.dataset.op;
    if (op === 'clear') { INST.sel.clear(); return renderInstBody(false); }
    const items = INST.items.filter((m) => m.type === INST.tab && INST.sel.has(m.file));
    if (!items.length) return;
    if (op === 'rm') {
      const ok = await confirmDialog(Tx`${items.length} Dateien entfernen?`, Tx('Die ausgewählten Dateien werden aus der Instanz gelöscht.'), { danger: true });
      if (!ok) return;
    }
    let failed = 0;
    for (const m of items) {
      try {
        if (op === 'rm') { await api('mods:remove', INST.id, m.type, m.file); delete INST.updates[m.file]; }
        else if ((op === 'on') !== m.enabled) await api('mods:toggle', INST.id, m.file);
      } catch { failed++; }
    }
    INST.sel.clear();
    if (failed) toast(Tx`${failed} Dateien konnten nicht geändert werden`, 'err');
    else toast(op === 'rm' ? Tx('Entfernt') : op === 'on' ? Tx('Aktiviert') : Tx('Deaktiviert'), 'ok');
    renderInstBody(true);
  },
  'card-play': async (el) => {
    const id = el.dataset.id;
    if (gameOf(id).state !== 'idle') return toast(Tx('Dieses Profil läuft bereits.'), 'ok');
    await api('profile:select', id); await reload(); await go('home'); actions.play();
  },
  'card-more': (el) => popMenu(el, [
    ...window.Profiles.menu(el.dataset.id),
    { act: 'edit-profile', data: { id: el.dataset.id }, icon: 'edit', label: Tx('Bearbeiten') },
    { act: 'dup-profile', data: { id: el.dataset.id }, icon: 'copy', label: Tx('Duplizieren') },
    { act: 'folder', data: { id: el.dataset.id }, icon: 'folder', label: Tx('Ordner öffnen') },
    { act: 'sc-profile', data: { id: el.dataset.id }, icon: 'desktop', label: Tx('Verknüpfung auf dem Desktop') },
    '-',
    { act: 'del-profile', data: { id: el.dataset.id }, icon: 'trash', label: Tx('Löschen') },
  ]),
  'inst-more': (el) => popMenu(el, [
    { act: 'sc-profile', data: { id: el.dataset.id }, icon: 'desktop', label: Tx('Verknüpfung auf dem Desktop'), sub: Tx('Startet dieses Profil per Doppelklick') },
    { act: 'settings-export', data: { id: el.dataset.id }, icon: 'upload', label: Tx('Einstellungen exportieren'), sub: Tx('Minecraft- und Mod-Einstellungen als Datei') },
    { act: 'settings-import', data: { id: el.dataset.id }, icon: 'download', label: Tx('Einstellungen importieren'), sub: Tx('Aus einer .aurorasettings-Datei übernehmen') },
    { act: 'export-mrpack', data: { id: el.dataset.id }, icon: 'puzzle', label: Tx('Als Modpack exportieren'), sub: Tx('Ganze Instanz als .mrpack-Datei') },
    '-',
    { act: 'inst-boost', data: { id: el.dataset.id }, icon: 'puzzle', label: Tx('Aurora Boost installieren'), sub: Tx('Mod wieder einsetzen, falls du ihn entfernt hast') },
    { act: 'inst-repair', data: { id: el.dataset.id }, icon: 'wrench', label: Tx('Instanz reparieren'), sub: Tx('Spieldateien prüfen und kaputte neu laden') },
    { act: 'find-mod', data: { id: el.dataset.id }, icon: 'search', label: Tx('Fehler-Mod finden'), sub: Tx('Testet deine Mods durch, bis die schuldige übrig ist') },
  ]),
  'inst-modrinth': (el) => ModDetail.open(el.dataset.id, { profileId: INST.id }),
  'mod-open': (el) => ModDetail.open(el.dataset.id, { profileId: cur()?.id }),
  'inst-play': async (el) => { if (gameOf(el.dataset.id).state !== 'idle') return toast(Tx('Dieses Profil läuft bereits.'), 'ok'); await api('profile:select', el.dataset.id); await reload(); actions.play(); },
  'inst-repair': (el) => repairInstance(el.dataset.id),
  'inst-boost': async (el) => {
    try { await api('boost:install', el.dataset.id); toast(Tx('Aurora Boost ist installiert.'), 'ok'); }
    catch (e) { toast(e.message, 'err', 7000); }
    if (S.view === 'instance') renderInstBody(true);
  },
  'inst-add': () => { M.type = TYPES[INST.tab] ? INST.tab : 'mod'; M.tab = 'discover'; go('mods'); },
  'inst-versions': async (el) => {
    const projectId = el.dataset.id; const type = el.dataset.type; const title = el.dataset.title;
    openModal(Tx`<h1>${esc(title)}: Version wählen</h1><p class="sub">Nur Versionen für Minecraft ${esc(cur().mc)}${cur().loader !== 'vanilla' ? Tx(' und ') + esc(LOADERS[cur().loader] || cur().loader) : ''}. Eine gewählte Version bleibt bei „Alle aktualisieren“ erhalten.</p><div id="vl" style="max-height:52vh;overflow:auto;margin:12px 0"><div class="skel"></div></div><div class="foot"><button class="btn" id="vl-c">Schließen</button></div>`);
    $('#vl-c').onclick = closeModal;
    let list = [];
    try { list = await api('mods:versions', INST.id, projectId, type); } catch (e) { $('#vl').innerHTML = `<p class="sub">${esc(e.message)}</p>`; return; }
    const tag = (c) => (c === 'release' ? '' : c === 'beta' ? '<span class="pill">Beta</span>' : '<span class="pill">Alpha</span>');
    $('#vl').innerHTML = list.length ? list.map((v) => `<div class="card mrow" style="margin-bottom:6px"><div class="info"><b>${esc(v.number)}</b><span>${esc(v.name || '')} · ${esc((v.date || '').slice(0, 10))}</span></div>${tag(v.channel)}${v.current ? Tx('<span class="pill acc">Installiert</span>') : Tx`<button class="btn sm pri" data-vid="${esc(v.id)}">Installieren</button>`}</div>`).join('') : Tx('<p class="sub">Keine passenden Versionen gefunden.</p>');
    $('#vl').onclick = async (e) => {
      const b = e.target.closest('[data-vid]'); if (!b) return;
      b.disabled = true; b.innerHTML = `${spinner()} …`;
      const ok = await guard(() => api('mods:installVersion', INST.id, projectId, type, b.dataset.vid), Tx('Version installiert'));
      if (ok) { closeModal(); INST.updates = {}; renderInstBody(true); } else { b.disabled = false; b.textContent = Tx('Installieren'); }
    };
  },
  'inst-import': () => instImport(null),
  'mods-import': async () => { if ((await importModFiles(cur().id))?.imported.length) renderModBody(); },
  'inst-toggle': async (el) => {
    const m = INST.items.find((x) => x.type === 'mod' && x.file === el.dataset.file);
    el.classList.toggle('on');
    try { await api('mods:toggle', INST.id, el.dataset.file); if (m) m.enabled = !m.enabled; renderInstBody(false); }
    catch (e) { toast(e.message, 'err', 7000); renderInstBody(true); }
  },
  'inst-remove': async (el) => {
    const r = await confirmDialog(Tx('Entfernen?'), Tx('Die Datei wird aus der Instanz gelöscht.'), { danger: true });
    if (!r) return;
    await guard(() => api('mods:remove', INST.id, el.dataset.type, el.dataset.file), Tx('Entfernt'));
    delete INST.updates[el.dataset.file]; renderInstBody(true);
  },
  'inst-check': async () => {
    if (INST.checking) return;
    INST.checking = true; renderInstBody(false);
    try { INST.updates = await api('mods:checkUpdates', INST.id); toast(Object.keys(INST.updates).length ? Tx`${Object.keys(INST.updates).length} Update(s) verfügbar` : Tx('Alles aktuell'), 'ok'); }
    catch (e) { toast(Tx('Update-Prüfung fehlgeschlagen: ') + e.message, 'err'); }
    INST.checking = false; renderInstBody(false);
  },
  'inst-update': async (el) => {
    await guard(() => api('mods:install', INST.id, el.dataset.id, el.dataset.type), Tx('Aktualisiert'));
    INST.updates = await api('mods:checkUpdates', INST.id).catch(() => INST.updates); renderInstBody(true);
  },
  'inst-update-all': async () => {
    const r = await guard(() => api('mods:updateAll', INST.id));
    if (r) toast(r.updated ? Tx`${r.updated} aktualisiert` : Tx('Alles aktuell'), 'ok');
    INST.updates = {}; renderInstBody(true);
  },
  'inst-backup': async (el) => { el.disabled = true; el.innerHTML = Tx`${spinner()} Sichere …`; await guard(() => api('worlds:backup', INST.id, el.dataset.name), Tx('Backup erstellt')); renderInstBody(false); },
  'select-profile': async (el) => { await api('profile:select', el.dataset.id); await reload(); go('profiles'); },
  'pick-profile': async (el) => { await api('profile:select', el.value); await reload(); go(S.view); },
  'dup-profile': async (el) => { await guard(() => api('profile:duplicate', el.dataset.id), Tx('Profil dupliziert')); await reload(); go('profiles'); },
  'del-profile': async (el) => {
    const p = S.profiles.find((x) => x.id === el.dataset.id);
    const r = await confirmDialog(Tx('Profil löschen?'), Tx`„${esc(p.name)}“ wird entfernt.`, { danger: true, extra: Tx('<label class="row" style="margin-top:12px"><input type="checkbox" id="cx"> Auch Welten, Mods und Einstellungen löschen</label>') });
    if (!r) return;
    await guard(() => api('profile:delete', p.id, r.checked));
    await reload(); go('profiles');
  },
  folder: (el) => guard(() => api('profile:folder', el.dataset.id, el.dataset.sub || '')),
  'open-data': () => api('open-path'),
  'discord-join': () => { window.open(DISCORD_URL, '_blank'); dcSave({ joined: true }); $('#dc-nudge')?.remove(); },
  'dc-toggle': (el) => { const off = !dcState().off; dcSave(off ? { off } : { off, joined: false, next: 0 }); el.classList.toggle('on', !off); },
  'open-mail': () => api('open-mail'),
  'copy-text': (el) => { navigator.clipboard.writeText(el.dataset.text || '').then(() => toast(Tx('Kopiert'), 'ok')).catch(() => toast(Tx('Kopieren nicht möglich'), 'err')); },
  play: async (el) => {
    const server = el?.dataset?.addr || '';
    const world = el?.dataset?.world || '';
    const p = cur();
    const g = gameOf(p?.id);
    if (g.state === 'running') return armStop(el?.closest ? el : $('#playbtn'), () => api('game:stop', p.id));
    if (g.state === 'installing') return;
    if (!account()) {
      openModal(Tx`<h1>Anmelden</h1><p class="sub">Aurora Client benötigt ein Microsoft-Konto mit gekauftem Minecraft Java Edition.</p><div class="foot"><button class="btn" id="fn-c">Abbrechen</button><button class="btn pri" id="fn-ms">Mit Microsoft anmelden</button></div>`);
      $('#fn-c').onclick = closeModal;
      $('#fn-ms').onclick = async () => { closeModal(); actions['acc-ms'](); };
      return;
    }
    S.games[p.id] = { state: 'installing', stage: Tx('Bereite vor'), pct: 0 };
    updatePlay();
    const ok = await guard(() => api('game:launch', p.id, server, world));
    if (ok === undefined && gameOf(p.id).state !== 'running') { S.games[p.id] = { state: 'idle', stage: '', pct: 0 }; updatePlay(); }
  },
  mtype: (el) => { M.type = el.dataset.id; M.cat = ''; go('mods'); },
  mcat: (el) => { M.cat = M.cat === el.dataset.id ? '' : el.dataset.id; if ($('#mcat')) $('#mcat').value = M.cat; searchMods(); },
  mtab: (el) => { M.tab = el.dataset.id; go('mods'); },
  'st-range': (el) => { ST.range = Number(el.dataset.id); document.querySelectorAll('#st-range button').forEach((b) => b.classList.toggle('on', b === el)); drawStatsChart(); },
  srv: (el) => window.ServerBrowser.act(el),
  'mods-more': () => loadMore(searchSeq),
  install: async (el) => {
    const id = el.dataset.id;
    el.disabled = true;
    el.innerHTML = Tx`${spinner()} Lädt …`;
    if (M.type === 'modpack') {
      el.disabled = false;
      el.innerHTML = Tx`${icon('download', 15)} Installieren`;
      ModDetail.open(id, { tab: 'versions' });
      return;
    }
    const r = await guard(() => api('mods:install', cur().id, id, M.type));
    if (r) {
      toast(Tx`${r.installed.join(', ')} installiert`, 'ok');
      r.warnings.forEach((w) => toast(w, 'err', 7000));
    }
    await refreshInstalled();
    if (r && document.body.contains(el)) { el.className = 'btn sm'; el.disabled = true; el.innerHTML = Tx`${icon('check', 15)} Installiert`; }
    else if (document.body.contains(el)) { el.disabled = false; el.className = 'btn sm pri'; el.innerHTML = Tx`${icon('download', 15)} Installieren`; }
  },
  'install-featured': async (el) => {
    el.disabled = true; el.innerHTML = Tx`${spinner()} Lädt …`;
    const ok = await guard(() => api('mods:install-featured', cur().id));
    await refreshInstalled();
    if (ok && document.body.contains(el)) { el.className = 'btn sm'; el.innerHTML = Tx`${icon('check', 15)} Installiert`; toast(Tx('Aurora Boost installiert'), 'ok'); }
  },
  'toggle-mod': async (el) => { await guard(() => api('mods:toggle', cur().id, el.dataset.file)); renderModBody(); },
  'rm-mod': async (el) => { await guard(() => api('mods:remove', cur().id, el.dataset.type, el.dataset.file), Tx('Entfernt')); renderModBody(); },
  'update-all': async (el) => {
    el.disabled = true; el.innerHTML = Tx`${spinner()} Prüfe …`;
    const r = await guard(() => api('mods:updateAll', cur().id));
    if (r) { toast(r.updated ? Tx`${r.updated} Mod(s) aktualisiert` : Tx('Alles aktuell'), 'ok'); r.warnings.forEach((w) => toast(w, 'err', 7000)); }
    renderModBody();
  },
  opreset: (el) => { OP.preset = el.dataset.id; $$('#presets button').forEach((c) => c.classList.toggle('on', c === el)); $('#preset-desc').textContent = presetText(OP.preset); },
  oapply: async (el) => {
    if (OP.running) return;
    const p = cur();
    const pr = OPT_PRESETS[OP.preset];
    if (pr.mods !== 'none' && p.loader === 'vanilla') {
      await api('profile:save', { ...p, loader: 'fabric' });
      await reload();
    }
    OP.running = true; OP.steps = [];
    el.disabled = true; el.innerHTML = Tx`${spinner()} Optimiere …`;
    const r = await guard(() => api('opt:apply', p.id, { mods: pr.mods, options: pr.options, jvm: true, card: OP.preset }));
    OP.running = false;
    el.disabled = false; el.innerHTML = Tx`${icon('bolt')} Optimierung anwenden`;
    if (r) {
      const ok = r.filter((x) => x.ok).length;
      toast(pr.mods === 'none' ? Tx('Einstellungen optimiert') : Tx`${ok}/${r.length} Mods installiert · Einstellungen & JVM optimiert`, 'ok');
      await reload();
      OP.opts = await api('opt:get', p.id); renderVideo(); refreshScore();
    }
  },
  'ram-rec': async () => { await saveProfilePatch({ ram: S.sys.recommendedRam }); go('optimize'); },
  vpreset: async (el) => { OP.opts = await guard(() => api('opt:presetOptions', cur().id, el.dataset.id), Tx('Videoeinstellungen angewendet')) || OP.opts; renderVideo(); },
  vsync: async () => { const v = OP.opts.enableVsync === 'true' ? 'false' : 'true'; OP.opts.enableVsync = v; await api('opt:set', cur().id, { enableVsync: v }); renderVideo(); },
  join: (el) => actions.play(el),
  'add-server': () => {
    openModal(Tx`<h1>Server hinzufügen</h1><div class="field"><label class="f">Name</label><input type="text" id="sv-n" placeholder="Mein Server"></div><div class="field"><label class="f">Adresse</label><input type="text" id="sv-a" placeholder="mc.example.net"></div><div class="foot"><button class="btn" id="sv-c">Abbrechen</button><button class="btn pri" id="sv-ok">Hinzufügen</button></div>`);
    $('#sv-c').onclick = closeModal;
    $('#sv-ok').onclick = async () => { if (await guard(async () => { await api('servers:add', $('#sv-n').value, $('#sv-a').value); return true; })) { closeModal(); await reload(); go('home'); } };
  },
  'server-packs': () => {
    const PACKS = [
      ['Hypixel', 'mc.hypixel.net', Tx('Bedwars, SkyWars, SkyBlock und viele Minispiele. Der größte Server überhaupt.')],
      ['CubeCraft', 'play.cubecraft.net', Tx('Minispiele wie EggWars, SkyWars und Parkour.')],
      ['GommeHD', 'gommehd.net', Tx('Deutscher Minispiel-Server (BedWars, SkyWars, Cores).')],
      ['Wynncraft', 'play.wynncraft.com', Tx('Großes MMORPG-Abenteuer mit Quests und Klassen.')],
      ['Minemen Club', 'minemen.club', Tx('PvP-Server mit Duellen und Ranglisten.')],
      ['ManaCube', 'play.manacube.com', Tx('Survival, Prison und Skyblock.')],
      ['2b2t', '2b2t.org', Tx('Der älteste Anarchie-Server, ohne Regeln.')],
    ];
    const rows = PACKS.map(([n, a, d], i) => Tx`<div class="srv" style="align-items:center"><div class="ico">${icon('server', 20)}</div><div class="info"><b>${esc(n)}</b><span>${esc(d)}</span></div><button class="btn sm" data-pack-add="${i}">${icon('plus', 14)}</button><button class="btn sm pri" data-pack-join="${i}">${icon('play', 14)} Beitreten</button></div>`).join('');
    openModal(Tx`<h1>Server-Pakete</h1><p class="sub">Beliebte Server mit einem Klick: Aurora Boost ist schon dabei, Minimap und Freecam sind je nach Server gesperrt oder erlaubt.</p><div id="packs" style="display:grid;gap:8px;max-height:340px;overflow:auto;margin:10px 0">${rows}</div><div class="foot"><button class="btn" id="pk-c">Schließen</button></div>`);
    $('#pk-c').onclick = closeModal;
    const addPack = async (i) => { const [n, a] = PACKS[i]; if (!S.servers.some((x) => x.address === a)) { await api('servers:add', n, a); await reload(); } };
    for (const b of document.querySelectorAll('[data-pack-add]')) b.onclick = async () => { await guard(() => addPack(+b.dataset.packAdd), Tx('Server hinzugefügt')); closeModal(); go('home'); };
    for (const b of document.querySelectorAll('[data-pack-join]')) b.onclick = async () => { await addPack(+b.dataset.packJoin); closeModal(); actions.play({ dataset: { addr: PACKS[+b.dataset.packJoin][1] } }); };
  },
  'del-server': async (el) => { await api('servers:remove', el.dataset.id); await reload(); go('home'); },
  backup: async (el) => { el.disabled = true; el.innerHTML = Tx`${spinner()} Sichere …`; await guard(() => api('worlds:backup', cur().id, el.dataset.name), Tx('Backup erstellt')); go('worlds'); },
  restore: async (el) => {
    const r = await confirmDialog(Tx('Backup wiederherstellen?'), Tx('Die aktuelle Welt wird nicht gelöscht, sondern umbenannt (…_vor_wiederherstellung).'));
    if (r) { await guard(() => api('worlds:restore', cur().id, el.dataset.file), Tx('Wiederhergestellt')); go('worlds'); }
  },
  'del-backup': async (el) => { await guard(() => api('worlds:deleteBackup', cur().id, el.dataset.file)); go('worlds'); },
  'open-shot': (el) => openShot(el.dataset.name),
  'shot-open': (el) => api('screens:open', cur().id, el.dataset.name),
  'shot-del': async (el) => {
    const r = await confirmDialog(Tx('Screenshot löschen?'), Tx('Das Bild wird endgültig von deinem Rechner entfernt.'), { danger: true }); if (!r) return;
    await guard(() => api('screens:delete', cur().id, el.dataset.name)); closeModal(); go(S.view);
  },
  'cloud-link': async (el) => {
    const st = await api('cloud:status').catch(() => null);
    if (!st?.connected) { toast(Tx('Verbinde zuerst die AuroraCloud (Navigation: Cloud).'), 'err', 6000); return; }
    const old = el.innerHTML; el.disabled = true; el.innerHTML = `${spinner()} ${Tx('Lädt hoch …')}`;
    const r = await guard(() => api('cloud:shareShot', el.dataset.pid || null, el.dataset.name, 7));
    if (document.body.contains(el)) { el.disabled = false; el.innerHTML = old; }
    if (r) toast(Tx`Link kopiert, gültig bis ${new Date(r.until).toLocaleDateString(Tx.locale)}`, 'ok', 6000);
  },
  'shot-copy': async (el) => { await guard(() => api('screens:copy', cur().id, el.dataset.name), Tx('Bild in die Zwischenablage kopiert')); },
  'lb-prev': () => lbStep(-1),
  'lb-next': () => lbStep(1),
  cloud: (el) => window.AuroraCloud.act(el),
  'ev-act': (el) => window.EventPacks?.act(el),
  'ev-toggle': (el) => { const on = !EventPacks.enabled(); EventPacks.setEnabled(on); el.classList.toggle('on', on); toast(on ? Tx('Event-Design an') : Tx('Event-Design aus: dein Farbthema ist zurück'), 'ok'); },
  'set-lang': async (el) => { if (el.dataset.id === (S.settings.lang || 'auto')) return; await guard(() => api('lang:set', el.dataset.id, SET.tab, S.view === 'instance' ? 'profiles' : S.view)); },
  'set-mode': (el) => { lsSet('aurora-mode', el.dataset.id); applyMode(); $$('.qs-mode button').forEach((b) => b.classList.toggle('on', b.dataset.id === el.dataset.id)); $$('.qs-mode').forEach((t) => t.style.setProperty('--i', el.dataset.id === 'light' ? 1 : 0)); },
  'acc-menu': (el) => accountMenu(el),
  'acc-advanced': () => { SET.tab = 'account'; go('settings', true); },
  'set-tab': (el) => { SET.tab = el.dataset.id; $$('.set-nav button').forEach((b) => b.classList.toggle('on', b === el)); $('#setbody').innerHTML = setSection(SET.tab); const bd = $('#setbody'); bd.classList.remove('swap'); void bd.offsetWidth; bd.classList.add('swap'); },
  'gal-tab': (el) => { G.tab = el.dataset.id; lsSet('aurora-gal-tab', G.tab); $$('#gtabs button').forEach((b) => b.classList.toggle('on', b === el)); drawGallery(); },
  'gal-size': (el) => { G.size = el.dataset.id; lsSet('aurora-gal-size', G.size); $$('#gsize button').forEach((b) => b.classList.toggle('on', b === el)); drawGallery(); },
  'gal-sort': (el) => { G.sort = el.value; lsSet('aurora-gal-sort', G.sort); drawGallery(); },
  theme: (el) => { if (PLUS_THEMES[el.dataset.id] && !isPlus()) return toast(Tx('Dieses Farbthema gibt es nur mit Aurora+.')); if (window.CustomBg?.accent()) { window.CustomBg.release(); go('settings'); } applyTheme(el.dataset.id); $$('#themes i').forEach((i) => i.classList.toggle('on', i === el)); },
  'copy-log': () => { navigator.clipboard.writeText(S.logs.join('\n')); toast(Tx('Log kopiert'), 'ok'); },
  'clear-log': () => { S.logs = []; go('console'); },
  'acc-select': async (el) => { await api('account:select', el.dataset.id); await reload(); go(S.view); },
  'acc-remove': async (el) => { await api('account:remove', el.dataset.id); await reload(); go('settings'); },
  'settings-export': async (el) => {
    const id = el.dataset.id;
    const sum = await guard(() => api('settings:summary', id));
    if (!sum) return;
    const cur = S.profiles.find((x) => x.id === id);
    openModal(Tx`<h1>Einstellungen speichern</h1><p class="sub">Das Einstellungsprofil landet in deiner Bibliothek und ist danach in jeder Instanz über „Importieren“ schnell auswählbar.</p>
      <div class="field" style="margin-top:12px"><input type="text" id="sx-name" maxlength="50" value="${esc(cur?.name || Tx('Einstellungen'))}" placeholder="Name des Einstellungsprofils"></div>
      <div class="col" style="gap:8px;margin-top:12px">${sum.map((c) => `<label class="chk"><input type="checkbox" data-cat="${c.id}" ${c.count ? 'checked' : 'disabled'}> <span>${esc(c.label)} <span class="sub">(${c.count} ${c.count === 1 ? Tx('Datei') : Tx('Dateien')})</span></span></label>`).join('')}
      <label class="chk"><input type="checkbox" id="sx-mods" checked> <span>Liste der installierten Mods mitgeben <span class="sub">(zum Nachinstallieren beim Import)</span></span></label>
      <label class="chk"><input type="checkbox" id="sx-file"> <span>Zusätzlich als Datei exportieren <span class="sub">(zum Weitergeben an andere)</span></span></label></div>
      <div class="foot"><button class="btn" id="sx-c">Abbrechen</button><button class="btn pri" id="sx-ok">${icon('upload', 15)} Speichern</button></div>`);
    $('#sx-c').onclick = closeModal;
    $('#sx-ok').onclick = async () => {
      const cats = $$('input[data-cat]').filter((i) => i.checked).map((i) => i.dataset.cat);
      const name = $('#sx-name').value.trim();
      if (!name) return toast(Tx('Bitte einen Namen eingeben'), 'err');
      if (!cats.length) return toast(Tx('Bitte mindestens eine Kategorie wählen'), 'err');
      const withFile = $('#sx-file').checked;
      const r = await guard(() => api('sprofile:save', id, cats, $('#sx-mods').checked, name));
      if (!r) return;
      if (withFile) await guard(() => api('settings:export', id, cats, $('#sx-mods').checked));
      closeModal();
      toast(Tx`„${name}“ gespeichert (${r.files} Dateien)`, 'ok');
    };
  },
  'export-mrpack': async (el) => {
    const id = el.dataset.id;
    const cur = S.profiles.find((x) => x.id === id);
    openModal(Tx`<h1>Als Modrinth-Modpack exportieren</h1><p class="sub">Erzeugt eine .mrpack-Datei, die in der Modrinth App, Prism und anderen Launchern genau diese Instanz ergibt: Mods von Modrinth als exakte Versionen, alles andere (Konfigurationen, Optionen, Serverliste, eigene Mods) 1:1 als Overrides.</p>
      <div class="field" style="margin-top:12px"><input type="text" id="mx-name" maxlength="80" value="${esc(cur?.name || 'Modpack')}" placeholder="Name"></div>
      <div class="field" style="margin-top:8px"><input type="text" id="mx-ver" maxlength="40" value="1.0.0" placeholder="Version"></div>
      <div class="col" style="gap:8px;margin-top:12px">
        <label class="chk"><input type="checkbox" id="mx-saves" checked> <span>Welten mitnehmen <span class="sub">(kann groß werden, Grenze 4 GB)</span></span></label>
        <label class="chk"><input type="checkbox" id="mx-shots" checked> <span>Screenshots mitnehmen</span></label></div>
      <div class="foot"><button class="btn" id="mx-c">Abbrechen</button><button class="btn pri" id="mx-ok">${icon('upload', 15)} Exportieren</button></div>`);
    $('#mx-c').onclick = closeModal;
    $('#mx-ok').onclick = async () => {
      const name = $('#mx-name').value.trim(); if (!name) return toast(Tx('Bitte einen Namen eingeben'), 'err');
      const opts = { name, versionId: $('#mx-ver').value.trim() || '1.0.0', saves: $('#mx-saves').checked, screenshots: $('#mx-shots').checked };
      openModal(Tx`<h1>Exportiere …</h1><p class="sub" id="impmsg">Starte</p><div class="pbar on" style="margin-top:12px"><i id="impbar" style="width:4%"></i></div>`);
      const r = await guard(() => api('export:mrpack', id, opts));
      closeModal();
      if (r) toast(Tx`Exportiert: ${r.files} Modrinth-Dateien, ${r.overrides} Overrides${r.warnings.length ? Tx` (${r.warnings.length} Hinweise)` : ''}`, 'ok', 7000);
    };
  },
  'settings-import': async (el) => {
    const id = el.dataset.id;
    const lib = await guard(() => api('settings:library'));
    if (!lib) return;
    const cur = S.profiles.find((x) => x.id === id);
    const items = lib.map((p) => Tx`<div class="card mrow lift" style="padding:10px 14px;cursor:pointer" data-act="settings-pick" data-id="${id}" data-file="${esc(p.file)}">
        <div class="noimg" style="width:40px;height:40px">${icon('layers', 20)}</div>
        <div class="info"><b>${esc(p.title)}</b><span>${esc(p.name)} · Minecraft ${esc(p.mc)} · ${p.files} Dateien${p.mods ? ' · ' + p.mods + ' Mods' : ''}</span></div>
        <button class="btn sm danger" data-act="settings-remove" data-id="${id}" data-file="${esc(p.file)}" title="Aus der Bibliothek löschen">${icon('trash', 14)}</button></div>`).join('');
    openModal(Tx`<h1>Einstellungen importieren</h1><p class="sub">Wähle ein gespeichertes Einstellungsprofil für <b>${esc(cur?.name || '')}</b>.</p>
      <div class="list" style="margin-top:12px;max-height:340px;overflow:auto">${items || Tx`<div class="empty" style="padding:24px 10px">${icon('layers', 32)}<p>Noch keine gespeicherten Profile. Speichere zuerst die Einstellungen einer Instanz über „Einstellungen exportieren“.</p></div>`}</div>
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
    if (!(await confirmDialog(Tx('Profil löschen'), Tx('Dieses Einstellungsprofil aus der Bibliothek löschen?')))) return;
    await guard(() => api('settings:remove', el.dataset.file));
    actions['settings-import']({ dataset: { id: el.dataset.id } });
  },
  'acc-ms': async () => {
    openModal(Tx`<h1>Microsoft-Anmeldung</h1><p class="sub" id="msinfo">${spinner()} Ein Anmeldefenster geht gleich auf. Melde dich dort mit deinem Microsoft-Konto an.</p><div class="foot"><button class="btn" id="mscl">Schließen</button></div>`);
    $('#mscl').onclick = closeModal;
    await guard(() => api('account:msLogin'));
    closeModal();
    await reload();
    go(S.view);
  },
  'skin-name': () => { lsSet('aurora-skin-name', $('#skinname').value.trim()); lsSet('aurora-skin-file', ''); toast(Tx('Skin gesetzt'), 'ok'); },
  'skin-reset': () => { lsSet('aurora-skin-name', ''); lsSet('aurora-skin-file', ''); go('settings'); toast(Tx('Skin zurückgesetzt'), 'ok'); },
  'check-update': () => checkUpdate(true),
  'do-update': async () => {
    S.updating = { phase: 'download', pct: 0 };
    drawUpdate();
    const r = await guard(() => api('update:install'));
    if (r === undefined) { S.updating = null; closeModal(); if ($('#updatebox')) $('#updatebox').innerHTML = updateBanner(); }
  },
  'set-autoperf': async () => { await api('settings:save', { autoPerf: S.settings.autoPerf === false }); await reload(); go('settings'); },
  'set-automod': async () => { await api('settings:save', { autoInstallMod: S.settings.autoInstallMod === false }); await reload(); go('settings'); },
  'set-conwin': async () => { await api('settings:save', { consoleWindow: S.settings.consoleWindow === false }); await reload(); go('settings'); },
  'console-win': () => ConsoleSheet.open(),
  'set-thin': () => { lsSet('aurora-clean-thin', cleanOn('thin') ? 'off' : 'on'); applyClean(); go('settings'); },
  'set-calm': () => { lsSet('aurora-clean-calm', cleanOn('calm') ? 'off' : 'on'); applyClean(); go('settings'); },
  'sky-time': (el) => { window.WinterBg?.setTime(el.dataset.id); document.querySelectorAll('[data-act="sky-time"]').forEach((b) => b.classList.toggle('on', b === el)); },
  'sky-clouds': (el) => { window.WinterBg?.setClouds(el.dataset.id); document.querySelectorAll('[data-act="sky-clouds"]').forEach((b) => b.classList.toggle('on', b === el)); },
  'set-lg': () => { window.LiquidGlass?.set(!window.LiquidGlass.enabled()); go('settings'); },
  'home-layout': async (el) => { await api('settings:save', { homeLayout: el.dataset.id }); await reload(); go('settings'); },
  'set-dcoverlay': async () => { await api('settings:save', { discordOverlay: S.settings.discordOverlay === false }); await reload(); go('settings'); },
  'dc-connect': async () => { toast(Tx('Bitte die Anfrage in Discord bestätigen …'), 'info', 6000); if (await guard(() => api('discord:overlay-connect'))) { toast(Tx('Discord-Overlay verbunden'), 'ok'); dcOverlayStatus(); } },
  'dc-disconnect': async () => { await guard(() => api('discord:overlay-disconnect')); dcOverlayStatus(); },
  'set-tray': async () => { await api('settings:save', { tray: !(S.settings.tray ?? S.sys?.platform !== 'linux') }); await reload(); go('settings'); },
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
    try { const url = await readSkinFile(f); await guard(() => api('skins:add', f.name.replace(/\.png$/i, ''), url, 'classic'), Tx('Skin hinzugefügt')); go('skins'); } catch (err) { toast(err.message, 'err', 6000); }
    return;
  }
  if (e.target.id === 'skinfile' && e.target.files[0]) {
    const f = e.target.files[0];
    if (f.size > 200000) return toast(Tx('Datei zu groß (max. 200 KB)'), 'err');
    const r = new FileReader();
    r.onload = () => { lsSet('aurora-skin-file', r.result); toast(Tx('Skin gesetzt'), 'ok'); };
    r.readAsDataURL(f);
  }
  if (e.target.matches('select[data-act]')) actions[e.target.dataset.act]?.(e.target, e);
  if (e.target.id === 'fr-mic') {
    lsSet('aurora-mic', e.target.value || null);
    if (PARTY.voice) { leaveVoice(); await joinVoice(); }
  }
  if (e.target.id === 'defram') api('settings:save', { defaultRam: +e.target.value }).then(reload);
  if (['st-ch', 'st-cd', 'st-iv'].includes(e.target.id)) streamSave({});
  if (e.target.dataset.optsel) { OP.opts[e.target.dataset.optsel] = e.target.value; api('opt:set', cur().id, { [e.target.dataset.optsel]: e.target.value }); }
  if (e.target.dataset.opt) api('opt:set', cur().id, { [e.target.dataset.opt]: e.target.value });
});
document.addEventListener('input', (e) => {
  if (e.target.dataset.vol) {
    const key = e.target.dataset.vol;
    lsSet('aurora-vol-' + key, e.target.value);
    const d = VOICE.dec.get(key); if (d) d.gain.gain.value = +e.target.value / 100;
  }
  if (e.target.id === 'gq') { G.q = e.target.value; drawGallery(); }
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
aurora.on('calendar', (m) => window.AdventCalendar.opened(m));
aurora.on('coins', (m) => { const was = isPlus(); const doors = window.AdventCalendar.count(); COSM.eco = m; if (doors !== window.AdventCalendar.count()) renderSide(); window.AdventCalendar.refresh(); try { applyTheme(curTheme()); if (was !== isPlus()) { renderSide(); if (['plus', 'settings', 'cloud'].includes(S.view)) go(isPlus() ? S.view : (S.view === 'settings' ? S.view : 'home')); } } catch {  } if ($('#cos-bal')) { cosDecorate(); if (COSM.tab === 'quests') cosRenderQuests(); } window.EventPacks?.onCoins(); });
aurora.on('hub-toast', (t) => toast(t, 'ok', 6000));
aurora.on('hub-popup', (t) => codeTextDialog(t));
aurora.on('open-chat', (name) => { if ($('#modal').classList.contains('open')) closeModal(); openChat(name); });
aurora.on('toast-main', (t) => toast(t, 'err', 6000));
aurora.on('clip-saved', (n) => { toast(Tx('Clip gespeichert: ') + n, 'ok', 6000); if (S.view === 'gallery') go('gallery'); });
aurora.on('hub-dm', ({ with: w, message }) => {
  const me = (S.hub.name || '').toLowerCase();
  if (S.chat && S.chat.with === w) {
    S.chat.messages.push(message); drawChat(true);
    if (message.from.toLowerCase() !== me) api('hub:dm-read', w).catch(() => {});
  } else if (message.from.toLowerCase() !== me) {
    const what = message.type === 'share' ? { screenshot: Tx('einen Screenshot'), clip: Tx('einen Clip'), modpack: Tx('ein Modpack') }[message.kind] + Tx(' geschickt') : message.text.slice(0, 80);
    toast(`${message.from}: ${what}`, 'ok', 6000);
  }
});
aurora.on('progress', ({ profileId, stage, done, total }) => {
  if (!profileId) return;
  const g = gameOf(profileId);
  g.stage = stage;
  g.done = done; g.total = total;
  g.pct = total ? Math.round((done / total) * 100) : 0;
  updatePlay();
});
aurora.on('game-state', ({ profileId, pstate, games, code }) => {
  if (!profileId || !games) return;
  const was = gameOf(profileId).state;
  syncGames(games);
  S.running = anyGame();
  updatePlay();
  if (pstate === 'idle' && was === 'running') {
    if (code && code !== 0) toast(Tx`Das Spiel wurde mit Code ${code} beendet. Details findest du in der Konsole.`, 'err', 8000);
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
  openModal(Tx`<h1>Microsoft-Anmeldung</h1><p class="sub">Öffne <b>${esc(url)}</b> und gib diesen Code ein:</p><br><div class="code">${esc(code)}</div><p class="sub" style="margin-top:14px">${spinner()} Ich warte auf deine Anmeldung …</p><div class="foot"><button class="btn" id="mscl">Abbrechen</button></div>`);
  $('#mscl').onclick = closeModal;
  navigator.clipboard.writeText(code).catch(() => {});
});


function askEventDesign() {
  const EP = window.EventPacks; const ev = EP?.available?.();
  if (!ev || lsGet('aurora-eventpacks-asked')) return;
  openModal(Tx`<h1>${icon('star', 20)} Event-Designs?</h1>
    <p class="sub">Zu Anlässen wie <b>${esc(ev.title)}</b> schmückt sich der Launcher für eine Weile. Wie viel Deko du möchtest, bestimmst du selbst. Danach kommt dein Farbthema automatisch zurück.</p>
    <div data-evdeko></div>
    <p class="sub" style="font-size:12.5px;margin-top:14px">${icon('settings', 13)} Du kannst alles <b>jederzeit</b> ändern: <b>Setup → Darstellung → Event-Design</b>. Diese Frage kommt nur einmal.</p>
    <div class="foot"><button class="btn" id="evq-no">Nein, lieber nicht</button><button class="btn pri" id="evq-yes">Ja, gerne</button></div>`);
  const done = (on) => { lsSet('aurora-eventpacks-asked', '1'); closeModal(); EP.setEnabled(on); evMirror(); toast(on ? Tx('Event-Designs sind an. Ändern kannst du das jederzeit in Setup → Darstellung.') : Tx('Event-Designs sind aus. Du kannst sie jederzeit in Setup → Darstellung einschalten.'), 'ok', 5500); };
  $('#evq-yes').onclick = () => done(true);
  $('#evq-no').onclick = () => done(false);
}

function askCalm() {
  if (lsGet('aurora-calm-asked')) return;
  if ($('#modal').classList.contains('open')) return setTimeout(askCalm, 1500);
  lsSet('aurora-calm-asked', '1');
  openModal(Tx`<h1>Hintergrund weichzeichnen?</h1>
    <p class="sub">Die Landschaft kann auf allen Seiten außer Start weich und dunkler werden, dann lässt sich alles ruhiger lesen.</p>
    <div class="calm-pick"><button data-calm="off"><span></span><b>Scharf lassen</b></button><button data-calm="on"><span class="blur"></span><b>Weichzeichnen</b></button></div>
    <p class="sub keep fr-hint">Du kannst das jederzeit ändern: Setup → Darstellung. Diese Frage kommt nur einmal.</p>`);
  document.querySelectorAll('[data-calm]').forEach((b) => { b.onclick = () => { lsSet('aurora-clean-calm', b.dataset.calm); applyClean(); closeModal(); }; });
}

const EV_KEYS = ['aurora-eventpacks', 'aurora-eventpacks-asked', 'aurora-ev-deko'];
function evSnapshot() { const o = {}; for (const k of EV_KEYS) { const v = lsGet(k); if (v != null) o[k] = v; } return o; }
async function evRestore() {
  try {
    const saved = S.settings.evPrefs;
    if (saved && saved['aurora-eventpacks-asked'] && !lsGet('aurora-eventpacks-asked')) {
      for (const k of EV_KEYS) lsSet(k, saved[k] || null);
      window.EventPacks?.sync?.();
    }
  } catch {  }
}
let evLast = '';
async function evMirror() {
  try {
    const snap = evSnapshot(); const j = JSON.stringify(snap);
    if (!snap['aurora-eventpacks-asked'] || j === evLast) return;
    evLast = j; await api('settings:save', { evPrefs: snap }); if (S.settings) S.settings.evPrefs = snap;
  } catch {  }
}

if (window.EventPacks) {
  EventPacks.onChange = () => { applyTheme(curTheme()); renderSide(); if (S.view) go(S.view); };
  EventPacks.onReady = () => { applyTheme(curTheme()); renderSide(); window.EventPacks.afterRender(S.view); };
}
(async () => {
  applyTheme(curTheme());
  try { COSM.eco = COSM.eco || (await api('coins:state')) || null; applyTheme(curTheme()); } catch {  }
  try { await reload(); } catch (e) { toast(e.message, 'err'); }
  await evRestore(); evLast = JSON.stringify(S.settings?.evPrefs || {}); evMirror(); setInterval(evMirror, 20000);
  try { S.appVersion = await api('app:version'); } catch {  }
  { const q = new URLSearchParams(location.search); if (q.get('tab')) SET.tab = q.get('tab'); go(q.get('view') || 'home'); }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', () => window.Shortcuts.boot(), { once: true }); else window.Shortcuts.boot();
  checkUpdate(false);
  setTimeout(askEventDesign, 1200);
  if (!/nosplash/.test(location.search)) setTimeout(askCalm, 1600);
  if (!/view=/.test(location.search)) dcSave({ starts: (dcState().starts || 0) + 1 });
  setTimeout(dcNudge, 25000);
  setInterval(dcNudge, 20 * 60000);
})();


(() => {
  const open = { menu: null, owner: null };
  const closeMenu = () => { if (open.menu) { window.Motion.leaveMenu(open.menu); open.menu = null; open.owner?.classList.remove('open'); open.owner = null; } };
  const fill = (el, o) => {
    const name = o?.textContent || '', sub = o?.dataset.sub || '', key = `${name}|${sub}`;
    if (el.dataset.key === key) return;
    el.dataset.key = key;
    el.replaceChildren(Object.assign(document.createElement('span'), { textContent: name }));
    if (sub) el.append(Object.assign(document.createElement('small'), { textContent: sub }));
  };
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
    const sync = () => { fill(btn.firstChild, sel.selectedOptions[0]); btn.disabled = sel.disabled; };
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
        fill(it, o);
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
      const below = window.innerHeight - r.bottom - 14, above = r.top - 14;
      const want = Math.min(menu.offsetHeight, 320);
      const down = below >= want || below >= above;
      menu.style.maxHeight = Math.max(90, Math.min(320, down ? below : above)) + 'px';
      menu.style.left = Math.max(8, Math.min(r.left + r.width / 2 > window.innerWidth / 2 ? r.right - menu.offsetWidth : r.left, window.innerWidth - menu.offsetWidth - 8)) + 'px';
      if (down) menu.style.top = r.bottom + 6 + 'px';
      else menu.style.bottom = window.innerHeight - r.top + 6 + 'px';
      menu.classList.toggle('up', !down);
      const sel0 = menu.querySelector('.ddi.on');
      if (sel0) menu.scrollTop = sel0.offsetTop - (menu.clientHeight - sel0.offsetHeight) / 2;
      btn.classList.add('open');
      open.menu = menu; open.owner = btn; open.top = r.top;
    });
  }
  const scan = () => { if (open.owner && !open.owner.isConnected) closeMenu(); document.querySelectorAll('select').forEach(enhance); document.querySelectorAll('select.dd-native').forEach((s) => s._ddSync?.()); };
  new MutationObserver(scan).observe(document.body, { childList: true, subtree: true });
  document.addEventListener('click', closeMenu);
  document.addEventListener('keydown', (e) => { if (e.key === 'Escape') closeMenu(); });
  window.addEventListener('blur', closeMenu);
  window.addEventListener('resize', closeMenu);
  document.addEventListener('scroll', (e) => { if (open.menu && e.target !== open.menu && Math.abs(open.owner.getBoundingClientRect().top - open.top) > 2) closeMenu(); }, true);
  setInterval(() => document.querySelectorAll('select.dd-native').forEach((s) => s._ddSync?.()), 400);
  scan();
})();
