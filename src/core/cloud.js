'use strict';
const Tx = require('../../renderer/i18n');
const http = require('http');
const fs = require('fs');
const fsp = fs.promises;
const os = require('os');
const path = require('path');
const crypto = require('crypto');
const EventEmitter = require('events');
const P = require('./paths');
const S = require('./store');
const Zip = require('./zip');
const X = require('./extras');
const Share = require('./share');
const SP = require('./settingsprofile');

const ACCOUNT = process.env.AURORA_ACCOUNT || 'https://irgendwas.net/account';
const API = process.env.AURORA_CLOUD || 'https://cloud.irgendwas.net/auroraclient.php';
const CLIENT = 'auroraclient';
const PORTS = [47631, 47632, 47633];
const FILE = path.join(P.root, 'cloud.json');
const TMP = path.join(P.root, 'cache', 'cloud');
const PART = 8 * 1024 * 1024;
const KEEP = [1, 3, 5, 10];
const DEFAULTS = { autoWorlds: true, autoData: true, keep: 3, autoShots: false };
const KINDS = new Set(['world', 'data', 'profile', 'shot']);
const MIME = { '.png': 'image/png', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.webp': 'image/webp', '.mp4': 'video/mp4', '.webm': 'video/webm' };
const SHOT_MAX = 2 * 1024 * 1024 * 1024;
const STOP = new Set(['quota', 'plus_required', 'unauthorized', 'login', 'net', 'storage', 'maintenance']);
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const err = (code, msg) => Object.assign(new Error(msg), { code });
const z2 = (n) => String(n).padStart(2, '0');
const stamp = (d = new Date()) => `${d.getFullYear()}-${z2(d.getMonth() + 1)}-${z2(d.getDate())} ${z2(d.getHours())}-${z2(d.getMinutes())}-${z2(d.getSeconds())}`;
const clean = (n) => String(n).replace(/[\\/:*?"<>|\x00-\x1f]/g, '_').trim().slice(0, 80) || 'Unbenannt';
const fmt = (n) => (n >= 1073741824 ? (n / 1073741824).toFixed(1) + ' GB' : Math.round(n / 1048576) + ' MB');

class Cloud extends EventEmitter {
  constructor() { super(); this.safe = null; this.hub = null; this.st = null; this.busy = null; this.cancelled = false; this.login = null; }

  load() {
    if (!this.st) {
      try { this.st = JSON.parse(fs.readFileSync(FILE, 'utf8')); } catch { this.st = {}; }
      this.st.settings = { ...DEFAULTS, ...(this.st.settings || {}) }; this.st.done = this.st.done || {};
    }
    return this.st;
  }
  save() { fs.writeFileSync(FILE, JSON.stringify(this.load(), null, 1), { mode: 0o600 }); }
  async token() {
    const t = this.load().token; if (!t) return null;
    try { return t.enc ? (await this.safe.decryptStringAsync(Buffer.from(t.v, 'base64'))).result : t.v; } catch { return null; }
  }
  async setToken(v) {
    const enc = !!(await this.safe?.isAsyncEncryptionAvailable?.());
    this.load().token = v ? { enc, v: enc ? (await this.safe.encryptStringAsync(v)).toString('base64') : v } : null;
    this.save();
  }
  connected() { return !!this.load().token; }
  plus() { return !!this.hub?.coins?.premium?.active; }
  settings(patch) {
    const s = this.load().settings;
    if (patch) { for (const k of ['autoWorlds', 'autoData', 'autoShots']) if (typeof patch[k] === 'boolean') s[k] = patch[k]; if (KEEP.includes(patch.keep)) s.keep = patch.keep; this.save(); }
    return s;
  }

  async connect(open) {
    if (!this.plus()) throw err('plus', Tx('Die AuroraCloud gibt es nur mit Aurora+.'));
    this.login?.stop();
    const verifier = crypto.randomBytes(32).toString('base64url'); const state = crypto.randomBytes(16).toString('hex');
    const challenge = crypto.createHash('sha256').update(verifier).digest('base64url');
    const { code, redirect } = await this.waitForCode(open, state, challenge);
    const r = await fetch(`${ACCOUNT}/api/token.php`, { method: 'POST', body: new URLSearchParams({ grant_type: 'authorization_code', client_id: CLIENT, code, redirect_uri: redirect, code_verifier: verifier }) });
    const j = await r.json().catch(() => ({}));
    if (!r.ok || !j.access_token) throw new Error(Tx('Anmeldung fehlgeschlagen: ') + (j.message || j.error || r.status));
    await this.setToken(j.access_token);
    try { await this.link(); } catch (e) { await this.disconnect().catch(() => {}); throw e; }
  }
  waitForCode(open, state, challenge) {
    return new Promise((resolve, reject) => {
      let timer = null; let me = null;
      const server = http.createServer((req, res) => {
        const u = new URL(req.url, 'http://127.0.0.1');
        const mine = u.pathname === '/callback' && u.searchParams.get('state') === state;
        if (!mine) { res.writeHead(404); return res.end(); }
        const code = u.searchParams.get('code');
        const [h, t] = code ? [Tx('Verbunden'), Tx('Du kannst dieses Fenster schließen und zum Aurora Client zurückkehren.')] : [Tx('Nicht verbunden'), Tx('Die Anmeldung wurde abgebrochen.')];
        res.writeHead(code ? 200 : 400, { 'Content-Type': 'text/html; charset=utf-8', 'Content-Security-Policy': "default-src 'none'; style-src 'unsafe-inline'", Connection: 'close' });
        res.end(`<!doctype html><meta charset="utf-8"><title>Aurora Client</title><body style="background:#0a0c16;color:#ececf4;font:16px system-ui;display:grid;place-items:center;height:100vh;margin:0"><div style="text-align:center"><h1>${h}</h1><p style="color:#9aa">${t}</p></div>`);
        const redirect = `http://127.0.0.1:${server.address().port}/callback`;
        done();
        if (code) resolve({ code, redirect }); else reject(new Error(Tx('Die Anmeldung wurde abgebrochen.')));
      });
      const done = () => { clearTimeout(timer); if (this.login === me) this.login = null; server.close(); };
      const fail = (m) => { done(); reject(new Error(m)); };
      timer = setTimeout(() => fail(Tx('Die Anmeldung hat zu lange gedauert.')), 5 * 60000);
      me = { stop: () => fail(Tx('Die Anmeldung wurde abgebrochen.')) };
      this.login = me;
      const tryPort = (i) => {
        if (i >= PORTS.length) return fail(Tx('Die Anmeldung konnte nicht gestartet werden (Ports belegt).'));
        server.once('error', () => tryPort(i + 1));
        server.listen(PORTS[i], '127.0.0.1', () => {
          server.removeAllListeners('error');
          open(`${ACCOUNT}/login/index.php?` + new URLSearchParams({ client_id: CLIENT, redirect_uri: `http://127.0.0.1:${PORTS[i]}/callback`, response_type: 'code', scope: 'profile', state, code_challenge: challenge, code_challenge_method: 'S256' }));
        });
        return undefined;
      };
      tryPort(0);
    });
  }
  cancelLogin() { this.login?.stop(); }
  async disconnect() {
    const t = await this.token();
    this.load().token = null; this.st.done = {}; this.save();
    if (!t) return;
    try { await this.call('unlink', { method: 'POST', json: {}, token: t }); } catch {  }
    try { await fetch(`${ACCOUNT}/api/token.php?action=revoke`, { method: 'POST', body: new URLSearchParams({ client_id: CLIENT, token: t }) }); } catch {  }
  }
  async link() { return this.call('link', { method: 'POST', json: { ticket: await this.hub.cloudTicket() } }); }

  async call(action, { method = 'GET', json, body, query = {}, token: given, tries = 1 } = {}) {
    const token = given === undefined ? await this.token() : given;
    if (!token) throw err('login', Tx('Nicht mit der AuroraCloud verbunden.'));
    for (let i = 1; ; i++) {
      try {
        const u = new URL(API); for (const [k, v] of Object.entries({ action, ...query })) u.searchParams.set(k, v);
        const r = await fetch(u, { method, headers: { Authorization: 'Bearer ' + token, ...(json ? { 'Content-Type': 'application/json' } : body ? { 'Content-Type': 'application/octet-stream' } : {}) }, body: json ? JSON.stringify(json) : body, signal: AbortSignal.timeout(body ? 300000 : 60000) });
        const j = await r.json().catch(() => null);
        if (r.ok && j) return j;
        const e = Object.assign(err(j?.error || 'http', this.message(j, r.status)), { status: r.status, data: j });
        if (r.status === 401 && j?.error === 'unauthorized' && token === await this.token()) await this.setToken(null);
        throw e;
      } catch (e) {
        const again = !e.status || (e.status >= 500 && e.status !== 507);
        if (!again || i >= tries || this.cancelled) throw e.status ? e : err('net', Tx('Die AuroraCloud ist nicht erreichbar.'));
        await sleep(Math.min(20000, 1000 * 2 ** i));
      }
    }
  }
  message(j, status) {
    if (j?.error === 'quota') return Tx`Dein Cloud-Speicher ist voll. Frei sind noch ${fmt(j.free || 0)}.`;
    const m = {
      unauthorized: Tx('Bitte verbinde dich neu mit der AuroraCloud.'), plus_required: Tx('Die AuroraCloud gibt es nur mit Aurora+.'), storage: Tx('Der Speicherserver ist gerade nicht erreichbar.'),
      maintenance: Tx('Die AuroraCloud wird gerade gewartet.'), not_found: Tx('Diese Sicherung gibt es nicht mehr.'), busy: Tx('Es laufen schon mehrere Uploads.'),
      ticket: Tx('Die Verknüpfung ist fehlgeschlagen. Versuche es noch einmal.'), size: Tx('Die Sicherung ist zu groß (höchstens 20 GB).'),
    };
    return m[j?.error] || Tx`Die AuroraCloud antwortet mit einem Fehler (${j?.error || status}).`;
  }
  async status() {
    const base = { plus: this.plus(), connected: this.connected(), settings: this.settings(), busy: this.busy };
    if (!base.plus || !base.connected) return base;
    const mc = (this.hub.account?.name || '').toLowerCase();
    const d = await this.call('status');
    if (d.mc !== mc || !d.plus.active) await this.link();
    const l = await this.call('list');
    for (const f of l.files) { f.file = f.path.split('/').pop(); f.kind = KINDS.has(f.meta.kind) ? f.meta.kind : 'world'; }
    const sh = await this.call('shares').catch(() => ({ shares: [] }));
    return { ...base, ...l, shares: sh.shares, plus: true };
  }

  async run(label, fn) {
    if (!this.plus()) throw err('plus', Tx('Die AuroraCloud gibt es nur mit Aurora+.'));
    if (this.busy) throw err('running', Tx('Es läuft schon eine Cloud-Übertragung.'));
    this.cancelled = false; this.busy = { label, stage: '', pct: 0 };
    const progress = (stage, done, total) => {
      const pct = total ? Math.min(100, Math.floor((done / total) * 100)) : 0;
      if (!this.busy || (pct === this.busy.pct && stage === this.busy.stage)) return;
      Object.assign(this.busy, { stage, pct }); this.emit('progress', this.busy);
    };
    this.emit('progress', this.busy);
    try { return await fn(progress); } catch (e) { throw e.message === 'cancelled' ? err('cancelled', Tx('Abgebrochen')) : e; } finally {
      this.busy = null; this.emit('progress', null);
      await fsp.rm(TMP, { recursive: true, force: true }).catch(() => {});
    }
  }
  cancel() { this.cancelled = true; }
  check() { if (this.cancelled) throw new Error('cancelled'); }

  async upload(file, size, cloudPath, meta, progress) {
    const h = crypto.createHash('sha256');
    for await (const c of fs.createReadStream(file, { highWaterMark: 1 << 20 })) { h.update(c); this.check(); }
    const { id } = await this.call('begin', { method: 'POST', json: { path: cloudPath, size, meta: { ...meta, sha256: h.digest('hex'), v: 1 } } });
    const fh = await fsp.open(file, 'r');
    try {
      let off = 0; let clash = 0; const buf = Buffer.alloc(PART);
      while (off < size) {
        this.check(); progress(Tx('Lade hoch'), off, size);
        const { bytesRead } = await fh.read(buf, 0, Math.min(PART, size - off), off);
        if (!bytesRead) throw new Error(Tx('Die Datei hat sich geändert.'));
        try { off = (await this.call('part', { method: 'PUT', body: buf.subarray(0, bytesRead), query: { id, offset: off }, tries: 6 })).received; } catch (e) {
          if (e.code !== 'offset' || ++clash > 20) throw e;
          off = e.data.received;
        }
      }
      progress(Tx('Schließe ab'), 1, 1);
      return await this.call('commit', { method: 'POST', json: { id } });
    } catch (e) { this.call('abort', { method: 'POST', json: { id } }).catch(() => {}); throw e; } finally { await fh.close(); }
  }
  async download(f, progress) {
    await fsp.mkdir(TMP, { recursive: true });
    const target = path.join(TMP, 'download.zip'); const fh = await fsp.open(target, 'w'); const h = crypto.createHash('sha256');
    try {
      let off = 0; let fails = 0;
      while (off < f.size) {
        this.check();
        try {
          const u = new URL(API); u.searchParams.set('action', 'file'); u.searchParams.set('id', f.id);
          const r = await fetch(u, { headers: { Authorization: 'Bearer ' + await this.token(), Range: `bytes=${off}-${Math.min(f.size, off + 4 * PART) - 1}` } });
          if (r.status !== 206) throw Object.assign(err('http', this.message(await r.json().catch(() => null), r.status)), { status: r.status });
          for await (const c of r.body) {
            const b = Buffer.from(c);
            if (off + b.length > f.size) throw Object.assign(new Error(Tx('Die Sicherung ist beschädigt (Prüfsumme stimmt nicht).')), { status: 400 });
            await fh.write(b, 0, b.length, off); h.update(b); off += b.length; fails = 0;
            progress(Tx('Lade herunter'), off, f.size); this.check();
          }
        } catch (e) {
          if (e.message === 'cancelled' || (e.status && e.status < 500)) throw e;
          if (++fails > 5) throw e.status ? e : err('net', Tx('Die AuroraCloud ist nicht erreichbar.'));
          await sleep(1000 * 2 ** fails);
        }
      }
    } finally { await fh.close(); }
    if (f.meta.sha256 && h.digest('hex') !== f.meta.sha256) throw new Error(Tx('Die Sicherung ist beschädigt (Prüfsumme stimmt nicht).'));
    return target;
  }
  async find(id) { const f = (await this.call('list')).files.find((x) => x.id === id); if (!f) throw err('not_found', Tx('Diese Sicherung gibt es nicht mehr.')); f.file = f.path.split('/').pop(); return f; }
  async remove(id) {
    const f = await this.find(id);
    const r = await this.call('delete', { method: 'POST', json: { id } });
    if (f.meta.kind === 'world') { delete this.load().done[`${f.meta.profile}/${f.meta.world}`]; this.save(); }
    return r;
  }
  async prune(test, keep = this.settings().keep) {
    const { files } = await this.call('list');
    for (const f of files.filter(test).sort((a, b) => b.created - a.created || b.id - a.id).slice(keep)) await this.call('delete', { method: 'POST', json: { id: f.id } });
  }

  async walk(dir, rel, out = []) {
    for (const e of await fsp.readdir(dir, { withFileTypes: true })) {
      const p = path.join(dir, e.name); const n = `${rel}/${e.name}`;
      if (e.isDirectory()) await this.walk(p, n, out);
      else if (e.isFile() && e.name !== 'session.lock') out.push({ name: n, file: p, size: (await fsp.stat(p)).size });
    }
    return out;
  }
  async world(profile, name, progress, extra = {}) {
    if (name !== path.basename(name) || ['.', '..'].includes(name)) throw new Error(Tx('Ungültiger Weltname'));
    const dir = path.join(P.instance(profile.id), 'saves', name);
    if (!fs.existsSync(path.join(dir, 'level.dat'))) throw new Error(Tx('Welt nicht gefunden'));
    const mtime = (await fsp.stat(path.join(dir, 'level.dat'))).mtimeMs;
    const files = await this.walk(dir, name); const total = files.reduce((a, f) => a + f.size, 0);
    const zip = path.join(TMP, 'world.zip'); let done = 0;
    const z = await Zip.create(zip, files, { cancelled: () => this.cancelled, onBytes: (n) => progress(Tx('Packe ein'), done += n, total) });
    const r = await this.upload(zip, z.size, ['Welten', clean(profile.name), clean(name), stamp() + '.zip'], { kind: 'world', profile: profile.id, profileName: profile.name, world: name, mc: profile.mc, loader: profile.loader, raw: total, mtime, ...extra }, progress);
    this.load().done[`${profile.id}/${name}`] = mtime; this.save();
    await this.prune((f) => f.meta.kind === 'world' && f.meta.profile === profile.id && f.meta.world === name).catch(() => {});
    return r;
  }
  backupWorld(profile, name) { return this.run(name, (p) => this.world(profile, name, p)); }
  backupWorlds(profiles, all = false) {
    return this.run(Tx('Welten'), async (p) => {
      let count = 0; const failed = [];
      for (const pr of profiles) for (const w of X.worldNames(pr.id)) {
        if (!all && this.load().done[`${pr.id}/${w.name}`] === w.mtime) continue;
        this.busy.label = w.name;
        try { await this.world(pr, w.name, p); count++; } catch (e) { if (e.message === 'cancelled' || STOP.has(e.code)) throw e; failed.push(`${w.name}: ${e.message}`); }
      }
      return { count, failed };
    });
  }
  restoreWorld(id, profile) {
    return this.run(Tx('Welt'), async (p) => {
      const f = await this.find(id); const name = String(f.meta.world || '');
      if (!name || ['.', '..'].includes(name) || /[\\/:*?"<>|\0]/.test(name)) throw new Error(Tx('Ungültiger Weltname'));
      this.busy.label = name;
      const zip = await this.download(f, p);
      const saves = path.join(P.instance(profile.id), 'saves'); let target = name;
      for (let i = 1; fs.existsSync(path.join(saves, target)); i++) target = `${name} (Cloud ${f.file.replace(/\.zip$/, '')}${i > 1 ? ` ${i}` : ''})`;
      const part = path.join(saves, `.cloud-${crypto.randomBytes(4).toString('hex')}`); let done = 0; const total = (await Zip.list(zip)).reduce((a, e) => a + e.usize, 0);
      try {
        await Zip.extract(zip, part, { map: (n) => (n.startsWith(name + '/') ? n.slice(name.length + 1) : null), onBytes: (n) => { this.check(); p(Tx('Entpacke'), done += n, total); } });
        if (!fs.existsSync(path.join(part, 'level.dat'))) throw new Error(Tx('Die Sicherung enthält keine Welt.'));
        await fsp.rename(part, path.join(saves, target));
      } catch (e) { await fsp.rm(part, { recursive: true, force: true }).catch(() => {}); throw e; }
      return { name: target };
    });
  }

  dataEntries() {
    const { profiles, selectedProfile, servers, settings } = S.get(); const out = [];
    out.push({ name: 'launcher/config.json', data: Buffer.from(JSON.stringify({ profiles, selectedProfile, servers, settings }, null, 1)) });
    for (const f of ['cosmetics.json', 'outfits.json', 'stream.json']) { const p = path.join(P.root, f); if (fs.existsSync(p)) out.push({ name: 'launcher/' + f, file: p }); }
    for (const d of ['settings-profiles', 'skins']) {
      let l = []; try { l = fs.readdirSync(path.join(P.root, d), { withFileTypes: true }); } catch {  }
      for (const e of l) if (e.isFile()) out.push({ name: `launcher/${d}/${e.name}`, file: path.join(P.root, d, e.name) });
    }
    for (const p of profiles) {
      const dir = P.instance(p.id); if (!fs.existsSync(dir)) continue;
      for (const list of Object.values(SP.scan(p))) for (const r of list) out.push({ name: `instances/${p.id}/files/${r}`, file: path.join(dir, r) });
      if (p.loader === 'vanilla') continue;
      try { const k = Share.exportPack(p); k.items = k.items.filter((i) => !i.custom); out.push({ name: `instances/${p.id}/pack.json`, data: Buffer.from(JSON.stringify(k)) }); } catch {  }
    }
    return out.filter((e) => !/[\\:]/.test(e.name));
  }
  backupData() {
    return this.run(Tx('Launcher-Daten'), async (p) => {
      const entries = this.dataEntries(); const zip = path.join(TMP, 'data.zip'); let n = 0;
      const total = entries.reduce((a, e) => a + (e.data ? e.data.length : fs.statSync(e.file).size), 0);
      const z = await Zip.create(zip, entries, { cancelled: () => this.cancelled, onBytes: (b) => p(Tx('Packe ein'), n += b, total) });
      const r = await this.upload(zip, z.size, ['Daten', `Aurora Client ${stamp()}.zip`], { kind: 'data', profiles: S.get().profiles.map((x) => String(x.name).slice(0, 40)).slice(0, 30), raw: total, host: os.hostname().slice(0, 40) }, p);
      this.load().lastData = Date.now(); this.save();
      await this.prune((f) => f.meta.kind === 'data').catch(() => {});
      return r;
    });
  }
  restoreData(id) {
    return this.run(Tx('Launcher-Daten'), async (p) => {
      const zip = await this.download(await this.find(id), p); const list = await Zip.list(zip); const get = (n) => list.find((e) => e.name === n);
      const ce = get('launcher/config.json'); if (!ce) throw new Error(Tx('Die Sicherung enthält keine Launcher-Daten.'));
      const c = JSON.parse((await Zip.read(zip, ce)).toString('utf8')); const cfg = S.get();
      await Zip.create(path.join(P.root, 'cloud-sicherung', `vor-wiederherstellung ${stamp()}.zip`), this.dataEntries());
      const fresh = []; const ids = new Set();
      for (const x of Array.isArray(c.profiles) ? c.profiles : []) {
        if (!x || !/^[a-z0-9][a-z0-9-]{0,60}$/.test(String(x.id)) || typeof x.name !== 'string' || !/^[0-9A-Za-z._-]{2,32}$/.test(String(x.mc)) || !['vanilla', 'fabric', 'quilt', 'forge', 'neoforge', 'horizon'].includes(x.loader)) continue;
        if (!cfg.profiles.some((y) => y.id === x.id)) { const n = { ...x, javaPath: '', lastPlayed: null }; cfg.profiles.push(n); fresh.push(n); }
        fs.mkdirSync(P.instance(x.id), { recursive: true }); ids.add(x.id);
      }
      const allowed = (r) => Object.values(SP.CATS).some((k) => k.test(r));
      await Zip.extract(zip, P.root, { map: (n) => {
        let m = /^instances\/([a-z0-9-]+)\/files\/(.+[^/])$/.exec(n);
        if (m) return ids.has(m[1]) && allowed(m[2]) ? `instances/${m[1]}/${m[2]}` : null;
        m = /^launcher\/((?:settings-profiles|skins)\/[^/]+|outfits\.json)$/.exec(n);
        return m && !fs.existsSync(path.join(P.root, m[1])) ? m[1] : null;
      } });
      const cos = get('launcher/cosmetics.json');
      if (cos) {
        const t = path.join(P.root, 'cosmetics.json'); let ex = {}; try { ex = JSON.parse(fs.readFileSync(t, 'utf8')); } catch {  }
        const b = JSON.parse((await Zip.read(zip, cos)).toString('utf8')); delete b.owned;
        fs.writeFileSync(t, JSON.stringify({ ...ex, ...b }));
      }
      for (const s of Array.isArray(c.servers) ? c.servers : []) if (s?.address && !cfg.servers.some((y) => y.address === s.address)) cfg.servers.push(s);
      if (c.settings && typeof c.settings === 'object') cfg.settings = { ...cfg.settings, ...c.settings, defaultRam: cfg.settings.defaultRam };
      if (!cfg.profiles.some((y) => y.id === cfg.selectedProfile)) cfg.selectedProfile = cfg.profiles[0]?.id || null;
      S.save();
      const failed = [];
      for (const x of fresh) {
        const e = get(`instances/${x.id}/pack.json`); if (!e) continue;
        try { const r = await Share.syncPack(JSON.parse((await Zip.read(zip, e)).toString('utf8')), x, (d, t, what) => p(Tx`Mods für ${x.name}: ${what}`, d, t)); failed.push(...r.failed); } catch (e2) { failed.push(`${x.name}: ${e2.message}`); }
      }
      return { profiles: fresh.length, failed };
    });
  }
  profileEntries(p) {
    const dir = P.instance(p.id); const out = [];
    const info = { id: p.id, name: p.name, mc: p.mc, loader: p.loader, loaderVersion: p.loaderVersion || null, ram: p.ram, jvmPreset: p.jvmPreset, icon: p.icon, gfxPreset: p.gfxPreset };
    out.push({ name: 'profile.json', data: Buffer.from(JSON.stringify(info, null, 1)) });
    if (p.loader !== 'vanilla') { try { const k = Share.exportPack(p); k.items = k.items.filter((i) => !i.custom); out.push({ name: 'pack.json', data: Buffer.from(JSON.stringify(k)) }); } catch {  } }
    for (const list of Object.values(SP.scan(p))) for (const r of list) out.push({ name: 'files/' + r, file: path.join(dir, r) });
    for (const d of ['resourcepacks', 'shaderpacks']) {
      let l = []; try { l = fs.readdirSync(path.join(dir, d), { withFileTypes: true }); } catch {  }
      for (const e of l) if (e.isFile() && /\.zip$/i.test(e.name)) out.push({ name: `files/${d}/${e.name}`, file: path.join(dir, d, e.name) });
    }
    return out.filter((e) => !/[\\:]/.test(e.name));
  }
  uploadProfile(p) {
    return this.run(p.name, async (pr) => {
      const entries = this.profileEntries(p); const zip = path.join(TMP, 'profile.zip'); let n = 0;
      const total = entries.reduce((a, e) => a + (e.data ? e.data.length : fs.statSync(e.file).size), 0);
      const z = await Zip.create(zip, entries, { cancelled: () => this.cancelled, onBytes: (b) => pr(Tx('Packe ein'), n += b, total) });
      let mods = 0; try { mods = Share.exportPack(p).items.filter((i) => !i.custom).length; } catch {  }
      const r = await this.upload(zip, z.size, ['Profile', clean(p.name), stamp() + '.zip'], { kind: 'profile', profile: p.id, profileName: String(p.name).slice(0, 60), mc: p.mc, loader: p.loader, mods, raw: total, host: os.hostname().slice(0, 40) }, pr);
      await this.prune((f) => f.meta.kind === 'profile' && f.meta.profile === p.id, 2).catch(() => {});
      return r;
    });
  }
  restoreProfile(id, isRunning) {
    return this.run(Tx('Profil'), async (pr) => {
      const zip = await this.download(await this.find(id), pr); const list = await Zip.list(zip); const get = (n) => list.find((e) => e.name === n);
      const pe = get('profile.json'); if (!pe) throw new Error(Tx('Die Sicherung enthält kein Profil.'));
      const x = JSON.parse((await Zip.read(zip, pe)).toString('utf8'));
      if (!x || !/^[a-z0-9][a-z0-9-]{0,60}$/.test(String(x.id)) || typeof x.name !== 'string' || !/^[0-9A-Za-z._-]{2,32}$/.test(String(x.mc)) || !['vanilla', 'fabric', 'quilt', 'forge', 'neoforge', 'horizon'].includes(x.loader)) throw new Error(Tx('Ungültiges Profil in der Sicherung.'));
      if (isRunning?.(x.id)) throw new Error(Tx('Beende zuerst das Spiel.'));
      this.busy.label = x.name;
      const cfg = S.get(); let p = cfg.profiles.find((y) => y.id === x.id); const fresh = !p;
      if (fresh) { p = { id: x.id, name: x.name.slice(0, 40), mc: x.mc, loader: x.loader, loaderVersion: x.loaderVersion || null, ram: Number(x.ram) || cfg.settings?.defaultRam || 4096, jvmPreset: x.jvmPreset || 'performance', icon: x.icon, gfxPreset: x.gfxPreset, javaPath: '', lastPlayed: null, created: Date.now() }; cfg.profiles.push(p); }
      else {
        const old = this.profileEntries(p);
        await Zip.create(path.join(P.root, 'cloud-sicherung', `${clean(p.name)} vor Abgleich ${stamp()}.zip`), old);
        Object.assign(p, { mc: x.mc, loader: x.loader, loaderVersion: x.loaderVersion || p.loaderVersion || null });
      }
      S.save();
      const dir = P.instance(p.id); fs.mkdirSync(dir, { recursive: true });
      const allowed = (r) => Object.values(SP.CATS).some((k) => k.test(r)) || /^(resourcepacks|shaderpacks)\/[^/]+\.zip$/i.test(r);
      let done = 0; const total = list.reduce((a, e) => a + e.usize, 0);
      await Zip.extract(zip, dir, { map: (n) => { const m = /^files\/(.+[^/])$/.exec(n); return m && allowed(m[1]) && !m[1].split('/').includes('..') ? m[1] : null; }, onBytes: (b) => { this.check(); pr(Tx('Entpacke'), done += b, total); } });
      const failed = []; let removed = 0;
      const k = get('pack.json');
      if (k) { const r = await Share.syncPack(JSON.parse((await Zip.read(zip, k)).toString('utf8')), p, (d, t, what) => pr(Tx`Mods: ${what}`, d, t)); failed.push(...r.failed); removed = r.removed; }
      return { id: p.id, name: p.name, fresh, failed, removed };
    });
  }

  async uploadShot(file, meta) {
    const st = await fsp.stat(file);
    if (st.size <= 0 || st.size > SHOT_MAX) throw new Error(Tx('Die Datei ist zu groß.'));
    const ext = path.extname(file).toLowerCase(); const mime = MIME[ext]; if (!mime) throw new Error(Tx('Dieser Dateityp wird nicht unterstützt.'));
    const key = `${meta.profile || 'clip'}/${path.basename(file)}/${Math.round(st.mtimeMs)}`;
    const have = this.load().shots?.[key];
    if (have) { try { return await this.find(have); } catch {  } }
    const r = await this.upload(file, st.size, ['Galerie', clean(meta.profileName || Tx('Clips')), path.basename(file)], { kind: 'shot', mime, name: path.basename(file), ...meta }, () => {});
    (this.load().shots ||= {})[key] = r.id; this.save();
    return { id: r.id };
  }
  shotFile(file, meta) { return this.run(path.basename(file), () => this.uploadShot(file, meta)); }
  share(id, days = 7) { return this.call('share', { method: 'POST', json: { id: Number(id), days } }); }
  unshare(token) { return this.call('unshare', { method: 'POST', json: { token: String(token) } }); }
  shares() { return this.call('shares'); }
  async shareShot(file, meta, days) { const { id } = await this.shotFile(file, meta); return this.share(id, days); }

  shareWorld(profile, name, days = 7) {
    return this.run(name, async (pr) => {
      const r = await this.world(profile, name, pr, { owner: this.hub?.account?.name || '' });
      return this.share(r.id, days);
    });
  }
  async sharedInfo(url) {
    const u = this.sharedUrl(url); u.searchParams.set('action', 'shared_info');
    const r = await fetch(u, { signal: AbortSignal.timeout(20000) }).catch(() => null);
    const j = r ? await r.json().catch(() => null) : null;
    if (!r?.ok || !j) throw err(j?.error || 'net', j?.message || Tx('Der Link ist ungültig oder abgelaufen.'));
    return j;
  }
  sharedUrl(url) {
    let u; try { u = new URL(String(url).trim()); } catch { throw err('link', Tx('Das ist kein gültiger Link.')); }
    const api = new URL(API); const t = u.searchParams.get('t') || '';
    if (u.origin !== api.origin || u.pathname !== api.pathname || !/^[A-Za-z0-9_-]{22,64}$/.test(t)) throw err('link', Tx('Das ist kein AuroraCloud-Link.'));
    const out = new URL(API); out.searchParams.set('action', 'shared'); out.searchParams.set('t', t); return out;
  }
  importSharedWorld(url, profile) {
    return this.run(Tx('Welt'), async (pr) => {
      const info = await this.sharedInfo(url);
      if (info.kind !== 'world') throw new Error(Tx('Dieser Link enthält keine Welt.'));
      const name = String(info.world || '').trim();
      if (!name || ['.', '..'].includes(name) || /[\\/:*?"<>|\0]/.test(name)) throw new Error(Tx('Ungültiger Weltname'));
      this.busy.label = name;
      await fsp.mkdir(TMP, { recursive: true });
      const zip = path.join(TMP, 'shared.zip'); const u = this.sharedUrl(url); u.searchParams.set('dl', '1');
      const r = await fetch(u); if (!r.ok || !r.body) throw new Error(Tx('Der Link ist ungültig oder abgelaufen.'));
      const fh = await fsp.open(zip, 'w'); let got = 0;
      try { for await (const c of r.body) { this.check(); const b = Buffer.from(c); await fh.write(b); got += b.length; if (got > info.size) throw new Error(Tx('Die Datei ist beschädigt.')); pr(Tx('Lade herunter'), got, info.size); } } finally { await fh.close(); }
      if (got !== info.size) throw new Error(Tx('Der Download war unvollständig.'));
      const saves = path.join(P.instance(profile.id), 'saves'); fs.mkdirSync(saves, { recursive: true }); let target = name;
      for (let i = 2; fs.existsSync(path.join(saves, target)); i++) target = `${name} (${info.from || Tx('geteilt')}${i > 2 ? ` ${i - 1}` : ''})`;
      const part = path.join(saves, `.shared-${crypto.randomBytes(4).toString('hex')}`); let done = 0; const total = (await Zip.list(zip)).reduce((a, e) => a + e.usize, 0);
      try {
        await Zip.extract(zip, part, { map: (n) => (n.startsWith(name + '/') ? n.slice(name.length + 1) : null), onBytes: (n) => { this.check(); pr(Tx('Entpacke'), done += n, total); } });
        if (!fs.existsSync(path.join(part, 'level.dat'))) throw new Error(Tx('Die Datei enthält keine Welt.'));
        await fsp.rename(part, path.join(saves, target));
      } catch (e) { await fsp.rm(part, { recursive: true, force: true }).catch(() => {}); throw e; }
      return { name: target, mc: info.mc, loader: info.loader };
    });
  }

  async auto(profile, shots = []) {
    const s = this.settings();
    if (!this.plus() || !this.connected() || this.busy) return null;
    const res = { worlds: 0, data: false, shots: 0 };
    if (s.autoWorlds) res.worlds = (await this.backupWorlds([profile])).count;
    if (s.autoShots && shots.length) {
      await this.run(Tx('Screenshots'), async () => { for (const f of shots.slice(0, 50)) { try { await this.uploadShot(f, { profile: profile.id, profileName: profile.name }); res.shots++; } catch (e) { if (STOP.has(e.code)) break; } } }).catch(() => {});
    }
    if (s.autoData && Date.now() - (this.load().lastData || 0) > 20 * 3600000) { await this.backupData(); res.data = true; }
    return res;
  }
}

module.exports = new Cloud();
