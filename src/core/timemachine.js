const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const P = require('./paths');
const U = require('./util');

const DIRS = { mod: 'mods', resourcepack: 'resourcepacks', shader: 'shaderpacks' };
const PACK = { mods: /\.jar(\.disabled)?$/i, resourcepacks: /\.zip$/i, shaderpacks: /\.(zip|txt)$/i };
const PRIVATE = /account|token|secret|securechat|session|credential|password/i;
const OWN = /^(aurora_map|aurora_boost_waypoints\.json|aurora_boost_notes\.json|aurora_boost_afk_restore\.json)/i;
const SKIP_DIR = /^(cache|caches|logs?|backups?|\..*)$/i;
const SKIP_EXT = /\.(bin|db|sqlite3?|cached|log|part|tmp|jar|zip|gz|dat|lock)$/i;
const MAX_CFG = 1024 * 1024, MAX_CFG_FILES = 3000, MAX_AUTO = 25, BURST = 3 * 60000;

const store = (id) => path.join(P.root, 'timemachine', id);
const indexFile = (id) => path.join(store(id), 'index.json');
const object = (id, h) => path.join(store(id), 'objects', h);
const okPath = (r) => typeof r === 'string' && !/(^|\/)\.\.?(\/|$)|[\\:\0]/.test(r) && /^((mods|resourcepacks|shaderpacks)\/[^/]+|config\/.+|options\.txt|aurora-mods\.json)$/.test(r);
const okHash = (h) => /^[0-9a-f]{40}$/.test(h);

function load(id) {
  try { const j = JSON.parse(fs.readFileSync(indexFile(id), 'utf8')); if (Array.isArray(j.snaps)) return j; } catch {  }
  return { snaps: [] };
}
const save = (id, ix) => U.writeJson(indexFile(id), ix);

const queues = new Map();
function queue(id, fn) {
  const r = (queues.get(id) || Promise.resolve()).then(fn, fn);
  queues.set(id, r.catch(() => {  }));
  return r;
}

function walkConfig(root, rel, out) {
  let l = [];
  try { l = fs.readdirSync(path.join(root, rel), { withFileTypes: true }); } catch { return; }
  for (const e of l) {
    if (out.length >= MAX_CFG_FILES) return;
    const r = `${rel}/${e.name}`;
    if (PRIVATE.test(e.name) || OWN.test(r.slice(7))) continue;
    if (e.isDirectory()) { if (!SKIP_DIR.test(e.name)) walkConfig(root, r, out); } else if (e.isFile() && !SKIP_EXT.test(e.name)) out.push(r);
  }
}

const hashes = new Map();
async function scan(profile) {
  const root = P.instance(profile.id); const list = [];
  for (const [d, ext] of Object.entries(PACK)) {
    let l = [];
    try { l = fs.readdirSync(path.join(root, d), { withFileTypes: true }); } catch {  }
    for (const e of l) if (e.isFile() && ext.test(e.name)) list.push(`${d}/${e.name}`);
  }
  walkConfig(root, 'config', list);
  for (const f of ['options.txt', 'aurora-mods.json']) if (fs.existsSync(path.join(root, f))) list.push(f);
  const files = {};
  await U.pool(list.filter(okPath), 6, async (r) => {
    const abs = path.join(root, r);
    try {
      const st = await fs.promises.stat(abs);
      if (r.startsWith('config/') && st.size > MAX_CFG) return;
      const key = `${abs}|${st.size}|${st.mtimeMs}`;
      let h = hashes.get(key);
      if (!h) { h = await U.sha1File(abs); hashes.set(key, h); }
      files[r] = { h, s: st.size };
    } catch {  }
  });
  let items = [];
  try { items = JSON.parse(fs.readFileSync(path.join(root, 'aurora-mods.json'), 'utf8')).items || []; } catch {  }
  const names = {};
  for (const i of items) {
    if (!DIRS[i?.type] || typeof i.file !== 'string') continue;
    for (const f of [i.file, i.file + '.disabled']) { const r = `${DIRS[i.type]}/${f}`; if (files[r]) names[r] = { t: String(i.title || i.file).slice(0, 90), v: String(i.versionNumber || '').slice(0, 50), p: String(i.projectId || '') }; }
  }
  return { mc: profile.mc, loader: profile.loader, lv: profile.loaderVersion || null, boostOff: !!profile.boostOff, files, names };
}

const isPack = (r) => /^(mods|resourcepacks|shaderpacks)\//.test(r);
const packKey = (s) => JSON.stringify([s.mc, s.loader, s.lv, Object.keys(s.files).filter((r) => isPack(r) && !/\.txt$/i.test(r)).sort().map((r) => [r, s.files[r].h])]);
const fullKey = (s) => packKey(s) + JSON.stringify(Object.keys(s.files).sort().map((r) => [r, s.files[r].h]));

async function keep(profile, files) {
  const root = P.instance(profile.id);
  fs.mkdirSync(path.join(store(profile.id), 'objects'), { recursive: true });
  const lost = [];
  await U.pool(Object.entries(files), 6, async ([r, f]) => {
    const to = object(profile.id, f.h); const from = path.join(root, r);
    try { if ((await fs.promises.stat(to)).size === f.s) return; await fs.promises.unlink(to); } catch {  }
    try {
      if (isPack(r) && !/\.txt$/i.test(r)) { try { await fs.promises.link(from, to); return; } catch (e) { if (e.code === 'EEXIST') return; } }
      const tmp = `${to}.${crypto.randomBytes(4).toString('hex')}.tmp`;
      await fs.promises.copyFile(from, tmp, fs.constants.COPYFILE_FICLONE);
      if ((await U.sha1File(tmp)) !== f.h) { await fs.promises.unlink(tmp); lost.push(r); return; }
      await fs.promises.rename(tmp, to);
    } catch { lost.push(r); }
  });
  for (const r of lost) delete files[r];
  return lost;
}

function clean(id, ix) {
  const auto = ix.snaps.filter((s) => !s.keep).sort((a, b) => b.time - a.time);
  const good = auto.find((s) => s.ok);
  const drop = new Set(auto.slice(MAX_AUTO).filter((s) => s !== good).map((s) => s.id));
  ix.snaps = ix.snaps.filter((s) => !drop.has(s.id));
}
function sweep(id, ix) {
  const used = new Set(); for (const s of ix.snaps) for (const f of Object.values(s.files)) used.add(f.h);
  let l = [];
  try { l = fs.readdirSync(path.join(store(id), 'objects')); } catch { return; }
  for (const f of l) if (!used.has(f)) { try { fs.unlinkSync(path.join(store(id), 'objects', f)); } catch {  } }
}

async function take(profile, reason, { detail = '', name = '', ok = false, force = false } = {}) {
  const id = profile.id; const ix = load(id); const now = Date.now();
  const last = ix.snaps.reduce((a, s) => (!a || s.time > a.time ? s : a), null);
  if (!force && !ok && last && now - last.time < BURST) return null;
  const st = await scan(profile);
  if (!Object.keys(st.files).some(isPack) && !last && !force) return null;
  if (last && packKey(last) === packKey(st)) {
    if (fullKey(last) === fullKey(st)) {
      if (ok) last.ok = true;
      if (name) { last.name = name; last.keep = true; }
      save(id, ix); return last.id;
    }
    if (!last.keep && !name && reason !== 'restore') {
      await keep(profile, st.files);
      Object.assign(last, st, { time: now, ok: last.ok || ok });
      save(id, ix); sweep(id, ix); return last.id;
    }
  }
  await keep(profile, st.files);
  const snap = { id: now.toString(36) + crypto.randomBytes(3).toString('hex'), time: now, reason, detail: String(detail || '').slice(0, 90), name, keep: !!name, ok, ...st };
  ix.snaps.push(snap); clean(id, ix); save(id, ix); sweep(id, ix);
  return snap.id;
}

const label = (s, r) => s.names?.[r] || { t: path.posix.basename(r).replace(/\.disabled$/i, '').replace(/\.(jar|zip)$/i, ''), v: '', p: '' };
function diff(a, b) {
  const out = []; const map = (s) => {
    const m = new Map();
    for (const r of Object.keys(s.files)) {
      if (!isPack(r) || /\.txt$/i.test(r)) continue;
      const n = label(s, r); const dir = r.split('/')[0]; const base = path.posix.basename(r).replace(/\.disabled$/i, '');
      m.set(`${dir}|${n.p || base}`, { ...n, h: s.files[r].h, off: /\.disabled$/i.test(r) });
    }
    return m;
  };
  const x = map(a), y = map(b);
  for (const [k, n] of y) {
    const o = x.get(k);
    if (!o) out.push({ k: 'add', t: n.t, v: n.v });
    else if (o.h !== n.h) out.push({ k: 'update', t: n.t, from: o.v, v: n.v });
    else if (o.off !== n.off) out.push({ k: n.off ? 'off' : 'on', t: n.t });
  }
  for (const [k, o] of x) if (!y.has(k)) out.push({ k: 'remove', t: o.t, v: o.v });
  const stem = (t) => t.toLowerCase().replace(/[-_+ ]*(mc|v)?\d.*$/, '');
  for (const n of out.filter((q) => q.k === 'add')) {
    const s = stem(n.t); const o = s && out.filter((q) => q.k === 'remove' && stem(q.t) === s);
    if (o?.length === 1 && out.filter((q) => q.k === 'add' && stem(q.t) === s).length === 1) { Object.assign(n, { k: 'update', from: o[0].v }); out.splice(out.indexOf(o[0]), 1); }
  }
  const cfg = new Set([...Object.keys(a.files), ...Object.keys(b.files)].filter((r) => !isPack(r) && r !== 'aurora-mods.json' && r !== 'options.txt' && a.files[r]?.h !== b.files[r]?.h)).size;
  return { items: out, version: a.mc !== b.mc || a.loader !== b.loader || a.lv !== b.lv ? { from: [a.mc, a.loader], to: [b.mc, b.loader] } : null, config: cfg, options: a.files['options.txt']?.h !== b.files['options.txt']?.h };
}
const same = (d) => !d.items.length && !d.version;

function usage(id) {
  let n = 0;
  try { for (const f of fs.readdirSync(path.join(store(id), 'objects'))) { const st = fs.statSync(path.join(store(id), 'objects', f)); if (st.nlink < 2) n += st.size; } } catch {  }
  return n;
}
const brief = (s) => ({ id: s.id, time: s.time, reason: s.reason, detail: s.detail, name: s.name, keep: s.keep, ok: s.ok, mc: s.mc, loader: s.loader, mods: Object.keys(s.files).filter((r) => r.startsWith('mods/') && !/\.disabled$/i.test(r)).length });

async function list(profile) {
  const now = await scan(profile); const snaps = load(profile.id).snaps.sort((a, b) => b.time - a.time);
  return { size: usage(profile.id), now: brief({ ...now, id: '' }), snaps: snaps.map((s, i) => { const d = diff(s, i ? snaps[i - 1] : now); return { ...brief(s), diff: d, current: same(diff(s, now)) }; }) };
}
function get(profile, sid) {
  const s = load(profile.id).snaps.find((x) => x.id === sid);
  if (!s) throw new Error(Tx('Diesen Stand gibt es nicht mehr.'));
  return s;
}
async function preview(profile, sid) { const s = get(profile, sid); return { ...brief(s), diff: diff(await scan(profile), s) }; }
async function lastGood(profile) {
  const s = load(profile.id).snaps.filter((x) => x.ok).sort((a, b) => b.time - a.time)[0]; if (!s) return null;
  const d = diff(await scan(profile), s);
  return same(d) ? null : { ...brief(s), diff: d };
}

async function fromModrinth(h, dest) {
  const v = await U.getJson(`https://api.modrinth.com/v2/version_file/${h}?algorithm=sha1`);
  const f = (v.files || []).find((x) => x.hashes?.sha1 === h);
  if (!f || new URL(f.url).hostname !== 'cdn.modrinth.com') throw new Error('nicht gefunden');
  await U.download(f.url, dest, { sha1: h });
}

async function restore(profile, sid, { config = true, options = false, force = false } = {}) {
  const snap = get(profile, sid); const root = P.instance(profile.id);
  const want = Object.entries(snap.files).filter(([r, f]) => okPath(r) && okHash(f.h) && (isPack(r) || r === 'aurora-mods.json' || (config && r.startsWith('config/')) || (options && r === 'options.txt')));
  const now = await scan(profile);
  const need = want.filter(([r, f]) => now.files[r]?.h !== f.h);
  const missing = [];
  await U.pool(need, 4, async ([r, f]) => {
    const o = object(profile.id, f.h);
    try { if ((await U.sha1File(o)) === f.h) return; fs.unlinkSync(o); } catch {  }
    try { if (!isPack(r)) throw new Error('lokal'); await fromModrinth(f.h, o); } catch { missing.push(r); }
  });
  if (missing.length && !force) return { missing: missing.map((r) => label(snap, r).t) };
  const back = await take(profile, 'restore', { force: true });
  const saved = back && load(profile.id).snaps.find((s) => s.id === back);
  if (!saved) throw new Error(Tx('Der jetzige Stand konnte nicht gesichert werden, darum wurde nichts geändert.'));
  const stage = path.join(root, '.aurora', 'timemachine');
  fs.rmSync(stage, { recursive: true, force: true }); fs.mkdirSync(stage, { recursive: true });
  try {
    const put = [];
    for (const [r, f] of need) {
      if (missing.includes(r)) continue;
      const tmp = path.join(stage, String(put.length));
      if (isPack(r) && !/\.txt$/i.test(r)) { try { fs.linkSync(object(profile.id, f.h), tmp); } catch { fs.copyFileSync(object(profile.id, f.h), tmp); } } else fs.copyFileSync(object(profile.id, f.h), tmp);
      put.push([tmp, path.join(root, r)]);
    }
    const goal = new Set(want.map(([r]) => r));
    for (const [r, f] of Object.entries(now.files)) {
      if (!isPack(r) || /\.txt$/i.test(r) || goal.has(r)) continue;
      if (saved.files[r]?.h !== f.h) throw new Error(Tx`${path.basename(r)} wurde gerade geändert. Versuch es noch einmal.`);
      fs.unlinkSync(path.join(root, r));
    }
    for (const [tmp, to] of put) { fs.mkdirSync(path.dirname(to), { recursive: true }); fs.renameSync(tmp, to); }
  } finally { try { fs.rmSync(stage, { recursive: true, force: true }); } catch {  } }
  Object.assign(profile, { mc: snap.mc, loader: snap.loader, loaderVersion: snap.lv, boostOff: snap.boostOff });
  return { restored: need.length - missing.length, missing: [], skipped: missing.map((r) => label(snap, r).t) };
}

function change(profile, sid, patch) {
  const ix = load(profile.id); const s = ix.snaps.find((x) => x.id === sid); if (!s) return;
  if ('name' in patch) { s.name = String(patch.name || '').replace(/\s+/g, ' ').trim().slice(0, 60); s.keep = !!s.name; }
  save(profile.id, ix);
}
function remove(profile, sid) { const ix = load(profile.id); ix.snaps = ix.snaps.filter((s) => s.id !== sid); save(profile.id, ix); sweep(profile.id, ix); }
const drop = (id) => { if (/^[\w.-]+$/.test(id) && !/^\.+$/.test(id)) fs.rmSync(store(id), { recursive: true, force: true }); };

module.exports = {
  before: (p, reason, detail) => queue(p.id, () => take(p, reason, { detail })),
  played: (p) => queue(p.id, () => take(p, 'play', { ok: true })),
  manual: (p, name) => queue(p.id, () => take(p, 'manual', { name: String(name || '').replace(/\s+/g, ' ').trim().slice(0, 60), force: true })),
  list: (p) => queue(p.id, () => list(p)),
  preview: (p, s) => queue(p.id, () => preview(p, s)),
  lastGood: (p) => queue(p.id, () => lastGood(p)),
  restore: (p, s, o) => queue(p.id, () => restore(p, s, o)),
  change: (p, s, patch) => queue(p.id, () => change(p, s, patch)),
  remove: (p, s) => queue(p.id, () => remove(p, s)),
  count: (id) => load(id).snaps.length,
  drop, diff,
};
