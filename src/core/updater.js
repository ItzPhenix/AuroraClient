const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const os = require('os');
const crypto = require('crypto');
const { spawn } = require('child_process');
const { pipeline } = require('stream/promises');
const { Readable, Transform } = require('stream');
const U = require('./util');
const Sig = require('./updatesig');

const BASE = process.env.AURORA_UPDATE_BASE || 'https://irgendwas.net/auroraclient/downloads/';

const parse = (v) => String(v).split(/[.+-]/).slice(0, 3).map((n) => parseInt(n, 10) || 0);
function newer(a, b) {
  const x = parse(a); const y = parse(b);
  for (let i = 0; i < 3; i++) if (x[i] !== y[i]) return x[i] > y[i];
  return false;
}

const unsigned = () => new Error(Tx('Das Update ist nicht gültig signiert, deshalb installiere ich es nicht.'));

async function check(current) {
  const j = await U.getJson(BASE + 'releases.json?t=' + Date.now());
  const open = (j.releases || []).filter((r) => r.channel !== 'beta' && r.file && newer(r.version, current))
    .sort((a, b) => (newer(a.version, b.version) ? -1 : 1));
  if (!open.length) return { available: false, current };
  for (const rel of open) {
    const signed = Sig.verify(rel);
    if (signed && signed.channel !== 'beta') return { available: true, current, latest: { ...rel, ...signed, url: BASE + encodeURIComponent(signed.file) } };
  }
  throw unsigned();
}

async function download(url, dest, sha256, sizeHint, onProgress) {
  const r = await fetch(url, { headers: { 'User-Agent': U.UA } });
  if (!r.ok) throw new Error(Tx`Download fehlgeschlagen (HTTP ${r.status})`);
  const total = Number(r.headers.get('content-length')) || sizeHint || 0;
  const hash = crypto.createHash('sha256');
  let done = 0;
  const count = new Transform({ transform(chunk, _e, cb) { hash.update(chunk); done += chunk.length; onProgress(done, total); cb(null, chunk); } });
  try {
    await pipeline(Readable.fromWeb(r.body), count, fs.createWriteStream(dest));
  } catch (e) {
    fs.rmSync(dest, { force: true });
    throw e;
  }
  if (!sha256 || hash.digest('hex') !== sha256.toLowerCase()) {
    fs.unlinkSync(dest);
    throw new Error(Tx('Die Prüfsumme des Updates stimmt nicht, deshalb habe ich den Download verworfen.'));
  }
}

function unpack(file, outDir) {
  const prev = process.noAsar;
  process.noAsar = true;
  try { unpackInner(file, outDir); } finally { process.noAsar = prev; }
}

function unpackInner(file, outDir) {
  const buf = fs.readFileSync(file);
  const hl = buf.readUInt32BE(0);
  const head = JSON.parse(buf.subarray(4, 4 + hl).toString('utf8'));
  let pos = 4 + hl;
  fs.rmSync(outDir, { recursive: true, force: true });
  for (const f of head.files) {
    const norm = path.normalize(f.path);
    if (path.isAbsolute(norm) || norm.startsWith('..')) throw new Error(Tx('Ungültiger Pfad im Update'));
    const data = buf.subarray(pos, pos + f.size);
    pos += f.size;
    if (crypto.createHash('sha256').update(data).digest('hex') !== f.sha256) throw new Error(Tx('Update-Paket beschädigt'));
    const dest = path.join(outDir, norm);
    fs.mkdirSync(path.dirname(dest), { recursive: true });
    fs.writeFileSync(dest, data);
  }
}

function canPatch(latest, env) {
  return !!(env.packaged && !env.appImage && latest.payload && latest.payload.file && latest.payload.electron === process.versions.electron);
}

function applyInPlace(staging, resDir) {
  const prev = process.noAsar;
  process.noAsar = true;
  try {
    (function walk(dir, rel) {
      for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
        const src = path.join(dir, e.name);
        const r = rel ? path.join(rel, e.name) : e.name;
        if (e.isDirectory()) { walk(src, r); continue; }
        const dest = path.join(resDir, r);
        fs.mkdirSync(path.dirname(dest), { recursive: true });
        if (fs.existsSync(dest)) {
          const old = dest + '.old';
          try { fs.rmSync(old, { force: true }); } catch {  }
          try { fs.renameSync(dest, old); } catch (err) { throw new Error(Tx('Datei gesperrt: ') + r + ' (' + err.code + ')'); }
        }
        fs.copyFileSync(src, dest);
      }
    })(staging, '');
  } finally { process.noAsar = prev; }
}

function cleanup(resDir) {
  try {
    const prev = process.noAsar; process.noAsar = true;
    for (const f of fs.readdirSync(resDir, { recursive: true })) if (String(f).endsWith('.old')) fs.rmSync(path.join(resDir, String(f)), { force: true });
    process.noAsar = prev;
  } catch {  }
}

function applyAfterExit(staging, env) {
  const script = path.join(env.tmp, 'aurora-apply-update.js');
  fs.writeFileSync(script, `
process.noAsar = true;
const fs = require('fs'), path = require('path'), { spawn } = require('child_process');
const [pid, staging, res, exe] = process.argv.slice(2);
const alive = (p) => { try { process.kill(Number(p), 0); return true; } catch { return false; } };
(async () => {
  for (let i = 0; i < 120 && alive(pid); i++) await new Promise((r) => setTimeout(r, 500));
  for (let t = 0; t < 30; t++) {
    try { fs.cpSync(staging, res, { recursive: true, force: true }); break; } catch { await new Promise((r) => setTimeout(r, 700)); }
  }
  try { fs.rmSync(staging, { recursive: true, force: true }); } catch {}
  const env = { ...process.env }; delete env.ELECTRON_RUN_AS_NODE;
  spawn(exe, [], { detached: true, stdio: 'ignore', env }).unref();
})();
`);
  const child = spawn(env.execPath, [script, String(env.pid), staging, env.resourcesPath, env.execPath], {
    detached: true, stdio: 'ignore', windowsHide: true, env: { ...process.env, ELECTRON_RUN_AS_NODE: '1' },
  });
  child.unref();
}

async function install(latest, onProgress, env, onPhase = () => {}) {
  const signed = Sig.verify(latest);
  if (!signed) throw unsigned();
  latest = { ...signed, url: BASE + encodeURIComponent(signed.file) };
  env = { packaged: false, resourcesPath: '', execPath: process.execPath, pid: process.pid, tmp: os.tmpdir(), appImage: process.env.APPIMAGE || '', ...env };
  if (env.appImage) {
    const f = latest.linux && latest.linux.appimage && latest.linux.appimage[process.arch === 'arm64' ? 'arm64' : 'x64'];
    if (!f || f.file !== path.basename(f.file)) {
      const e = new Error(Tx('Dieses Update braucht ein neues Paket. Lade es von https://irgendwas.net/auroraclient/ herunter.'));
      e.manualUrl = 'https://irgendwas.net/auroraclient/';
      throw e;
    }
    const part = env.appImage + '.update';
    onPhase('download');
    try {
      await download(BASE + encodeURIComponent(f.file), part, f.sha256, f.size, onProgress);
      onPhase('install');
      fs.chmodSync(part, 0o755);
      fs.renameSync(part, env.appImage);
    } catch (e) {
      try { fs.rmSync(part, { force: true }); } catch {  }
      throw e;
    }
    return 'patch';
  }
  if (canPatch(latest, env)) {
    const pl = latest.payload;
    if (pl.file !== path.basename(pl.file)) throw new Error(Tx('Ungültiger Dateiname im Update'));
    const pkg = path.join(env.tmp, pl.file);
    onPhase('download');
    await download(BASE + encodeURIComponent(pl.file), pkg, pl.sha256, pl.size, onProgress);
    onPhase('verify');
    const staging = path.join(env.tmp, 'aurora-update-staging');
    unpack(pkg, staging);
    fs.unlinkSync(pkg);
    onPhase('install');
    try {
      applyInPlace(staging, env.resourcesPath);
      fs.rmSync(staging, { recursive: true, force: true });
      return 'patch';
    } catch (e) {
      applyAfterExit(staging, env);
      return 'patch-later';
    }
  }
  if (process.platform !== 'win32') {
    const e = new Error(Tx('Dieses Update braucht ein neues Paket. Lade es von https://irgendwas.net/auroraclient/ herunter.'));
    e.manualUrl = 'https://irgendwas.net/auroraclient/';
    throw e;
  }
  const dest = path.join(env.tmp, latest.file);
  if (latest.file !== path.basename(latest.file)) throw new Error(Tx('Ungültiger Dateiname im Update'));
  onPhase('download');
  await download(latest.url, dest, latest.sha256, latest.size, onProgress);
  onPhase('install');
  spawn(dest, ['/S', '--force-run'], { detached: true, stdio: 'ignore', windowsHide: true }).unref();
  return 'setup';
}

module.exports = { check, install, newer, canPatch, unpack, cleanup };
