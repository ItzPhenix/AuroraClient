const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const AdmZip = require('adm-zip');
const P = require('./paths');
const U = require('./util');
const M = require('./mojang');
const L = require('./loader');
const Mod = require('./modrinth');
const Bundled = require('./bundled');

const MANIFEST = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';

function zipOk(file) {
  try { new AdmZip(file).getEntries(); return true; } catch { return false; }
}

async function intact(file, { sha1, size } = {}) {
  let st;
  try { st = fs.statSync(file); } catch { return false; }
  if (size && st.size !== size) return false;
  if (sha1) return (await U.sha1File(file)) === sha1;
  if (/\.(jar|zip)$/i.test(file)) return zipOk(file);
  return st.size > 0;
}

async function fix(rep, url, dest, meta = {}) {
  rep.checked++;
  try {
    if (await intact(dest, meta)) return false;
    const had = fs.existsSync(dest);
    fs.rmSync(dest, { force: true });
    await U.download(url, dest, meta);
    rep[had ? 'broken' : 'missing']++;
    return true;
  } catch (e) {
    rep.failed.push(`${path.basename(dest)}: ${e.message}`);
    return false;
  }
}

async function eachFile(items, limit, stage, progress, fn) {
  let done = 0;
  await U.pool(items, limit, async (x) => {
    await fn(x);
    if (++done % 20 === 0 || done === items.length) progress(stage, done, items.length);
  });
}

async function rebuildLoader(profile, progress) {
  const current = await L.ensure(profile, progress);
  const file = P.versionJson(current);
  const bak = file + '.bak';
  fs.renameSync(file, bak);
  try {
    const id = await L.ensure(profile, progress);
    if (!fs.existsSync(P.versionJson(id))) throw new Error(Tx('Der Installer hat keine Version angelegt.'));
    fs.rmSync(bak, { force: true });
    return id;
  } catch (e) {
    fs.renameSync(bak, file);
    throw e;
  }
}

async function repairJava(rep, v, profile, progress) {
  if (profile.javaPath && fs.existsSync(profile.javaPath)) return;
  const comp = v.javaVersion?.component || 'jre-legacy';
  const dir = P.runtimeDir(comp);
  await M.ensureJava(v, profile, progress);
  if (!fs.existsSync(dir)) return;
  const markers = fs.readdirSync(dir).filter((f) => f.startsWith('.ok-'));
  if (!markers.length) {
    for (const f of fs.readdirSync(dir)) if (f.startsWith('.temurin-')) fs.rmSync(path.join(dir, f), { force: true });
    await M.ensureJava(v, profile, progress);
    return;
  }
  const all = JSON.parse(fs.readFileSync(P.runtimeIndex, 'utf8'));
  const entry = Object.values(all).map((x) => x?.[comp]?.[0]).find((e) => e && markers.includes(`.ok-${e.manifest.sha1}`));
  if (!entry) return;
  const manifest = await U.getJson(entry.manifest.url);
  const files = Object.entries(manifest.files).filter(([, f]) => f.type === 'file');
  await eachFile(files, 12, 'Java', progress, async ([p, f]) => {
    const raw = f.downloads.raw;
    const dest = path.join(dir, p);
    if (await fix(rep, raw.url, dest, { sha1: raw.sha1, size: raw.size })) {
      if (f.executable) try { fs.chmodSync(dest, 0o755); } catch {  }
    }
  });
}

async function repairAssets(rep, v, gameDir, progress) {
  const ai = v.assetIndex;
  const idxFile = path.join(P.assets, 'indexes', ai.id + '.json');
  await fix(rep, ai.url, idxFile, { sha1: ai.sha1, size: ai.size });
  const idx = JSON.parse(fs.readFileSync(idxFile, 'utf8'));
  const objs = Object.entries(idx.objects);
  const objPath = (h) => path.join(P.assets, 'objects', h.slice(0, 2), h);
  const unique = [...new Map(objs.map(([, o]) => [o.hash, o])).values()];
  await eachFile(unique, 16, 'Assets', progress, (o) => fix(rep, `https://resources.download.minecraft.net/${o.hash.slice(0, 2)}/${o.hash}`, objPath(o.hash), { sha1: o.hash, size: o.size }));
  if (!idx.virtual && !idx.map_to_resources) return;
  const target = idx.virtual ? path.join(P.assets, 'virtual', ai.id) : path.join(gameDir, 'resources');
  for (const [name, o] of objs) {
    const dest = path.join(target, name);
    if (await intact(dest, { sha1: o.hash, size: o.size })) continue;
    if (!fs.existsSync(objPath(o.hash))) continue;
    fs.mkdirSync(path.dirname(dest), { recursive: true });
    fs.copyFileSync(objPath(o.hash), dest);
  }
}

async function repairContent(rep, profile, progress) {
  let items = [];
  try { items = JSON.parse(fs.readFileSync(path.join(P.instance(profile.id), 'aurora-mods.json'), 'utf8')).items || []; } catch {  }
  const known = new Set();
  await eachFile(items.filter((i) => i.versionId && i.file), 4, Tx('Mods und Packs'), progress, async (it) => {
    const dir = Mod.dirOf(profile, it.type);
    const on = path.join(dir, path.basename(it.file));
    const dest = !fs.existsSync(on) && fs.existsSync(on + '.disabled') ? on + '.disabled' : on;
    known.add(on);
    try {
      const ver = await Mod.getVersion(it.versionId);
      const f = ver.files.find((x) => x.filename === it.file) || ver.files.find((x) => x.primary) || ver.files[0];
      await fix(rep, f.url, dest, { sha1: f.hashes?.sha1, size: f.size });
    } catch (e) { rep.failed.push(`${it.title || it.file}: ${e.message}`); }
  });
  const mods = Mod.dirOf(profile, 'mod');
  if (!fs.existsSync(mods)) return;
  for (const f of fs.readdirSync(mods)) {
    if (!/\.jar$/i.test(f) || known.has(path.join(mods, f)) || /^aurora-boost/.test(f)) continue;
    if (!zipOk(path.join(mods, f))) rep.damaged.push(f);
  }
}

async function repair(profile, progress, { bundled = true } = {}) {
  const rep = { checked: 0, missing: 0, broken: 0, failed: [], damaged: [] };
  const gameDir = P.instance(profile.id);
  fs.mkdirSync(gameDir, { recursive: true });

  progress('Version', 0, 1);
  let man;
  try { man = await U.getJson(MANIFEST); }
  catch (e) { throw new Error(Tx`Zum Reparieren brauchst du eine Internetverbindung (${e.message})`); }
  const entry = man.versions.find((x) => x.id === profile.mc);
  if (!entry) throw new Error(Tx`Minecraft-Version ${profile.mc} nicht gefunden`);
  U.writeJson(P.versionJson(profile.mc), await U.getJson(entry.url));
  const vanilla = M.readVersion(profile.mc);
  const cj = vanilla.downloads?.client;
  if (cj) await fix(rep, cj.url, P.versionJar(vanilla.jarId), { sha1: cj.sha1, size: cj.size });
  progress('Version', 1, 1);

  await repairJava(rep, vanilla, profile, progress);

  const modded = profile.loader && profile.loader !== 'vanilla';
  const id = modded ? await rebuildLoader(profile, progress) : profile.mc;
  const v = M.readVersion(id);
  if (v.javaVersion?.component !== vanilla.javaVersion?.component) await repairJava(rep, v, profile, progress);
  if (['forge', 'neoforge'].includes(profile.loader) && id !== v.jarId) fs.copyFileSync(P.versionJar(v.jarId), P.versionJar(id));

  const { libs, natives } = M.libTasks(v);
  await eachFile([...libs, ...natives], 12, Tx('Bibliotheken'), progress, async (l) => {
    if (l.url) return fix(rep, l.url, l.abs, { sha1: l.sha1, size: l.size });
    rep.checked++;
    if (!(await intact(l.abs, { sha1: l.sha1, size: l.size }))) rep.failed.push(path.basename(l.abs));
  });
  fs.rmSync(P.natives(id), { recursive: true, force: true });

  const log = v.logging?.client?.file;
  if (log) await fix(rep, log.url, path.join(P.assets, 'log_configs', log.id), { sha1: log.sha1, size: log.size });
  await repairAssets(rep, v, gameDir, progress);
  await repairContent(rep, profile, progress);
  if (bundled) {
    try { await Bundled.ensure(profile, progress); } catch (e) { rep.failed.push(`Aurora Boost: ${e.message}`); }
  }
  await M.installGame(profile, progress);
  return rep;
}

module.exports = { repair };
