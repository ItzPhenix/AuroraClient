'use strict';
const fs = require('fs');
const path = require('path');
const P = require('./paths');

const STORE = () => path.join(P.root, 'shared-settings');
const OPTION_FILES = ['options.txt', 'optionsof.txt', 'optionsshaders.txt'];
const CATS = ['minecraft', 'boost', 'shaders', 'servers', 'mods'];
const DEFAULT_CATS = ['minecraft', 'boost', 'servers'];
const SKIP_KEYS = new Set(['version']);

const cleanCats = (cats) => {
  const list = (Array.isArray(cats) ? cats : DEFAULT_CATS).filter((c) => CATS.includes(c));
  return [...new Set(list)];
};

function readLines(file) {
  try { return fs.readFileSync(file, 'utf8').split(/\r?\n/).filter((l) => l.length); } catch { return null; }
}
const keyOf = (line) => { const i = line.indexOf(':'); return i > 0 ? line.slice(0, i) : null; };
const valOf = (line) => line.slice(line.indexOf(':') + 1);

function writeAtomic(file, data) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  const tmp = file + '.aurora-tmp';
  fs.writeFileSync(tmp, data);
  fs.renameSync(tmp, file);
}

function copyFile(from, to) {
  try { fs.statSync(from); } catch { return false; }
  fs.mkdirSync(path.dirname(to), { recursive: true });
  fs.copyFileSync(from, to);
  return true;
}

function walk(root, rel = '', out = []) {
  let list;
  try { list = fs.readdirSync(path.join(root, rel), { withFileTypes: true }); } catch { return out; }
  for (const e of list) {
    const r = rel ? rel + '/' + e.name : e.name;
    if (e.isDirectory()) { if (!/^(\.cache|cache|logs|backups?)$/i.test(e.name)) walk(root, r, out); } else out.push(r);
  }
  return out;
}

const isBoost = (r) => /^aurora_boost.*\.json$/i.test(r) && !/afk_restore|\.tmp$/i.test(r);
const isShaderOpt = (r) => /\.txt$/i.test(r);

function captureOptions(dir, store) {
  let n = 0;
  for (const f of OPTION_FILES) {
    const src = readLines(path.join(dir, f));
    if (!src) continue;
    const meta = path.join(store, f + '.json');
    let shared = {};
    try { shared = JSON.parse(fs.readFileSync(meta, 'utf8')); } catch {  }
    const values = shared.values || {};
    let version = shared.version;
    for (const line of src) {
      const k = keyOf(line);
      if (!k) continue;
      if (k === 'version') { version = valOf(line); continue; }
      values[k] = valOf(line);
    }
    writeAtomic(meta, JSON.stringify({ version, values }));
    n++;
  }
  return n;
}

function applyOptions(dir, store) {
  let n = 0;
  for (const f of OPTION_FILES) {
    let shared;
    try { shared = JSON.parse(fs.readFileSync(path.join(store, f + '.json'), 'utf8')); } catch { continue; }
    const values = shared.values || {};
    const target = path.join(dir, f);
    const lines = readLines(target) || [];
    const seen = new Set();
    let ownVersion = null;
    const out = lines.map((line) => {
      const k = keyOf(line);
      if (!k) return line;
      seen.add(k);
      if (k === 'version') { ownVersion = valOf(line); return line; }
      if (SKIP_KEYS.has(k) || !(k in values)) return line;
      return `${k}:${values[k]}`;
    });
    for (const [k, v] of Object.entries(values)) if (!seen.has(k) && !SKIP_KEYS.has(k)) out.push(`${k}:${v}`);
    const sv = Number(shared.version);
    if (shared.version != null && Number.isFinite(sv)) {
      const i = out.findIndex((l) => keyOf(l) === 'version');
      if (i < 0) out.unshift(`version:${shared.version}`);
      else if (ownVersion != null && sv < Number(ownVersion)) out[i] = `version:${shared.version}`;
    }
    writeAtomic(target, out.join('\n') + '\n');
    n++;
  }
  return n;
}

function mirror(fromRoot, toRoot, sub, test) {
  let n = 0;
  for (const r of walk(path.join(fromRoot, sub))) {
    if (!test(r)) continue;
    if (copyFile(path.join(fromRoot, sub, r), path.join(toRoot, sub, r))) n++;
  }
  return n;
}

function capture(profile, cats) {
  cats = cleanCats(cats);
  const dir = P.instance(profile.id); const store = STORE();
  fs.mkdirSync(store, { recursive: true });
  let n = 0;
  if (cats.includes('minecraft')) n += captureOptions(dir, store);
  if (cats.includes('servers') && copyFile(path.join(dir, 'servers.dat'), path.join(store, 'servers.dat'))) n++;
  if (cats.includes('shaders')) n += mirror(dir, store, 'shaderpacks', (r) => !r.includes('/') && isShaderOpt(r));
  if (cats.includes('boost')) n += mirror(dir, store, 'config', (r) => !r.includes('/') && isBoost(r));
  if (cats.includes('mods')) n += mirror(dir, store, 'config', (r) => !isBoost(r));
  if (n) {
    try { fs.writeFileSync(path.join(store, 'source.json'), JSON.stringify({ profileId: profile.id, mc: profile.mc, at: Date.now() })); } catch {  }
  }
  return n;
}

function apply(profile, cats) {
  cats = cleanCats(cats);
  const dir = P.instance(profile.id); const store = STORE();
  if (!fs.existsSync(store)) return 0;
  fs.mkdirSync(dir, { recursive: true });
  let n = 0;
  if (cats.includes('minecraft')) n += applyOptions(dir, store);
  if (cats.includes('servers') && copyFile(path.join(store, 'servers.dat'), path.join(dir, 'servers.dat'))) n++;
  if (cats.includes('shaders')) n += mirror(store, dir, 'shaderpacks', (r) => !r.includes('/') && isShaderOpt(r));
  if (cats.includes('boost')) n += mirror(store, dir, 'config', (r) => !r.includes('/') && isBoost(r));
  if (cats.includes('mods')) n += mirror(store, dir, 'config', (r) => !isBoost(r));
  return n;
}

module.exports = { CATS, DEFAULT_CATS, cleanCats, capture, apply };
