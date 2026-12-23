'use strict';
const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const P = require('./paths');
const U = require('./util');
const Mod = require('./modrinth');
const Bisect = require('./bisect');
const Extras = require('./extras');

const LOADERS = ['fabric', 'quilt', 'forge', 'neoforge'];
const SKIP = /^(saves|logs|crash-reports|screenshots|mods|backups?|replay_recordings|replay_videos|downloads|schematics|journeymap|xaero.*|voxelmap|distant_horizons.*|cache|caches|\..*)$/i;
const SKIP_CFG = /^(aurora_map|aurora_securechat\.json)/i;
const PACK = /\.(jar|zip)$/i;
const BIG = 48 * 1024 * 1024;
const MENU = /Sound engine started|Error starting SoundSystem/;
const SETTLE = Number(process.env.AURORA_FINDER_SETTLE) || 12000;
const PAUSE = 1500;
const ANSWERS = ['ok', 'bad', 'skip'];

const file = (id) => path.join(P.root, 'modfinder', id + '.json');
const boxId = (id) => '.fehlersuche-' + id;
const live = new Map();
let io = null;

function read(id) {
  try { const s = JSON.parse(fs.readFileSync(file(id), 'utf8')); return Array.isArray(s.mods) && Array.isArray(s.answers) ? s : null; } catch { return null; }
}
const write = (id, s) => U.writeJson(file(id), s);
const state = (id) => { if (!live.has(id)) live.set(id, { phase: 'idle', menu: false, err: '' }); return live.get(id); };
const enabled = (profile) => { try { return fs.readdirSync(Mod.dirOf(profile, 'mod')).filter((f) => /\.jar$/i.test(f)).sort(); } catch { return []; } };
const changed = (profile, s) => enabled(profile).join('\n') !== s.mods.map((m) => m.file).sort().join('\n');
const wipe = (id) => fs.promises.rm(P.instance(boxId(id)), { recursive: true, force: true, maxRetries: 12, retryDelay: 250 });
const plan = (s) => Bisect.replay(Bisect.graph(s.mods), s.answers);

function brief(profile) {
  const s = read(profile.id);
  const base = { id: profile.id, name: profile.name, loader: LOADERS.includes(profile.loader) };
  if (!s) return { ...base, active: false, mods: enabled(profile).length, worlds: Extras.worldNames(profile.id).map((w) => w.name).slice(0, 60) };
  const r = plan(s); const st = state(profile.id);
  const of = (f) => { const m = s.mods.find((x) => x.file === f); return { file: f, name: m?.name || f, projectId: m?.projectId || null }; };
  const out = { ...base, active: true, mode: s.mode, world: s.world, mods: s.mods.length, step: s.answers.length + (r.done ? 0 : 1), answers: s.answers, phase: r.done ? 'done' : st.phase, menu: st.menu, err: st.err, changed: changed(profile, s) };
  if (!r.done) return { ...out, test: r.phase, on: r.on.length, left: r.left };
  return { ...out, result: { kind: r.kind, confirmed: !!r.confirmed, files: (r.files || []).map(of), found: r.found.map((h) => ({ mods: h.files.map(of), drop: of(h.drop), also: h.also.map(of) })) } };
}
const tell = (profile, show = false) => io.emit('finder', { ...brief(profile), show });

async function begin(profile, { mode, world } = {}) {
  if (!LOADERS.includes(profile.loader)) throw new Error(Tx('Dieses Profil hat keinen Mod-Loader.'));
  if (io.busy(profile.id)) throw new Error(Tx('Beende zuerst das Spiel.'));
  const files = enabled(profile);
  if (!files.length) throw new Error(Tx('In diesem Profil ist keine Mod eingeschaltet.'));
  if (world && !Extras.worldNames(profile.id).some((w) => w.name === world)) throw new Error(Tx('Welt nicht gefunden'));
  const items = Mod.loadMeta(profile).items || [];
  const mods = [];
  for (const f of files) {
    const m = Bisect.readMod(await fs.promises.readFile(path.join(Mod.dirOf(profile, 'mod'), f)), profile.loader);
    const it = items.find((i) => i.type === 'mod' && i.file === f);
    mods.push({ file: f, name: String(it?.title || m.name || f.replace(/\.jar$/i, '')).slice(0, 90), projectId: it?.projectId || null, ids: [...m.ids], deps: [...m.deps] });
  }
  live.delete(profile.id);
  write(profile.id, { started: Date.now(), mode: mode === 'play' ? 'play' : 'start', world: mode === 'play' && world ? String(world) : '', mods, answers: [] });
  await run(profile);
  return brief(profile);
}

async function link(src, dest) {
  try { await fs.promises.link(src, dest); } catch { await fs.promises.copyFile(src, dest); }
}
async function copy(src, dest, root) {
  let l = [];
  try { l = await fs.promises.readdir(src, { withFileTypes: true }); } catch { return; }
  await fs.promises.mkdir(dest, { recursive: true });
  for (const e of l) {
    if ((root === '' && SKIP.test(e.name)) || (root === 'config' && SKIP_CFG.test(e.name)) || e.name === 'session.lock') continue;
    const a = path.join(src, e.name); const b = path.join(dest, e.name);
    if (e.isDirectory()) await copy(a, b, root === '' ? e.name : null);
    else if (e.isFile()) {
      if (PACK.test(e.name)) await link(a, b);
      else if (root === 'world' || (await fs.promises.stat(a)).size <= BIG) await fs.promises.copyFile(a, b);
    }
  }
}

async function build(profile, s, on) {
  try { await wipe(profile.id); } catch { throw new Error(Tx('Das Testspiel ist noch offen. Schließ es und versuch es noch einmal.')); }
  const from = P.instance(profile.id); const to = P.instance(boxId(profile.id));
  await copy(from, to, '');
  const mods = path.join(to, 'mods'); await fs.promises.mkdir(mods, { recursive: true });
  const all = new Set(s.mods.map((m) => m.file)); const use = new Set(on);
  for (const e of await fs.promises.readdir(path.join(from, 'mods'), { withFileTypes: true })) {
    const a = path.join(from, 'mods', e.name); const b = path.join(mods, e.name);
    if (e.isDirectory()) { if (!/^\./.test(e.name)) await copy(a, b, null); continue; }
    if (/\.disabled$/i.test(e.name) || (all.has(e.name) && !use.has(e.name))) continue;
    await link(a, b);
  }
  if (s.world) await copy(path.join(from, 'saves', s.world), path.join(to, 'saves', s.world), 'world');
}

function loaderGap(text, s, on) {
  const g = Bisect.graph(s.mods); const use = new Set(on);
  const have = new Set(s.mods.filter((m) => use.has(m.file)).flatMap((m) => m.ids));
  const ids = [...text.matchAll(/requires [^\n]*?\bof (?:mod )?(?:'[^'\n]*' \()?([a-z][a-z0-9_-]*)\)?, which is missing/g), ...text.matchAll(/Mod ID: '([^'\n]+)'[^\n]*\[MISSING\]/g)].map((m) => m[1]);
  return ids.some((id) => g.known(id) && !have.has(id));
}

async function run(profile) {
  const s = read(profile.id);
  if (!s) throw new Error(Tx('Es läuft keine Fehlersuche.'));
  const st = state(profile.id);
  if (st.phase === 'starting' || st.phase === 'running') return;
  if (io.busy(profile.id)) throw new Error(Tx('Beende zuerst das Spiel.'));
  if (changed(profile, s)) { Object.assign(st, { phase: 'idle' }); return tell(profile); }
  const r = plan(s);
  if (r.done) return tell(profile, true);
  clearTimeout(st.timer);
  const turn = {};
  Object.assign(st, { phase: 'starting', menu: false, err: '', turn });
  tell(profile);
  let tail = '';
  try {
    await build(profile, s, r.on);
    if (st.turn !== turn) return;
    const child = await io.launch(profile.id, '', s.world, {
      profile: { ...profile, id: boxId(profile.id), autoPerf: false },
      onLine: (l) => {
        tail = (tail + l + '\n').slice(-60000);
        if (st.turn !== turn || st.menu || !MENU.test(l)) return;
        st.menu = true;
        tell(profile);
        if (s.mode === 'start') st.settle = setTimeout(() => { if (st.turn === turn) answer(profile, 'ok'); }, SETTLE);
      },
      onExit: (code, stopped) => {
        if (st.child === child) st.child = null;
        clearTimeout(st.settle);
        if (st.turn !== turn) return;
        if (code && !stopped) return answer(profile, loaderGap(tail, s, r.on) ? 'skip' : 'bad');
        st.phase = 'ask';
        tell(profile, true);
      },
    });
    if (st.turn !== turn) { io.stop(child); return; }
    st.child = child; st.phase = 'running';
    tell(profile);
  } catch (e) {
    if (st.turn !== turn) return;
    Object.assign(st, { phase: 'error', err: e.message || String(e), turn: null });
    tell(profile, true);
  }
}

function halt(st) {
  st.turn = null; clearTimeout(st.settle); clearTimeout(st.timer);
  if (st.child) io.stop(st.child);
}
function next(profile) {
  const st = state(profile.id); let tries = 0;
  const go = () => {
    if (!read(profile.id)) return;
    if (io.busy(profile.id) && tries++ < 40) { st.timer = setTimeout(go, 500); return; }
    run(profile).catch((e) => { Object.assign(st, { phase: 'error', err: e.message || String(e) }); tell(profile, true); });
  };
  st.timer = setTimeout(go, PAUSE);
}
function answer(profile, a) {
  const s = read(profile.id);
  if (!s || !ANSWERS.includes(a)) throw new Error(Tx('Es läuft keine Fehlersuche.'));
  const st = state(profile.id);
  if (!['running', 'ask'].includes(st.phase)) return brief(profile);
  s.answers.push(a); write(profile.id, s);
  halt(st); st.phase = 'next';
  const done = plan(s).done;
  tell(profile, done);
  if (done) setTimeout(() => wipe(profile.id).catch(() => {  }), 4000); else next(profile);
  return brief(profile);
}
function undo(profile) {
  const s = read(profile.id);
  if (!s) throw new Error(Tx('Es läuft keine Fehlersuche.'));
  s.answers.pop(); write(profile.id, s);
  const st = state(profile.id); halt(st); st.phase = 'next'; next(profile);
  return brief(profile);
}
function pause(profile) {
  const st = state(profile.id); halt(st); st.phase = 'idle';
  return brief(profile);
}
async function end(profile) {
  halt(state(profile.id)); live.delete(profile.id);
  fs.rmSync(file(profile.id), { force: true });
  setTimeout(() => { if (!read(profile.id)) wipe(profile.id).catch(() => {  }); }, 4000);
  return true;
}
async function fix(profile) {
  const s = read(profile.id); const r = s && plan(s);
  if (!r?.done || !r.found.length) throw new Error(Tx('Es läuft keine Fehlersuche.'));
  if (io.busy(profile.id)) throw new Error(Tx('Beende zuerst das Spiel.'));
  const on = new Set(enabled(profile)); const off = [...new Set(r.found.flatMap((h) => [h.drop, ...h.also]))].filter((f) => on.has(f));
  await io.before(profile, 'fix');
  for (const f of off) Mod.toggle(profile, f);
  await end(profile);
  return off.length;
}

module.exports = { init: (x) => { io = x; }, brief, begin, run, answer, undo, pause, end, fix, forget: (id) => { fs.rmSync(file(id), { force: true }); return wipe(id).catch(() => {  }); } };
