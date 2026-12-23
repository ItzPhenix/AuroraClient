'use strict';
const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const Nbt = require('./nbt');
const Extras = require('./extras');
const P = require('./paths');

const LIMIT = 32 * 1024 * 1024;
const MODES = ['survival', 'creative', 'adventure', 'spectator'];
const LEVELS = ['peaceful', 'easy', 'normal', 'hard'];

const load = (f) => { try { if (fs.statSync(f).size > LIMIT) return null; return Nbt.parse(fs.readFileSync(f)); } catch { return null; } };
const json = (f) => { try { if (fs.statSync(f).size > LIMIT) return null; return JSON.parse(fs.readFileSync(f, 'utf8')); } catch { return null; } };
const files = (dir, ext) => { try { return fs.readdirSync(dir).filter((f) => f.endsWith(ext)); } catch { return []; } };
const num = (v) => (typeof v === 'bigint' ? Number(v) : typeof v === 'number' && Number.isFinite(v) ? v : null);
const bool = (v) => v === true || v === 'true' || (typeof v === 'number' && v !== 0);
const clean = (s) => (typeof s === 'string' ? s.replace(/§./g, '').slice(0, 120) : '');
const short = (s) => String(s || '').replace(/^minecraft:/, '');
const pos = (a) => (Array.isArray(a) && a.length === 3 && a.every((v) => num(v) !== null) ? a.map((v) => Math.floor(num(v))) : null);
const uuid = (a) => { if (!Array.isArray(a) || a.length !== 4) return ''; const h = a.map((v) => (v >>> 0).toString(16).padStart(8, '0')).join(''); return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`; };
const DIMS = { '-1': 'the_nether', 0: 'overworld', 1: 'the_end' };
const dim = (d) => (typeof d === 'number' ? DIMS[d] || String(d) : short(d));

function readStats(f) {
  const j = json(f); if (!j) return null;
  const s = j.stats || {}; const c = s['minecraft:custom'] || {};
  const get = (k) => num(c['minecraft:' + k]) ?? 0;
  const sum = (o) => Object.values(o || {}).reduce((a, v) => a + (num(v) || 0), 0);
  return {
    time: (get('play_time') || get('play_one_minute')) * 50, deaths: get('deaths'), kills: get('mob_kills'), mined: sum(s['minecraft:mined']),
    walked: Object.entries(c).reduce((a, [k, v]) => a + (/^minecraft:(?!fall_).*_one_cm$/.test(k) ? num(v) || 0 : 0), 0) / 100,
  };
}
function readAdvancements(f) {
  const j = json(f); if (!j) return 0;
  return Object.entries(j).filter(([k, v]) => v && v.done === true && !/:recipes\//.test(k)).length;
}

function detail(profile, name) {
  if (typeof name !== 'string' || name !== path.basename(name) || /^\.+$/.test(name)) throw new Error(Tx('Ungültiger Weltname'));
  const dir = path.join(P.instance(profile.id), 'saves', name);
  if (!fs.existsSync(path.join(dir, 'level.dat'))) throw new Error(Tx('Welt nicht gefunden'));
  const base = Extras.worlds(profile.id).find((w) => w.name === name) || { name, size: 0, mtime: 0, icon: null };
  const out = { ...base, pid: profile.id, title: name, readable: false, backups: Extras.backups(profile.id).filter((b) => b.file.replace(/__[^_]*\.zip$/, '') === name) };
  let d = load(path.join(dir, 'level.dat'))?.Data;
  if (!d) { d = load(path.join(dir, 'level.dat_old'))?.Data; out.old = !!d; }
  if (!d) return out;
  const data = (n) => load(path.join(dir, 'data', 'minecraft', n + '.dat'))?.data;
  const gen = d.WorldGenSettings || data('world_gen_settings') || {};
  const rules = d.GameRules || data('game_rules') || {};
  const clock = data('world_clocks')?.['minecraft:overworld']; const weather = d.raining === undefined ? data('weather') || {} : d;
  const diff = d.difficulty_settings || {};
  const over = gen.dimensions?.['minecraft:overworld']?.generator || {};
  const kind = short(over.type) === 'flat' ? 'flat' : short(over.type) === 'debug' ? 'debug' : ['amplified', 'large_biomes'].includes(short(over.settings)) ? short(over.settings) : over.type ? 'normal' : '';
  const seed = gen.seed ?? d.RandomSeed;
  const day = num(clock?.total_ticks) ?? num(d.DayTime) ?? num(d.Time);
  const dragon = d.DragonFight || load(path.join(dir, 'dimensions/minecraft/the_end/data/minecraft/ender_dragon_fight.dat'))?.data || {};
  const nu = fs.existsSync(path.join(dir, 'players'));
  const [pd, sd, ad] = nu ? ['players/data', 'players/stats', 'players/advancements'] : ['playerdata', 'stats', 'advancements'];
  const people = files(path.join(dir, pd), '.dat').map((f) => f.slice(0, -4));
  let me = uuid(d.singleplayer_uuid) || uuid(d.Player?.UUID);
  if (!me && people.length === 1) me = people[0];
  const pl = (me && load(path.join(dir, pd, me + '.dat'))) || d.Player || null;
  const death = pl?.LastDeathLocation;
  Object.assign(out, {
    readable: true, title: clean(d.LevelName) || name,
    version: clean(d.Version?.Name), snapshot: bool(d.Version?.Snapshot), brand: clean(d.ServerBrands?.at?.(-1)), modded: bool(d.WasModded),
    seed: typeof seed === 'bigint' || typeof seed === 'number' ? String(seed) : '',
    mode: MODES[num(pl?.playerGameType) ?? num(d.GameType)] || '', hardcore: bool(diff.hardcore ?? d.hardcore),
    difficulty: typeof diff.difficulty === 'string' ? short(diff.difficulty) : LEVELS[num(d.Difficulty)] || '',
    cheats: bool(d.allowCommands), keep: bool(rules['minecraft:keep_inventory'] ?? rules.keepInventory),
    kind, day: day === null ? null : Math.floor(day / 24000) + 1, rain: bool(weather.thundering) && bool(weather.raining) ? 'thunder' : bool(weather.raining) ? 'rain' : 'clear',
    spawn: pos(d.spawn?.pos) || pos([d.SpawnX, d.SpawnY, d.SpawnZ]), dragon: bool(dragon.PreviouslyKilled ?? dragon.previously_killed) || bool(dragon.DragonKilled ?? dragon.dragon_killed),
    packs: (d.DataPacks?.Enabled || []).filter((x) => typeof x === 'string' && x.startsWith('file/')).map((x) => x.slice(5)).slice(0, 40),
    players: people.length,
    player: pl ? { pos: pos(pl.Pos), dim: dim(pl.Dimension), health: num(pl.Health), food: num(pl.foodLevel), xp: num(pl.XpLevel), death: pos(death?.pos), deathDim: dim(death?.dimension) } : null,
    stats: me ? readStats(path.join(dir, sd, me + '.json')) : null, done: me ? readAdvancements(path.join(dir, ad, me + '.json')) : 0,
  });
  return out;
}

module.exports = { detail };
