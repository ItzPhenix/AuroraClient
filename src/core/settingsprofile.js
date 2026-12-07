'use strict';
const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const AdmZip = require('adm-zip');
const P = require('./paths');

const FORMAT = 1;
const MAX_FILE = 8 * 1024 * 1024;

const CATS = {
  minecraft: { label: 'Minecraft-Einstellungen (Grafik, Ton, Steuerung/Tastenbelegung, Ressourcenpakete)', test: (r) => ['options.txt', 'optionsof.txt', 'optionsshaders.txt'].includes(r) },
  mods: { label: 'Mod-Einstellungen (Ordner config)', test: (r) => r.startsWith('config/') },
  shaders: { label: 'Shader-Einstellungen (Auswahl und Optionen der Shaderpacks)', test: (r) => /^shaderpacks\/[^/]+\.txt$/.test(r) },
  servers: { label: 'Serverliste', test: (r) => r === 'servers.dat' },
  other: { label: 'Weitere Mod-Dateien im Hauptordner (z. B. Fadenkreuz, Minimap, Replay)', test: (r) => !r.includes('/') && /\.(json|json5|properties|toml|cfg|ccmcfg|conf|yaml|yml)$/i.test(r) && !/^(usercache|whitelist|banned|ops|aurora-mods|clicktest|debug-profile)/i.test(r) },
};

function walk(root, rel = '', out = []) {
  let list;
  try { list = fs.readdirSync(path.join(root, rel), { withFileTypes: true }); } catch { return out; }
  for (const e of list) {
    const r = rel ? rel + '/' + e.name : e.name;
    if (e.isDirectory()) {
      if (['mods', 'saves', 'logs', 'crash-reports', 'screenshots', 'resourcepacks', '.mixin.out', 'versions', 'libraries', 'cache', 'downloads', 'essential'].includes(e.name) && !rel) continue;
      if (rel.startsWith('config') && /^(\.cache|cache|logs)$/i.test(e.name)) continue;
      walk(root, r, out);
    } else out.push(r);
  }
  return out;
}

function scan(profile) {
  const dir = P.instance(profile.id);
  const files = walk(dir);
  const res = {};
  for (const id of Object.keys(CATS)) res[id] = [];
  for (const r of files) {
    let size = 0;
    try { size = fs.statSync(path.join(dir, r)).size; } catch { continue; }
    if (size > MAX_FILE) continue;
    for (const [id, c] of Object.entries(CATS)) { if (c.test(r)) { res[id].push(r); break; } }
  }
  return res;
}

function summary(profile) {
  const s = scan(profile);
  return Object.entries(CATS).map(([id, c]) => ({ id, label: Tx(c.label), count: s[id].length }));
}

function modList(profile) {
  try {
    const m = JSON.parse(fs.readFileSync(path.join(P.instance(profile.id), 'aurora-mods.json'), 'utf8'));
    return (m.items || []).filter((i) => i.projectId && i.type === 'mod' && !i.auto).map((i) => ({ projectId: i.projectId, versionId: i.versionId || null, versionNumber: i.versionNumber || '', title: i.title || i.file }));
  } catch { return []; }
}

function exportTo(profile, categories, file, { includeMods = true, title = '' } = {}) {
  const dir = P.instance(profile.id);
  const scanned = scan(profile);
  const zip = new AdmZip();
  let count = 0;
  const cats = categories.filter((c) => CATS[c]);
  for (const id of cats) {
    for (const r of scanned[id]) {
      const data = fs.readFileSync(path.join(dir, r));
      zip.addFile('files/' + r, data);
      count++;
    }
  }
  const manifest = {
    format: FORMAT, app: 'Aurora Client', title: title || profile.name, name: profile.name, mc: profile.mc, loader: profile.loader, loaderVersion: profile.loaderVersion || "", created: new Date().toISOString(),
    categories: cats, files: count, mods: includeMods ? modList(profile) : [],
  };
  zip.addFile('manifest.json', Buffer.from(JSON.stringify(manifest, null, 2)));
  zip.writeZip(file);
  return { file, files: count, mods: manifest.mods.length };
}

function inspect(file) {
  const zip = new AdmZip(file);
  const e = zip.getEntry('manifest.json');
  if (!e) throw new Error(Tx('Das ist keine Einstellungsdatei von Aurora Client.'));
  const m = JSON.parse(e.getData().toString('utf8'));
  if (m.format !== FORMAT) throw new Error(Tx('Diese Einstellungsdatei ist für eine andere Version des Launchers.'));
  const counts = {};
  for (const en of zip.getEntries()) {
    if (!en.entryName.startsWith('files/') || en.isDirectory) continue;
    const r = en.entryName.slice(6);
    for (const [id, c] of Object.entries(CATS)) { if (c.test(r)) { counts[id] = (counts[id] || 0) + 1; break; } }
  }
  return { ...m, cats: Object.entries(CATS).filter(([id]) => counts[id]).map(([id, c]) => ({ id, label: Tx(c.label), count: counts[id] })) };
}

function importFrom(profile, file, categories) {
  const dir = P.instance(profile.id);
  const zip = new AdmZip(file);
  let n = 0;
  for (const en of zip.getEntries()) {
    if (en.isDirectory || !en.entryName.startsWith('files/')) continue;
    const r = en.entryName.slice(6);
    const norm = path.normalize(r);
    if (path.isAbsolute(norm) || norm.startsWith('..')) continue;
    const id = Object.entries(CATS).find(([, c]) => c.test(r.split(String.fromCharCode(92)).join('/')))?.[0];
    if (!id || !categories.includes(id)) continue;
    const dest = path.join(dir, norm);
    fs.mkdirSync(path.dirname(dest), { recursive: true });
    if (fs.existsSync(dest) && !fs.existsSync(dest + '.vor-import')) { try { fs.copyFileSync(dest, dest + '.vor-import'); } catch {  } }
    fs.writeFileSync(dest, en.getData());
    n++;
  }
  return { files: n };
}

const libDir = () => path.join(P.root, 'settings-profiles');

function safeName(n) {
  return String(n || Tx('Einstellungen')).split('').map((ch) => (/[A-Za-z0-9 _-]/.test(ch) ? ch : '_')).join('').trim().slice(0, 60) || Tx('Einstellungen');
}

function library() {
  let files = [];
  try { files = fs.readdirSync(libDir()).filter((f) => f.endsWith('.aurorasettings')); } catch { return []; }
  const out = [];
  for (const f of files) {
    const file = path.join(libDir(), f);
    try {
      const m = inspect(file);
      out.push({ file, id: f, title: m.title || f.replace(/\.aurorasettings$/, ''), name: m.name, mc: m.mc, loader: m.loader, loaderVersion: m.loaderVersion || "", created: m.created, files: m.files, mods: (m.mods || []).length, cats: m.cats });
    } catch {  }
  }
  return out.sort((a, b) => String(b.created).localeCompare(String(a.created)));
}

function saveToLibrary(profile, categories, title, opts) {
  fs.mkdirSync(libDir(), { recursive: true });
  const file = path.join(libDir(), safeName(title) + '.aurorasettings');
  const r = exportTo(profile, categories, file, { ...opts, title: String(title || profile.name) });
  return r;
}

function removeFromLibrary(file) {
  const f = path.resolve(String(file));
  if (path.dirname(f) !== path.resolve(libDir()) || !f.endsWith('.aurorasettings')) throw new Error(Tx('Ungültige Datei'));
  fs.rmSync(f, { force: true });
}

module.exports = { scan, summary, exportTo, inspect, importFrom, modList, CATS, library, saveToLibrary, removeFromLibrary, libDir };
