const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const os = require('os');
const P = require('./paths');
const Mod = require('./modrinth');

const BALANCED = ['sodium', 'lithium', 'ferrite-core', 'immediatelyfast', 'entityculling', 'modernfix', 'dynamic-fps', 'moreculling', 'badoptimizations', 'krypton', 'scalablelux', 'fastquit', 'debugify'];
const MODS = {
  none: [],
  balanced: BALANCED,
  max: [...BALANCED, 'sodium-extra', 'reeses-sodium-options', 'noisium', 'c2me-fabric', 'vmp-fabric', 'clumps', 'ksyxis', 'alternate-current'],
};

const OPTIONS = {
  low: { renderDistance: 6, simulationDistance: 5, maxFps: 260, enableVsync: false, graphicsMode: 0, particles: 2, entityShadows: false, biomeBlendRadius: 0, mipmapLevels: 0, renderClouds: '"false"', entityDistanceScaling: 0.5,
    prioritizeChunkUpdates: 0, chunkSectionFadeInTime: 0.0, ao: false, cutoutLeaves: false, improvedTransparency: false, weatherRadius: 3, maxAnisotropyBit: 0, menuBackgroundBlurriness: 0 },
  balanced: { renderDistance: 12, simulationDistance: 8, maxFps: 260, enableVsync: false, graphicsMode: 0, particles: 1, entityShadows: false, biomeBlendRadius: 1, mipmapLevels: 2, renderClouds: '"fast"', entityDistanceScaling: 0.75,
    prioritizeChunkUpdates: 0, chunkSectionFadeInTime: 0.25, ao: true, cutoutLeaves: true, improvedTransparency: false, weatherRadius: 5, maxAnisotropyBit: 1, menuBackgroundBlurriness: 5 },
  quality: { renderDistance: 18, simulationDistance: 12, maxFps: 144, enableVsync: true, graphicsMode: 1, particles: 0, entityShadows: true, biomeBlendRadius: 3, mipmapLevels: 4, renderClouds: '"true"', entityDistanceScaling: 1,
    prioritizeChunkUpdates: 1, chunkSectionFadeInTime: 0.75, ao: true, cutoutLeaves: true, improvedTransparency: false, weatherRadius: 10, maxAnisotropyBit: 1, menuBackgroundBlurriness: 5 },
};

const GAME_PRESET = { low: 'max_fps', balanced: 'balanced', quality: 'quality' };

function markPreset(profile, options, card) {
  const id = options && GAME_PRESET[options];
  if (id) profile.gfxPreset = { id, at: Date.now(), card: card || (options === 'low' ? 'max' : options === 'balanced' ? 'balanced' : '') };
  else delete profile.gfxPreset;
}

const optFile = (profile) => path.join(P.instance(profile.id), 'options.txt');

function readOptions(profile) {
  const out = {};
  try {
    for (const line of fs.readFileSync(optFile(profile), 'utf8').split(/\r?\n/)) {
      const i = line.indexOf(':');
      if (i > 0) out[line.slice(0, i)] = line.slice(i + 1);
    }
  } catch {  }
  return out;
}

function writeOptions(profile, patch) {
  const f = optFile(profile);
  fs.mkdirSync(path.dirname(f), { recursive: true });
  let lines = [];
  try { lines = fs.readFileSync(f, 'utf8').split(/\r?\n/).filter((l) => l.length); } catch {  }
  for (const [k, v] of Object.entries(patch)) {
    const line = `${k}:${v}`;
    const i = lines.findIndex((l) => l.startsWith(k + ':'));
    if (i >= 0) lines[i] = line; else lines.push(line);
  }
  fs.writeFileSync(f, lines.join('\n') + '\n');
}

function recommendedRam() {
  const gb = os.totalmem() / 2 ** 30;
  if (gb <= 6) return 2048;
  if (gb <= 10) return 3072;
  if (gb <= 18) return 4096;
  return 6144;
}

async function applyPreset(profile, { mods = 'balanced', options = 'balanced', jvm = true }, report) {
  const results = [];
  if (mods !== 'none') {
    if (profile.loader === 'vanilla') throw new Error(Tx('Für Performance-Mods braucht das Profil Fabric oder Quilt.'));
    const ctx = { seen: new Set(), installed: [], warnings: [] };
    for (const slug of MODS[mods]) {
      report(slug, 'busy');
      try {
        await Mod.installBySlug(profile, slug, 'mod', ctx);
        results.push({ slug, ok: true });
        report(slug, 'ok');
      } catch (e) {
        results.push({ slug, ok: false, error: e.message });
        report(slug, 'skip', e.message);
      }
    }
  }
  if (options && OPTIONS[options]) writeOptions(profile, OPTIONS[options]);
  return results;
}

module.exports = { MODS, OPTIONS, markPreset, readOptions, writeOptions, applyPreset, recommendedRam };
