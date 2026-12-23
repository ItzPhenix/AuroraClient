'use strict';
const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const os = require('os');
const crypto = require('crypto');
const zlib = require('zlib');
const P = require('./paths');
const U = require('./util');

const APPDATA = process.env.AURORA_IMPORT_APPDATA || process.env.APPDATA || path.join(os.homedir(), 'AppData', 'Roaming');
const HOME = process.env.AURORA_IMPORT_HOME || os.homedir();
const SUPPORTED = new Set(['vanilla', 'fabric', 'quilt', 'forge', 'neoforge']);
const COPY_DIRS = ['mods', 'config', 'saves', 'resourcepacks', 'shaderpacks', 'datapacks', 'screenshots', 'schematics', 'defaultconfigs', 'kubejs', 'scripts', 'journeymap', 'XaeroWorldMap', 'XaeroWaypoints'];
const COPY_FILES = ['options.txt', 'optionsof.txt', 'optionsshaders.txt', 'servers.dat', 'servers.dat_old'];

const readJson = (f) => { try { return JSON.parse(fs.readFileSync(f, 'utf8')); } catch { return null; } };
const isDir = (p) => { try { return fs.statSync(p).isDirectory(); } catch { return false; } };
const subdirs = (p) => { try { return fs.readdirSync(p, { withFileTypes: true }).filter((d) => d.isDirectory()).map((d) => d.name); } catch { return []; } };

function entry(launcher, name, dir, mc, loader, loaderVersion = '') {
  loader = String(loader || 'vanilla').toLowerCase();
  const ok = SUPPORTED.has(loader);
  return { launcher, name, dir, mc: mc || '', loader, loaderVersion, supported: ok, note: !ok ? Tx`${loader[0].toUpperCase()}${loader.slice(1)} wird von Aurora nicht unterstützt` : !mc ? Tx('Version unbekannt, es wird die neueste verwendet') : '' };
}

function modrinthApp() {
  const out = [];
  for (const root of [path.join(APPDATA, 'ModrinthApp'), path.join(APPDATA, 'com.modrinth.theseus')]) {
    const db = path.join(root, 'app.db');
    if (!fs.existsSync(db)) continue;
    let rows = [];
    try {
      const { DatabaseSync } = require('node:sqlite');
      const tmp = path.join(os.tmpdir(), 'aurora-import-modrinth-' + Date.now());
      fs.mkdirSync(tmp, { recursive: true });
      for (const f of ['app.db', 'app.db-wal', 'app.db-shm']) if (fs.existsSync(path.join(root, f))) fs.copyFileSync(path.join(root, f), path.join(tmp, f));
      const d = new DatabaseSync(path.join(tmp, 'app.db'), { readOnly: true });
      const tables = d.prepare("select name from sqlite_master where type='table'").all().map((r) => r.name);
      if (tables.includes('instance_content_sets')) {
        rows = d.prepare('select i.path as path, i.name as name, s.game_version as mc, s.loader as loader, s.loader_version as lv from instances i left join instance_content_sets s on s.id = i.applied_content_set_id').all();
      } else if (tables.includes('profiles')) {
        rows = d.prepare('select path, name, game_version as mc, mod_loader as loader, mod_loader_version as lv from profiles').all();
      }
      d.close();
      fs.rmSync(tmp, { recursive: true, force: true });
    } catch {  }
    const profiles = path.join(root, 'profiles');
    const known = new Set();
    for (const r of rows) {
      const dir = path.join(profiles, r.path);
      if (!isDir(dir)) continue;
      known.add(r.path);
      out.push(entry('Modrinth App', r.name || r.path, dir, r.mc, r.loader || 'vanilla', r.lv || ''));
    }
    for (const n of subdirs(profiles)) if (!known.has(n)) out.push(entry('Modrinth App', n, path.join(profiles, n), '', 'vanilla'));
  }
  return out;
}

function prismLike() {
  const out = [];
  const roots = [['Prism Launcher', path.join(APPDATA, 'PrismLauncher', 'instances')], ['MultiMC', path.join(APPDATA, 'MultiMC', 'instances')], ['PolyMC', path.join(APPDATA, 'PolyMC', 'instances')], ['Prism Launcher', path.join(HOME, 'AppData', 'Local', 'Programs', 'PrismLauncher', 'instances')]];
  for (const [label, root] of roots) {
    for (const n of subdirs(root)) {
      const base = path.join(root, n);
      const pack = readJson(path.join(base, 'mmc-pack.json'));
      if (!pack) continue;
      let name = n;
      try { const m = /^name=(.*)$/m.exec(fs.readFileSync(path.join(base, 'instance.cfg'), 'utf8')); if (m) name = m[1].trim(); } catch {  }
      const comp = (uid) => (pack.components || []).find((c) => c.uid === uid);
      const mc = comp('net.minecraft')?.version || '';
      let loader = 'vanilla'; let lv = '';
      for (const [uid, l] of [['net.fabricmc.fabric-loader', 'fabric'], ['org.quiltmc.quilt-loader', 'quilt'], ['net.neoforged', 'neoforge'], ['net.minecraftforge', 'forge'], ['com.mumfrey.liteloader', 'liteloader']]) {
        const c = comp(uid); if (c) { loader = l; lv = c.version || ''; break; }
      }
      const game = ['.minecraft', 'minecraft'].map((d) => path.join(base, d)).find(isDir) || base;
      out.push(entry(label, name, game, mc, loader, lv));
    }
  }
  return out;
}

function curseForge() {
  const out = [];
  const roots = [path.join(HOME, 'curseforge', 'minecraft', 'Instances'), path.join(HOME, 'Documents', 'curseforge', 'minecraft', 'Instances')];
  for (const root of roots) {
    for (const n of subdirs(root)) {
      const dir = path.join(root, n);
      const j = readJson(path.join(dir, 'minecraftinstance.json'));
      if (!j) continue;
      const bl = String(j.baseModLoader?.name || '').toLowerCase();
      const loader = bl.split('-')[0] || 'vanilla';
      out.push(entry('CurseForge', j.name || n, dir, j.gameVersion || j.baseModLoader?.minecraftVersion || '', loader, bl.split('-')[1] || ''));
    }
  }
  return out;
}

function vanilla() {
  const dir = path.join(APPDATA, '.minecraft');
  if (!isDir(dir)) return [];
  const lp = readJson(path.join(dir, 'launcher_profiles.json'));
  let last = null;
  for (const p of Object.values(lp?.profiles || {})) if (p.lastVersionId && (!last || String(p.lastUsed || '') > String(last.lastUsed || ''))) last = p;
  const id = last?.lastVersionId || '';
  let mc = ''; let loader = 'vanilla'; let lv = '';
  let m;
  if ((m = /^fabric-loader-([\d.]+)-(.+)$/.exec(id))) { loader = 'fabric'; lv = m[1]; mc = m[2]; }
  else if ((m = /^quilt-loader-([\d.]+)-(.+)$/.exec(id))) { loader = 'quilt'; lv = m[1]; mc = m[2]; }
  else if ((m = /^neoforge-((\d+)\.(\d+)(?:\.(\d+))?.*)$/i.exec(id))) {
    loader = 'neoforge'; lv = m[1];
    mc = +m[2] >= 26 ? `${m[2]}.${m[3]}${+m[4] ? '.' + m[4] : ''}` : `1.${m[2]}${+m[3] ? '.' + m[3] : ''}`;
  }
  else if (/forge/i.test(id)) { loader = 'forge'; mc = (/(\d+\.\d+(?:\.\d+)?)/.exec(id) || [])[1] || ''; }
  else if (/^\d/.test(id)) mc = id;
  else if (id === 'latest-release') mc = '';
  return [entry('Minecraft Launcher', 'Minecraft (.minecraft)', dir, mc, loader, lv)];
}

function atLauncher() {
  const out = [];
  const root = path.join(APPDATA, 'ATLauncher', 'instances');
  for (const n of subdirs(root)) {
    const dir = path.join(root, n);
    const j = readJson(path.join(dir, 'instance.json'));
    if (!j) continue;
    const lt = String(j.launcher?.loaderVersion?.type || '').toLowerCase();
    out.push(entry('ATLauncher', j.launcher?.name || n, dir, j.id || '', lt || 'vanilla', j.launcher?.loaderVersion?.version || ''));
  }
  return out;
}

function detect() {
  const all = [];
  for (const f of [modrinthApp, prismLike, curseForge, atLauncher, vanilla]) { try { all.push(...f()); } catch {  } }
  return all.map((e, i) => ({ ...e, id: i }));
}

function inspectFolder(dir) {
  const base = path.resolve(dir);
  if (!isDir(base)) throw new Error(Tx('Das ist kein Ordner.'));
  const game = ['.minecraft', 'minecraft'].map((d) => path.join(base, d)).find(isDir) || base;
  const pack = readJson(path.join(base, 'mmc-pack.json'));
  const cf = readJson(path.join(base, 'minecraftinstance.json'));
  if (pack || cf) {
    const hit = [...prismLike(), ...curseForge()].find((e) => path.resolve(e.dir) === game || path.resolve(e.dir) === base);
    if (hit) return hit;
  }
  if (!fs.existsSync(path.join(game, 'mods')) && !fs.existsSync(path.join(game, 'saves')) && !fs.existsSync(path.join(game, 'options.txt'))) throw new Error(Tx('Dort wurde keine Minecraft-Instanz gefunden (mods, saves oder options.txt fehlen).'));
  return entry(Tx('Ordner'), path.basename(base), game, '', 'vanilla');
}

function dirSize(p, limit = 8 * 2 ** 30) {
  let n = 0;
  const walk = (d) => {
    for (const e of fs.readdirSync(d, { withFileTypes: true })) {
      if (n > limit) return;
      const f = path.join(d, e.name);
      if (e.isDirectory()) walk(f); else { try { n += fs.statSync(f).size; } catch {  } }
    }
  };
  try { walk(p); } catch {  }
  return n;
}

async function copyDir(src, dest, onFile) {
  await fs.promises.mkdir(dest, { recursive: true });
  for (const e of await fs.promises.readdir(src, { withFileTypes: true })) {
    const s = path.join(src, e.name); const d = path.join(dest, e.name);
    if (e.isDirectory()) await copyDir(s, d, onFile);
    else if (e.isFile()) { await fs.promises.copyFile(s, d); onFile?.(); }
  }
}

const sha1 = (f) => crypto.createHash('sha1').update(fs.readFileSync(f)).digest('hex');

async function identifyContent(instDir) {
  const meta = { items: [] };
  const files = [];
  for (const [sub, type] of [['mods', 'mod'], ['resourcepacks', 'resourcepack'], ['shaderpacks', 'shader']]) {
    const d = path.join(instDir, sub);
    if (!isDir(d)) continue;
    for (const f of fs.readdirSync(d)) {
      if (type === 'mod' ? !/\.jar$/i.test(f) : !/\.zip$/i.test(f)) continue;
      try { files.push({ type, file: f, hash: sha1(path.join(d, f)) }); } catch {  }
    }
  }
  if (!files.length) return 0;
  let versions = {};
  try {
    const r = await fetch('https://api.modrinth.com/v2/version_files', { method: 'POST', headers: { 'Content-Type': 'application/json', 'User-Agent': U.UA }, body: JSON.stringify({ hashes: files.map((f) => f.hash), algorithm: 'sha1' }) });
    if (r.ok) versions = await r.json();
  } catch {  }
  const pids = [...new Set(Object.values(versions).map((v) => v.project_id))];
  const projects = {};
  for (let i = 0; i < pids.length; i += 80) {
    try {
      const list = await U.getJson('https://api.modrinth.com/v2/projects?ids=' + encodeURIComponent(JSON.stringify(pids.slice(i, i + 80))));
      for (const p of list) projects[p.id] = p;
    } catch {  }
  }
  for (const f of files) {
    const v = versions[f.hash];
    if (!v) continue;
    const p = projects[v.project_id] || {};
    meta.items.push({ projectId: v.project_id, versionId: v.id, versionNumber: v.version_number, type: f.type, file: f.file, title: p.title || v.name, icon: p.icon_url || null, slug: p.slug || v.project_id, auto: false, installedAt: Date.now() });
  }
  if (meta.items.length) U.writeJson(path.join(instDir, 'aurora-mods.json'), meta);
  return meta.items.length;
}

async function importInstance(e, createProfile, progress = () => {}, fallbackMc = '') {
  if (!e.supported) throw new Error(e.note || Tx('Nicht unterstützt'));
  if (!isDir(e.dir)) throw new Error(Tx('Der Instanz-Ordner existiert nicht mehr.'));
  const profile = createProfile({ name: e.name, mc: e.mc || fallbackMc, loader: e.loader, loaderVersion: e.loaderVersion || null });
  const dest = P.instance(profile.id);
  const items = [...COPY_DIRS.filter((d) => isDir(path.join(e.dir, d))), ...COPY_FILES.filter((f) => fs.existsSync(path.join(e.dir, f)))];
  let n = 0;
  for (const it of items) {
    progress(Tx`Kopiere ${it}`, n++, items.length);
    const src = path.join(e.dir, it);
    if (isDir(src)) await copyDir(src, path.join(dest, it)); else await fs.promises.copyFile(src, path.join(dest, it));
  }
  progress(Tx('Mods erkennen'), items.length, items.length + 1);
  const known = await identifyContent(dest);
  return { profile, copied: items.length, identified: known };
}

function unzipAll(zipFile, outDir, filter) {
  const buf = fs.readFileSync(zipFile);
  let eocd = -1;
  for (let i = buf.length - 22; i >= Math.max(0, buf.length - 65557); i--) if (buf.readUInt32LE(i) === 0x06054b50) { eocd = i; break; }
  if (eocd < 0) throw new Error(Tx('Keine gültige ZIP-Datei'));
  const count = buf.readUInt16LE(eocd + 10);
  let p = buf.readUInt32LE(eocd + 16);
  const prev = process.noAsar; process.noAsar = true;
  const out = {};
  try {
    for (let k = 0; k < count; k++) {
      if (buf.readUInt32LE(p) !== 0x02014b50) break;
      const method = buf.readUInt16LE(p + 10); const csize = buf.readUInt32LE(p + 20);
      const nlen = buf.readUInt16LE(p + 28); const elen = buf.readUInt16LE(p + 30); const clen = buf.readUInt16LE(p + 32);
      const lho = buf.readUInt32LE(p + 42);
      const name = buf.toString('utf8', p + 46, p + 46 + nlen);
      p += 46 + nlen + elen + clen;
      if (name.endsWith('/')) continue;
      const rel = filter(name);
      if (rel === null) continue;
      const norm = path.normalize(rel);
      if (path.isAbsolute(norm) || norm.startsWith('..')) continue;
      const lnl = buf.readUInt16LE(lho + 26); const lel = buf.readUInt16LE(lho + 28);
      const data = buf.subarray(lho + 30 + lnl + lel, lho + 30 + lnl + lel + csize);
      const raw = method === 0 ? data : zlib.inflateRawSync(data);
      if (outDir) { const dest = path.join(outDir, norm); fs.mkdirSync(path.dirname(dest), { recursive: true }); fs.writeFileSync(dest, raw); }
      out[name] = raw;
    }
  } finally { process.noAsar = prev; }
  return out;
}

async function importMrpack(file, createProfile, progress = () => {}) {
  const idx = unzipAll(file, null, (n) => (n === 'modrinth.index.json' ? n : null))['modrinth.index.json'];
  if (!idx) throw new Error(Tx('Das ist keine .mrpack-Datei (modrinth.index.json fehlt).'));
  const j = JSON.parse(idx.toString('utf8'));
  const dep = j.dependencies || {};
  const loader = dep['fabric-loader'] ? 'fabric' : dep['quilt-loader'] ? 'quilt' : dep.forge ? 'forge' : dep.neoforge ? 'neoforge' : 'vanilla';
  if (!SUPPORTED.has(loader)) throw new Error(Tx`${loader} wird von Aurora nicht unterstützt.`);
  const profile = createProfile({ name: j.name || path.basename(file, '.mrpack'), mc: dep.minecraft, loader, loaderVersion: dep['fabric-loader'] || dep['quilt-loader'] || dep.forge || dep.neoforge || null });
  const dest = P.instance(profile.id);
  const files = (j.files || []).filter((f) => !(f.env && f.env.client === 'unsupported'));
  let n = 0;
  for (const f of files) {
    const rel = path.normalize(f.path);
    if (path.isAbsolute(rel) || rel.startsWith('..')) continue;
    progress(Tx`Lade ${path.basename(f.path)}`, n++, files.length);
    await U.download(f.downloads[0], path.join(dest, rel), { sha1: f.hashes?.sha1, size: f.fileSize });
  }
  unzipAll(file, dest, (name) => (name.startsWith('overrides/') ? name.slice(10) : name.startsWith('client-overrides/') ? name.slice(17) : null));
  progress(Tx('Mods erkennen'), files.length, files.length + 1);
  const known = await identifyContent(dest);
  return { profile, copied: files.length, identified: known };
}

module.exports = { detect, inspectFolder, importInstance, importMrpack, dirSize, SUPPORTED };
