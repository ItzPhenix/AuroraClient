const Tx = require('./renderer/i18n');
const { app, BrowserWindow, ipcMain, safeStorage, shell, dialog, desktopCapturer, session, globalShortcut, Notification, clipboard, ClipboardItem, nativeImage } = require('electron');
const path = require('path');
const fs = require('fs');
const os = require('os');
const crypto = require('crypto');

const P = require('./src/core/paths');
const S = require('./src/core/store');
const Lang = require('./src/core/lang');
const M = require('./src/core/mojang');
const L = require('./src/core/launcher');
const A = require('./src/core/accounts');
const Mod = require('./src/core/modrinth');
const O = require('./src/core/optimize');
const Loader = require('./src/core/loader');
const X = require('./src/core/extras');
const Upd = require('./src/core/updater');
const Hub = require('./src/core/hub');
const Cloud = require('./src/core/cloud');
const Doctor = require('./src/core/crashdoctor');
const Share = require('./src/core/share');
const Discord = require('./src/core/discord');
const Api = require('./src/core/api');
const Importer = require('./src/core/importer');
const Skins = require('./src/core/skins');
const TrayIcon = require('./src/core/tray');
const Shortcuts = require('./src/core/shortcuts');
const DISCORD_APP_ID = '1574471006813159515';

if (process.platform === 'linux') {
  try {
    const st = fs.statSync(path.join(path.dirname(process.execPath), 'chrome-sandbox'));
    if (!(st.mode & 0o4000) || st.uid !== 0) app.commandLine.appendSwitch('no-sandbox');
  } catch { app.commandLine.appendSwitch('no-sandbox'); }
}

let win = null;
const games = new Map();
const starting = new Set();

let launching = null;
let launchStage = ''; let launchError = '';
const RUNFILE = path.join(P.root, 'running.json');
const saveRuns = () => { try { const own = [...games.values()].filter((c) => !c.isTest); if (own.length) fs.writeFileSync(RUNFILE, JSON.stringify(own.map((c) => c.run))); else fs.unlinkSync(RUNFILE); } catch {  } };
const lastGame = () => [...games.values()].pop() || null;
const aggState = () => (games.size ? 'running' : starting.size ? 'installing' : 'idle');
const gameStates = () => { const o = {}; for (const id of starting) o[id] = 'installing'; for (const id of games.keys()) o[id] = 'running'; return o; };
const pidAlive = (pid) => { try { process.kill(pid, 0); return true; } catch (e) { return e.code === 'EPERM'; } };
function pidIsJava(pid) {
  if (!pidAlive(pid)) return false;
  try {
    const { execFileSync } = require('child_process');
    const out = process.platform === 'win32'
      ? execFileSync('tasklist', ['/FI', `PID eq ${pid}`, '/FO', 'CSV', '/NH'], { encoding: 'utf8', windowsHide: true })
      : execFileSync('ps', ['-p', String(pid), '-o', 'comm='], { encoding: 'utf8' });
    return /java/i.test(out);
  } catch { return true; }
}

const CON_CH = new Set(['log', 'game-state', 'progress']);
const CON = { logs: [], profile: null, state: 'idle', since: 0 };
const gameState = (profileId, pstate, extra = {}) => emit('game-state', { state: aggState(), profileId, pstate, games: gameStates(), ...extra });
const emit = (c, d) => {
  if (win && !win.isDestroyed()) win.webContents.send(c, d);
  if (c === 'game-state' || c === 'hub') TrayIcon.refresh();
  if (!CON_CH.has(c)) return;
  if (c === 'log') { CON.logs.push(d); if (CON.logs.length > 6000) CON.logs.splice(0, CON.logs.length - 6000); }
  if (c === 'game-state') { CON.state = d.state; if (d.state === 'running' && !CON.since) CON.since = Date.now(); }
};

function openConsoleWindow(profile, reset = true) {
  if (reset) {
    CON.logs = [];
    CON.since = 0;
    CON.state = 'installing';
  }
  if (profile) CON.profile = { id: profile.id, name: profile.name, mc: profile.mc, loader: profile.loader, color: profile.color };
  if (win && !win.isDestroyed()) win.webContents.send('console-reset', { profile: CON.profile, show: true });
}


function handle(name, fn) {
  ipcMain.handle(name, async (_e, ...a) => {
    try { return { ok: true, data: await fn(...a) }; }
    catch (e) { console.error(`[${name}]`, e); return { ok: false, error: e.message || String(e) }; }
  });
}

const profileById = (id) => {
  const p = S.get().profiles.find((x) => x.id === id);
  if (!p) throw new Error(Tx('Profil nicht gefunden'));
  return p;
};

const slug = (s) => s.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '').slice(0, 24) || 'profil';

handle('state', async () => {
  const cfg = S.get();
  if (!cfg.profiles.length) {
    try {
      const man = await M.getManifest();
      cfg.profiles.push({
        id: 'standard-' + crypto.randomBytes(2).toString('hex'), name: Tx('Aurora Standard'), mc: man.latest.release,
        loader: 'fabric', loaderVersion: null, ram: O.recommendedRam(), jvmPreset: 'performance', jvmArgs: '',
        width: 0, height: 0, javaPath: '', color: '#8b5cf6', lastPlayed: null, created: Date.now(),
      });
      cfg.selectedProfile = cfg.profiles[0].id;
      S.save();
    } catch {  }
  }
  return {
    ...cfg,
    running: games.size > 0,
    games: gameStates(),
    sys: { ram: os.totalmem(), cpus: os.cpus().length, platform: process.platform, data: P.root, recommendedRam: O.recommendedRam() },
  };
});

handle('versions', async () => {
  const man = await M.getManifest();
  return { latest: man.latest, versions: man.versions.map((v) => ({ id: v.id, type: v.type })) };
});

handle('loader-versions', (loader, mc) => Loader.listVersions(String(loader), String(mc)));
const LANGS = ['auto', 'de', 'en'];
ipcMain.on('lang:current', (e) => { e.returnValue = Tx.lang; });
handle('lang:get', () => { const st = S.get().settings; return { choice: st.lang || 'auto', lang: Tx.lang, country: st.langCountry || '' }; });
handle('ui:mode', (mode) => {
  const light = mode === 'light';
  scaler?.tint(light ? '#171b33' : '#e6e8ff');
  if (win && !win.isDestroyed()) win.setBackgroundColor(light ? '#eceef7' : '#0a0c16');
});
handle('lang:set', async (v, tab, view) => {
  if (!LANGS.includes(v)) throw new Error('lang');
  S.get().settings.lang = v; S.save();
  await Lang.init(2500);
  startHub(); startDiscord();
  if (win && !win.isDestroyed()) win.loadFile(path.join(__dirname, 'renderer', 'index.html'), { query: { nosplash: '1', view: /^[a-z]{1,12}$/.test(view) ? view : 'settings', tab: /^[a-z]{1,12}$/.test(tab) ? tab : 'lang' } });
});

handle('open-path', (p) => shell.openPath(p || P.root));
handle('open-mail', () => shell.openExternal('mailto:itzphenix@irgendwas.net?subject=' + encodeURIComponent('Aurora Client')));

const Time = require('./src/core/timemachine');
const Finder = require('./src/core/modfinder');
async function before(profile, reason, detail = '') {
  if (S.get().settings.timeMachine === false || !profile) return;
  try { await Time.before(profile, reason, detail); } catch (e) { emit('log', Tx`[Aurora] Zeitmaschine: ${e.message}`); }
}
function timePlayed(profile, startedAt, good) {
  if (!good || S.get().settings.timeMachine === false || Date.now() - startedAt < 60000) return;
  Time.played(profile).catch((e) => emit('log', Tx`[Aurora] Zeitmaschine: ${e.message}`));
}
const modTitle = (p, type, file) => { try { return Mod.listInstalled(p).find((m) => m.type === type && m.file === file)?.title || file; } catch { return String(file || ''); } };
handle('time:list', (id) => Time.list(profileById(id)));
handle('time:count', (id) => Time.count(profileById(id).id));
handle('time:preview', (id, sid) => Time.preview(profileById(id), String(sid)));
handle('time:lastGood', (id) => Time.lastGood(profileById(id)));
handle('time:save', (id, name) => Time.manual(profileById(id), name));
handle('time:name', (id, sid, name) => Time.change(profileById(id), String(sid), { name }));
handle('time:remove', (id, sid) => Time.remove(profileById(id), String(sid)));
handle('time:restore', async (id, sid, opts) => {
  const p = profileById(id);
  if (games.has(id) || starting.has(id) || repairing) throw new Error(Tx('Beende zuerst das Spiel.'));
  starting.add(id);
  try { const r = await Time.restore(p, String(sid), { config: opts?.config !== false, options: !!opts?.options, force: !!opts?.force }); S.save(); return r; } finally { starting.delete(id); }
});

handle('profile:save', async (p) => {
  const cfg = S.get();
  if (!p.mc) throw new Error(Tx('Bitte eine Minecraft-Version wählen'));
  if (!p.name?.trim()) throw new Error(Tx('Bitte einen Namen eingeben'));
  p.icon = typeof p.icon === 'string' && (/^p:[a-z-]{1,20}$/.test(p.icon) || (/^data:image\/(png|jpeg|webp|gif);base64,[A-Za-z0-9+/=]+$/.test(p.icon) && p.icon.length <= 160000)) ? p.icon : '';
  let cur = p.id && cfg.profiles.find((x) => x.id === p.id);
  if (cur && (p.mc !== cur.mc || p.loader !== cur.loader || (p.loaderVersion || null) !== (cur.loaderVersion || null))) await before(cur, 'edit');
  if (cur) {
    const gfxPreset = cur.gfxPreset;
    Object.assign(cur, p);
    if (gfxPreset) cur.gfxPreset = gfxPreset; else delete cur.gfxPreset;
  }
  else {
    cur = { color: '#8b5cf6', lastPlayed: null, created: Date.now(), ...p, autoPerf: ['fabric', 'quilt'].includes(p.loader), id: `${slug(p.name)}-${crypto.randomBytes(2).toString('hex')}` };
    cfg.profiles.push(cur);
    if (!cfg.selectedProfile) cfg.selectedProfile = cur.id;
  }
  fs.mkdirSync(P.instance(cur.id), { recursive: true });
  S.save();
  return cur.id;
});

handle('profile:delete', (id, deleteFiles) => {
  if (games.has(id) || starting.has(id)) throw new Error(Tx('Beende zuerst das Spiel.'));
  const cfg = S.get();
  cfg.profiles = cfg.profiles.filter((p) => p.id !== id);
  if (cfg.selectedProfile === id) cfg.selectedProfile = cfg.profiles[0]?.id || null;
  if (deleteFiles) { fs.rmSync(P.instance(id), { recursive: true, force: true }); Time.drop(id); Finder.forget(id); }
  S.save();
});

handle('profiles:arrange', (patch) => { require('./src/core/arrange').arrange(S.get(), patch || {}); S.save(); });
handle('profile:duplicate', (id) => {
  const cfg = S.get();
  const src = profileById(id);
  const copy = { ...src, name: src.name + Tx(' (Kopie)'), id: `${slug(src.name)}-${crypto.randomBytes(2).toString('hex')}`, lastPlayed: null, created: Date.now() };
  if (fs.existsSync(P.instance(src.id))) fs.cpSync(P.instance(src.id), P.instance(copy.id), { recursive: true });
  cfg.profiles.push(copy);
  S.save();
  return copy.id;
});

const curAccount = () => { const c = S.get(); const a = c.accounts.find((x) => x.id === c.selectedAccount); if (!a) throw new Error(Tx('Kein Account gewählt.')); return a; };
const COS = {
  cape: ['', 'aurora', 'flame', 'ocean', 'forest', 'sakura', 'gold', 'void', 'galaxy', 'rainbow', 'lava', 'frost', 'sunset', 'matrix', 'neon', 'toxic', 'candy', 'carbon', 'royal', 'ember', 'midnight', 'cherry', 'emerald', 'steel', 'pixel', 'monster', 'spezi', 'advent2026', 'crafti08', 'storm', 'honey', 'alpen', 'koi', 'synthwave', 'scales', 'eclipse', 'holo', 'celestial', 'abyss', 'solar', 'borealis', 'nebula', 'starfall', 'thunder', 'cascade', 'circuit', 'glitch', 'blossom', 'lavalamp', 'tempest', 'shogun', 'hyperspace', 'inferno', 'koipond', 'prism', 'frostking', 'cosmos', 'dragonfire', 'deepsea', 'chrono', 'grove', 'sugarland', 'pharaoh', 'shadowclan', 'rainbowsky', 'bloodmoon', 'reactor', 'soulking', 'moonlight', 'bladestorm', 'eventhorizon', 'greatwave', 'arcade'],
  title: ['', 'pro', 'legend', 'builder', 'pvp', 'dev', 'vip', 'mvp', 'king', 'ninja', 'sniper', 'speed', 'ghost', 'elite', 'fire', 'ice', 'champ'],
  color: ['', 'violet', 'cyan', 'gold', 'red', 'green', 'pink', 'white', 'orange', 'mint', 'rainbow', 'auroragrad', 'sunfire', 'oceanwave', 'goldshine', 'candyflow', 'nightfall', 'lavaflow', 'custom'],
  wings: ['', 'angel', 'dragon', 'butterfly', 'phoenix', 'aurora', 'ender', 'bat'],
  halo: ['', 'gold', 'ice', 'fire', 'pink', 'aurora', 'toxic', 'void', 'rainbow'],
  wing3: ['','angel','demon','dragon','fairy','phoenix','crystal','aurora','raven','monarch','frost','mecha','storm','sakura','void','cyber','bone','icewing','starwing','dragonlord','manta','gearwing','leafwing','candywing','scarab','shadowwing','rainbowwing','vampwing','jetwing','soulwing','moonwing','swordwing','stainedglass'],
  hat: ['','tophat','crown','wizard','cap','cowboy','pirate','santa','party','viking','bunny','cat','propeller','headphones','halo3d','devil','shades','auroracrown','beanie','chef','graduate','flowers','antlers','unicorn','kabuto','neonhorns','witch','jester','mushroom','icecrown','saturn','froghat','dragonhorns','pumpkin','coralcrown','chickhat','steamhat','sombrero','leafcrown','flowerpot','cupcake','bow','pharaoh','pizza','ninjaband','buckethat','cloudcrown','tiara','vampcrown','mohawk','antenna','cone','lichcrown','mooncrown','bladecrown','shark'],
  trail: ['', 'flame', 'hearts', 'notes', 'snow', 'stardust', 'enchant', 'soul', 'magic', 'cherry', 'spark', 'bubbles', 'glow'],
};
try {
  const m3 = JSON.parse(fs.readFileSync(path.join(__dirname, 'renderer', 'assets', 'cosmetics', 'cosmetics3d.json'), 'utf8'));
  for (const k of ['pet', 'aura', 'back', 'face']) COS[k] = ['', ...Object.keys(m3[k + 's'] || {})];
} catch { for (const k of ['pet', 'aura', 'back', 'face']) COS[k] = ['']; }
const COS_EXCLUSIVE = ['cape:advent2026', 'cape:crafti08', 'title:dev'];
const cosFile = () => path.join(P.root, 'cosmetics.json');
const COS_FONTS = ['', 'pixel', 'script', 'scifi', 'comic', 'medieval', 'round', 'elegant', 'horror'];
const COS_KILLFX = ['', 'firework', 'lightning', 'souls', 'hearts', 'confetti', 'frost'];
const cosHex = (v, d) => (/^[0-9a-fA-F]{6}$/.test(v || '') ? v.toUpperCase() : d);
const cosPlusFields = (c) => ({ font: COS_FONTS.includes(c?.font) ? c.font : '', c1: cosHex(c?.c1, 'A78BFA'), c2: cosHex(c?.c2, '22D3EE'), status: String(c?.status || '').replace(/[\p{C}\u00a7]/gu, '').replace(/\s+/g, ' ').trim().slice(0, 32), killfx: COS_KILLFX.includes(c?.killfx) ? c.killfx : '', star: c?.star !== false });
const cosClean = (c) => { const ok = (k) => (COS[k].includes(c?.[k]) ? c[k] : ''); return { cape: ok('cape'), title: ok('title'), color: ok('color'), wings: ok('wings'), halo: ok('halo'), trail: ok('trail'), wing3: ok('wing3'), hat: ok('hat'), pet: ok('pet'), aura: ok('aura'), back: ok('back'), face: ok('face'), flap: Number.isFinite(Number(c?.flap ?? NaN)) ? Math.max(0, Math.min(150, Math.round(Number(c.flap)))) : 100, ...cosPlusFields(c) }; };
const cosEmpty = (c) => !c || Object.entries(c).every(([k, v]) => ['flap', 'c1', 'c2', 'star'].includes(k) || !v);
function cosRead() {
  let file = null;
  try { file = JSON.parse(fs.readFileSync(cosFile(), 'utf8')); } catch {  }
  const backup = S.get().settings?.cosmetics || null;
  if (file) return { ...cosClean(backup || {}), ...Object.fromEntries(Object.entries(cosClean(file)).filter(([k]) => file[k] !== undefined)) };
  if (backup && !cosEmpty(backup)) {
    try { fs.mkdirSync(P.root, { recursive: true }); fs.writeFileSync(cosFile(), JSON.stringify(cosClean(backup))); } catch {  }
    return cosClean(backup);
  }
  return cosClean(file || {});
}
function cosWriteOwned(owned, plus) {
  try {
    let ex = {}; try { ex = JSON.parse(fs.readFileSync(cosFile(), 'utf8')); } catch {  }
    if (JSON.stringify(ex.owned) === JSON.stringify(owned) && ex.plus === plus) return;
    fs.mkdirSync(P.root, { recursive: true });
    fs.writeFileSync(cosFile(), JSON.stringify({ ...ex, owned, plus }));
  } catch {  }
}
const outfitFile = () => path.join(P.root, 'outfits.json');
const outfitLook = (l) => { const c = cosClean(l); return Object.fromEntries(Object.keys(COS).map((k) => [k, c[k]])); };
const outfitName = (n) => String(n || '').replace(/[\p{C}\u00a7]/gu, '').replace(/\s+/g, ' ').trim().slice(0, 24) || 'Look';
function outfitList() {
  if (!fs.existsSync(outfitFile())) return [];
  const j = JSON.parse(fs.readFileSync(outfitFile(), 'utf8'));
  return (Array.isArray(j.list) ? j.list : []).filter((o) => o && typeof o === 'object').map((o) => ({ id: String(o.id), name: outfitName(o.name), look: outfitLook(o.look) }));
}
function outfitSave(list) {
  fs.mkdirSync(P.root, { recursive: true });
  fs.writeFileSync(outfitFile() + '.tmp', JSON.stringify({ list }));
  fs.renameSync(outfitFile() + '.tmp', outfitFile());
  return list;
}
handle('outfits:get', () => outfitList());
handle('outfits:add', (name, look) => {
  const l = outfitList();
  if (l.length >= 30) throw new Error(Tx('Du kannst höchstens 30 Outfits speichern.'));
  return outfitSave([...l, { id: Date.now().toString(36), name: outfitName(name), look: outfitLook(look) }]);
});
handle('outfits:update', (id, o) => outfitSave(outfitList().map((x) => (x.id === String(id) ? { ...x, ...(o?.name ? { name: outfitName(o.name) } : {}), ...(o?.look ? { look: outfitLook(o.look) } : {}) } : x))));
handle('outfits:delete', (id) => outfitSave(outfitList().filter((x) => x.id !== String(id))));
handle('cosmetics:get', () => cosRead());
handle('coins:state', () => Hub.coins || null);
handle('coins:refresh', () => { Hub.getCoins(); return Hub.coins || null; });
handle('web:code', async () => { const r = await Hub.webCode(); return { code: r.code, exp: r.exp }; });
handle('code:redeem', (code) => { Hub.redeemCode(String(code || '').slice(0, 40)); });
handle('calendar:open', (day) => { Hub.openDoor(Math.floor(Number(day)) || 0); });
handle('coins:claim', (id) => { Hub.claim(String(id)); });
handle('coins:buy', (k, v) => { Hub.buy(String(k), String(v)); });
handle('cosmetics:set', (c) => {
  const out = cosClean(c);
  const have = Hub.coins?.owned;
  const plus = !!Hub.coins?.premium?.active;
  if (have) for (const k of Object.keys(COS)) if (out[k] && !have.includes(`${k}:${out[k]}`) && !(plus && k === 'color' && out[k] === 'custom')) out[k] = '';
  let existing = {};
  try { existing = JSON.parse(fs.readFileSync(cosFile(), 'utf8')); } catch {  }
  if (!have) for (const k of Object.keys(out)) if (COS_EXCLUSIVE.includes(`${k}:${out[k]}`) && !existing.owned?.includes(`${k}:${out[k]}`)) out[k] = '';
  fs.mkdirSync(P.root, { recursive: true });
  fs.writeFileSync(cosFile(), JSON.stringify({ ...existing, ...out }));
  const cfg = S.get(); cfg.settings = cfg.settings || {}; cfg.settings.cosmetics = out; S.save();
  return out;
});
handle('skins:list', () => ({ skins: Skins.list(), active: S.get().accounts.find((a) => a.id === S.get().selectedAccount)?.skin || null }));
handle('skins:add', (name, dataUrl, model) => Skins.add(name, Buffer.from(String(dataUrl).split(',')[1] || '', 'base64'), model));
handle('skins:add-user', (name) => Skins.fromUser(String(name).trim()));
handle('skins:delete', (id) => Skins.remove(String(id)));
handle('skins:model', (id, model) => Skins.setModel(String(id), model));
handle('skins:use', async (id) => { const acc = curAccount(); return Skins.use(acc, String(id), async () => (await A.forLaunch(acc)).token); });
handle('skins:reset', () => { const a = curAccount(); delete a.skin; S.save(); });

let importCache = [];
const makeProfile = (info) => {
  const cfg = S.get();
  const prof = { color: '#22d3ee', lastPlayed: null, created: Date.now(), ram: Math.max(4096, O.recommendedRam()), jvmPreset: 'performance', jvmArgs: '', width: 0, height: 0, javaPath: '', ...info, id: `${slug(info.name)}-${crypto.randomBytes(2).toString('hex')}` };
  cfg.profiles.push(prof);
  fs.mkdirSync(P.instance(prof.id), { recursive: true });
  S.save();
  return prof;
};
handle('import:detect', () => { importCache = Importer.detect(); return importCache.map(({ id, launcher, name, mc, loader, loaderVersion, supported, note }) => ({ id, launcher, name, mc, loader, loaderVersion, supported, note })); });
handle('import:folder', async () => {
  const r = await dialog.showOpenDialog(win, { properties: ['openDirectory'], title: Tx('Instanz-Ordner wählen') });
  if (r.canceled || !r.filePaths[0]) return null;
  const e = Importer.inspectFolder(r.filePaths[0]);
  e.id = importCache.length; importCache.push(e);
  const { id, launcher, name, mc, loader, loaderVersion, supported, note } = e;
  return { id, launcher, name, mc, loader, loaderVersion, supported, note };
});
handle('import:run', async (id) => {
  const e = importCache.find((x) => x.id === id);
  if (!e) throw new Error(Tx('Bitte die Liste neu laden.'));
  const man = await M.getManifest();
  const r = await Importer.importInstance(e, makeProfile, (text, done, total) => emit('import-progress', { text, done, total }), man.latest.release);
  return { id: r.profile.id, copied: r.copied, identified: r.identified };
});
handle('import:mrpack', async () => {
  const r = await dialog.showOpenDialog(win, { properties: ['openFile'], filters: [{ name: Tx('Modrinth-Modpack'), extensions: ['mrpack'] }], title: Tx('.mrpack-Datei wählen') });
  if (r.canceled || !r.filePaths[0]) return null;
  const x = await Importer.importMrpack(r.filePaths[0], makeProfile, (text, done, total) => emit('import-progress', { text, done, total }));
  return { id: x.profile.id, copied: x.copied, identified: x.identified };
});
handle('profile:select', (id) => { S.get().selectedProfile = id; S.save(); });
handle('profile:folder', (id, sub) => {
  const dir = path.join(P.instance(id), sub || '');
  fs.mkdirSync(dir, { recursive: true });
  return shell.openPath(dir);
});

handle('account:select', (id) => { const r = A.select(id); startHub(); return r; });
handle('account:remove', (id) => { const r = A.remove(id); startHub(); return r; });
function openAuthWindow(url, redirect) {
  return new Promise((resolve) => {
    const w = new BrowserWindow({
      width: 520, height: 740, parent: win || undefined, modal: !!win, autoHideMenuBar: true, title: Tx('Microsoft-Anmeldung'), backgroundColor: '#ffffff',
      webPreferences: { partition: 'aurora-msauth-' + Date.now(), sandbox: true, contextIsolation: true, nodeIntegration: false },
    });
    w.setMenuBarVisibility(false);
    let done = false;
    const finish = (v) => { if (done) return; done = true; try { w.destroy(); } catch {  } resolve(v); };
    const check = (e, u) => { if (String(u).startsWith(redirect)) { e.preventDefault(); finish({ url: u }); } };
    w.webContents.on('will-redirect', check);
    w.webContents.on('will-navigate', check);
    w.webContents.on('did-finish-load', async () => {
      try {
        const t = await w.webContents.executeJavaScript('document.body ? document.body.innerText : ""');
        if (/AADSTS(50011|700016|7000218|900144)|invalid_request|redirect_uri|redirect URI/i.test(t)) finish({ problem: String(t).slice(0, 160) });
      } catch {  }
    });
    w.on('closed', () => finish(null));
    w.loadURL(url).catch(() => finish({ problem: Tx('Seite nicht ladbar') }));
  });
}
let deviceWin = null;
function openDeviceWindow(url) {
  if (!url) { try { deviceWin?.destroy(); } catch {  } deviceWin = null; return; }
  deviceWin = new BrowserWindow({ width: 520, height: 700, parent: win || undefined, autoHideMenuBar: true, title: Tx('Microsoft-Anmeldung'), webPreferences: { partition: 'aurora-msdev-' + Date.now(), sandbox: true } });
  deviceWin.setMenuBarVisibility(false);
  deviceWin.on('closed', () => { deviceWin = null; });
  deviceWin.loadURL(url).catch(() => {});
}
handle('account:msLogin', async () => { const r = await A.msLogin(emit, { openAuth: openAuthWindow, openDevice: openDeviceWindow }); startHub(); return r; });
handle('settings:save', (patch) => { Object.assign(S.get().settings, patch); S.save(); if ('hub' in patch) startHub(); if ('tray' in patch) startTray(); if ('uiScale' in patch) scaler?.apply(true); if ('hideActivity' in patch) { Hub.setHide(patch.hideActivity); startDiscord(); } if ('discord' in patch || 'discordClientId' in patch) startDiscord(); });

function streamClean(c) {
  c = c || {};
  return { enabled: !!c.enabled, channel: String(c.channel || '').toLowerCase().replace(/^.*twitch\.tv\//, '').replace(/[^a-z0-9_]/g, '').slice(0, 25), mode: c.mode === 'vote' ? 'vote' : 'commands',
    cooldown: Math.min(300, Math.max(3, Number(c.cooldown) || 15)), interval: Math.min(600, Math.max(15, Number(c.interval) || 45)) };
}
handle('stream:set', (c) => {
  const out = streamClean(c);
  fs.mkdirSync(P.root, { recursive: true });
  fs.writeFileSync(path.join(P.root, 'stream.json'), JSON.stringify(out));
  const cfg = S.get(); cfg.settings.stream = out; S.save();
  return out;
});

const startedAt0 = Date.now();
function discordActivity(playing) {
  const cfg = S.get();
  const p = cfg.profiles.find((x) => x.id === cfg.selectedProfile);
  const buttons = [{ label: Tx('Aurora Client holen'), url: 'https://irgendwas.net/auroraclient/' }];
  if (cfg.settings.hideActivity) return { details: 'Aurora Client', start: startedAt0, buttons };
  if (playing) {
    return { details: Tx`Spielt Minecraft ${playing.mc}`, state: playing.server ? Tx`Auf ${playing.server}` : Tx`Profil: ${playing.name}`, start: playing.since, buttons };
  }
  return { details: Tx('Im Launcher'), state: p ? Tx`Profil: ${p.name}` : Tx('Bereit zum Spielen'), start: startedAt0, buttons };
}
async function encSecret(v) {
  if (!v) return '';
  try { return (await safeStorage.isAsyncEncryptionAvailable()) ? 'e:' + (await safeStorage.encryptStringAsync(v)).toString('base64') : 'p:' + Buffer.from(v).toString('base64'); } catch { return ''; }
}
async function decSecret(v) {
  if (!v) return '';
  try { return v.startsWith('e:') ? (await safeStorage.decryptStringAsync(Buffer.from(v.slice(2), 'base64'))).result : Buffer.from(v.slice(2), 'base64').toString(); } catch { return ''; }
}
function discordRedirect() { return S.get().settings.discordRedirect || 'http://127.0.0.1'; }
async function discordTokenRequest(params) {
  const st = S.get().settings;
  const secret = await decSecret(st.discordSecret);
  let j;
  if (secret) {
    const body = new URLSearchParams({ client_id: st.discordClientId || DISCORD_APP_ID, client_secret: secret, redirect_uri: discordRedirect(), ...params });
    const r = await fetch('https://discord.com/api/oauth2/token', { method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' }, body });
    j = await r.json().catch(() => ({}));
    if (!r.ok || !j.access_token) throw new Error(Tx`Discord hat die Anmeldung abgelehnt: ${j.error_description || j.error || r.status}`);
  } else {
    if (Hub.status !== 'online') throw new Error(Tx('Für das Discord-Overlay musst du mit dem Aurora Hub verbunden sein.'));
    const grant = params.grant_type === 'refresh_token' ? 'refresh_token' : 'authorization_code';
    const m = await Hub.discordToken(grant, grant === 'refresh_token' ? params.refresh_token : params.code);
    j = { access_token: m.access, refresh_token: m.refresh, expires_in: m.expires_in };
  }
  const tok = { access: j.access_token, refresh: j.refresh_token, expires: Date.now() + (j.expires_in || 604800) * 1000 };
  st.discordVoice = await encSecret(JSON.stringify(tok));
  S.save();
  return tok;
}
const discordVoiceAuth = {
  async getToken() {
    const st = S.get().settings;
    if (st.discordOverlay === false || !st.discordVoice) return null;
    let tok = null;
    try { tok = JSON.parse((await decSecret(st.discordVoice)) || 'null'); } catch {  }
    if (!tok) return null;
    if (Date.now() > tok.expires - 120000 && tok.refresh) {
      try { tok = await discordTokenRequest({ grant_type: 'refresh_token', refresh_token: tok.refresh }); } catch { return null; }
    }
    return tok.access;
  },
};
require('./src/core/authbridge').setExtra('discord', () => ({ enabled: S.get().settings.discordOverlay !== false && !!S.get().settings.discordVoice, ...Discord.voiceState() }));
handle('discord:overlay-status', () => {
  const st = S.get().settings;
  const v = Discord.voiceState();
  return { enabled: st.discordOverlay !== false, hasSecret: !!st.discordSecret, linked: !!st.discordVoice, connected: v.connected, channel: v.channel, members: v.members.length, redirect: discordRedirect(), discordRunning: Discord.ready };
});
handle('discord:overlay-connect', async (secret) => {
  const st = S.get().settings;
  if (typeof secret === 'string' && secret.trim()) { st.discordSecret = await encSecret(secret.trim()); S.save(); }
  if (!Discord.ready) throw new Error(Tx('Discord läuft nicht. Starte Discord und versuche es erneut.'));
  const code = await Discord.authorize();
  await discordTokenRequest({ grant_type: 'authorization_code', code });
  Discord.authed = false;
  Discord.setVoiceAuth(discordVoiceAuth);
  return true;
});
handle('discord:overlay-disconnect', () => {
  const st = S.get().settings;
  delete st.discordVoice;
  S.save();
  Discord.setVoiceAuth(null);
  return true;
});

function startDiscord() {
  const st = S.get().settings;
  const id = st.discordClientId || DISCORD_APP_ID;
  if (st.discord === false || !id) return Discord.stop();
  Discord.start(id);
  Discord.setActivity(discordActivity(null));
  Discord.setVoiceAuth(st.discordOverlay !== false && st.discordVoice ? discordVoiceAuth : null);
}

const coinsCacheFile = () => path.join(P.root, 'coins-cache.json');
function cachedCoins(acc) {
  try {
    const c = JSON.parse(fs.readFileSync(coinsCacheFile(), 'utf8'));
    if (!c?.m || String(c.name || '').toLowerCase() !== String(acc.name || '').toLowerCase() || Date.now() - (c.at || 0) > 30 * 86400000) return null;
    const until = c.m.premium?.until || 0;
    return { ...c.m, cached: true, premium: { ...(c.m.premium || {}), active: !!c.m.premium?.active && (!until || until > Date.now()) } };
  } catch { return null; }
}
function startHub() {
  const cfg = S.get();
  const acc = cfg.accounts.find((a) => a.id === cfg.selectedAccount);
  if (acc && Hub.account?.name !== acc.name) { Hub.coins = cachedCoins(acc); if (Hub.coins) emit('coins', Hub.coins); }
  if (!acc || cfg.settings.hub === false) return Hub.stop();
  Hub.hide = !!cfg.settings.hideActivity;
  Hub.start({ name: acc.name, type: acc.type, lang: Tx.lang }, async () => (await A.forLaunch(acc)).token);
}
Hub.on('state', (s) => emit('hub', s));
Hub.on('toast', (t) => emit('hub-toast', t));
Hub.on('popup', (t) => emit('hub-popup', t));
Hub.on('calendar', (m) => emit('calendar', m));
Hub.on('coins', (m) => { cosWriteOwned(m.owned, !!m.premium?.active); emit('coins', m); try { if (Hub.account?.name) fs.writeFileSync(coinsCacheFile(), JSON.stringify({ name: Hub.account.name, at: Date.now(), m })); } catch {  } });
handle('hub:state', () => Hub.snapshot());
handle('hub:friend', (op, name) => { if (!['add', 'accept', 'decline', 'remove'].includes(op)) throw new Error(Tx('Ungültig')); Hub.friend(op, String(name || '').trim()); });
handle('hub:join', (name) => Hub.join(name));
handle('hub:leave', (name) => Hub.leave(name));
Hub.on('dm', (d) => { emit('hub-dm', d); if (win && !win.isDestroyed() && !win.isFocused() && d.message.from.toLowerCase() !== (Hub.account?.name || '').toLowerCase()) win.flashFrame(true); });
const friendName = (n) => { n = String(n || ''); if (!Hub.data.friends.some((f) => f.name === n)) throw new Error(Tx('Das ist kein Freund von dir.')); return n; };
Hub.on('party', (m) => emit('party', m));
Hub.on('party-invite', (m) => { emit('party-invite', m); if (win && !win.isDestroyed() && !win.isFocused()) win.flashFrame(true); });
Hub.on('party-signal', (m) => emit('party-signal', m));
Hub.on('party-go', (m) => { emit('party-go', m); if (win && !win.isDestroyed() && !win.isFocused()) win.flashFrame(true); });
handle('party:op', (op, extra) => {
  if (!['create', 'invite', 'accept', 'decline', 'leave', 'kick', 'go'].includes(op)) throw new Error(Tx('Ungültig'));
  const e = extra || {};
  if (op === 'invite' || op === 'kick') friendName(e.name);
  if (op === 'go') Hub.party('go', { server: e.server ? String(e.server).slice(0, 80) : null, host: e.host ? friendName(e.host) : null });
  else Hub.party(op, op === 'invite' || op === 'kick' ? { name: e.name } : {});
});
Hub.on('voice-frame', (f) => { if (win && !win.isDestroyed()) win.webContents.send('voice-frame', f); });
Hub.on('voice-cmd', (c) => { if (win && !win.isDestroyed()) win.webContents.setBackgroundThrottling(false); emit('voice-cmd', c); });
ipcMain.on('voice:frame', (_e, data) => { if (data && data.byteLength < 1500) Hub.sendVoice(data); });
handle('voice:state', (st) => { Hub.voiceState({ active: !!st.active, muted: !!st.muted, deaf: !!st.deaf, speaking: !!st.speaking }); });
handle('party:signal', (to, data) => { Hub.party('signal', { to: String(to).slice(0, 16), data }); });
handle('hub:dm-send', (to, text) => Hub.sendDm(friendName(to), String(text || '').slice(0, 500)));
handle('hub:dm-read', (name) => Hub.readDm(friendName(name)));
handle('hub:dm-history', (name) => Hub.history(friendName(name)));
handle('hub:file-url', (id) => { if (!/^[0-9a-f]{32}$/.test(String(id))) throw new Error(Tx('Ungültig')); return Hub.fileUrl(id); });
const packDownload = (it, dest) => { try { fs.unlinkSync(dest); } catch {  } return require('./src/core/util').download(Hub.fileUrl(it.fileId), dest, { sha1: it.sha1 }); };
async function exportWithFiles(profile) { return Share.uploadCustom(Share.exportPack(profile), profile, Hub); }
handle('hub:share-pack', async (to, profileId) => { const name = friendName(to); Hub.sharePack(name, await exportWithFiles(profileById(profileId))); });
handle('hub:share-file', async (to, kind, file) => {
  friendName(to);
  if (!file) {
    const r = await dialog.showOpenDialog(win, kind === 'clip'
      ? { filters: [{ name: 'Videos', extensions: ['webm', 'mp4', 'mkv'] }], properties: ['openFile'], defaultPath: path.join(P.root, 'clips') }
      : { filters: [{ name: Tx('Bilder'), extensions: ['png', 'jpg', 'jpeg'] }], properties: ['openFile'] });
    if (r.canceled || !r.filePaths[0]) return false;
    file = r.filePaths[0];
  }
  await Hub.sendFile(to, kind === 'clip' ? 'clip' : 'screenshot', file);
  return true;
});
handle('hub:share-shot', async (to, pid, name) => { friendName(to); await Hub.sendFile(to, 'screenshot', path.join(P.instance(profileById(pid).id), 'screenshots', path.basename(String(name)))); return true; });
handle('hub:import-pack', async (pack) => {
  const r = await Share.importPack(pack, (info) => {
    const cfg = S.get();
    const prof = { color: '#22d3ee', lastPlayed: null, created: Date.now(), ram: Math.max(4096, O.recommendedRam()), jvmPreset: 'performance', jvmArgs: '', width: 0, height: 0, javaPath: '', ...info, id: `${slug(info.name)}-${crypto.randomBytes(2).toString('hex')}` };
    cfg.profiles.push(prof);
    fs.mkdirSync(P.instance(prof.id), { recursive: true });
    S.save();
    return prof;
  }, (done, total, text) => { emit('progress', { stage: 'Modpack', done, total }); emit('pack-progress', { title: pack?.name || 'Modpack', text, done, total }); }, packDownload);
  return { id: r.profile.id, installed: r.installed, failed: r.failed };
});

handle('coop:join', async (name) => {
  friendName(name);
  const conn = await Hub.join(name);
  const prog = (done, total, text) => emit('pack-progress', { title: Tx`Modpack von ${name}`, text, done, total });
  let pack = null;
  try { pack = await Hub.getPack(name); } catch {  }
  if (!pack) return { address: conn.address, profileId: null, synced: false };
  const cfg = S.get();
  let target = cfg.profiles.find((p) => { try { const d = Share.diff(pack, p); return d.loaderOk && !d.missing.length && !d.extra.length; } catch { return false; } });
  let result = { installed: 0, failed: [], removed: 0 };
  if (!target) {
    const id = `coop-${slug(name)}`;
    target = cfg.profiles.find((p) => p.id === id);
    const v = Share.validate(pack);
    if (target) await before(target, 'coop');
    if (!target) {
      target = { color: '#22d3ee', lastPlayed: null, created: Date.now(), ram: Math.max(4096, O.recommendedRam()), jvmPreset: 'performance', jvmArgs: '', width: 0, height: 0, javaPath: '', id, name: Tx`Koop: ${name}`, mc: v.mc, loader: v.loader, loaderVersion: v.loaderVersion };
      cfg.profiles.push(target);
    } else Object.assign(target, { mc: v.mc, loader: v.loader, loaderVersion: v.loaderVersion });
    fs.mkdirSync(P.instance(target.id), { recursive: true });
    S.save();
    result = await Share.syncPack(pack, target, prog, packDownload);
  }
  emit('pack-progress', { done: 1, total: 1, finished: true });
  cfg.selectedProfile = target.id; S.save();
  return { address: conn.address, profileId: target.id, profileName: target.name, synced: true, ...result };
});

let repairing = false;
const Sync = require('./src/core/syncsettings');
const syncOn = () => S.get().settings.syncSettings === true;
const syncCats = () => Sync.cleanCats(S.get().settings.syncCats);
function syncCapture(profile, log) {
  if (!syncOn()) return;
  try { Sync.capture(profile, syncCats()); } catch (e) { log(Tx`[Aurora] Gemeinsame Einstellungen konnten nicht gespeichert werden: ${e.message}`); }
}
function syncAll(cat) {
  const cfg = S.get();
  const cats = cat ? Sync.cleanCats([String(cat)]) : syncCats();
  const source = [...cfg.profiles].filter((p) => fs.existsSync(path.join(P.instance(p.id), 'options.txt'))).sort((a, b) => (b.lastPlayed || 0) - (a.lastPlayed || 0))[0] || null;
  if (source) Sync.capture(source, cats);
  let done = 0; const skipped = [];
  for (const p of cfg.profiles) {
    if (source && p.id === source.id) continue;
    if (games.has(p.id) || starting.has(p.id)) { skipped.push(p.name); continue; }
    try { Sync.apply(p, cats); done++; } catch {  }
  }
  return { profiles: done, skipped, source: source ? source.name : '' };
}
handle('sync:now', (cat) => syncAll(cat));
let prepQueue = Promise.resolve();
const serial = (fn) => { const r = prepQueue.then(fn, fn); prepQueue = r.catch(() => {  }); return r; };
function afterGame() {
  const g = lastGame();
  if (!g) {
    try { Hub.offerPack(null); } catch {  }
    stopClips();
    Discord.setActivity(discordActivity(null));
    return;
  }
  const p = g.profile;
  exportWithFiles(p).then((pk) => Hub.offerPack(pk)).catch(() => {  });
  Discord.setActivity(discordActivity({ mc: p.mc, name: p.name, server: g.run.server || '', since: g.run.startedAt }));
}
const launchGame = async (id, server = '', world = '', test = null) => {
  if (games.has(id) || starting.has(id)) throw new Error(Tx('Dieses Profil läuft bereits.'));
  if (repairing) throw new Error(Tx('Gerade wird eine Instanz repariert.'));
  const cfg = S.get();
  const profile = profileById(id);
  const acc = cfg.accounts.find((a) => a.id === cfg.selectedAccount);
  if (!acc) throw new Error(Tx('Du hast noch keinen Account gewählt. Leg zuerst unter „Einstellungen“ einen an.'));
  if (!test && cfg.settings.consoleWindow !== false && !process.env.AURORA_SHOT) { try { openConsoleWindow(profile, !games.size && !starting.size); } catch {  } }
  starting.add(id);
  const log = (l) => emit('log', games.size + starting.size > 1 ? `[${profile.name}] ${l}` : l);
  log(`──────── Start: ${profile.name} (${profile.mc}, ${profile.loader}) ────────`);
  gameState(id, 'installing');
  try {
    const child = await serial(async () => {
      if (test) return L.launch(test.profile, acc, (stage, done, total) => { launchStage = stage; emit('progress', { profileId: id, stage, done, total }); }, (l) => { log(l); test.onLine(l); }, '', world, true);
      emit('progress', { profileId: id, stage: Tx('Mods prüfen'), done: 0, total: 1 });
      await before(profile, 'launch');
      if (profile.loader !== 'horizon') try {
        const r = await Mod.fixCompat(profile, log);
        for (const t of r.remaining) log(Tx`[Aurora] Mod-Konflikt (nicht automatisch lösbar): ${t.text}`);
        if (r.fixed.length) emit('hub-toast', Tx('Mods angepasst: ') + r.fixed.join(', '));
        for (const d of r.disabled || []) emit('toast-main', Tx`${d.name} wurde abgeschaltet, sonst startet das Spiel nicht: ${d.reason}`);
      } catch (e) { log(Tx`[Aurora] Mod-Prüfung übersprungen: ${e.message}`); }
      if (syncOn()) {
        try { const n = Sync.apply(profile, syncCats()); if (n) log(Tx`[Aurora] Gemeinsame Einstellungen übernommen (${n} Dateien)`); } catch (e) { log(Tx`[Aurora] Gemeinsame Einstellungen konnten nicht übernommen werden: ${e.message}`); }
      }
      return L.launch(profile, acc, (stage, done, total) => { launchStage = stage; emit('progress', { profileId: id, stage, done, total }); }, log, server, world);
    });
    const startedAt = Date.now();
    child.profile = profile;
    child.run = { pid: child.pid, profileId: id, startedAt, server: server || '' };
    starting.delete(id);
    games.set(id, child);
    if (test) {
      child.isTest = true;
      gameState(id, 'running', { test: true });
      child.on('exit', (code) => {
        games.delete(id);
        log(Tx`[Aurora] Spiel beendet (Code ${code})`);
        gameState(id, 'idle', { test: true });
        test.onExit(code, !!child.stoppedByUser);
        quitWhenIdle();
      });
      return child;
    }
    saveRuns();
    exportWithFiles(profile).then((pk) => Hub.offerPack(pk)).catch(() => { try { Hub.offerPack(Share.exportPack(profile)); } catch {  } });
    profile.lastPlayed = Date.now();
    S.save();
    gameState(id, 'running');
    Discord.setActivity(discordActivity({ mc: profile.mc, name: profile.name, server: server || '', since: startedAt }));
    startClips();
    if (cfg.settings.minimizeOnLaunch && win && win.isVisible()) win.minimize();
    child.on('exit', (code) => {
      games.delete(id);
      saveRuns();
      syncCapture(profile, log);
      afterGame();
      profile.playtime = (profile.playtime || 0) + (Date.now() - startedAt);
      S.save();
      recordSession(profile, startedAt, server);
      cloudAuto(profile, startedAt);
      timePlayed(profile, startedAt, code === 0);
      log(Tx`[Aurora] Spiel beendet (Code ${code})`);
      gameState(id, 'idle', { code });
      if (code && code !== 0 && !child.stoppedByUser && child.javaAuto && Date.now() - startedAt < 45000 && !profile.javaMode) {
        profile.javaMode = 'mojang';
        S.save();
        log(Tx('[Aurora] Das Spiel ist direkt beim Start abgestürzt. Beim nächsten Start nimmt Aurora wieder die Standard-Java-Version von Mojang.'));
      }
      if (code && code !== 0 && !child.stoppedByUser) {
        try {
          const r = Doctor.analyze(profile, P.instance(profile.id), startedAt);
          if (r.diagnosis || r.report) { if (win && !win.isDestroyed() && !win.isVisible()) showWindow(); emit('crash-diagnosis', { profileId: profile.id, profileName: profile.name, code, ...r }); }
        } catch (e) { log(Tx`[Aurora] Crash-Doktor: ${e.message}`); }
      }
      if (child.restartReq?.want) {
        const rq = child.restartReq;
        setTimeout(() => launchGame(profile.id, rq.server || '', rq.world || '').catch((e) => log(Tx`[Aurora] Neustart fehlgeschlagen: ${e.message}`)), 1200);
        return;
      }
      if (!games.size && win && win.isVisible() && win.isMinimized()) win.restore();
      quitWhenIdle();
    });
  } catch (e) {
    starting.delete(id);
    log(Tx`[Aurora] Fehler: ${e.message}`);
    gameState(id, 'idle');
    throw e;
  } finally {
    starting.delete(id);
  }
};
const idle = () => !games.size && !starting.size;
let cloudJobs = 0;
const quitWhenIdle = () => { if (win || !idle()) return; setTimeout(() => { if (win || !idle()) return; if (cloudJobs) return quitWhenIdle(); app.quit(); }, 8000); };
const stopGame = (child) => { if (!child) return; child.stoppedByUser = true; child.kill(); };
handle('game:launch', (id, server, world) => launchGame(id, server, world).then(() => {  }));
Finder.init({
  launch: launchGame, stop: stopGame, before, busy: (id) => games.has(id) || starting.has(id) || repairing,
  emit: (c, d) => { if (d.show && win && !win.isDestroyed()) { if (!win.isVisible() || win.isMinimized()) showWindow(); else win.focus(); } emit(c, d); },
});
handle('find:status', (id) => Finder.brief(profileById(id)));
handle('find:begin', (id, o) => Finder.begin(profileById(id), { mode: o?.mode, world: typeof o?.world === 'string' ? o.world : '' }));
handle('find:go', async (id) => { const p = profileById(id); await Finder.run(p); return Finder.brief(p); });
handle('find:answer', (id, a) => Finder.answer(profileById(id), a));
handle('find:undo', (id) => Finder.undo(profileById(id)));
handle('find:pause', (id) => Finder.pause(profileById(id)));
handle('find:end', (id) => Finder.end(profileById(id)));
handle('find:fix', (id) => Finder.fix(profileById(id)));
let uiReady = false;
let pendingPlay = Shortcuts.parse(process.argv);
handle('shortcut:create', (target, name, png) => { profileById(target?.id); return Shortcuts.create(target, name, png); });
handle('shortcut:pending', () => { uiReady = true; const t = pendingPlay; pendingPlay = null; return t; });
function playShortcut(argv) {
  const t = Shortcuts.parse(argv);
  if (!t) return;
  if (uiReady && win && !win.isDestroyed()) emit('shortcut-play', t);
  else pendingPlay = t;
}

handle('instance:repair', async (id) => {
  if (games.size || starting.size) throw new Error(Tx('Beende zuerst das Spiel.'));
  if (repairing) throw new Error(Tx('Gerade wird eine Instanz repariert.'));
  const profile = profileById(id);
  repairing = true;
  emit('log', Tx`[Aurora] Reparatur: ${profile.name}`);
  try {
    await before(profile, 'repair');
    const r = await require('./src/core/repair').repair(profile,
      (stage, done, total) => emit('pack-progress', { title: Tx('Reparatur'), text: stage, done, total }),
      { bundled: S.get().settings.autoInstallMod !== false });
    emit('log', Tx`[Aurora] Reparatur fertig: ${r.checked} geprüft, ${r.missing} fehlten, ${r.broken} waren kaputt`);
    for (const f of r.failed) emit('log', Tx`[Aurora] Nicht reparierbar: ${f}`);
    for (const f of r.damaged) emit('log', Tx`[Aurora] Beschädigte Mod-Datei: ${f}`);
    return r;
  } finally {
    repairing = false;
  }
});

function adoptRunningGame() {
  let list;
  try { list = JSON.parse(fs.readFileSync(RUNFILE, 'utf8')); } catch { return; }
  if (!Array.isArray(list)) list = [list];
  for (const info of list) {
    const profile = (S.get().profiles || []).find((p) => p.id === info?.profileId);
    if (!info?.pid || !profile || games.has(profile.id) || !pidIsJava(info.pid)) continue;
    const ghost = new (require('events'))();
    ghost.pid = info.pid;
    ghost.run = info;
    ghost.profile = profile;
    ghost.kill = () => { try { process.kill(info.pid); } catch {  } };
    games.set(profile.id, ghost);
    const timer = setInterval(() => {
      if (pidAlive(info.pid)) return;
      clearInterval(timer);
      games.delete(profile.id);
      saveRuns();
      syncCapture(profile, (l) => emit('log', l));
      afterGame();
      profile.playtime = (profile.playtime || 0) + (Date.now() - info.startedAt);
      S.save();
      recordSession(profile, info.startedAt, info.server);
      cloudAuto(profile, info.startedAt);
      emit('log', Tx('[Aurora] Spiel beendet'));
      gameState(profile.id, 'idle');
      quitWhenIdle();
    }, 2000);
  }
  saveRuns();
  if (!games.size) return;
  emit('log', Tx('[Aurora] Spiel läuft noch vom letzten Start. Das Log davon ist nicht mehr verfügbar.'));
  setTimeout(() => { if (games.size) { afterGame(); startClips(); } }, 5000);
}
const apiErr = (m, status) => Object.assign(new Error(m), { status });
function findProfile(q) {
  const ps = S.get().profiles; const l = q.trim().toLowerCase();
  if (!l) throw apiErr('profile missing', 400);
  const hit = ps.find((p) => p.id.toLowerCase() === l) || ps.find((p) => (p.name || '').toLowerCase() === l);
  if (hit) return hit;
  const part = ps.filter((p) => (p.name || '').toLowerCase().includes(l) || p.id.toLowerCase().startsWith(l));
  if (part.length === 1) return part[0];
  throw apiErr(part.length ? 'ambiguous instance, matches: ' + part.map((p) => p.name).join(', ') : 'instance not found: ' + q, part.length ? 409 : 404);
}
const apiOps = {
  profiles: () => S.get().profiles.map((p) => ({ id: p.id, name: p.name, mc: p.mc, loader: p.loader, lastPlayed: p.lastPlayed || null, playtime: p.playtime || 0 })),
  status: () => {
    const g = lastGame();
    const cur = launching || (g && g.profile) || null;
    const running = [...games.values()].map((c) => ({ profileId: c.profile.id, profileName: c.profile.name, since: c.run.startedAt }));
    return { state: launching ? 'installing' : g ? 'running' : 'idle', running: !!g && !launching, profileId: cur ? cur.id : null, profileName: cur ? cur.name : null, since: g ? g.run.startedAt : null, games: running, stage: launching ? launchStage : '', error: launching ? '' : launchError, version: app.getVersion() };
  },
  launch: async (q, server) => {
    if (launching) throw apiErr('a game is already starting', 409);
    const profile = findProfile(q); const cfg = S.get();
    if (games.has(profile.id) || starting.has(profile.id)) throw apiErr('this instance is already running or starting', 409);
    if (!cfg.accounts.find((a) => a.id === cfg.selectedAccount)) throw apiErr('no account selected in the launcher', 400);
    launching = profile; launchStage = ''; launchError = '';
    launchGame(profile.id, server).catch((e) => { launchError = e.message || String(e); }).finally(() => { launching = null; });
    return { started: true, profileId: profile.id, profileName: profile.name, mc: profile.mc, loader: profile.loader };
  },
  stop: () => { if (!games.size) throw apiErr('no game running', 409); for (const c of games.values()) stopGame(c); },
};
function startApi() {
  if (S.get().settings.api === false) { Api.stop(); return; }
  Api.start(apiOps);
}
function writeCliShims() {
  if (!app.isPackaged || process.env.APPIMAGE) return;
  try {
    const dir = path.join(P.root, 'bin'); fs.mkdirSync(dir, { recursive: true });
    const exe = process.execPath; const cli = path.join(process.resourcesPath, 'app.asar', 'cli.js');
    if (process.platform === 'win32') {
      const lines = ['@echo off', 'setlocal', 'set "ELECTRON_RUN_AS_NODE=1"', `set "AURORA_EXE=${exe}"`,
        'for /f "tokens=2 delims=:." %%a in (\'chcp\') do set "CP=%%a"', 'chcp 65001 >nul',
        'set "T=%TEMP%\\aurora-cli-%RANDOM%%RANDOM%.txt"', `"${exe}" "${cli}" %* > "%T%" 2>&1`, 'set "RC=%ERRORLEVEL%"',
        'type "%T%"', 'del "%T%" >nul 2>&1', 'chcp %CP% >nul', 'exit /b %RC%', ''];
      fs.writeFileSync(path.join(dir, 'aurora.cmd'), lines.join('\r\n'));
    } else {
      const q = (x) => "'" + x.replace(/'/g, "'\\''") + "'";
      const f = path.join(dir, 'aurora');
      fs.writeFileSync(f, `#!/bin/sh\nAURORA_EXE=${q(exe)} ELECTRON_RUN_AS_NODE=1 exec ${q(exe)} ${q(cli)} "$@"\n`, { mode: 0o755 });
      fs.chmodSync(f, 0o755);
    }
  } catch {  }
}
handle('api:info', () => ({ enabled: S.get().settings.api !== false, bin: path.join(P.root, 'bin'), file: Api.FILE }));
handle('console:init', () => { if (!CON.profile) { try { const p = profileById(S.get().selectedProfile); CON.profile = { id: p.id, name: p.name, mc: p.mc, loader: p.loader, color: p.color }; } catch {  } } return { logs: CON.logs, profile: CON.profile, state: aggState(), since: CON.since }; });
handle('console:folder', () => { const p = CON.profile && S.get().profiles.find((x) => x.name === CON.profile.name); shell.openPath(p ? path.join(P.instance(p.id), 'logs') : P.root); });
handle('console:copy', (t) => { clipboard.writeText(String(t || '')); });
handle('console:open', () => { if (!CON.profile) { try { const p = profileById(S.get().selectedProfile); CON.profile = { id: p.id, name: p.name, mc: p.mc, loader: p.loader, color: p.color }; } catch {  } } CON.state = aggState(); openConsoleWindow(null, false); });
handle('game:stop', (id) => {
  if (id) return stopGame(games.get(id));
  stopGame(games.get(CON.profile?.id) || lastGame());
});

handle('crash:analyze', (pid) => { const p = profileById(pid); return Doctor.analyze(p, P.instance(p.id), 0); });
handle('crash:fix', async (pid, a) => {
  const p = profileById(pid);
  a = a || {};
  const installed = Mod.listInstalled(p);
  if (['disable', 'update', 'install'].includes(a.type)) await before(p, 'fix');
  switch (a.type) {
    case 'disable': { const m = installed.find((x) => x.type === 'mod' && x.file === a.file && x.enabled); if (!m) throw new Error(Tx('Mod nicht gefunden')); Mod.toggle(p, m.file); return Tx`${m.title} deaktiviert`; }
    case 'update': { if (!/^[A-Za-z0-9_-]{2,64}$/.test(String(a.projectId))) throw new Error(Tx('Ungültig')); await Mod.installProject(p, a.projectId, 'mod'); return Tx('Aktualisiert'); }
    case 'install': { if (!/^[A-Za-z0-9_.-]{2,64}$/.test(String(a.slug))) throw new Error(Tx('Ungültig')); await Mod.installBySlug(p, a.slug, 'mod'); return Tx`${a.slug} installiert`; }
    case 'ram': { const r = Math.min(32768, Math.max(1024, Number(a.ram) || 0)); if (!r) throw new Error(Tx('Ungültig')); p.ram = r; S.save(); return `RAM: ${r} MB`; }
    case 'clear-java': p.javaPath = ''; S.save(); return Tx('Java-Pfad entfernt');
    case 'folder': shell.openPath(Mod.dirOf(p, 'mod')); return Tx('Ordner geöffnet');
    case 'report': if (a.file && path.dirname(String(a.file)) === path.join(P.instance(p.id), 'crash-reports')) shell.showItemInFolder(String(a.file)); return '';
    default: throw new Error(Tx('Unbekannte Aktion'));
  }
});

const CLIP_KEY = () => S.get().settings.clipKey || 'Alt+F9';
let clipWin = null;
let clipReady = false;
let clipActive = false;
const clipsDir = () => { const d = path.join(P.root, 'clips'); fs.mkdirSync(d, { recursive: true }); return d; };
function clipCmd(c) { if (clipWin && !clipWin.isDestroyed()) clipWin.webContents.send('clip-cmd', c); }
function ensureClipWin() {
  if (clipWin && !clipWin.isDestroyed()) return;
  clipReady = false;
  clipWin = new BrowserWindow({ show: false, width: 320, height: 200, webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, backgroundThrottling: false } });
  clipWin.loadFile(path.join(__dirname, 'renderer', 'clip.html'));
  session.defaultSession.setDisplayMediaRequestHandler(async (_req, cb) => {
    try {
      const src = await findGameSource();
      if (!src) return cb({});
      cb({ video: src, audio: 'loopback' });
    } catch { cb({}); }
  });
}
async function findGameSource() {
  const want = process.env.AURORA_CLIP_TITLE || 'Minecraft';
  const list = await desktopCapturer.getSources({ types: ['window'], thumbnailSize: { width: 0, height: 0 } });
  return list.find((s) => s.name.startsWith(want)) || null;
}
async function startClips() {
  if ((!S.get().settings.clips && !process.env.AURORA_CLIP_TITLE) || clipActive) return;
  ensureClipWin();
  for (let i = 0; i < 90 && !clipReady; i++) await new Promise((r) => setTimeout(r, 500));
  for (let i = 0; i < 120; i++) {
    if (!games.size && !process.env.AURORA_CLIP_TITLE) return;
    if (await findGameSource()) break;
    await new Promise((r) => setTimeout(r, 1500));
  }
  clipActive = true;
  clipCmd('start');
  try { globalShortcut.register(CLIP_KEY(), () => clipCmd('save')); } catch {  }
}
function stopClips() {
  if (!clipActive) return;
  clipActive = false;
  clipCmd('stop');
  try { globalShortcut.unregister(CLIP_KEY()); } catch {  }
}
handle('clip:ready', () => { clipReady = true; });
handle('clip:state', () => {});
handle('clip:error', (m) => { emit('log', Tx('[Aurora] Clip-Fehler: ') + m); emit('toast-main', Tx('Clip-Aufnahme nicht möglich: ') + m); });
handle('clip:saved', (buf, secs) => {
  if (!buf) return emit('toast-main', Tx('Noch keine Aufnahme vorhanden.'));
  const d = new Date(); const z = (n) => String(n).padStart(2, '0');
  const file = path.join(clipsDir(), `AuroraClip-${d.getFullYear()}${z(d.getMonth() + 1)}${z(d.getDate())}-${z(d.getHours())}${z(d.getMinutes())}${z(d.getSeconds())}.webm`);
  fs.writeFileSync(file, Buffer.from(buf));
  emit('log', Tx`[Aurora] Clip gespeichert: ${file} (${secs}s)`);
  emit('clip-saved', path.basename(file));
  try { new Notification({ title: Tx('Aurora Clip gespeichert'), body: Tx`Die letzten ${secs} Sekunden wurden aufgenommen.`, silent: true }).show(); } catch {  }
});
handle('clips:list', () => fs.existsSync(clipsDir()) ? fs.readdirSync(clipsDir()).filter((f) => /\.(webm|mp4)$/i.test(f)).map((f) => { const st = fs.statSync(path.join(clipsDir(), f)); return { name: f, size: st.size, time: st.mtimeMs, url: require('url').pathToFileURL(path.join(clipsDir(), f)).href }; }).sort((a, b) => b.time - a.time) : []);
handle('clips:delete', (name) => fs.rmSync(path.join(clipsDir(), path.basename(String(name))), { force: true }));
handle('clips:open', (name) => shell.showItemInFolder(path.join(clipsDir(), path.basename(String(name)))));
handle('clips:share', async (to, name) => { friendName(to); await Hub.sendFile(to, 'clip', path.join(clipsDir(), path.basename(String(name)))); return true; });
handle('clips:status', () => ({ enabled: !!S.get().settings.clips, active: clipActive, key: CLIP_KEY() }));
if (process.env.AURORA_CLIP_TITLE) {
  app.whenReady().then(() => { setTimeout(startClips, 3000); if (process.env.AURORA_CLIP_SAVE) setTimeout(() => clipCmd('save'), Number(process.env.AURORA_CLIP_SAVE) * 1000); });
}

handle('mods:search', (pid, opts) => Mod.search(profileById(pid), opts));
handle('mods:installed', (pid) => Mod.listInstalled(profileById(pid)));
const SettingsProfile = require('./src/core/settingsprofile');
handle('settings:summary', (pid) => SettingsProfile.summary(profileById(pid)));
handle('settings:library', () => SettingsProfile.library());
handle('sprofile:save', (pid, cats, includeMods, title) => SettingsProfile.saveToLibrary(profileById(pid), (cats || []).map(String), String(title || ''), { includeMods: !!includeMods }));
handle('settings:remove', (file) => SettingsProfile.removeFromLibrary(file));
handle('settings:inspect', (file) => ({ file, ...SettingsProfile.inspect(String(file)) }));
handle('settings:open-library', () => { require('fs').mkdirSync(SettingsProfile.libDir(), { recursive: true }); return shell.openPath(SettingsProfile.libDir()); });
handle('settings:export', async (pid, cats, includeMods) => {
  const p = profileById(pid);
  const safeName = String(p.name).split('').map((ch) => (/[A-Za-z0-9 _-]/.test(ch) ? ch : '_')).join('');
  const r = await dialog.showSaveDialog(win, {
    title: Tx('Einstellungen exportieren'), defaultPath: path.join(app.getPath('documents'), safeName + '.aurorasettings'),
    filters: [{ name: Tx('Aurora-Einstellungen'), extensions: ['aurorasettings'] }],
  });
  if (r.canceled || !r.filePath) return null;
  return SettingsProfile.exportTo(p, (cats || []).map(String), r.filePath, { includeMods: !!includeMods });
});
handle('export:mrpack', async (pid, opts) => {
  const p = profileById(pid);
  opts = opts || {};
  const safeName = String(p.name).split('').map((ch) => (/[A-Za-z0-9 _-]/.test(ch) ? ch : '_')).join('');
  const r = await dialog.showSaveDialog(win, {
    title: Tx('Als Modrinth-Modpack exportieren'), defaultPath: path.join(app.getPath('documents'), safeName + '.mrpack'),
    filters: [{ name: Tx('Modrinth-Modpack'), extensions: ['mrpack'] }],
  });
  if (r.canceled || !r.filePath) return null;
  const res = await require('./src/core/mrpackexport').exportTo(p, r.filePath, {
    saves: opts.saves !== false, screenshots: opts.screenshots !== false,
    name: String(opts.name || p.name).slice(0, 80), versionId: String(opts.versionId || '1.0.0').slice(0, 40), summary: String(opts.summary || '').slice(0, 300),
  }, (text, done, total) => emit('import-progress', { text, done, total }));
  return { ...res, file: r.filePath };
});
handle('settings:pick', async () => {
  const r = await dialog.showOpenDialog(win, { title: Tx('Einstellungsdatei wählen'), properties: ['openFile'], filters: [{ name: Tx('Aurora-Einstellungen'), extensions: ['aurorasettings'] }] });
  if (r.canceled || !r.filePaths[0]) return null;
  return { file: r.filePaths[0], ...SettingsProfile.inspect(r.filePaths[0]) };
});
handle('settings:import', async (pid, file, cats) => (await before(profileById(pid), 'settings'), SettingsProfile.importFrom(profileById(pid), String(file), (cats || []).map(String))));
handle('mods:install', async (pid, projectId, type) => {
  await before(profileById(pid), Mod.listInstalled(profileById(pid)).some((m) => m.projectId === projectId) ? 'update' : 'install');
  const ctx = await Mod.installProject(profileById(pid), projectId, type);
  return { installed: ctx.installed, warnings: ctx.warnings };
});
handle('mods:import', async (pid) => {
  const r = await dialog.showOpenDialog(win, { title: Tx('Mods oder Packs wählen'), properties: ['openFile', 'multiSelections'], filters: [{ name: Tx('Mods, Resourcepacks, Shader'), extensions: ['jar', 'zip'] }] });
  if (r.canceled || !r.filePaths.length) return null;
  await before(profileById(pid), 'import');
  return Mod.importFiles(profileById(pid), r.filePaths);
});
handle('mods:importPaths', async (pid, paths) => {
  if (!Array.isArray(paths)) throw new Error(Tx('Ungültig'));
  const files = paths.map(String).filter((f) => { try { return path.isAbsolute(f) && fs.statSync(f).isFile(); } catch { return false; } }).slice(0, 200);
  if (files.length) await before(profileById(pid), 'import');
  return Mod.importFiles(profileById(pid), files);
});
handle('boost:install', async (pid) => {
  const profile = profileById(pid);
  await before(profile, 'boost');
  const names = await require('./src/core/bundled').ensure(profile, () => {}, true);
  if (!names.length) throw new Error(Tx('Für dieses Profil gibt es keinen Aurora Boost.'));
  return names;
});
handle('mods:remove', async (pid, type, file) => { const p = profileById(pid); await before(p, 'remove', modTitle(p, type, file)); return Mod.remove(p, type, file); });
handle('mods:toggle', async (pid, file) => { const p = profileById(pid); await before(p, 'toggle', modTitle(p, 'mod', file)); return Mod.toggle(p, file); });
handle('mods:versions', (pid, projectId, type) => Mod.versionChoices(profileById(pid), String(projectId), String(type || 'mod')));
handle('mods:installVersion', async (pid, projectId, type, versionId) => (await before(profileById(pid), 'version'), Mod.installVersion(profileById(pid), String(projectId), String(type || 'mod'), String(versionId))));
handle('mods:checkUpdates', (pid) => Mod.checkUpdates(profileById(pid)));
handle('mods:updateAll', async (pid) => (await before(profileById(pid), 'update'), Mod.updateAll(profileById(pid))));

handle('opt:get', (pid) => O.readOptions(profileById(pid)));
handle('opt:set', (pid, patch) => { const profile = profileById(pid); O.writeOptions(profile, patch); O.markPreset(profile, null); S.save(); });
handle('opt:presetOptions', (pid, name) => { O.writeOptions(profileById(pid), O.OPTIONS[name]); O.markPreset(profileById(pid), name); S.save(); return O.readOptions(profileById(pid)); });
handle('opt:apply', async (pid, cfgIn) => {
  const profile = profileById(pid);
  await before(profile, 'preset');
  const res = await O.applyPreset(profile, cfgIn, (slugName, status, detail) => emit('opt-progress', { slug: slugName, status, detail }));
  if (cfgIn.jvm) profile.jvmPreset = 'performance';
  O.markPreset(profile, cfgIn.options, cfgIn.card);
  S.save();
  return res;
});

handle('news', () => X.news());
let pendingUpdate = null;
handle('update:check', async () => {
  const r = await Upd.check(app.getVersion());
  pendingUpdate = r.available ? r.latest : null;
  return { ...r, version: app.getVersion() };
});
handle('update:install', async () => {
  if (!pendingUpdate) throw new Error(Tx('Kein Update vorbereitet'));
  if (!idle()) throw new Error(Tx('Bitte erst Minecraft beenden, dann aktualisieren.'));
  let how;
  try {
    how = await Upd.install(pendingUpdate, (done, total) => emit('update-progress', { done, total }), {
      packaged: app.isPackaged, resourcesPath: process.resourcesPath, execPath: process.execPath, pid: process.pid,
    }, (phase) => emit('update-progress', { phase }));
  } catch (e) { if (e.manualUrl) shell.openExternal(e.manualUrl); throw e; }
  emit('update-progress', { phase: 'restart' });
  await new Promise((r) => setTimeout(r, 1500));
  if (how === 'patch') { app.relaunch(); app.exit(0); } else app.quit();
});
handle('app:version', () => app.getVersion());
handle('mods:bundled', () => require('./src/core/bundled').dir() !== null);
handle('mods:featured', (pid) => {
  const B = require('./src/core/bundled');
  const d = B.dir();
  if (!d) return null;
  const p = profileById(pid);
  const all = JSON.parse(fs.readFileSync(path.join(d, 'manifest.json'), 'utf8')).mods || [];
  if (!all.length) return null;
  const m = all.find((x) => x.minecraft.includes(p.mc) && x.loaders.includes(p.loader)) || all[0];
  const vs = [...new Set(all.flatMap((x) => x.minecraft))].sort((a, b) => b.localeCompare(a, undefined, { numeric: true }));
  return {
    name: m.name, version: m.version, versions: vs,
    supported: all.some((x) => x.minecraft.includes(p.mc) && x.loaders.includes(p.loader)),
    installed: fs.existsSync(path.join(Mod.dirOf(p, 'mod'), m.file)),
  };
});
handle('mods:install-featured', async (pid) => { await require('./src/core/bundled').ensure(profileById(pid), () => {}); return true; });
handle('servers:add', (name, address) => {
  address = String(address || '').trim();
  if (!address) throw new Error(Tx('Bitte eine Serveradresse eingeben'));
  S.get().servers.push({ id: crypto.randomBytes(3).toString('hex'), name: name?.trim() || address, address });
  S.save();
});
handle('servers:remove', (id) => { const c = S.get(); c.servers = c.servers.filter((s) => s.id !== id); S.save(); });
handle('servers:status', (address) => X.serverStatus(address));
handle('servers:ping', async (address) => {
  try { return await require('./src/core/slp').status(String(address), 4000); } catch {
    const r = await X.serverStatus(String(address)); return r.online ? { ...r, ping: null, motd: r.motd ? [[r.motd, null]] : [] } : { online: false };
  }
});
handle('servers:list', () => S.get().servers);
handle('screens:list', (pid, limit) => X.screenshots(pid, limit));
handle('screens:delete', (pid, name) => X.deleteScreenshot(pid, name));
handle('screens:open', (pid, name) => shell.openPath(path.join(P.instance(pid), 'screenshots', path.basename(name))));
const shotFile = (pid, name) => { profileById(pid); const n = String(name || ''); if (!n || n !== path.basename(n) || !/\.(png|jpe?g)$/i.test(n)) throw new Error(Tx('Ungültiger Dateiname')); return path.join(P.instance(pid), 'screenshots', n); };
const pngBuffer = (data) => {
  const b = data instanceof Uint8Array ? Buffer.from(data.buffer, data.byteOffset, data.byteLength) : null;
  if (!b || b.length > 150 * 1024 * 1024 || b.length < 60 || b.readUInt32BE(0) !== 0x89504e47) throw new Error(Tx('Bild konnte nicht gelesen werden'));
  return b;
};
const copyImage = async (img) => { if (img.isEmpty()) throw new Error(Tx('Bild konnte nicht gelesen werden')); await clipboard.write([new ClipboardItem({ 'image/png': new Blob([img.toPNG()], { type: 'image/png' }) })]); return true; };
const Background = require('./src/core/background');
const bgState = () => Background.view(S.get().settings.background);
handle('scene:image', (id, name) => { if (!/^(nether|end)$/.test(id) || !/^(ground|mask)\.webp$/.test(name)) throw new Error(Tx('Ungültiger Dateiname')); return fs.promises.readFile(path.join(__dirname, 'renderer', 'assets', 'bg', id, name)); });
handle('bg:get', () => bgState());
handle('bg:set', (patch) => { const st = S.get().settings; st.background = Background.clean({ ...st.background, ...patch }); S.save(); return bgState(); });
handle('bg:pick', async () => {
  const r = await dialog.showOpenDialog(win, { title: Tx('Hintergrund wählen'), properties: ['openFile'], filters: [{ name: Tx('Bilder und Videos'), extensions: [...Background.IMAGES, ...Background.VIDEOS] }] });
  return r.canceled || !r.filePaths[0] ? null : Background.add(r.filePaths[0]);
});
handle('bg:read', (file) => Background.read(file));
handle('bg:drop', () => Background.prune(S.get().settings.background?.file || ''));
handle('screens:read', (pid, name) => fs.promises.readFile(shotFile(pid, name)));
handle('screens:copyData', (data) => copyImage(nativeImage.createFromBuffer(pngBuffer(data))));
handle('screens:save', async (pid, name, data) => {
  const src = shotFile(pid, name);
  const buf = pngBuffer(data);
  const stem = path.basename(src).replace(/\.[^.]+$/, '').replace(/-edit(-\d+)?$/, '');
  for (let i = 1; i < 1000; i++) {
    const out = `${stem}-edit${i > 1 ? '-' + i : ''}.png`;
    try { await fs.promises.writeFile(path.join(path.dirname(src), out), buf, { flag: 'wx' }); return out; }
    catch (e) { if (e.code !== 'EEXIST') throw e; }
  }
  throw new Error(Tx('Bild konnte nicht erstellt werden'));
});
handle('screens:copy', (pid, name) => copyImage(nativeImage.createFromPath(shotFile(pid, name))));
Cloud.hub = Hub; Cloud.safe = safeStorage;
Cloud.on('progress', (b) => emit('cloud-progress', b));
const notRunning = (pid) => { if (games.has(pid)) throw new Error(Tx('Beende zuerst das Spiel, damit die Welt vollständig gesichert wird.')); };
handle('cloud:status', () => Cloud.status());
handle('cloud:connect', async () => { await Cloud.connect((u) => shell.openExternal(u)); if (win && !win.isDestroyed()) { if (win.isMinimized()) win.restore(); win.focus(); } });
handle('cloud:cancelLogin', () => Cloud.cancelLogin());
handle('cloud:disconnect', () => Cloud.disconnect());
handle('cloud:settings', (p) => Cloud.settings(p && typeof p === 'object' ? p : {}));
handle('cloud:worlds', () => { const done = Cloud.load().done; return S.get().profiles.map((p) => ({ id: p.id, name: p.name, mc: p.mc, loader: p.loader, worlds: X.worldNames(p.id).map((w) => ({ ...w, saved: done[`${p.id}/${w.name}`] === w.mtime })) })).filter((p) => p.worlds.length); });
handle('cloud:backupWorld', (pid, name) => { notRunning(pid); return Cloud.backupWorld(profileById(pid), String(name)); });
handle('cloud:backupAll', () => Cloud.backupWorlds(S.get().profiles.filter((p) => !games.has(p.id))));
handle('cloud:backupData', () => Cloud.backupData());
handle('cloud:restoreWorld', (id, pid) => Cloud.restoreWorld(Number(id), profileById(pid)));
handle('cloud:restoreData', (id) => { if (games.size) throw new Error(Tx('Beende zuerst das Spiel.')); return Cloud.restoreData(Number(id)); });
handle('cloud:remove', (id) => Cloud.remove(Number(id)));
handle('cloud:cancel', () => Cloud.cancel());
handle('cloud:uploadProfile', (pid) => Cloud.uploadProfile(profileById(pid)));
handle('cloud:restoreProfile', (id) => Cloud.restoreProfile(Number(id), (pid) => games.has(pid)));
const shotPath = (pid, name) => { if (pid) { profileById(pid); return path.join(P.instance(pid), 'screenshots', path.basename(String(name))); } return path.join(clipsDir(), path.basename(String(name))); };
const shotMeta = (pid) => (pid ? { profile: pid, profileName: profileById(pid).name } : { profileName: Tx('Clips') });
handle('cloud:uploadShot', (pid, name) => Cloud.shotFile(shotPath(pid, name), shotMeta(pid)));
handle('cloud:shareShot', async (pid, name, days) => { const r = await Cloud.shareShot(shotPath(pid, name), shotMeta(pid), Number(days) || 7); clipboard.writeText(r.url); return r; });
handle('cloud:share', async (id, days) => { const r = await Cloud.share(Number(id), Number(days) || 7); clipboard.writeText(r.url); return r; });
handle('cloud:unshare', (token) => Cloud.unshare(token));
handle('cloud:shareWorld', async (pid, name, days, to) => {
  notRunning(pid);
  const r = await Cloud.shareWorld(profileById(pid), String(name), Number(days) || 7);
  clipboard.writeText(r.url);
  if (to) { friendName(to); Hub.sendDm(to, Tx`Ich teile meine Welt „${String(name)}“ mit dir: ${r.url} (im Aurora Client unter Cloud → Geteilte Welt öffnen)`); }
  return r;
});
handle('cloud:sharedInfo', (url) => Cloud.sharedInfo(url));
handle('cloud:importWorld', (url, pid) => { notRunning(pid); return Cloud.importSharedWorld(url, profileById(pid)); });
const STATS = () => path.join(P.root, 'stats.json');
function readStats() { try { const j = JSON.parse(fs.readFileSync(STATS(), 'utf8')); return Array.isArray(j.sessions) ? j : { sessions: [] }; } catch { return { sessions: [] }; } }
function recordSession(profile, start, server) {
  const end = Date.now(); if (!start || end - start < 30000) return;
  const st = readStats(); st.sessions.push({ p: profile.id, s: start, e: end, srv: server ? String(server).slice(0, 80) : '' });
  if (st.sessions.length > 20000) st.sessions = st.sessions.slice(-20000);
  try { fs.writeFileSync(STATS(), JSON.stringify(st)); } catch {  }
}
handle('stats:get', () => {
  const st = readStats();
  if (!st.sessions.length) {
    st.legacy = S.get().profiles.filter((p) => p.playtime > 0).map((p) => ({ p: p.id, ms: p.playtime, last: p.lastPlayed || 0 }));
  }
  return { ...st, profiles: S.get().profiles.map((p) => ({ id: p.id, name: p.name, mc: p.mc, loader: p.loader, playtime: p.playtime || 0, color: p.color || '' })) };
});

function cloudAuto(profile, since = 0) {
  setTimeout(() => {
    if (games.has(profile.id)) return;
    const shots = since ? X.screenshots(profile.id, 100).filter((s) => s.mtime >= since).map((s) => path.join(P.instance(profile.id), 'screenshots', s.name)) : [];
    cloudJobs++;
    Cloud.auto(profile, shots).then((r) => {
      if (r && (r.worlds || r.data)) emit('hub-toast', r.worlds ? Tx`AuroraCloud: ${r.worlds} ${r.worlds === 1 ? Tx('Welt') : Tx('Welten')} gesichert` : Tx('AuroraCloud: Launcher-Daten gesichert'));
      if (r?.shots) emit('hub-toast', Tx`AuroraCloud: ${r.shots} Screenshots hochgeladen`);
    })
      .catch((e) => { if (e.code !== 'cancelled') emit('log', Tx`[Aurora] AuroraCloud: ${e.message}`); if (e.code === 'quota') emit('toast-main', e.message); })
      .finally(() => { cloudJobs--; });
  }, 4000);
}
handle('worlds:recent', (n) => X.recentWorlds(S.get().profiles.map((p) => p.id), Math.min(30, +n || 12)));
handle('worlds:names', (pid) => X.worldNames(pid));
handle('worlds:list', (pid) => ({ worlds: X.worlds(pid), backups: X.backups(pid) }));
handle('worlds:detail', (pid, name) => require('./src/core/worldinfo').detail(profileById(pid), name));
handle('worlds:backup', (pid, name) => X.backupWorld(pid, name));
handle('worlds:restore', (pid, file) => { notRunning(pid); return X.restoreBackup(pid, file); });
handle('worlds:deleteBackup', (pid, file) => X.deleteBackup(pid, file));
handle('project:get', (id) => Mod.details(String(id)));
handle('project:versions', (id) => Mod.allVersions(String(id)));
handle('project:changelog', (versionId) => Mod.changelog(String(versionId)));
handle('mods:installPack', async (projectId, versionId) => {
  emit('game-state', { state: idle() ? 'installing' : aggState() });
  const before = S.get().selectedProfile;
  let made = null;
  try {
    const p = await Mod.installModpack(projectId, (info) => {
      const cfg = S.get();
      const prof = { color: '#22d3ee', lastPlayed: null, created: Date.now(), ram: Math.max(4096, O.recommendedRam()), jvmPreset: 'performance', jvmArgs: '', width: 0, height: 0, javaPath: '', ...info, id: `${slug(info.name)}-${crypto.randomBytes(2).toString('hex')}` };
      cfg.profiles.push(prof);
      cfg.selectedProfile = prof.id;
      S.save();
      made = prof;
      return prof;
    }, (done, total) => emit('progress', { stage: 'Modpack', done, total }), versionId ? String(versionId) : null);
    return p.id;
  } catch (e) {
    if (made) {
      const cfg = S.get();
      cfg.profiles = cfg.profiles.filter((x) => x.id !== made.id);
      if (cfg.selectedProfile === made.id) cfg.selectedProfile = before;
      S.save();
      fs.rmSync(P.instance(made.id), { recursive: true, force: true });
    }
    throw e;
  } finally { emit('game-state', { state: aggState() }); }
});

let quitting = false;
const trayWanted = () => S.get().settings.tray ?? process.platform !== 'linux';
function showWindow() {
  if (!app.isReady()) return;
  if (!win || win.isDestroyed()) { createWindow(); return; }
  win.webContents.setBackgroundThrottling(false);
  if (win.isMinimized()) win.restore();
  win.show();
  win.focus();
}
async function hideToTray() {
  const w = win;
  const voice = await w.webContents.executeJavaScript('!!PARTY.voice').catch(() => true);
  if (w.isDestroyed()) return;
  if (!voice) w.webContents.setBackgroundThrottling(true);
  w.hide();
  const st = S.get().settings;
  if (st.trayHint || !Notification.isSupported()) return;
  st.trayHint = true;
  S.save();
  try {
    const n = new Notification({ title: Tx('Aurora Client läuft weiter'), body: Tx('Du findest ihn neben der Uhr. Rechtsklick auf das Symbol zum Spielen oder Beenden.'), silent: true });
    n.on('click', showWindow);
    n.show();
  } catch {  }
}
function toRenderer(channel, data) {
  const fresh = !win || win.isDestroyed();
  showWindow();
  if (fresh) win.webContents.once('did-finish-load', () => setTimeout(() => emit(channel, data), 2500));
  else emit(channel, data);
}
function startTray() {
  if (!trayWanted()) {
    TrayIcon.stop();
    if (win && !win.isDestroyed() && !win.isVisible()) showWindow();
    return;
  }
  TrayIcon.start({
    state: () => ({ profiles: S.get().profiles, states: gameStates(), hub: Hub.snapshot() }),
    show: showWindow,
    launch: (id) => launchGame(id).catch((e) => toRenderer('toast-main', e.message)),
    stop: (id) => stopGame(games.get(id)),
    chat: (name) => toRenderer('open-chat', name),
    quit: () => { quitting = true; app.quit(); },
  });
}

const UiScale = require('./src/core/uiscale');
let scaler = null;
handle('ui:scale', () => scaler?.state() || null);
function createWindow() {
  const wa = process.env.AURORA_WA ? { width: +process.env.AURORA_WA.split('x')[0], height: +process.env.AURORA_WA.split('x')[1] } : require('electron').screen.getPrimaryDisplay().workAreaSize;
  const fit = Math.min(1, (wa.width - 24) / 1420, (wa.height - 16) / 1020);
  const ww = Math.round(1420 * fit);
  const wh = Math.round(ww * 920 / 1280);
  win = new BrowserWindow({
    width: ww, height: wh, minWidth: Math.min(980, ww), minHeight: Math.min(600, wh),
    backgroundColor: '#0a0c16',
    title: 'Aurora Client',
    icon: nativeImage.createFromPath(path.join(__dirname, 'renderer', 'assets', 'app-icon.png')),
    titleBarStyle: 'hidden',
    titleBarOverlay: { color: '#00000000', symbolColor: '#e6e8ff', height: 40 },
    show: false,
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, nodeIntegration: false, sandbox: false, backgroundThrottling: false, autoplayPolicy: 'no-user-gesture-required' },
  });
  win.webContents.session.setPermissionRequestHandler((_wc, perm, cb) => cb(['media', 'audioCapture', 'clipboard-sanitized-write'].includes(perm)));
  win.setMenuBarVisibility(false);
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'), { query: process.env.AURORA_SHOT || process.env.AURORA_EVAL || pendingPlay ? { nosplash: '1' } : { v: app.getVersion() } });
  scaler = UiScale.attach(win, () => S.get().settings.uiScale, (v) => { S.get().settings.uiScale = v; S.save(); }, emit);
  win.webContents.on('did-start-loading', () => { uiReady = false; });
  win.once('ready-to-show', () => win.show());
  win.on('close', (e) => { if (!quitting && TrayIcon.active()) { e.preventDefault(); hideToTray(); } });
  win.on('query-session-end', () => { quitting = true; });
  win.on('session-end', () => { quitting = true; });
  win.on('closed', () => { win = null; if (idle() && clipWin && !clipWin.isDestroyed()) clipWin.destroy(); });
  win.webContents.on('will-navigate', (e, url) => { if (!/\/renderer\/index\.html(\?|#|$)/.test(url) || !url.startsWith('file:')) e.preventDefault(); });
  if (process.env.AURORA_SPLASHSHOT) {
    win.webContents.once('did-finish-load', async () => {
      const t0 = Date.now();
      for (const ms of (process.env.AURORA_SPLASHTIMES || '600,1300,2000,2700,3300,3800,5200').split(',').map(Number)) {
        await new Promise((r) => setTimeout(r, Math.max(0, ms - (Date.now() - t0))));
        fs.writeFileSync(path.join(process.env.AURORA_SPLASHSHOT, `splash-${ms}.png`), (await win.webContents.capturePage()).toPNG());
      }
      app.quit();
    });
  }
  if (process.env.AURORA_EVAL) {
    win.webContents.once('did-finish-load', async () => {
      await new Promise((r) => setTimeout(r, 5000));
      try { console.log('EVAL', JSON.stringify(await win.webContents.executeJavaScript(fs.readFileSync(process.env.AURORA_EVAL, 'utf8')))); } catch (e) { console.log('EVAL-FEHLER', e.message); }
      app.quit();
    });
  }
  if (process.env.AURORA_SHOT) {
    win.webContents.once('did-finish-load', async () => {
      await new Promise((r) => setTimeout(r, 6000));
      for (const v of (process.env.AURORA_VIEWS || 'home,profiles,mods,optimize,worlds,gallery,settings').split(',')) {
        const [view, click0] = v.split('@'); const click = click0 === 'PRE' ? '!' + fs.readFileSync(process.env.AURORA_PRE, 'utf8') : click0;
        await win.webContents.executeJavaScript(`go('${view}')`);
        await new Promise((r) => setTimeout(r, 2500));
        if (click) { await win.webContents.executeJavaScript(click.startsWith('!') ? click.slice(1) : `document.querySelector('${click}')?.click()`); await new Promise((r) => setTimeout(r, 600)); }
        fs.writeFileSync(path.join(process.env.AURORA_SHOT, v.replace(/[^a-z0-9]+/gi, '_') + '.png'), (await win.webContents.capturePage()).toPNG());
      }
      if (process.env.AURORA_CONSHOT) {
        openConsoleWindow(profileById(S.get().selectedProfile));
        const demo = fs.readFileSync(process.env.AURORA_CONSHOT, 'utf8').split(String.fromCharCode(10)).map((l) => l.trimEnd());
        emit('progress', { stage: 'Bibliotheken', done: 40, total: 120 });
        await new Promise((r) => setTimeout(r, 1500));
        for (const l of demo) emit('log', l);
        emit('game-state', { state: 'running' });
        await new Promise((r) => setTimeout(r, 2500));
        fs.writeFileSync(path.join(process.env.AURORA_SHOT, 'console_window.png'), (await win.webContents.capturePage()).toPNG());
      }
      app.quit();
    });
  }
  win.webContents.setWindowOpenHandler(({ url }) => { if (/^https:/.test(url)) shell.openExternal(url); return { action: 'deny' }; });
}

if (process.env.AURORA_FAKE_MEDIA) { app.commandLine.appendSwitch('use-fake-device-for-media-stream'); app.commandLine.appendSwitch('use-fake-ui-for-media-stream'); }
const soloLock = !app.isPackaged || process.env.AURORA_HOME || process.env.AURORA_SHOT || process.env.AURORA_EVAL ? true : app.requestSingleInstanceLock();
if (!soloLock) app.quit();
app.on('second-instance', (_e, argv) => {
  showWindow();
  playShortcut(argv);
});
app.on('activate', () => showWindow());
function refreshShortcuts() {
  if (process.platform !== 'win32' || !app.isPackaged) return;
  try {
    const dir = path.join(app.getPath('userData'), 'icons');
    fs.mkdirSync(dir, { recursive: true });
    const src = fs.readFileSync(path.join(__dirname, 'renderer', 'assets', 'app-icon.ico'));
    const ico = path.join(dir, 'app-icon-' + require('crypto').createHash('sha1').update(src).digest('hex').slice(0, 8) + '.ico');
    if (!fs.existsSync(ico)) fs.writeFileSync(ico, src);
    const roots = [
      app.getPath('desktop'),
      path.join(app.getPath('appData'), 'Microsoft', 'Windows', 'Start Menu', 'Programs'),
      path.join(app.getPath('appData'), 'Microsoft', 'Internet Explorer', 'Quick Launch', 'User Pinned', 'TaskBar'),
    ];
    const exe = path.resolve(process.execPath).toLowerCase();
    let changed = false;
    for (const root of roots) {
      let names = [];
      try { names = fs.readdirSync(root).filter((n) => /\.lnk$/i.test(n) && /aurora/i.test(n)); } catch {}
      for (const n of names) {
        const f = path.join(root, n);
        try {
          const l = shell.readShortcutLink(f);
          if (path.resolve(l.target || '').toLowerCase() !== exe || Shortcuts.isOurs(l)) continue;
          if (path.resolve(l.icon || '').toLowerCase() === ico.toLowerCase()) continue;
          if (shell.writeShortcutLink(f, 'update', { icon: ico, iconIndex: 0 })) changed = true;
        } catch {}
      }
    }
    if (changed) require('child_process').execFile('ie4uinit.exe', ['-show'], { windowsHide: true }, () => {});
  } catch {}
}
app.whenReady().then(async () => {
  if (!soloLock) return; app.setAppUserModelId('net.aurora.client'); refreshShortcuts(); await Lang.init(); adoptRunningGame(); createWindow(); startTray(); startApi(); writeCliShims(); startHub(); startDiscord(); if (app.isPackaged) Upd.cleanup(process.resourcesPath); });
if (process.env.AURORA_AUTOUPDATE) {
  app.whenReady().then(async () => {
    await new Promise((r) => setTimeout(r, 5000));
    try {
      const r = await Upd.check(app.getVersion());
      console.log('AUTOUPDATE check', JSON.stringify({ current: r.current, available: r.available, latest: r.latest?.version }));
      if (!r.available) return;
      const how = await Upd.install(r.latest, () => {}, { packaged: app.isPackaged, resourcesPath: process.resourcesPath, execPath: process.execPath, pid: process.pid }, (p) => console.log('AUTOUPDATE phase', p));
      console.log('AUTOUPDATE installiert via', how);
      if (how === 'patch') { app.relaunch(); app.exit(0); } else setTimeout(() => app.quit(), 800);
    } catch (e) { console.log('AUTOUPDATE FEHLER', e.message); }
  });
}
app.on('before-quit', () => { quitting = true; TrayIcon.stop(); Api.stop(); Hub.stop(); Discord.stop(); try { globalShortcut.unregisterAll(); } catch {  } });
app.on('window-all-closed', () => { if (idle()) app.quit(); });
