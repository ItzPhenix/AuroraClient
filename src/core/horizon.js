const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { spawn, execFile } = require('child_process');
const P = require('./paths');
const U = require('./util');
const M = require('./mojang');
const A = require('./accounts');

const MC = '26.3';
const BASE = 'https://github.com/horizon-rust/horizon/releases/download/nightly';
const SIGN_TAG = 'nightly';
const KEYS = ['MU4oiIQcCxkZvbwSjjXs7SySCuM6ywRQ3nGaJYZG0gw=', 'm++JJAsVOqwwVfOArWR4yvwctB7mxJbeapvFs2ZcUfw='];
const ED_SPKI = Buffer.from('302a300506032b6570032100', 'hex');
const win = process.platform === 'win32';
const exe = (n) => (win ? n + '.exe' : n);
const root = () => path.join(P.root, 'horizon');

function assetName() {
  const arch = process.arch === 'arm64' ? 'arm64' : 'x64';
  if (win) return `horizon-windows-${arch}.zip`;
  if (process.platform === 'darwin') return `horizon-macos-${arch}.zip`;
  if (process.arch === 'x64') return 'horizon-linux-x86_64.tar.gz';
  throw new Error(Tx('Horizon gibt es für diese Plattform nicht.'));
}

async function text(url) {
  const r = await fetch(url, { headers: { 'User-Agent': U.UA } });
  if (!r.ok) throw new Error(Tx`HTTP ${r.status} bei ${url}`);
  return Buffer.from(await r.arrayBuffer());
}

function verifySums(sums, sigText) {
  const sig = Buffer.from(sigText.toString('utf8').trim(), 'base64');
  const msg = Buffer.concat([Buffer.from(`horizon release ${SIGN_TAG}\n`), sums]);
  return KEYS.some((k) => {
    try {
      const key = crypto.createPublicKey({ key: Buffer.concat([ED_SPKI, Buffer.from(k, 'base64')]), format: 'der', type: 'spki' });
      return crypto.verify(null, msg, key, sig);
    } catch { return false; }
  });
}

function sha256File(p) {
  return new Promise((res, rej) => {
    const h = crypto.createHash('sha256');
    fs.createReadStream(p).on('data', (d) => h.update(d)).on('end', () => res(h.digest('hex'))).on('error', rej);
  });
}

function findGameDir(dir) {
  const stack = [dir];
  while (stack.length) {
    const d = stack.pop();
    if (fs.existsSync(path.join(d, exe('horizon-client'))) && fs.existsSync(path.join(d, exe('horizon-prepare')))) return d;
    for (const e of fs.readdirSync(d, { withFileTypes: true })) if (e.isDirectory()) stack.push(path.join(d, e.name));
  }
  return null;
}

function installedBuilds() {
  const d = path.join(root(), 'versions');
  if (!fs.existsSync(d)) return [];
  return fs.readdirSync(d)
    .map((n) => ({ id: n, dir: path.join(d, n), t: fs.statSync(path.join(d, n)).mtimeMs }))
    .filter((b) => fs.existsSync(path.join(b.dir, '.aurora-ok')))
    .sort((a, b) => b.t - a.t);
}

async function ensureBuild(progress, onLog) {
  const name = assetName();
  let latest = null;
  try {
    progress(Tx('Horizon: Version prüfen'), 0, 1);
    const [sums, sig] = await Promise.all([text(`${BASE}/SHA256SUMS`), text(`${BASE}/SHA256SUMS.sig`)]);
    if (!verifySums(sums, sig)) throw new Error(Tx('Die Signatur der Horizon-Prüfsummen ist ungültig. Der Download wird nicht benutzt.'));
    const line = sums.toString('utf8').split('\n').find((l) => l.trim().endsWith('  ' + name));
    if (!line) throw new Error(Tx`Horizon-Release ohne ${name}`);
    latest = line.trim().split(/\s+/)[0];
  } catch (e) {
    const have = installedBuilds()[0];
    if (!have) throw e;
    onLog(Tx`[Aurora] Horizon-Update nicht geprüft (${e.message}), die installierte Version wird benutzt.`);
    return have.dir;
  }
  const id = 'nightly-' + latest.slice(0, 12);
  const dir = path.join(root(), 'versions', id);
  if (fs.existsSync(path.join(dir, '.aurora-ok'))) return dir;
  fs.mkdirSync(root(), { recursive: true });
  const archive = path.join(root(), name);
  fs.rmSync(archive, { force: true });
  progress(Tx('Horizon wird geladen'), 0, 1);
  await U.download(`${BASE}/${name}`, archive, {});
  if ((await sha256File(archive)) !== latest) {
    fs.rmSync(archive, { force: true });
    throw new Error(Tx('Prüfsumme des Horizon-Downloads stimmt nicht'));
  }
  progress(Tx('Horizon wird entpackt'), 0, 1);
  fs.rmSync(dir, { recursive: true, force: true });
  fs.mkdirSync(dir, { recursive: true });
  await new Promise((res, rej) => execFile(win ? path.join(process.env.SystemRoot || 'C:\\Windows', 'System32', 'tar.exe') : 'tar', ['-xf', archive, '-C', dir], { windowsHide: true }, (err) => (err ? rej(err) : res())));
  fs.rmSync(archive, { force: true });
  const game = findGameDir(dir);
  if (!game) throw new Error(Tx('Horizon-Archiv enthält kein Spiel'));
  if (!win) for (const n of ['horizon-client', 'horizon-prepare']) try { fs.chmodSync(path.join(game, n), 0o755); } catch {  }
  fs.writeFileSync(path.join(dir, '.aurora-ok'), JSON.stringify({ sha256: latest, game: path.relative(dir, game) }));
  return dir;
}

function gameDirOf(buildDir) {
  try {
    const rel = JSON.parse(fs.readFileSync(path.join(buildDir, '.aurora-ok'), 'utf8')).game;
    return path.join(buildDir, rel || '');
  } catch { return buildDir; }
}

function run(file, args, { onLine, input, cwd } = {}) {
  return new Promise((resolve) => {
    const c = spawn(file, args, { cwd, windowsHide: true });
    let out = '';
    let err = '';
    const feed = (s, store) => {
      let buf = '';
      s.on('data', (d) => {
        store.push(d.toString('utf8'));
        buf += d.toString('utf8');
        const lines = buf.split(/\r?\n/);
        buf = lines.pop();
        if (onLine) lines.forEach(onLine);
      });
    };
    const o = [];
    const e = [];
    feed(c.stdout, o);
    feed(c.stderr, e);
    c.on('error', (x) => resolve({ code: -1, out: '', err: x.message }));
    c.on('close', (code) => { out = o.join(''); err = e.join(''); resolve({ code, out, err }); });
    if (input !== undefined) c.stdin.end(input);
  });
}

async function pristineJson(game) {
  const lock = JSON.parse(fs.readFileSync(path.join(game, 'research-lock.json'), 'utf8'));
  const sha = lock.minecraft?.manifest_sha1;
  if (!sha) throw new Error(Tx('Horizon nennt keine Minecraft-Version.'));
  const dest = path.join(root(), 'minecraft', MC + '.json');
  await U.download(`https://piston-meta.mojang.com/v1/packages/${sha}/${MC}.json`, dest, { sha1: sha });
  return dest;
}

async function ensureMinecraft(profile, game, progress) {
  const pristine = await pristineJson(game);
  const sha = JSON.parse(fs.readFileSync(path.join(game, 'research-lock.json'), 'utf8')).minecraft.manifest_sha1;
  const vid = MC + '-horizon';
  const f = P.versionJson(vid);
  let have = null;
  try { have = JSON.parse(fs.readFileSync(f, 'utf8')); } catch {  }
  if (!have || have.auroraPin !== sha) {
    const j = JSON.parse(fs.readFileSync(pristine, 'utf8'));
    U.writeJson(f, { ...j, id: vid, auroraPin: sha });
  }
  const inst = await M.installGame({ ...profile, loader: 'vanilla', mc: vid }, progress);
  const sv = inst.v.downloads?.server;
  if (!sv) throw new Error(Tx('Für diese Minecraft-Version gibt es keine Server-Datei.'));
  const jar = path.join(root(), 'server-jars', `${MC}.jar`);
  await U.download(sv.url, jar, { sha1: sv.sha1, size: sv.size });
  return { inst, jar, pristine, clientJar: P.versionJar(vid) };
}

async function ensurePrepared(buildDir, game, mc, progress, onLog) {
  const out = path.join(root(), 'prepared', path.basename(buildDir));
  const javaHome = path.dirname(path.dirname(mc.inst.java));
  const prep = path.join(game, exe('horizon-prepare'));
  const check = await run(prep, ['--check', '--output', out], { cwd: game });
  if (check.code === 0) return out;
  onLog(Tx('[Aurora] Horizon bereitet die Minecraft-Dateien vor (einmalig).'));
  fs.mkdirSync(out, { recursive: true });
  let failed = '';
  const res = await run(prep, ['--prepare', '--server-jar', mc.jar, '--minecraft-dir', P.root, '--version-json', mc.pristine, '--client-jar', mc.clientJar, '--libraries-dir', P.libraries, '--assets-dir', P.assets, '--java-home', javaHome, '--output', out, '--complete', '--progress', 'json'], {
    cwd: game,
    onLine: (l) => {
      try {
        const j = JSON.parse(l);
        if (j.error) failed = j.error;
        else if (typeof j.fraction === 'number') progress(j.message || Tx('Horizon bereitet vor'), Math.round(j.fraction * 1000), 1000);
      } catch { onLog(l); }
    },
  });
  if (res.code !== 0) throw new Error(Tx`Horizon konnte die Minecraft-Dateien nicht vorbereiten: ${failed || res.err.trim().split('\n').pop() || res.code}`);
  return out;
}

async function launch(profile, account, progress, onLog, server = '', world = '') {
  if (account.type && account.type !== 'msa') throw new Error(Tx('Horizon startet nur mit einem Microsoft-Konto, das Minecraft: Java Edition besitzt.'));
  onLog(Tx('[Aurora] Horizon ist ein eigenständiges Open-Source-Projekt (MIT), kein offizielles Minecraft-Produkt und nicht von Mojang oder Microsoft genehmigt.'));
  const buildDir = await ensureBuild(progress, onLog);
  const game = gameDirOf(buildDir);
  const acc = await A.forLaunch(account);
  if (!acc.token) throw new Error(Tx('Keine gültige Microsoft-Sitzung. Bitte melde dich neu an.'));
  const mc = await ensureMinecraft(profile, game, progress);
  const prepared = await ensurePrepared(buildDir, game, mc, progress, onLog);
  const instDir = P.instance(profile.id);
  fs.mkdirSync(instDir, { recursive: true });
  const args = ['--resources', prepared, '--game-dir', instDir, '--home', instDir, '--session-stdin'];
  if (profile.width > 0 && profile.height > 0) args.push('--width', String(profile.width), '--height', String(profile.height));
  if (server) args.push('--quickPlayMultiplayer', server);
  else if (world) args.push('--quickPlaySingleplayer', world);
  progress(Tx('Starte Horizon'), 1, 1);
  onLog(`[Aurora] Horizon: ${path.basename(buildDir)}`);
  const child = spawn(path.join(game, exe('horizon-client')), args, { cwd: game, windowsHide: true, stdio: ['pipe', 'pipe', 'pipe'] });
  child.stdin.on('error', () => {});
  child.stdin.end(JSON.stringify({ name: acc.name, uuid: acc.uuid, access_token: acc.token, user_type: 'msa' }));
  const pipe = (s) => {
    let buf = '';
    s.setEncoding('utf8');
    s.on('data', (d) => {
      buf += d;
      const lines = buf.split(/\r?\n/);
      buf = lines.pop();
      lines.forEach((l) => onLog(acc.token ? l.split(acc.token).join('***') : l));
    });
  };
  pipe(child.stdout);
  pipe(child.stderr);
  child.on('error', (e) => onLog(Tx`[Aurora] Prozessfehler: ${e.message}`));
  try {
    await new Promise((res, rej) => { child.once('spawn', res); child.once('error', rej); });
  } catch (e) {
    throw new Error(Tx`Das Spiel konnte nicht gestartet werden: ${e.message}`);
  }
  child.restartReq = { want: false };
  return child;
}

module.exports = { launch, MC, assetName, verifySums, ensureBuild, ensureMinecraft, ensurePrepared, gameDirOf };
