const fs = require('fs');
const path = require('path');
const P = require('./paths');
const Mod = require('./modrinth');
const U = require('./util');

function dir() {
  const cands = [process.resourcesPath && path.join(process.resourcesPath, 'bundled-mods'), path.join(__dirname, '..', '..', 'bundled-mods')];
  return cands.find((d) => d && fs.existsSync(path.join(d, 'manifest.json'))) || null;
}

async function ensure(profile, progress = () => {}) {
  if (!['fabric', 'quilt', 'forge'].includes(profile.loader)) return [];
  const d = dir();
  if (!d) return [];
  const manifest = JSON.parse(fs.readFileSync(path.join(d, 'manifest.json'), 'utf8'));
  const modsDir = Mod.dirOf(profile, 'mod');
  const done = [];
  for (const m of manifest.mods || []) {
    if (!m.minecraft.includes(profile.mc) || !m.loaders.includes(profile.loader)) continue;
    const src = path.join(d, m.file);
    if (!fs.existsSync(src)) continue;
    progress('Aurora Boost', 0, 1);
    fs.mkdirSync(modsDir, { recursive: true });
    const prefix = m.file.split('-mc')[0] + '-mc';
    const forgeJar = m.file.startsWith('aurora-boost-forge');
    for (const f of fs.readdirSync(modsDir)) {
      if (!/^aurora-boost(-forge)?-mc/.test(f) || !/\.jar(\.disabled)?$/.test(f) || f === m.file) continue;
      if (f.startsWith('aurora-boost-forge-mc') === forgeJar) fs.unlinkSync(path.join(modsDir, f));
    }
    const dest = path.join(modsDir, m.file);
    if (!fs.existsSync(dest) || (await U.sha1File(dest)) !== (await U.sha1File(src))) fs.copyFileSync(src, dest);
    if (m.loaders.some((l) => l === 'fabric' || l === 'quilt') && profile.loader !== 'forge') {
      try { await Mod.installBySlug(profile, 'fabric-api', 'mod'); } catch {  }
    }
    done.push(m.name);
  }
  return done;
}

module.exports = { ensure, dir };
