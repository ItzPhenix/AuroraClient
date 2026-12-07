const Tx = require('../../renderer/i18n');
const { spawn } = require('child_process');
const M = require('./mojang');
const A = require('./accounts');
const Bundled = require('./bundled');
const S = require('./store');
const O = require('./optimize');

function formatEvent(xml) {
  const attr = (n) => (xml.match(new RegExp(`${n}="([^"]*)"`)) || [])[1] || '';
  const cdata = (tag) => (xml.match(new RegExp(`<log4j:${tag}><!\\[CDATA\\[([\\s\\S]*?)\\]\\]></log4j:${tag}>`)) || [])[1] || '';
  const t = new Date(Number(attr('timestamp')) || Date.now()).toTimeString().slice(0, 8);
  let out = `[${t}] [${attr('thread')}/${attr('level')}] ${cdata('Message')}`;
  const thr = cdata('Throwable');
  if (thr) out += '\n' + thr.trimEnd();
  return out;
}

async function launch(profile, account, progress, onLog, server = '') {
  const inst = await M.installGame(profile, progress);
  try { if (!O.readOptions(profile).lang) O.writeOptions(profile, { lang: Tx.lang === 'en' ? 'en_us' : 'de_de' }); } catch {  }
  if (S.get().settings.autoInstallMod !== false) {
    try {
      const names = await Bundled.ensure(profile, progress);
      if (names.length) onLog(Tx`[Aurora] Mod aktiv: ${names.join(', ')}`);
    } catch (e) { onLog(Tx`[Aurora] Aurora-Mod konnte nicht installiert werden: ${e.message}`); }
  }
  progress(Tx('Starte Minecraft'), 1, 1);
  const acc = await A.forLaunch(account);
  try {
    let current = account;
    const bridge = await require('./authbridge').start(async () => { const f = await A.forLaunch(current, true); return { token: f.token, name: f.name, uuid: f.uuid }; }, {
      list: () => ({ current: current.id, accounts: (S.get().accounts || []).map((a) => ({ id: a.id, name: a.name, uuid: a.uuid })) }),
      switchTo: async (id) => {
        const next = (S.get().accounts || []).find((a) => a.id === id);
        if (!next) throw new Error('Konto nicht gefunden');
        const f = await A.forLaunch(next);
        current = next;
        return { token: f.token, name: f.name, uuid: f.uuid, id: next.id };
      },
    });
    acc.authPort = bridge.port; acc.authKey = bridge.key;
  } catch (e) { onLog(Tx`[Aurora] Sitzungs-Brücke nicht verfügbar: ${e.message}`); }
  const { exe, args } = M.buildCommand(profile, acc, inst, server);
  onLog(`[Aurora] Java: ${exe}`);
  onLog(`[Aurora] Version: ${inst.id}, RAM: ${profile.ram} MB, Preset: ${profile.jvmPreset}`);
  const child = spawn(exe, args, { cwd: inst.gameDir, windowsHide: true, detached: true, env: gameEnv() });
  const pipe = (s) => {
    let buf = '';
    let ev = null;
    const feed = (line) => {
      if (ev === null && line.includes('<log4j:Event ')) ev = '';
      if (ev === null) return onLog(line);
      ev += line + '\n';
      if (line.includes('</log4j:Event>')) {
        const text = formatEvent(ev);
        ev = null;
        text.split('\n').forEach((l) => onLog(l));
      }
    };
    s.on('data', (d) => {
      buf += d.toString('utf8');
      const lines = buf.split(/\r?\n/);
      buf = lines.pop();
      lines.forEach(feed);
    });
  };
  pipe(child.stdout);
  pipe(child.stderr);
  child.on('error', (e) => onLog(Tx`[Aurora] Prozessfehler: ${e.message}`));
  return child;
}

function gameEnv() {
  const env = { ...process.env };
  if (process.platform === 'linux' && process.arch === 'arm64') {
    env.MESA_GL_VERSION_OVERRIDE = env.MESA_GL_VERSION_OVERRIDE || '3.3';
    env.MESA_GLSL_VERSION_OVERRIDE = env.MESA_GLSL_VERSION_OVERRIDE || '330';
  }
  return env;
}

module.exports = { launch };
