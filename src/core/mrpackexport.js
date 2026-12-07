'use strict';
const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');
const crypto = require('crypto');
const { promisify } = require('util');
const P = require('./paths');
const U = require('./util');

const deflate = promisify(zlib.deflateRaw);
const API = 'https://api.modrinth.com/v2';
const CONTENT = { mods: /\.jar(\.disabled)?$/i, resourcepacks: /\.zip(\.disabled)?$/i, shaderpacks: /\.zip(\.disabled)?$/i };
const SKIP_TOP = new Set(['logs', 'crash-reports', '.mixin.out', 'hs_err_pid', 'natives', '.fabric', 'debug']);
const SKIP_FILES = /^(aurora-mods\.json|clicktest.*|debug-profile.*|hs_err_pid.*\.log|usercache\.json|\.DS_Store|Thumbs\.db|launcher_log\.txt)$/i;
const STORED = /\.(jar|zip|png|jpg|jpeg|ogg|mp4|mca|gz|zst|mrpack|webp)$/i;

const crcTable = (() => { const t = new Uint32Array(256); for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; t[n] = c >>> 0; } return t; })();
function crc32(buf) {
  if (typeof zlib.crc32 === 'function') return zlib.crc32(buf);
  let c = 0xffffffff;
  for (let i = 0; i < buf.length; i++) c = crcTable[(c ^ buf[i]) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}
function dosTime(d) {
  const t = ((d.getHours() << 11) | (d.getMinutes() << 5) | (d.getSeconds() >> 1)) & 0xffff;
  const y = Math.max(1980, d.getFullYear());
  return [t, (((y - 1980) << 9) | ((d.getMonth() + 1) << 5) | d.getDate()) & 0xffff];
}

class ZipOut {
  constructor(file) { this.fd = fs.openSync(file, 'w'); this.pos = 0; this.entries = []; }
  _write(buf) { fs.writeSync(this.fd, buf); this.pos += buf.length; }
  async add(name, data, mtime = new Date()) {
    if (data.length >= 0xffffffff) throw new Error(Tx`„${name}“ ist zu groß (ZIP-Grenze 4 GB). Bitte die Datei vom Export ausschließen.`);
    if (this.pos >= 0xfffff000 || this.entries.length >= 0xfff0) throw new Error(Tx('Das Paket würde die ZIP-Grenze (4 GB bzw. 65.000 Dateien) überschreiten. Bitte Welten/Screenshots vom Export ausschließen.'));
    const crc = crc32(data);
    let method = 0; let body = data;
    if (data.length > 64 && !STORED.test(name)) {
      const d = await deflate(data, { level: 6 });
      if (d.length < data.length) { method = 8; body = d; }
    }
    const nm = Buffer.from(name, 'utf8');
    const [tm, dt] = dosTime(mtime);
    const h = Buffer.alloc(30);
    h.writeUInt32LE(0x04034b50, 0); h.writeUInt16LE(20, 4); h.writeUInt16LE(0x0800, 6); h.writeUInt16LE(method, 8);
    h.writeUInt16LE(tm, 10); h.writeUInt16LE(dt, 12); h.writeUInt32LE(crc, 14); h.writeUInt32LE(body.length, 18); h.writeUInt32LE(data.length, 22); h.writeUInt16LE(nm.length, 26);
    const offset = this.pos;
    this._write(h); this._write(nm); this._write(body);
    this.entries.push({ nm, crc, method, csize: body.length, size: data.length, tm, dt, offset });
  }
  close() {
    const start = this.pos;
    for (const e of this.entries) {
      const c = Buffer.alloc(46);
      c.writeUInt32LE(0x02014b50, 0); c.writeUInt16LE(20, 4); c.writeUInt16LE(20, 6); c.writeUInt16LE(0x0800, 8); c.writeUInt16LE(e.method, 10);
      c.writeUInt16LE(e.tm, 12); c.writeUInt16LE(e.dt, 14); c.writeUInt32LE(e.crc, 16); c.writeUInt32LE(e.csize, 20); c.writeUInt32LE(e.size, 24);
      c.writeUInt16LE(e.nm.length, 28); c.writeUInt32LE(e.offset, 42);
      this._write(c); this._write(e.nm);
    }
    const size = this.pos - start;
    const end = Buffer.alloc(22);
    end.writeUInt32LE(0x06054b50, 0); end.writeUInt16LE(this.entries.length, 8); end.writeUInt16LE(this.entries.length, 10); end.writeUInt32LE(size, 12); end.writeUInt32LE(start, 16);
    this._write(end);
    fs.closeSync(this.fd);
  }
  abort() { try { fs.closeSync(this.fd); } catch {  } }
}

function walk(root, opts, rel = '', out = []) {
  let list;
  try { list = fs.readdirSync(path.join(root, rel), { withFileTypes: true }); } catch { return out; }
  for (const e of list) {
    const r = rel ? rel + '/' + e.name : e.name;
    if (e.isDirectory()) {
      if (!rel && (SKIP_TOP.has(e.name) || e.name.startsWith('hs_err_pid'))) continue;
      if (!rel && e.name === 'saves' && !opts.saves) continue;
      if (!rel && e.name === 'screenshots' && !opts.screenshots) continue;
      if (/^(\.cache|\.git)$/.test(e.name)) continue;
      walk(root, opts, r, out);
    } else if (e.isFile()) {
      if (!rel && SKIP_FILES.test(e.name)) continue;
      out.push(r);
    }
  }
  return out;
}

async function resolveLoaderVersion(profile) {
  if (profile.loaderVersion) return String(profile.loaderVersion);
  const { loader, mc } = profile;
  if (loader === 'fabric' || loader === 'quilt') {
    try {
      const pre = `${loader}-loader-`;
      const hit = fs.readdirSync(P.versions).filter((d) => d.startsWith(pre) && d.endsWith('-' + mc)).sort().pop();
      if (hit) return hit.slice(pre.length, -(mc.length + 1));
    } catch {  }
  }
  const list = await require('./loader').listVersions(loader, mc);
  const v = list.find((x) => x.recommended) || list.find((x) => x.stable) || list[0];
  if (!v) throw new Error(Tx`Keine ${loader}-Version für Minecraft ${mc} gefunden.`);
  return v.version;
}

const hashFile = (f) => new Promise((res, rej) => {
  const a = crypto.createHash('sha1'); const b = crypto.createHash('sha512');
  fs.createReadStream(f).on('data', (d) => { a.update(d); b.update(d); }).on('end', () => res({ sha1: a.digest('hex'), sha512: b.digest('hex') })).on('error', rej);
});

async function modrinthLookup(sha1s) {
  const versions = {};
  for (let i = 0; i < sha1s.length; i += 400) {
    const r = await fetch(`${API}/version_files`, { method: 'POST', headers: { 'Content-Type': 'application/json', 'User-Agent': U.UA }, body: JSON.stringify({ hashes: sha1s.slice(i, i + 400), algorithm: 'sha1' }) });
    if (!r.ok) throw new Error(Tx('Modrinth antwortet mit HTTP ') + r.status);
    Object.assign(versions, await r.json());
  }
  const projects = {};
  const pids = [...new Set(Object.values(versions).map((v) => v.project_id))];
  for (let i = 0; i < pids.length; i += 80) {
    const list = await U.getJson(`${API}/projects?ids=${encodeURIComponent(JSON.stringify(pids.slice(i, i + 80)))}`);
    for (const p of list) projects[p.id] = p;
  }
  return { versions, projects };
}

async function exportTo(profile, file, opts = {}, progress = () => {}) {
  const o = { saves: opts.saves !== false, screenshots: opts.screenshots !== false };
  const dir = P.instance(profile.id);
  if (!fs.existsSync(dir)) throw new Error(Tx('Die Instanz hat noch keine Dateien (einmal starten).'));
  const warnings = [];
  progress(Tx('Dateien einsammeln'), 0, 1);
  const all = walk(dir, o);

  const content = all.filter((r) => { const [top, ...rest] = r.split('/'); return rest.length === 1 && CONTENT[top]?.test(r); });
  const hashes = new Map();
  let n = 0;
  for (const r of content) { progress(Tx`Prüfe ${path.basename(r)}`, n++, content.length); try { hashes.set(r, await hashFile(path.join(dir, r))); } catch {  } }
  let lookup = { versions: {}, projects: {} };
  progress(Tx('Modrinth abfragen'), content.length, content.length + 1);
  try { if (hashes.size) lookup = await modrinthLookup([...new Set([...hashes.values()].map((h) => h.sha1))]); }
  catch (e) { warnings.push(Tx('Modrinth war nicht erreichbar, alle Dateien wurden direkt eingepackt (') + e.message + ').'); }

  const index = [];
  const external = new Set();
  for (const [r, h] of hashes) {
    const v = lookup.versions[h.sha1];
    const f = v && (v.files || []).find((x) => x.hashes?.sha1 === h.sha1);
    if (!f || !/^https:\/\/(cdn\.modrinth\.com|github\.com|raw\.githubusercontent\.com)\//.test(f.url)) continue;
    const pr = lookup.projects[v.project_id] || {};
    index.push({
      path: r, hashes: { sha1: h.sha1, sha512: f.hashes?.sha512 || h.sha512 }, downloads: [f.url], fileSize: f.size,
      env: { client: pr.client_side || 'required', server: pr.server_side || 'required' },
    });
    external.add(r);
  }
  index.sort((a, b) => a.path.localeCompare(b.path));

  const dep = { minecraft: profile.mc };
  if (profile.loader && profile.loader !== 'vanilla') {
    const key = { fabric: 'fabric-loader', quilt: 'quilt-loader', forge: 'forge', neoforge: 'neoforge' }[profile.loader];
    if (key) dep[key] = await resolveLoaderVersion(profile);
  }
  const doc = {
    formatVersion: 1, game: 'minecraft', versionId: String(opts.versionId || '1.0.0'), name: String(opts.name || profile.name),
    ...(opts.summary ? { summary: String(opts.summary) } : {}), files: index, dependencies: dep,
  };

  const overrides = all.filter((r) => !external.has(r));
  const zip = new ZipOut(file);
  let bytes = 0;
  try {
    await zip.add('modrinth.index.json', Buffer.from(JSON.stringify(doc, null, 2)));
    let k = 0;
    for (const r of overrides) {
      progress(r, k++, overrides.length);
      const full = path.join(dir, r);
      let st; let data;
      try { st = fs.statSync(full); data = await fs.promises.readFile(full); } catch (e) { warnings.push(Tx`${r}: übersprungen (${e.code || e.message})`); continue; }
      await zip.add('overrides/' + r, data, st.mtime);
      bytes += data.length;
    }
    zip.close();
  } catch (e) { zip.abort(); try { fs.unlinkSync(file); } catch {  } throw e; }
  progress(Tx('Fertig'), 1, 1);
  return { files: index.length, overrides: overrides.length, bytes, warnings, loader: dep };
}

module.exports = { exportTo, ZipOut };
