const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const os = require('os');
const { spawn } = require('child_process');
const P = require('./paths');
const U = require('./util');

const BASES = {
  fabric: 'https://meta.fabricmc.net/v2',
  quilt: 'https://meta.quiltmc.org/v3',
};

async function getLoaderVersions(loader, mc) {
  const list = await U.getJson(`${BASES[loader]}/versions/loader/${mc}`);
  return list.map((x) => ({ version: x.loader.version, stable: x.loader.stable !== false }));
}

async function forgeVersion(mc, wanted) {
  if (wanted) return wanted;
  const promos = (await U.getJson('https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json')).promos || {};
  const v = promos[`${mc}-recommended`] || promos[`${mc}-latest`];
  if (!v) throw new Error(Tx`Für Minecraft ${mc} gibt es kein Forge`);
  return v;
}

async function neoforgeVersion(mc, wanted) {
  if (wanted) return wanted;
  const xml = await (await fetch('https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml', { headers: { 'User-Agent': U.UA } })).text();
  const all = [...xml.matchAll(/<version>([^<]+)<\/version>/g)].map((m) => m[1]);
  const parts = mc.split('.');
  const prefix = parts[0] === '1' ? `${parts[1]}.${parts[2] || 0}.` : `${mc}.`;
  const hits = all.filter((v) => v.startsWith(prefix));
  const stable = hits.filter((v) => !/-(beta|alpha|rc)/i.test(v));
  const v = (stable.length ? stable : hits).pop();
  if (!v) throw new Error(Tx`Für Minecraft ${mc} gibt es kein NeoForge`);
  return v;
}

function runInstaller(java, jar, args, onLine) {
  return new Promise((resolve, reject) => {
    const child = spawn(java, ['-jar', jar, ...args], { cwd: path.dirname(jar) });
    let tail = '';
    const on = (d) => {
      for (const l of d.toString().split(/\r?\n/)) {
        if (!l.trim()) continue;
        tail = (tail + '\n' + l).split('\n').slice(-12).join('\n');
        onLine?.(l);
      }
    };
    child.stdout.on('data', on); child.stderr.on('data', on);
    child.on('error', reject);
    child.on('exit', (code) => (code === 0 ? resolve() : reject(new Error(Tx`Installer fehlgeschlagen (Code ${code}):\n${tail}`))));
  });
}

async function ensureForgeLike(profile, progress = () => {}) {
  const M = require('./mojang');
  const { loader, mc } = profile;
  const ver = loader === 'forge' ? await forgeVersion(mc, profile.loaderVersion) : await neoforgeVersion(mc, profile.loaderVersion);
  const id = loader === 'forge' ? `${mc}-forge-${ver}` : `neoforge-${ver}`;
  if (fs.existsSync(P.versionJson(id))) return id;

  const vanilla = M.readVersion(mc);
  const cj = vanilla.downloads?.client;
  if (cj) await U.download(cj.url, P.versionJar(vanilla.jarId), { sha1: cj.sha1, size: cj.size });
  const java = await M.ensureJava(vanilla, profile, progress);

  const url = loader === 'forge'
    ? `https://maven.minecraftforge.net/net/minecraftforge/forge/${mc}-${ver}/forge-${mc}-${ver}-installer.jar`
    : `https://maven.neoforged.net/releases/net/neoforged/neoforge/${ver}/neoforge-${ver}-installer.jar`;
  const dir = path.join(os.tmpdir(), 'aurora-installer-' + id);
  fs.mkdirSync(dir, { recursive: true });
  const jar = path.join(dir, 'installer.jar');
  progress(Tx`${loader === 'forge' ? 'Forge' : 'NeoForge'} laden`, 0, 1);
  await U.download(url, jar, {});
  const lp = path.join(P.root, 'launcher_profiles.json');
  if (!fs.existsSync(lp)) fs.writeFileSync(lp, JSON.stringify({ profiles: {}, version: 3 }));
  const before = new Set(fs.existsSync(P.versions) ? fs.readdirSync(P.versions) : []);
  progress(Tx`${loader === 'forge' ? 'Forge' : 'NeoForge'} installieren (das dauert einige Minuten)`, 0, 1);
  let n = 0;
  const onLine = (l) => { if (/^(Downloading|Extracting|Processor|Task|Running)/i.test(l) && ++n % 4 === 0) progress(`${loader === 'forge' ? 'Forge' : 'NeoForge'}: ${l.slice(0, 60)}`, Math.min(n, 400), 400); };
  try { await runInstaller(java, jar, ['--installClient', P.root], onLine); }
  catch (e) { if (loader === 'neoforge') await runInstaller(java, jar, ['--install-client', P.root], onLine); else throw e; }
  fs.rmSync(dir, { recursive: true, force: true });
  if (fs.existsSync(P.versionJson(id))) return id;
  const fresh = fs.readdirSync(P.versions).find((d) => !before.has(d) && fs.existsSync(P.versionJson(d)));
  if (fresh) return fresh;
  throw new Error(Tx('Der Installer hat keine Version angelegt.'));
}

async function ensure(profile, progress) {
  if (profile.loader === 'forge' || profile.loader === 'neoforge') return ensureForgeLike(profile, progress);
  const { loader, mc } = profile;
  if (!BASES[loader]) throw new Error(Tx`Loader "${loader}" wird noch nicht unterstützt`);
  let lv = profile.loaderVersion;
  try {
    if (!lv) {
      const list = await getLoaderVersions(loader, mc);
      if (!list.length) throw new Error(Tx`${loader} unterstützt Minecraft ${mc} (noch) nicht`);
      lv = (list.find((x) => x.stable) || list[0]).version;
    }
    const id = `${loader}-loader-${lv}-${mc}`;
    if (!fs.existsSync(P.versionJson(id))) {
      const j = await U.getJson(`${BASES[loader]}/versions/loader/${mc}/${lv}/profile/json`);
      j.id = id;
      U.writeJson(P.versionJson(id), j);
    }
    return id;
  } catch (e) {
    if (profile.loaderVersion) throw new Error(Tx`${loader} ${profile.loaderVersion} fuer Minecraft ${mc} konnte nicht geladen werden: ${e.message}`);
    const prefix = `${loader}-loader-`;
    const hit = fs.existsSync(P.versions)
      ? fs.readdirSync(P.versions).filter((d) => d.startsWith(prefix) && d.endsWith('-' + mc)).sort().pop()
      : null;
    if (hit) return hit;
    throw e;
  }
}

async function listVersions(loader, mc) {
  if (loader === 'fabric' || loader === 'quilt') {
    const list = await getLoaderVersions(loader, mc);
    return list.map((x, i) => ({ version: x.version, stable: x.stable, recommended: i === (list.findIndex((y) => y.stable) < 0 ? 0 : list.findIndex((y) => y.stable)) }));
  }
  if (loader === 'forge') {
    const xml = await (await fetch('https://maven.minecraftforge.net/net/minecraftforge/forge/maven-metadata.xml', { headers: { 'User-Agent': U.UA } })).text();
    const prefix = `${mc}-`;
    const all = [...xml.matchAll(/<version>([^<]+)<\/version>/g)].map((m) => m[1]).filter((v) => v.startsWith(prefix));
    const vers = all.map((v) => v.slice(prefix.length).replace(new RegExp(`-${mc.replace(/\./g, '\.')}$`), ''));
    let rec = null;
    try { const promos = (await U.getJson('https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json')).promos || {}; rec = promos[`${mc}-recommended`] || promos[`${mc}-latest`] || null; } catch {  }
    return vers.reverse().map((v) => ({ version: v, stable: true, recommended: v === rec }));
  }
  if (loader === 'neoforge') {
    const xml = await (await fetch('https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml', { headers: { 'User-Agent': U.UA } })).text();
    const all = [...xml.matchAll(/<version>([^<]+)<\/version>/g)].map((m) => m[1]);
    const parts = mc.split('.');
    const prefix = parts[0] === '1' ? `${parts[1]}.${parts[2] || 0}.` : `${mc}.`;
    const hits = all.filter((v) => v.startsWith(prefix)).reverse();
    const firstStable = hits.find((v) => !/-(beta|alpha|rc)/i.test(v));
    return hits.map((v) => ({ version: v, stable: !/-(beta|alpha|rc)/i.test(v), recommended: v === firstStable }));
  }
  return [];
}

module.exports = { ensure, getLoaderVersions, listVersions };
