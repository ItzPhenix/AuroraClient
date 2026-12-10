'use strict';
const net = require('net');
const crypto = require('crypto');

const OP = { HANDSHAKE: 0, FRAME: 1, CLOSE: 2, PING: 3, PONG: 4 };

function pipePath(i) {
  if (process.platform === 'win32') return String.fromCharCode(92, 92) + '?' + String.fromCharCode(92) + 'pipe' + String.fromCharCode(92) + 'discord-ipc-' + i;
  const base = process.env.XDG_RUNTIME_DIR || process.env.TMPDIR || process.env.TMP || process.env.TEMP || '/tmp';
  return `${base.replace(/\/$/, '')}/discord-ipc-${i}`;
}

class Discord {
  constructor() {
    this.clientId = '';
    this.sock = null;
    this.ready = false;
    this.activity = null;
    this.timer = null;
    this.buf = Buffer.alloc(0);
    this.gen = 0;
    this.enabled = false;
    this.pending = new Map();
    this.voice = { channel: null, channelId: null, members: new Map() };
    this.auth = null;
    this.authed = false;
    this.voiceSubs = [];
  }

  start(clientId) {
    this.stop();
    if (!clientId) return;
    this.clientId = String(clientId);
    this.enabled = true;
    this.connect();
    this.timer = setInterval(() => { if (!this.sock && this.enabled) this.connect(); }, 15000);
  }

  stop() {
    this.enabled = false;
    clearInterval(this.timer);
    this.gen++;
    if (this.sock) { try { this.send(OP.CLOSE, {}); } catch {  } try { this.sock.destroy(); } catch {  } }
    this.sock = null;
    this.ready = false;
  }

  setActivity(a) {
    this.activity = a;
    if (this.ready) this.pushActivity();
  }

  connect(i = 0) {
    if (i > 9 || !this.enabled) return;
    const gen = this.gen;
    const sock = net.createConnection(pipePath(i));
    let opened = false;
    sock.on('connect', () => {
      opened = true;
      if (gen !== this.gen) return sock.destroy();
      this.authed = false;
      this.sock = sock;
      this.buf = Buffer.alloc(0);
      this.send(OP.HANDSHAKE, { v: 1, client_id: this.clientId });
    });
    sock.on('data', (d) => this.onData(d));
    sock.on('error', () => { if (!opened) this.connect(i + 1); });
    sock.on('close', () => { if (this.sock === sock) { this.sock = null; this.ready = false; this.authed = false; this.clearVoice(); } });
  }

  send(op, data) {
    if (!this.sock) return;
    const json = Buffer.from(JSON.stringify(data));
    const head = Buffer.alloc(8);
    head.writeUInt32LE(op, 0);
    head.writeUInt32LE(json.length, 4);
    this.sock.write(Buffer.concat([head, json]));
  }

  onData(d) {
    this.buf = Buffer.concat([this.buf, d]);
    while (this.buf.length >= 8) {
      const op = this.buf.readUInt32LE(0);
      const len = this.buf.readUInt32LE(4);
      if (this.buf.length < 8 + len) return;
      let msg = {};
      try { msg = JSON.parse(this.buf.subarray(8, 8 + len).toString()); } catch {  }
      this.buf = this.buf.subarray(8 + len);
      if (op === OP.PING) this.send(OP.PONG, msg);
      else if (op === OP.CLOSE) { try { this.sock.destroy(); } catch {  } this.sock = null; this.ready = false; }
      else if (msg.evt === 'READY') { this.ready = true; this.authed = false; this.pushActivity(); this.startVoice().catch(() => {}); }
      else if (msg.nonce && this.pending.has(msg.nonce)) {
        const p = this.pending.get(msg.nonce);
        this.pending.delete(msg.nonce);
        if (msg.evt === 'ERROR') p.reject(new Error(msg.data?.message || 'Discord-Fehler'));
        else p.resolve(msg.data);
      } else if (msg.cmd === 'DISPATCH') this.onEvent(msg.evt, msg.data || {});
    }
  }

  request(cmd, args = {}, evt) {
    if (!this.sock) return Promise.reject(new Error('Discord läuft nicht'));
    const nonce = crypto.randomUUID();
    return new Promise((resolve, reject) => {
      this.pending.set(nonce, { resolve, reject });
      setTimeout(() => { if (this.pending.delete(nonce)) reject(new Error('Discord antwortet nicht')); }, cmd === 'AUTHORIZE' ? 120000 : 8000);
      this.send(OP.FRAME, evt ? { cmd, args, evt, nonce } : { cmd, args, nonce });
    });
  }

  setVoiceAuth(auth) {
    this.auth = auth;
    if (this.ready && auth) this.startVoice().catch(() => {});
    if (!auth) this.clearVoice();
  }

  async authorize() {
    if (!this.ready) throw new Error('Discord läuft nicht oder ist nicht verbunden');
    const d = await this.request('AUTHORIZE', { client_id: this.clientId, scopes: ['rpc', 'rpc.voice.read'] });
    return d.code;
  }

  async startVoice() {
    if (!this.auth || !this.auth.getToken || this.authed) return;
    const token = await this.auth.getToken();
    if (!token) return;
    await this.request('AUTHENTICATE', { access_token: token });
    this.authed = true;
    await this.request('SUBSCRIBE', {}, 'VOICE_CHANNEL_SELECT');
    const ch = await this.request('GET_SELECTED_VOICE_CHANNEL', {});
    await this.setChannel(ch);
  }

  clearVoice() {
    this.voice = { channel: null, channelId: null, members: new Map() };
  }

  member(vs) {
    const u = vs.user || {};
    const st = vs.voice_state || {};
    return { id: u.id, name: vs.nick || u.global_name || u.username || '?', avatar: u.avatar ? `https://cdn.discordapp.com/avatars/${u.id}/${u.avatar}.png?size=64` : '', mute: !!(st.mute || st.self_mute || st.suppress), deaf: !!(st.deaf || st.self_deaf), speaking: false };
  }

  async setChannel(ch) {
    for (const [evt, args] of this.voiceSubs) this.request('UNSUBSCRIBE', args, evt).catch(() => {});
    this.voiceSubs = [];
    this.clearVoice();
    if (!ch || !ch.id) return;
    this.voice.channel = ch.name || '';
    this.voice.channelId = ch.id;
    for (const vs of ch.voice_states || []) { const m = this.member(vs); if (m.id) this.voice.members.set(m.id, m); }
    for (const evt of ['VOICE_STATE_CREATE', 'VOICE_STATE_UPDATE', 'VOICE_STATE_DELETE', 'SPEAKING_START', 'SPEAKING_STOP']) {
      const args = { channel_id: ch.id };
      this.voiceSubs.push([evt, args]);
      this.request('SUBSCRIBE', args, evt).catch(() => {});
    }
  }

  onEvent(evt, d) {
    if (evt === 'VOICE_CHANNEL_SELECT') {
      if (!d.channel_id) { this.setChannel(null); return; }
      this.request('GET_CHANNEL', { channel_id: d.channel_id }).then((ch) => this.setChannel(ch)).catch(() => {});
      return;
    }
    if (evt === 'VOICE_STATE_CREATE' || evt === 'VOICE_STATE_UPDATE') {
      const m = this.member(d);
      if (!m.id) return;
      const old = this.voice.members.get(m.id);
      if (old) { m.speaking = old.speaking; if (!m.avatar) m.avatar = old.avatar; if (m.name === '?') m.name = old.name; }
      this.voice.members.set(m.id, m);
    } else if (evt === 'VOICE_STATE_DELETE') {
      if (d.user?.id) this.voice.members.delete(d.user.id);
    } else if (evt === 'SPEAKING_START' || evt === 'SPEAKING_STOP') {
      const m = this.voice.members.get(d.user_id);
      if (m) m.speaking = evt === 'SPEAKING_START';
    }
  }

  voiceState() {
    return { connected: this.authed, channel: this.voice.channel, members: [...this.voice.members.values()] };
  }

  pushActivity() {
    const a = this.activity;
    const activity = a ? {
      details: a.details, state: a.state,
      timestamps: a.start ? { start: Math.floor(a.start / 1000) } : undefined,
      assets: { large_image: a.large || 'logo', large_text: a.largeText || 'Aurora Client' },
      buttons: a.buttons,
    } : null;
    this.send(OP.FRAME, { cmd: 'SET_ACTIVITY', args: { pid: process.pid, activity }, nonce: crypto.randomUUID() });
  }
}

module.exports = new Discord();
