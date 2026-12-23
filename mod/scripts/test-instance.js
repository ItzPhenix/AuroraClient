const fs = require('fs');
const path = require('path');

const ROOT = path.join(__dirname, '..', '..');
const M = require(path.join(ROOT, 'src', 'core', 'mojang'));
const Mod = require(path.join(ROOT, 'src', 'core', 'modrinth'));
const P = require(path.join(ROOT, 'src', 'core', 'paths'));

const MC = process.env.AURORA_MC || '26.3';

function findJar() {
  if (process.env.AURORA_JAR) return process.env.AURORA_JAR;
  const dir = path.join(__dirname, '..', 'build', 'libs');
  const jar = fs.readdirSync(dir).filter((f) => (f.startsWith(`aurora-boost-${MC}-`) || (MC === '26.3' && /^aurora-boost-[\d.]+\.jar$/.test(f))) && f.endsWith('.jar') && !f.includes('sources'))
    .sort((a, b) => fs.statSync(path.join(dir, b)).mtimeMs - fs.statSync(path.join(dir, a)).mtimeMs)[0];
  if (!jar) throw new Error('Keine gebaute Jar in ' + dir + ' – erst "gradlew build" ausführen');
  return path.join(dir, jar);
}

async function prepare({ withSodium = false, extra = (process.env.AURORA_EXTRA || '').split(',').filter(Boolean), jvm = [], clean = ['mods', 'config', 'logs', 'saves', 'screenshots', 'crash-reports', 'aurora-mods.json', '.mixin.out'] } = {}) {
  const profile = { id: 'smoke-test', name: 'smoke', mc: MC, loader: 'fabric', ram: 3072, jvmPreset: 'performance', jvmArgs: '' };
  const gameDir = P.instance(profile.id);
  if (path.basename(gameDir) !== 'smoke-test') throw new Error('Unerwarteter Instanzpfad ' + gameDir);

  for (const sub of clean.filter((c) => !(process.env.AURORA_KEEP_MODS && (c === 'mods' || c === 'config' || c === 'saves')))) fs.rmSync(path.join(gameDir, sub), { recursive: true, force: true });

  let last = '';
  const progress = (s, d, t) => { const l = `${s} ${d}/${t}`; if (l !== last && (d === t || d % 200 === 0)) console.log('  ›', l); last = l; };
  console.log('Installiere', MC, '+ Fabric');
  const inst = await M.installGame(profile, progress);
  console.log('Java:', inst.java, '| Version-ID:', inst.id);

  const ctx = { seen: new Set(), installed: [], warnings: [] };
  await Mod.installBySlug(profile, 'fabric-api', 'mod', ctx);
  if (withSodium) await Mod.installBySlug(profile, 'sodium', 'mod', ctx);
  for (const slug of extra) await Mod.installBySlug(profile, slug, 'mod', ctx);
  console.log('Modrinth:', ctx.installed.join(', ') || '(schon vorhanden)', ctx.warnings.length ? ctx.warnings : '');

  fs.copyFileSync(findJar(), path.join(gameDir, 'mods', 'aurora-boost-mc26.3.jar'));
  console.log('Mods:', fs.readdirSync(path.join(gameDir, 'mods')).join(', '));

  const { exe, args } = M.buildCommand(profile, { name: 'Tester', uuid: '00000000000000000000000000000000', token: '0', type: 'legacy' }, inst);
  const data = path.join(gameDir, 'aurora-data');
  fs.rmSync(data, { recursive: true, force: true });
  fs.mkdirSync(data, { recursive: true });
  if (process.env.AURORA_COS) {
    const m = fs.readFileSync(path.join(ROOT, 'main.js'), 'utf8');
    const COS = eval('(' + /const COS = (\{[\s\S]*?\n\});/.exec(m)[1] + ')');
    fs.writeFileSync(path.join(data, 'cosmetics.json'), JSON.stringify({ owned: Object.entries(COS).flatMap(([k, l]) => l.filter(Boolean).map((v) => k + ':' + v)) }));
  }
  if (process.env.AURORA_COSFILE) fs.copyFileSync(process.env.AURORA_COSFILE, path.join(data, 'cosmetics.json'));
  const di = args.findIndex((x) => x.startsWith('-Daurora.data='));
  if (di >= 0) args[di] = '-Daurora.data=' + data;
  args.splice(args.indexOf('-Daurora.launcher=1') + 1, 0, ...jvm);
  return { exe, args, gameDir };
}

module.exports = { prepare, MC, findJar };
