const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const os = require('os');
const AdmZip = require('adm-zip');
const P = require('./paths');
const U = require('./util');

const [PLATFORM, PARCH] = (process.env.AURORA_FAKE_PLATFORM || `${process.platform}/${process.arch}`).split('/');
const OS_NAME = { win32: 'windows', darwin: 'osx', linux: 'linux' }[PLATFORM];
const ARCH = { x64: 'x86_64', ia32: 'x86', arm64: 'arm64' }[PARCH];

let manifestCache = null;
async function getManifest() {
  if (manifestCache && Date.now() - manifestCache.t < 600000) return manifestCache.v;
  try {
    const v = await U.getJson('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json');
    manifestCache = { t: Date.now(), v };
    U.writeJson(P.manifestFile, v);
    return v;
  } catch (e) {
    if (fs.existsSync(P.manifestFile)) return JSON.parse(fs.readFileSync(P.manifestFile, 'utf8'));
    throw e;
  }
}

function ruleOk(rules, features = {}) {
  if (!rules || !rules.length) return true;
  let allowed = false;
  for (const r of rules) {
    let m = true;
    if (r.os) {
      if (r.os.name && r.os.name !== OS_NAME) m = false;
      if (r.os.arch && r.os.arch !== ARCH) m = false;
      if (r.os.version && !new RegExp(r.os.version).test(os.release())) m = false;
    }
    if (r.features) {
      for (const [k, v] of Object.entries(r.features)) if (!!features[k] !== v) m = false;
    }
    if (m) allowed = r.action === 'allow';
  }
  return allowed;
}

async function ensureVanillaJson(id) {
  const f = P.versionJson(id);
  if (fs.existsSync(f)) return;
  const man = await getManifest();
  const entry = man.versions.find((v) => v.id === id);
  if (!entry) throw new Error(Tx`Minecraft-Version ${id} nicht gefunden`);
  U.writeJson(f, await U.getJson(entry.url));
}

function readVersion(id) {
  const j = JSON.parse(fs.readFileSync(P.versionJson(id), 'utf8'));
  if (!j.inheritsFrom) return { ...j, jarId: j.jar || j.id };
  const p = readVersion(j.inheritsFrom);
  const m = { ...p, ...j };
  m.libraries = [...(j.libraries || []), ...(p.libraries || [])];
  if (p.arguments || j.arguments) {
    m.arguments = {
      game: [...(p.arguments?.game || []), ...(j.arguments?.game || [])],
      jvm: [...(p.arguments?.jvm || []), ...(j.arguments?.jvm || [])],
    };
  }
  m.jarId = p.jarId;
  m.id = j.id;
  return m;
}

function mavenPath(name) {
  let ext = 'jar';
  if (name.includes('@')) [name, ext] = name.split('@');
  const [g, a, v, c] = name.split(':');
  return `${g.replace(/\./g, '/')}/${a}/${v}/${a}-${v}${c ? '-' + c : ''}.${ext}`;
}

function libTasks(v) {
  const libs = [];
  const natives = [];
  const seen = new Set();
  const seenNatives = new Set();
  for (const lib of v.libraries) {
    if (!ruleOk(lib.rules)) continue;
    const [g, a, , cls] = lib.name.split(':');
    const key = `${g}:${a}:${cls || ''}`;
    const dup = seen.has(key);
    if (dup && !lib.natives) continue;
    seen.add(key);
    let art = lib.downloads?.artifact;
    if (!lib.downloads) {
      const rel = mavenPath(lib.name);
      art = { path: rel, url: (lib.url || 'https://libraries.minecraft.net/') + rel, sha1: lib.sha1, size: lib.size };
    }
    if (PLATFORM === 'linux' && PARCH === 'arm64' && cls === 'natives-linux') {
      if (g !== 'org.lwjgl') continue;
      const rel = mavenPath(lib.name.replace(/:natives-linux$/, ':natives-linux-arm64'));
      art = { path: rel, url: 'https://repo1.maven.org/maven2/' + rel };
    }
    if (!dup && art && art.path) libs.push({ ...art, abs: path.join(P.libraries, art.path) });
    const nk = lib.natives && lib.natives[OS_NAME];
    if (nk && !seenNatives.has(key)) {
      const cl = nk.replace('${arch}', PARCH === 'ia32' ? '32' : '64');
      const na = lib.downloads?.classifiers?.[cl];
      if (na) { seenNatives.add(key); natives.push({ ...na, abs: path.join(P.libraries, na.path), exclude: lib.extract?.exclude || [] }); }
    }
  }
  return { libs, natives };
}

function extractNatives(id, natives) {
  const dir = P.natives(id);
  const marker = path.join(dir, '.ok');
  const stamp = natives.map((n) => n.path).sort().join('\n') || '1';
  try { if (fs.readFileSync(marker, 'utf8') === stamp) return dir; } catch {  }
  fs.mkdirSync(dir, { recursive: true });
  for (const n of natives) {
    const zip = new AdmZip(n.abs);
    for (const e of zip.getEntries()) {
      if (e.isDirectory) continue;
      if (n.exclude.some((x) => e.entryName.startsWith(x))) continue;
      fs.writeFileSync(path.join(dir, path.basename(e.entryName)), e.getData());
    }
  }
  fs.writeFileSync(marker, stamp);
  return dir;
}

async function ensureAssets(v, gameDir, progress) {
  const ai = v.assetIndex;
  const idxFile = path.join(P.assets, 'indexes', ai.id + '.json');
  await U.download(ai.url, idxFile, { sha1: ai.sha1, size: ai.size });
  const idx = JSON.parse(fs.readFileSync(idxFile, 'utf8'));
  const objs = Object.entries(idx.objects);
  let done = 0;
  await U.pool(objs, 16, async ([, o]) => {
    const h = o.hash;
    await U.download(`https://resources.download.minecraft.net/${h.slice(0, 2)}/${h}`,
      path.join(P.assets, 'objects', h.slice(0, 2), h), { sha1: h, size: o.size });
    if (++done % 25 === 0 || done === objs.length) progress('Assets', done, objs.length);
  });
  let gameAssets = P.assets;
  if (idx.virtual || idx.map_to_resources) {
    const target = idx.virtual ? path.join(P.assets, 'virtual', ai.id) : path.join(gameDir, 'resources');
    for (const [name, o] of objs) {
      const dest = path.join(target, name);
      if (fs.existsSync(dest)) continue;
      fs.mkdirSync(path.dirname(dest), { recursive: true });
      fs.copyFileSync(path.join(P.assets, 'objects', o.hash.slice(0, 2), o.hash), dest);
    }
    if (idx.virtual) gameAssets = target;
  }
  return gameAssets;
}

async function ensureLogging(v) {
  const c = v.logging?.client;
  if (!c || !c.file) return null;
  const f = path.join(P.assets, 'log_configs', c.file.id);
  await U.download(c.file.url, f, { sha1: c.file.sha1, size: c.file.size });
  return c.argument.replace('${path}', f);
}

function runtimeKey() {
  if (PLATFORM === 'win32') return { x64: 'windows-x64', arm64: 'windows-arm64', ia32: 'windows-x86' }[PARCH];
  if (PLATFORM === 'darwin') return PARCH === 'arm64' ? 'mac-os-arm64' : 'mac-os';
  return PARCH === 'ia32' ? 'linux-i386' : 'linux';
}

function javaExe(dir) {
  const cands = PLATFORM === 'win32'
    ? ['bin/javaw.exe', 'bin/java.exe']
    : ['bin/java', 'jre.bundle/Contents/Home/bin/java', 'Contents/Home/bin/java'];
  for (const c of cands) {
    const p = path.join(dir, c);
    if (fs.existsSync(p)) return p;
  }
  return null;
}

function temurinTarget() {
  const os = PLATFORM === 'win32' ? 'windows' : PLATFORM === 'darwin' ? 'mac' : 'linux';
  const arch = { x64: 'x64', arm64: 'aarch64', ia32: 'x32' }[PARCH] || 'x64';
  return { os, arch, zip: PLATFORM === 'win32' };
}

async function ensureTemurin(major, dir, progress) {
  const marker = path.join(dir, `.temurin-${major}`);
  if (fs.existsSync(marker) && javaExe(dir)) return javaExe(dir);
  const t = temurinTarget();
  const url = `https://api.adoptium.net/v3/binary/latest/${major}/ga/${t.os}/${t.arch}/jre/hotspot/normal/eclipse`;
  const tmp = path.join(P.root, 'cache', `temurin-${major}.${t.zip ? 'zip' : 'tar.gz'}`);
  progress(`Java ${major}`, 0, 1);
  fs.rmSync(tmp, { force: true });
  await U.download(url, tmp, {});
  fs.rmSync(dir, { recursive: true, force: true });
  fs.mkdirSync(dir, { recursive: true });
  if (t.zip) {
    const zip = new AdmZip(tmp);
    for (const e of zip.getEntries()) {
      if (e.isDirectory) continue;
      const rel = e.entryName.split('/').slice(1).join('/');
      if (!rel) continue;
      const dest = path.join(dir, rel);
      if (!dest.startsWith(dir)) continue;
      fs.mkdirSync(path.dirname(dest), { recursive: true });
      fs.writeFileSync(dest, e.getData());
    }
  } else {
    require('child_process').execFileSync('tar', ['-xzf', tmp, '-C', dir, '--strip-components=1']);
  }
  fs.rmSync(tmp, { force: true });
  progress(`Java ${major}`, 1, 1);
  fs.writeFileSync(marker, '1');
  const exe = javaExe(dir);
  if (!exe) throw new Error(Tx('Java-Installation (Temurin) unvollständig'));
  return exe;
}

const COMP_MAJOR = { 'jre-legacy': 8, 'java-runtime-alpha': 16, 'java-runtime-beta': 17, 'java-runtime-gamma': 17, 'java-runtime-delta': 21, 'java-runtime-epsilon': 25 };

function bestJava(v, profile) {
  const comp = v.javaVersion?.component || 'jre-legacy';
  const need = v.javaVersion?.majorVersion || COMP_MAJOR[comp] || 8;
  const plain = { comp, major: need, why: 'mojang' };
  if (profile.javaMode === 'mojang') return plain;
  const forgeLike = ['forge', 'neoforge'].includes(profile.loader);
  if (need <= 8) return { temurin: 8, major: 8, why: 'auto' };
  if (need === 16) return { comp: 'java-runtime-gamma', major: 17, why: 'auto' };
  if (need === 17 && !forgeLike) return { comp: 'java-runtime-delta', major: 21, why: 'auto' };
  return plain;
}

async function ensureJava(v, profile, progress) {
  if (profile.javaPath && fs.existsSync(profile.javaPath)) return profile.javaPath;
  const best = bestJava(v, profile);
  if (best.temurin) {
    try { return await ensureTemurin(best.temurin, P.runtimeDir(`temurin-${best.temurin}`), progress); } catch {  }
    return ensureMojangJava(v, v.javaVersion?.component || 'jre-legacy', progress);
  }
  return ensureMojangJava(v, best.comp, progress);
}

async function ensureMojangJava(v, comp, progress) {
  const dir = P.runtimeDir(comp);
  let all;
  try {
    all = await U.getJson('https://launchermeta.mojang.com/v1/products/java-runtime/2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json');
    U.writeJson(P.runtimeIndex, all);
  } catch (e) {
    const existing = javaExe(dir);
    if (existing) return existing;
    if (fs.existsSync(P.runtimeIndex)) all = JSON.parse(fs.readFileSync(P.runtimeIndex, 'utf8'));
    else throw e;
  }
  const entry = all[runtimeKey()]?.[comp]?.[0];
  if (!entry && PLATFORM === 'linux' && PARCH === 'arm64') return ensureTemurin(COMP_MAJOR[comp] || v.javaVersion?.majorVersion || 21, dir, progress);
  if (!entry) throw new Error(Tx`Keine Java-Runtime "${comp}" für diese Plattform. Gib bitte in den Profil-Einstellungen einen Java-Pfad an.`);
  const marker = path.join(dir, `.ok-${entry.manifest.sha1}`);
  if (fs.existsSync(marker) && javaExe(dir)) return javaExe(dir);
  const manifest = await U.getJson(entry.manifest.url);
  const files = Object.entries(manifest.files).filter(([, f]) => f.type === 'file');
  for (const [p, f] of Object.entries(manifest.files)) if (f.type === 'directory') fs.mkdirSync(path.join(dir, p), { recursive: true });
  let done = 0;
  await U.pool(files, 12, async ([p, f]) => {
    const raw = f.downloads.raw;
    const dest = path.join(dir, p);
    await U.download(raw.url, dest, { sha1: raw.sha1, size: raw.size });
    if (f.executable) try { fs.chmodSync(dest, 0o755); } catch {  }
    if (++done % 10 === 0 || done === files.length) progress(`Java ${COMP_MAJOR[comp] || v.javaVersion?.majorVersion || ''}`.trim(), done, files.length);
  });
  fs.writeFileSync(marker, '1');
  const exe = javaExe(dir);
  if (!exe) throw new Error(Tx('Java-Installation unvollständig'));
  return exe;
}

async function installGame(profile, progress) {
  const loader = require('./loader');
  const gameDir = P.instance(profile.id);
  fs.mkdirSync(gameDir, { recursive: true });
  progress('Version', 0, 1);
  await ensureVanillaJson(profile.mc);
  const id = profile.loader && profile.loader !== 'vanilla' ? await loader.ensure(profile, progress) : profile.mc;
  const v = readVersion(id);

  const cj = v.downloads?.client;
  if (cj) await U.download(cj.url, P.versionJar(v.jarId), { sha1: cj.sha1, size: cj.size });
  if (['forge', 'neoforge'].includes(profile.loader) && id !== v.jarId && !fs.existsSync(P.versionJar(id))) fs.copyFileSync(P.versionJar(v.jarId), P.versionJar(id));

  const { libs, natives } = libTasks(v);
  const all = [...libs, ...natives];
  let done = 0;
  await U.pool(all, 12, async (l) => {
    if (l.url) await U.download(l.url, l.abs, { sha1: l.sha1, size: l.size });
    if (++done % 5 === 0 || done === all.length) progress(Tx('Bibliotheken'), done, all.length);
  });
  const nativesDir = extractNatives(id, natives);
  const logArg = await ensureLogging(v);
  const gameAssets = await ensureAssets(v, gameDir, progress);
  const java = await ensureJava(v, profile, progress);
  const javaMajor = profile.javaPath ? 0 : bestJava(v, profile).major;
  return { v, id, java, javaMajor, libs, nativesDir, logArg, gameAssets, gameDir };
}

const JVM_PRESETS = {
  default: ['-XX:+UseG1GC', '-XX:MaxGCPauseMillis=100'],
  performance: [
    '-XX:+UseG1GC', '-XX:+ParallelRefProcEnabled', '-XX:MaxGCPauseMillis=200', '-XX:+UnlockExperimentalVMOptions',
    '-XX:+DisableExplicitGC', '-XX:G1NewSizePercent=30', '-XX:G1MaxNewSizePercent=40', '-XX:G1HeapRegionSize=8M',
    '-XX:G1ReservePercent=20', '-XX:G1HeapWastePercent=5', '-XX:G1MixedGCCountTarget=4',
    '-XX:InitiatingHeapOccupancyPercent=15', '-XX:G1MixedGCLiveThresholdPercent=90',
    '-XX:G1RSetUpdatingPauseTimePercent=5', '-XX:SurvivorRatio=32', '-XX:+PerfDisableSharedMem',
    '-XX:MaxTenuringThreshold=1',
  ],
  lowmem: ['-XX:+UseSerialGC', '-Xss1M'],
};

function buildCommand(profile, account, inst, server = '', world = '') {
  const { v, java, libs, nativesDir, logArg, gameAssets, gameDir, javaMajor } = inst;
  const sep = PLATFORM === 'win32' ? ';' : ':';
  const gameJar = ['forge', 'neoforge'].includes(profile.loader) ? P.versionJar(v.id) : P.versionJar(v.jarId);
  const cp = [...new Set([...libs.map((l) => l.abs), gameJar])].join(sep);
  const vars = {
    auth_player_name: account.name,
    version_name: v.id,
    game_directory: gameDir,
    assets_root: P.assets,
    game_assets: gameAssets,
    assets_index_name: v.assetIndex.id,
    auth_uuid: account.uuid,
    auth_access_token: account.token,
    auth_session: account.token,
    clientid: 'aurora',
    auth_xuid: '0',
    user_type: account.type,
    user_properties: '{}',
    version_type: 'AuroraClient',
    resolution_width: String(profile.width || 854),
    resolution_height: String(profile.height || 480),
    natives_directory: nativesDir,
    launcher_name: 'AuroraClient',
    launcher_version: '0.1.0',
    classpath: cp,
    classpath_separator: sep,
    library_directory: P.libraries,
    quickPlayMultiplayer: server,
    quickPlaySingleplayer: world,
    quickPlayPath: 'quickPlay/log.json',
  };
  const features = { has_custom_resolution: !!(profile.width && profile.height), is_quick_play_multiplayer: !!server, is_quick_play_singleplayer: !!world && !server };
  const sub = (s) => s.replace(/\$\{(\w+)\}/g, (m, k) => (k in vars ? vars[k] : m));
  const expand = (list) => {
    const out = [];
    for (const a of list) {
      if (typeof a === 'string') out.push(sub(a));
      else if (ruleOk(a.rules, features)) out.push(...[].concat(a.value).map(sub));
    }
    return out;
  };
  let jvm; let game;
  if (v.arguments) {
    jvm = expand(v.arguments.jvm || []);
    game = expand(v.arguments.game || []);
  } else {
    jvm = [`-Djava.library.path=${nativesDir}`, '-cp', cp];
    game = v.minecraftArguments.split(' ').map(sub);
  }
  const ownGc = /-XX:\+Use\w*GC\b/.test(profile.jvmArgs || '');
  const preset = (JVM_PRESETS[profile.jvmPreset] || JVM_PRESETS.default).filter((a) => !ownGc || !/^-XX:\+Use\w*GC$/.test(a));
  const ram = Math.max(512, Number(profile.ram) || 4096);
  const args = [
    `-Xms${Math.min(ram, 1024)}M`, `-Xmx${ram}M`,
    ...preset,
    ...(profile.jvmPreset === 'performance' && (javaMajor || v.javaVersion?.majorVersion || 0) >= 25 && !/CompactObjectHeaders/.test(profile.jvmArgs || '') ? ['-XX:+UseCompactObjectHeaders'] : []),
    ...(profile.jvmArgs || '').split(/\s+/).filter(Boolean),
    '-Daurora.launcher=1',
    `-Daurora.data=${P.root}`,
    ...(profile.gfxPreset ? [`-Daurora.preset=${profile.gfxPreset.id}:${profile.gfxPreset.at}`] : []),
    ...(account.authPort ? [`-Daurora.authport=${account.authPort}`, `-Daurora.authkey=${account.authKey}`] : []),
    ...(account.skinFile ? [`-Daurora.skin=${account.skinFile}`, `-Daurora.skinModel=${account.skinModel || 'classic'}`] : []),
    ...(logArg ? [logArg] : []),
    ...jvm, v.mainClass, ...game,
    ...(server && !JSON.stringify(v.arguments || {}).includes('quickPlayMultiplayer')
      ? ['--server', server.split(':')[0], '--port', server.split(':')[1] || '25565'] : []),
  ];
  return { exe: java, args };
}

module.exports = { getManifest, installGame, buildCommand, readVersion, ensureJava, bestJava, ruleOk, JVM_PRESETS, OS_NAME, libTasks };
