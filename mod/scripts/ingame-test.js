const fs = require('fs');
const path = require('path');
const { spawn, execFileSync } = require('child_process');

const { prepare } = require('./test-instance');

const withSodium = process.argv.includes('--sodium');
const TIMEOUT_MS = 6 * 60 * 1000;

const HOOKS = {
  'net/minecraft/client/Minecraft': ['aurora$brandTitle', 'aurora$frame'],
  'com/mojang/blaze3d/platform/FramerateLimitTracker': ['aurora$limit'],
  'net/minecraft/client/renderer/Lightmap': ['aurora$fullbrightStart', 'aurora$fullbrightEnd'],
  'net/minecraft/client/Camera': ['aurora$zoom'],
  'net/minecraft/client/MouseHandler': ['aurora$zoomScroll', 'aurora$cps', 'aurora$zoomSensX', 'aurora$zoomSensY'],
  'net/minecraft/client/renderer/entity/EntityRenderer': ['aurora$distanceLimit', 'aurora$badge'],
  'net/minecraft/client/gui/components/PlayerTabOverlay': ['aurora$badge'],
  'net/minecraft/client/particle/ParticleEngine': ['aurora$limit'],
  'net/minecraft/client/renderer/SkyRenderer': ['aurora$hideSky', 'aurora$hideStars'],
  'net/minecraft/client/renderer/WeatherEffectRenderer': ['aurora$hideWeather'],
  'net/minecraft/client/renderer/ScreenEffectRenderer': ['aurora$water', 'aurora$fire'],
  'net/minecraft/client/gui/components/ChatComponent': ['aurora$decorate'],
};
const OFFLINE_NOISE = /(authlib|realms|MinecraftClientHttpException|SignedJWT|Telemetry|UnknownHost|YggdrasilServicesKeyInfo)/i;
function unexpectedExceptions(log) {
  return log.split(String.fromCharCode(10)).filter((l) => /Exception/.test(l) && !OFFLINE_NOISE.test(l));
}

function injectionChecks(gameDir) {
  const javap = path.join(__dirname, '..', '.tools', 'jdk', 'bin', process.platform === 'win32' ? 'javap.exe' : 'javap');
  const base = path.join(gameDir, '.mixin.out', 'class');
  const res = [];
  for (const [cls, hooks] of Object.entries(HOOKS)) {
    const file = path.join(base, cls + '.class');
    const short = cls.split('/').pop();
    if (!fs.existsSync(file)) { res.push([`Injektion ${short} (Klasse nicht exportiert)`, false]); continue; }
    const code = execFileSync(javap, ['-c', '-p', file], { encoding: 'utf8', maxBuffer: 64 << 20 });
    for (const h of hooks) {
      const calls = code.split(String.fromCharCode(10)).filter((l) => /invoke(static|virtual|special|interface)/.test(l) && l.includes(h)).length;
      res.push([`Injektion ${short}.${h} (${calls}x aufgerufen)`, calls > 0]);
    }
  }
  return res;
}

(async () => {
  const extra = ['-Daurora.boost.selftest=true', '-Dmixin.debug.countInjections=true', '-Dmixin.debug.export=true'];
  const { exe, args, gameDir } = await prepare({ withSodium, jvm: extra });

  const outDir = path.join(__dirname, '..', 'test-logs');
  fs.mkdirSync(outDir, { recursive: true });
  const logFile = path.join(outDir, `ingame${withSodium ? '-sodium' : ''}.log`);
  const out = fs.createWriteStream(logFile);
  const child = spawn(exe, args, { cwd: gameDir, windowsHide: false });
  const onData = (d) => {
    out.write(d);
    for (const l of d.toString().split(/\r?\n/)) {
      if (/SELFTEST|Aurora|aurora_boost|Exception|ERROR|Mixin|FATAL/.test(l)) console.log('  [mc]', l.slice(0, 220));
    }
  };
  child.stdout.on('data', onData);
  child.stderr.on('data', onData);
  const timer = setTimeout(() => { console.log('TIMEOUT – beende Minecraft'); child.kill(); }, TIMEOUT_MS);

  child.on('exit', (code) => {
    clearTimeout(timer);
    out.end();
    const latest = path.join(gameDir, 'logs', 'latest.log');
    const log = fs.existsSync(latest) ? fs.readFileSync(latest, 'utf8') : fs.readFileSync(logFile, 'utf8');
    fs.writeFileSync(path.join(outDir, `latest${withSodium ? '-sodium' : ''}.log`), log);
    const checks = [
      ['Mod-Liste enthält aurora_boost', /- aurora_boost \d/.test(log)],
      ['Init-Log "Aurora Boost … geladen"', /Aurora Boost \S+ geladen/.test(log)],
      ['Hauptmenü erreicht', /SELFTEST title-screen erreicht/.test(log)],
      ['Fenstertitel enthält "Aurora Client"', /Fenstertitel='[^']*Aurora Client/.test(log)],
      ['Aurora-Menü: alle 4 Tabs', ['PERFORMANCE', 'HUD', 'COMFORT', 'ABOUT'].every((t) => new RegExp(`menu offen, tab=${t} frames=[1-9]`).test(log))],
      ['HUD-Editor geöffnet', /SELFTEST hud-editor offen: true/.test(log)],
      ['Testwelt betreten', /SELFTEST welt betreten/.test(log)],
      ['HUD gerendert', /SELFTEST hud frames=[1-9]/.test(log)],
      ['10 HUD-Elemente sichtbar (inkl. Rüstung/Effekte im Spiel), Status ohne aktive Schalter ausgeblendet',
        (log.match(/SELFTEST hud-element \w+ sichtbar=true groesse=[1-9]/g) || []).length === 10 && /hud-element status sichtbar=false/.test(log)],
      ['Status-HUD bei Zoom/Fullbright sichtbar', /status-hud bei zoom\/fullbright sichtbar=true/.test(log)],
      ['Zoom aktiv (Faktor > 1)', /SELFTEST zoom aktiv, faktor=([2-9]|1\.[1-9])/.test(log)],
      ['Preset angewendet', /SELFTEST preset BALANCED: renderDistance \d+ -> 10/.test(log)],
      ['Menü im Spiel', /SELFTEST menu ingame offen: true/.test(log)],
      ['Todespunkt im Chat', /\[CHAT\].*(Todespunkt|Death point)/.test(log)],
      ['Chat-Zeitstempel', /\[CHAT\] \[\d\d:\d\d\]/.test(log)],
      ['Selbsttest komplett', /SELFTEST DONE/.test(log)],
      ['keine Mixin-Fehler', !/(Mixin apply.*failed|InvalidMixinException|InjectionError|MixinTransformerError|Critical injection failure)/i.test(log)],
      ['keine nicht erfüllten Injektionen', !/(expected \d+ but|Injection count|did not find|Unable to locate)/i.test(log)],
      ['keine Exceptions (außer Offline-Auth/Realms)', unexpectedExceptions(log).length === 0],
      ['kein Aurora-Code in Fehlern/Stacktraces', !/(\tat .*net\.aurora\.boost|WARN\]: HUD-Element|SELFTEST FAIL)/.test(log)],
      ['kein Absturz', !fs.existsSync(path.join(gameDir, 'crash-reports')) || fs.readdirSync(path.join(gameDir, 'crash-reports')).length === 0],
    ];
    const unexpected = unexpectedExceptions(log);
    if (unexpected.length) console.log('Unerwartete Exceptions:\n  ' + unexpected.slice(0, 10).join('\n  '));
    checks.push(...injectionChecks(gameDir));
    console.log('\n===== Ergebnis' + (withSodium ? ' (mit Sodium)' : '') + ' =====');
    let ok = true;
    for (const [name, pass] of checks) { console.log(pass ? '  ✔' : '  ✘', name); ok = ok && pass; }
    const shots = path.join(gameDir, 'screenshots');
    if (fs.existsSync(shots)) {
      for (const f of fs.readdirSync(shots)) fs.copyFileSync(path.join(shots, f), path.join(outDir, (withSodium ? 'sodium_' : '') + f));
      console.log('Screenshots:', fs.readdirSync(shots).join(', '));
    }
    console.log('Exit-Code', code, '| Log:', path.join(outDir, `latest${withSodium ? '-sodium' : ''}.log`));
    console.log(ok ? 'INGAME-OK' : 'INGAME-FAIL');
    process.exit(ok ? 0 : 1);
  });
})().catch((e) => { console.error('FEHLER', e); process.exit(1); });
