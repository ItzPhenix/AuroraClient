const Tx = require('../../renderer/i18n');
const { spawn } = require('child_process');
const M = require('./mojang');
const A = require('./accounts');
const Bundled = require('./bundled');
const S = require('./store');
const O = require('./optimize');

const VIA_MC = ['26.4', '26.4.1'];

function formatEvent(xml) {
  const attr = (n) => (xml.match(new RegExp(`${n}="([^"]*)"`)) || [])[1] || '';
  const cdata = (tag) => (xml.match(new RegExp(`<log4j:${tag}><!\\[CDATA\\[([\\s\\S]*?)\\]\\]></log4j:${tag}>`)) || [])[1] || '';
  const t = new Date(Number(attr('timestamp')) || Date.now()).toTimeString().slice(0, 8);
  let out = `[${t}] [${attr('thread')}/${attr('level')}] ${cdata('Message')}`;
  const thr = cdata('Throwable');
  if (thr) out += '\n' + thr.trimEnd();
  return out;
}

async function launch(profile, account, progress, onLog, server = '', world = '', pure = false) {
  if (profile.loader === 'horizon') return require('./horizon').launch(profile, account, progress, onLog, server, world);
  const inst = await M.installGame(profile, progress);
  try { if (!O.readOptions(profile).lang) O.writeOptions(profile, { lang: Tx.lang === 'en' ? 'en_us' : 'de_de' }); } catch {  }
  if (profile.autoPerf && ['fabric', 'quilt'].includes(profile.loader) && S.get().settings.autoPerf !== false) {
    onLog(Tx('[Aurora] Neues Profil: Performance-Mods werden einmalig installiert …'));
    try {
      const res = await O.applyPreset(profile, { mods: 'balanced', options: null }, (slug, st) => { if (st === 'busy') progress(Tx`Performance: ${slug}`, 0, 1); });
      const ok = res.filter((r) => r.ok).map((r) => r.slug);
      onLog(Tx`[Aurora] Performance-Mods: ${ok.join(', ') || '-'}`);
      delete profile.autoPerf;
      S.save();
    } catch (e) { onLog(Tx`[Aurora] Performance-Mods übersprungen: ${e.message}`); }
  }
  if (!pure && ['fabric', 'quilt'].includes(profile.loader) && VIA_MC.includes(profile.mc) && !profile.viaDone && S.get().settings.autoVia !== false && Date.now() - (profile.viaCheck || 0) > 6 * 3600000) {
    profile.viaCheck = Date.now();
    S.save();
    try {
      progress(Tx('Prüfe ViaFabricPlus'), 0, 1);
      await require('./modrinth').installProject(profile, 'viafabricplus', 'mod', null, true);
      profile.viaDone = true;
      S.save();
      onLog(Tx('[Aurora] ViaFabricPlus installiert: ältere Server (z. B. 26.3) sind jetzt erreichbar.'));
    } catch {  }
  }
  if (!pure && S.get().settings.autoInstallMod !== false) {
    try {
      const names = await Bundled.ensure(profile, progress);
      if (names.length) onLog(Tx`[Aurora] Mod aktiv: ${names.join(', ')}`);
    } catch (e) { onLog(Tx`[Aurora] Aurora-Mod konnte nicht installiert werden: ${e.message}`); }
  }
  progress(Tx('Starte Minecraft'), 1, 1);
  const acc = await A.forLaunch(account);
  const restartReq = { want: false };
  let bridgeKey = '';
  try {
    let current = account;
    const bridge = await require('./authbridge').start(async () => { const f = await A.forLaunch(current, true); return { token: f.token, name: f.name, uuid: f.uuid }; }, {
      restart: (b) => { restartReq.want = true; restartReq.world = typeof b.world === 'string' ? b.world.slice(0, 200) : ''; restartReq.server = typeof b.server === 'string' ? b.server.slice(0, 200) : ''; onLog(Tx('[Aurora] Neustart angefordert, das Spiel startet gleich wieder.')); return { ok: true }; },
      list: () => ({ current: current.id, accounts: (S.get().accounts || []).map((a) => ({ id: a.id, name: a.name, uuid: a.uuid })) }),
      switchTo: async (id) => {
        const next = (S.get().accounts || []).find((a) => a.id === id);
        if (!next) throw new Error('Konto nicht gefunden');
        const f = await A.forLaunch(next);
        current = next;
        return { token: f.token, name: f.name, uuid: f.uuid, id: next.id };
      },
    });
    acc.authPort = bridge.port; acc.authKey = bridge.key; bridgeKey = bridge.key;
  } catch (e) { onLog(Tx`[Aurora] Sitzungs-Brücke nicht verfügbar: ${e.message}`); }
  const { exe, args } = M.buildCommand(profile, acc, inst, server, world);
  onLog(`[Aurora] Java${inst.javaMajor ? ' ' + inst.javaMajor : ''}: ${exe}${inst.javaMajor && M.bestJava(inst.v, profile).why === 'auto' ? Tx(' (automatisch gewählt, schnellste passende Version)') : ''}`);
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
    s.setEncoding('utf8');
    s.on('data', (d) => {
      buf += d;
      const lines = buf.split(/\r?\n/);
      buf = lines.pop();
      lines.forEach(feed);
    });
    s.on('end', () => { if (buf) feed(buf); buf = ''; });
  };
  pipe(child.stdout);
  pipe(child.stderr);
  child.on('error', (e) => onLog(Tx`[Aurora] Prozessfehler: ${e.message}`));
  try {
    await new Promise((res, rej) => { child.once('spawn', res); child.once('error', rej); });
  } catch (e) {
    if (bridgeKey) require('./authbridge').end(bridgeKey);
    throw new Error(Tx`Das Spiel konnte nicht gestartet werden: ${e.message}`);
  }
  child.on('exit', () => { if (bridgeKey) require('./authbridge').end(bridgeKey); });
  child.restartReq = restartReq;
  child.javaAuto = !!inst.javaMajor && M.bestJava(inst.v, profile).why === 'auto';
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
