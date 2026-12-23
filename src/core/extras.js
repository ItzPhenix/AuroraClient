const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const { pathToFileURL } = require('url');
const Zip = require('./zip');
const P = require('./paths');
const U = require('./util');

let newsCache = null;
async function news() {
  if (newsCache && Date.now() - newsCache.t < 1800000) return newsCache.v;
  const j = await U.getJson('https://launchercontent.mojang.com/v2/javaPatchNotes.json');
  const v = j.entries.slice(0, 9).map((e) => ({
    title: e.title, version: e.version, type: e.type, date: e.date, text: e.shortText,
    image: e.image ? 'https://launchercontent.mojang.com' + e.image.url : null,
  }));
  newsCache = { t: Date.now(), v };
  return v;
}

async function serverStatus(address) {
  try {
    const j = await U.getJson(`https://api.mcsrvstat.us/3/${encodeURIComponent(address)}`);
    return {
      online: !!j.online, players: j.players || null, version: j.version || '',
      motd: (j.motd?.clean || []).join(' ').trim(), icon: j.icon || null,
    };
  } catch { return { online: false }; }
}

const shotDir = (id) => path.join(P.instance(id), 'screenshots');
function screenshots(id, limit = 200) {
  const dir = shotDir(id);
  if (!fs.existsSync(dir)) return [];
  return fs.readdirSync(dir).filter((f) => /\.(png|jpe?g)$/i.test(f))
    .map((f) => { const st = fs.statSync(path.join(dir, f)); return { name: f, url: pathToFileURL(path.join(dir, f)).href, mtime: st.mtimeMs, size: st.size }; })
    .sort((a, b) => b.mtime - a.mtime).slice(0, limit);
}
function deleteScreenshot(id, name) {
  if (name !== path.basename(name)) throw new Error(Tx('Ungültiger Dateiname'));
  fs.unlinkSync(path.join(shotDir(id), name));
}

function dirSize(d) {
  let n = 0;
  let list = [];
  try { list = fs.readdirSync(d, { withFileTypes: true }); } catch { return 0; }
  for (const e of list) {
    const p = path.join(d, e.name);
    try { n += e.isDirectory() ? dirSize(p) : fs.statSync(p).size; } catch {  }
  }
  return n;
}
const savesDir = (id) => path.join(P.instance(id), 'saves');
const backupDir = (id) => path.join(P.instance(id), 'backups');

function worlds(id) {
  const dir = savesDir(id);
  if (!fs.existsSync(dir)) return [];
  return fs.readdirSync(dir, { withFileTypes: true })
    .filter((e) => e.isDirectory() && !e.name.startsWith('.') && fs.existsSync(path.join(dir, e.name, 'level.dat')))
    .map((e) => {
      const p = path.join(dir, e.name);
      let icon = null;
      try { const f = path.join(p, 'icon.png'); if (fs.statSync(f).size < 256 * 1024) icon = 'data:image/png;base64,' + fs.readFileSync(f).toString('base64'); } catch {  }
      return { name: e.name, size: dirSize(p), mtime: fs.statSync(path.join(p, 'level.dat')).mtimeMs, icon };
    }).sort((a, b) => b.mtime - a.mtime);
}

function recentWorlds(ids, n) {
  return ids.flatMap((pid) => worldNames(pid).map((w) => ({ ...w, pid }))).sort((a, b) => b.mtime - a.mtime).slice(0, n).map((w) => {
    let icon = null;
    try { const f = path.join(savesDir(w.pid), w.name, 'icon.png'); if (fs.statSync(f).size < 256 * 1024) icon = 'data:image/png;base64,' + fs.readFileSync(f).toString('base64'); } catch {  }
    return { ...w, icon };
  });
}

function worldNames(id) {
  const dir = savesDir(id); let l = [];
  try { l = fs.readdirSync(dir, { withFileTypes: true }); } catch { return []; }
  const out = [];
  for (const e of l) if (e.isDirectory() && !e.name.startsWith('.')) { try { out.push({ name: e.name, mtime: fs.statSync(path.join(dir, e.name, 'level.dat')).mtimeMs }); } catch {  } }
  return out.sort((a, b) => b.mtime - a.mtime);
}

function backups(id) {
  const dir = backupDir(id);
  if (!fs.existsSync(dir)) return [];
  return fs.readdirSync(dir).filter((f) => f.endsWith('.zip'))
    .map((f) => { const st = fs.statSync(path.join(dir, f)); return { file: f, size: st.size, mtime: st.mtimeMs }; })
    .sort((a, b) => b.mtime - a.mtime);
}

function walk(dir, rel, out) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    if (e.name === 'session.lock') continue;
    const p = path.join(dir, e.name);
    if (e.isDirectory()) walk(p, `${rel}/${e.name}`, out);
    else if (e.isFile()) out.push({ name: `${rel}/${e.name}`, file: p });
  }
  return out;
}

async function backupWorld(id, name) {
  if (name !== path.basename(name)) throw new Error(Tx('Ungültiger Weltname'));
  const src = path.join(savesDir(id), name);
  if (!fs.existsSync(src)) throw new Error(Tx('Welt nicht gefunden'));
  fs.mkdirSync(backupDir(id), { recursive: true });
  const stamp = new Date().toISOString().replace(/[:T]/g, '-').slice(0, 19);
  const target = path.join(backupDir(id), `${name}__${stamp}.zip`);
  try {
    await Zip.create(target + '.part', walk(src, name, []));
    fs.renameSync(target + '.part', target);
  } catch (e) {
    fs.rmSync(target + '.part', { force: true });
    throw e;
  }
}

async function restoreBackup(id, file) {
  if (file !== path.basename(file)) throw new Error(Tx('Ungültiger Dateiname'));
  const zip = path.join(backupDir(id), file);
  const roots = new Set((await Zip.list(zip)).map((e) => e.name.split('/')[0]));
  const name = [...roots][0];
  if (roots.size !== 1 || !name || /^\.+$/.test(name)) throw new Error(Tx('Unsicheres Backup'));
  const target = path.join(savesDir(id), name);
  const tmp = path.join(savesDir(id), `.restore-${Date.now()}`);
  try {
    await Zip.extract(zip, tmp);
    if (fs.existsSync(target)) fs.renameSync(target, `${target}_vor_wiederherstellung_${Date.now()}`);
    fs.renameSync(path.join(tmp, name), target);
  } finally {
    fs.rmSync(tmp, { recursive: true, force: true });
  }
}

function deleteBackup(id, file) {
  if (file !== path.basename(file)) throw new Error(Tx('Ungültiger Dateiname'));
  fs.unlinkSync(path.join(backupDir(id), file));
}

module.exports = { news, serverStatus, screenshots, deleteScreenshot, worlds, worldNames, recentWorlds, backups, backupWorld, restoreBackup, deleteBackup };
