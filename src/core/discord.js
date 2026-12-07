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
      this.sock = sock;
      this.buf = Buffer.alloc(0);
      this.send(OP.HANDSHAKE, { v: 1, client_id: this.clientId });
    });
    sock.on('data', (d) => this.onData(d));
    sock.on('error', () => { if (!opened) this.connect(i + 1); });
    sock.on('close', () => { if (this.sock === sock) { this.sock = null; this.ready = false; } });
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
      else if (msg.evt === 'READY') { this.ready = true; this.pushActivity(); }
    }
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
