'use strict';
const Tx = require('../../renderer/i18n');
const net = require('net');
const fs = require('fs');
const path = require('path');
const EventEmitter = require('events');

const DEFAULT_URL = 'wss://irgendwas.net/auroraclient/hub';

class Hub extends EventEmitter {
  constructor() {
    super();
    this.url = process.env.AURORA_HUB || DEFAULT_URL;
    this.ws = null;
    this.account = null;
    this.getToken = null;
    this.status = 'offline';
    this.error = '';
    this.verified = false;
    this.data = { friends: [], incoming: [], outgoing: [] };
    this.wantOnline = false;
    this.retry = 0;
    this.timer = null;
    this.ping = null;
    this.gen = 0;
    this.listeners = new Map();
    this.pending = new Map();
    this.tunnels = new Map();
    this.nextRef = 1;
    this.waiters = new Map();
  }

  base() { return this.url.replace(/^ws/, 'http').replace(/\/+$/, ''); }
  fileUrl(id) { return this.base() + '/files/' + id; }

  snapshot() {
    return { status: this.status, error: this.error, verified: this.verified, name: this.account?.name || null, url: this.url, ...this.data,
      joined: [...this.listeners.entries()].map(([k, v]) => ({ key: k, port: v.port })) };
  }
  publish() { this.emit('state', this.snapshot()); }

  start(account, getToken) {
    this.stop(true);
    if (!account) return this.publish();
    this.account = account;
    this.getToken = getToken;
    this.wantOnline = true;
    this.retry = 0;
    this.connect();
  }

  stop(keepData) {
    this.gen++;
    this.wantOnline = false;
    clearTimeout(this.timer);
    clearInterval(this.ping);
    this.closeAllTunnels();
    for (const l of this.listeners.values()) l.server.close();
    this.listeners.clear();
    if (this.ws) { try { this.ws.close(); } catch {  } this.ws = null; }
    this.status = 'offline';
    this.error = '';
    if (!keepData) this.data = { friends: [], incoming: [], outgoing: [] };
    this.publish();
  }

  async connect() {
    const gen = this.gen;
    this.status = 'connecting';
    this.publish();
    let token = null;
    try { token = this.getToken ? await this.getToken() : null; } catch { token = null; }
    if (gen !== this.gen) return;
    let ws;
    try { ws = new WebSocket(this.url); } catch (e) { return this.failed(gen, e.message); }
    ws.binaryType = 'arraybuffer';
    this.ws = ws;
    ws.onopen = () => {
      if (gen !== this.gen) return;
      ws.send(JSON.stringify({ t: 'hello', name: this.account.name, kind: 'launcher', token, version: 'launcher', lang: this.account.lang }));
      this.ping = setInterval(() => { try { ws.send('{"t":"ping"}'); } catch {  } }, 30000);
    };
    ws.onmessage = (ev) => {
      if (gen !== this.gen) return;
      if (typeof ev.data !== 'string') return this.onBinary(Buffer.from(ev.data));
      let m;
      try { m = JSON.parse(ev.data); } catch { return; }
      this.onMessage(m);
    };
    ws.onerror = () => {  };
    ws.onclose = (ev) => {
      clearInterval(this.ping);
      if (gen !== this.gen) return;
      this.closeAllTunnels();
      this.failed(gen, ev.reason || '');
    };
  }

  failed(gen, reason) {
    if (gen !== this.gen) return;
    this.ws = null;
    this.status = reason ? 'error' : 'offline';
    this.error = reason || '';
    this.publish();
    if (!this.wantOnline) return;
    if (reason && /Microsoft|Name|ungültig/i.test(reason)) return;
    this.retry = Math.min(this.retry + 1, 6);
    this.timer = setTimeout(() => this.connect(), Math.min(60000, 2000 * 2 ** this.retry));
  }

  send(obj) {
    if (!this.ws || this.ws.readyState !== 1) throw new Error(Tx('Nicht mit dem Aurora Hub verbunden.'));
    this.ws.send(JSON.stringify(obj));
  }

  onMessage(m) {
    switch (m.t) {
      case 'welcome':
        this.status = 'online'; this.error = ''; this.verified = !!m.verified; this.retry = 0;
        if (this.offered) this.safeSend({ t: 'pack.offer', pack: this.offered });
        if (this.hide !== undefined && this.hide !== !!m.hide) this.safeSend({ t: 'privacy.set', hide: this.hide });
        return this.publish();
      case 'state':
        this.data = { friends: m.friends || [], incoming: m.incoming || [], outgoing: m.outgoing || [], worldOnly: !!m.worldOnly };
        for (const [k, l] of [...this.listeners]) {
          const f = this.data.friends.find((x) => x.name.toLowerCase() === k);
          if (!f || !f.hosting) this.leave(k);
          else void l;
        }
        return this.publish();
      case 'pack.data': return this.resolveWaiter('pack.data:' + m.ref, m.pack);
      case 'web.code': return this.resolveWaiter('web.code', m);
      case 'toast': return this.emit(m.popup ? 'popup' : 'toast', m.text);
      case 'cal.opened': return this.emit('calendar', m);
      case 'coins': this.coins = m; return this.emit('coins', m);
      case 'party.state': return this.emit('party', m);
      case 'party.invite': return this.emit('party-invite', m);
      case 'party.signal': return this.emit('party-signal', m);
      case 'party.go': return this.emit('party-go', m);
      case 'voice.cmd': return this.emit('voice-cmd', m.cmd);
      case 'dm': return this.emit('dm', { with: m.with, message: m.message });
      case 'dm.history': return this.resolveWaiter('dm.history:' + String(m.with).toLowerCase(), m.messages);
      case 'cloud.ticket': return this.resolveWaiter('cloud.ticket:' + m.ref, m);
      case 'discord.token': return this.resolveWaiter('discord.token:' + m.ref, m);
      case 'file.ticket': return this.resolveWaiter('file.ticket:' + m.ref, m.id);
      case 'error': this.error = m.msg || ''; this.emit('toast', m.msg); return this.publish();
      case 'tunnel.opened': {
        const sock = this.pending.get(m.ref);
        if (!sock) return this.safeSend({ t: 'tunnel.close', id: m.id });
        this.pending.delete(m.ref);
        this.tunnels.set(m.id, sock);
        sock.tunnelId = m.id;
        sock.resume();
        return undefined;
      }
      case 'tunnel.error': {
        for (const [ref, sock] of this.pending) { sock.destroy(); this.pending.delete(ref); }
        return this.emit('toast', m.reason || Tx('Beitritt nicht möglich'));
      }
      case 'tunnel.close': {
        const sock = this.tunnels.get(m.id);
        this.tunnels.delete(m.id);
        if (sock) sock.destroy();
        return undefined;
      }
      default: return undefined;
    }
  }

  resolveWaiter(k, v) { const w = this.waiters.get(k); if (w) { this.waiters.delete(k); w(v); } }
  waitFor(k, ms = 8000) {
    return new Promise((resolve, reject) => {
      const t = setTimeout(() => { this.waiters.delete(k); reject(new Error(Tx('Keine Antwort vom Aurora Hub'))); }, ms);
      this.waiters.set(k, (v) => { clearTimeout(t); resolve(v); });
    });
  }

  sendVoice(data) {
    if (!this.ws || this.ws.readyState !== 1) return;
    const hdr = Buffer.from([0xFF, 0xFF, 0xFF, 0xFF]);
    this.ws.send(Buffer.concat([hdr, Buffer.from(data)]));
  }
  voiceState(st) { this.safeSend({ t: 'voice.state', ...st }); }
  party(op, extra = {}) { this.send({ t: 'party.' + op, ...extra }); }

  sendDm(to, text) { this.send({ t: 'dm.send', to, text }); }
  readDm(name) { this.send({ t: 'dm.read', with: name }); }
  async history(name) {
    const w = this.waitFor('dm.history:' + String(name).toLowerCase());
    this.send({ t: 'dm.history', with: name });
    return w;
  }
  offerPack(pack) {
    this.offered = pack || null;
    this.safeSend(pack ? { t: 'pack.offer', pack } : { t: 'pack.clear' });
  }
  async getPack(host) {
    const ref = this.nextRef++;
    const w = this.waitFor('pack.data:' + ref);
    this.send({ t: 'pack.get', host, ref });
    return w;
  }
  async cloudTicket() {
    const ref = this.nextRef++;
    const w = this.waitFor('cloud.ticket:' + ref);
    this.send({ t: 'cloud.ticket', ref });
    const m = await w;
    if (m.error === 'ms') throw new Error(Tx('Dafür musst du mit deinem Microsoft-Konto am Aurora Hub angemeldet sein.'));
    if (!m.ticket) throw new Error(Tx('Die AuroraCloud gibt es nur mit Aurora+.'));
    return m.ticket;
  }
  async discordToken(grant, value) {
    const ref = this.nextRef++;
    const w = this.waitFor('discord.token:' + ref);
    this.send({ t: 'discord.token', ref, grant, value });
    const m = await w;
    if (m.error) throw new Error(m.error === 'nosecret' ? Tx('Der Aurora Hub kann Discord gerade nicht verbinden.') : m.error === 'rate' ? Tx('Zu viele Versuche, bitte kurz warten.') : Tx`Discord hat die Anmeldung abgelehnt: ${m.error}`);
    return m;
  }
  setWorldAccess(names) { this.send({ t: 'world.allow', names: Array.isArray(names) ? names.map(String) : null }); }
  setHide(hide) { this.hide = !!hide; this.safeSend({ t: 'privacy.set', hide: this.hide }); }
  getCoins() { this.safeSend({ t: 'coins.get' }); }
  redeemCode(code) { this.send({ t: 'code.redeem', code }); }
  async webCode() {
    const w = this.waitFor('web.code');
    this.send({ t: 'web.code' });
    return w;
  }
  openDoor(day) { this.send({ t: 'cal.open', day }); }
  claim(id) { this.send({ t: 'coins.claim', id }); }
  buy(k, v) { this.send({ t: 'shop.buy', k, v }); }
  async uploadPackFile(file, sha1) {
    this.packFiles = this.packFiles || new Map();
    const c = this.packFiles.get(sha1);
    if (c && Date.now() - c.ts < 12 * 3600 * 1000) return c.id;
    const size = fs.statSync(file).size;
    const ref = this.nextRef++;
    const w = this.waitFor('file.ticket:' + ref, 15000);
    this.send({ t: 'file.ticket', kind: 'packfile', name: path.basename(file), size, ref });
    const id = await w;
    const r = await fetch(this.fileUrl(id), { method: 'PUT', body: fs.readFileSync(file), headers: { 'Content-Type': 'application/octet-stream' } });
    if (!r.ok) throw new Error(Tx('Upload fehlgeschlagen (HTTP ') + r.status + ')');
    this.packFiles.set(sha1, { id, ts: Date.now() });
    return id;
  }
  sharePack(to, pack) { this.send({ t: 'share.pack', to, pack }); }
  async sendFile(to, kind, file) {
    const size = fs.statSync(file).size;
    const ref = this.nextRef++;
    const w = this.waitFor('file.ticket:' + ref);
    this.send({ t: 'file.ticket', to, kind, name: path.basename(file), size, ref });
    const id = await w;
    const r = await fetch(this.fileUrl(id), { method: 'PUT', body: fs.readFileSync(file), headers: { 'Content-Type': 'application/octet-stream' } });
    if (!r.ok) throw new Error(Tx('Upload fehlgeschlagen (HTTP ') + r.status + ')');
    return id;
  }

  safeSend(o) { try { this.send(o); } catch {  } }

  onBinary(buf) {
    if (buf.length < 4) return;
    if (buf.readUInt32BE(0) === 0xFFFFFFFF) {
      const n = buf[4];
      if (buf.length > 5 + n) this.emit('voice-frame', { name: buf.subarray(5, 5 + n).toString('utf8'), data: buf.subarray(5 + n) });
      return;
    }
    const sock = this.tunnels.get(buf.readUInt32BE(0));
    if (sock && !sock.destroyed) sock.write(buf.subarray(4));
  }

  closeAllTunnels() {
    for (const s of this.tunnels.values()) s.destroy();
    for (const s of this.pending.values()) s.destroy();
    this.tunnels.clear();
    this.pending.clear();
  }

  friend(op, name) {
    this.send({ t: 'friend.' + op, name });
  }

  join(name) {
    const f = this.data.friends.find((x) => x.name.toLowerCase() === String(name).toLowerCase());
    if (!f) throw new Error(Tx('Das ist kein Freund von dir.'));
    if (!f.hosting) throw new Error(Tx`${f.name} hat gerade keine Welt offen.`);
    const k = f.name.toLowerCase();
    const have = this.listeners.get(k);
    if (have) return Promise.resolve({ address: `127.0.0.1:${have.port}`, port: have.port });
    return new Promise((resolve, reject) => {
      const server = net.createServer((sock) => this.accept(f.name, sock));
      server.on('error', reject);
      server.listen(0, '127.0.0.1', () => {
        const port = server.address().port;
        this.listeners.set(k, { server, port });
        this.publish();
        resolve({ address: `127.0.0.1:${port}`, port });
      });
    });
  }

  accept(host, sock) {
    const ref = this.nextRef++;
    sock.pause();
    sock.setNoDelay(true);
    this.pending.set(ref, sock);
    try { this.send({ t: 'tunnel.open', host, ref }); } catch { sock.destroy(); this.pending.delete(ref); return; }
    sock.on('data', (chunk) => {
      if (sock.tunnelId == null || !this.ws) return;
      const hdr = Buffer.alloc(4);
      hdr.writeUInt32BE(sock.tunnelId);
      if (this.ws.bufferedAmount > 8 * 1024 * 1024) return sock.destroy();
      this.ws.send(Buffer.concat([hdr, chunk]));
    });
    const done = () => {
      this.pending.delete(ref);
      if (sock.tunnelId != null) {
        this.tunnels.delete(sock.tunnelId);
        this.safeSend({ t: 'tunnel.close', id: sock.tunnelId });
      }
    };
    sock.on('close', done);
    sock.on('error', () => {});
  }

  leave(name) {
    const k = String(name).toLowerCase();
    const l = this.listeners.get(k);
    if (!l) return;
    l.server.close();
    this.listeners.delete(k);
    this.publish();
  }
}

module.exports = new Hub();
