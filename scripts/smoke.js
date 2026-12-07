const { spawn } = require('child_process');
const M = require('../src/core/mojang');
const Mod = require('../src/core/modrinth');
const O = require('../src/core/optimize');

(async () => {
  const man = await M.getManifest();
  const mc = process.argv[2] || man.latest.release;
  const profile = { id: 'smoke-test', name: 'smoke', mc, loader: 'fabric', ram: 2048, jvmPreset: 'performance', jvmArgs: '' };
  let last = '';
  const progress = (s, d, t) => { const l = `${s} ${d}/${t}`; if (l !== last && (d === t || d % 100 === 0)) console.log('  ›', l); last = l; };
  console.log('Installiere', mc);
  const inst = await M.installGame(profile, progress);
  console.log('Java:', inst.java, '| Version-ID:', inst.id);

  const ctx = { seen: new Set(), installed: [], warnings: [] };
  await Mod.installBySlug(profile, 'sodium', 'mod', ctx);
  console.log('Mods:', ctx.installed.join(', '), ctx.warnings);
  O.writeOptions(profile, O.OPTIONS.balanced);

  const { exe, args } = M.buildCommand(profile, { name: 'Tester', uuid: '00000000000000000000000000000000', token: '0', type: 'legacy' }, inst);
  const child = spawn(exe, args, { cwd: inst.gameDir, windowsHide: true });
  let ok = false;
  const onData = (d) => {
    for (const l of d.toString().split(/\r?\n/)) {
      if (!l) continue;
      console.log('  [mc]', l.slice(0, 160));
      if (/Backend library: LWJGL|Reloading ResourceManager|Setting user/.test(l)) ok = true;
    }
  };
  child.stdout.on('data', onData);
  child.stderr.on('data', onData);
  child.on('exit', (c) => { console.log('exit', c, ok ? 'GAME-OK' : 'GAME-FAIL'); process.exit(ok ? 0 : 1); });
  setTimeout(() => { console.log(ok ? 'GAME-OK (beende)' : 'GAME-FAIL (Timeout)'); child.kill(); }, 90000);
})().catch((e) => { console.error('FEHLER', e); process.exit(1); });
