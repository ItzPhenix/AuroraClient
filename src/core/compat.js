'use strict';
const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const os = require('os');
const zlib = require('zlib');
const U = require('./util');

function readEntry(jar, wanted) {
  const buf = fs.readFileSync(jar);
  let eocd = -1;
  for (let i = buf.length - 22; i >= Math.max(0, buf.length - 65557); i--) if (buf.readUInt32LE(i) === 0x06054b50) { eocd = i; break; }
  if (eocd < 0) return null;
  const count = buf.readUInt16LE(eocd + 10);
  let p = buf.readUInt32LE(eocd + 16);
  for (let n = 0; n < count; n++) {
    if (buf.readUInt32LE(p) !== 0x02014b50) break;
    const method = buf.readUInt16LE(p + 10);
    const csize = buf.readUInt32LE(p + 20);
    const nlen = buf.readUInt16LE(p + 28); const elen = buf.readUInt16LE(p + 30); const clen = buf.readUInt16LE(p + 32);
    const lho = buf.readUInt32LE(p + 42);
    const name = buf.toString('utf8', p + 46, p + 46 + nlen);
    if (name === wanted) {
      const lnl = buf.readUInt16LE(lho + 26); const lel = buf.readUInt16LE(lho + 28);
      const data = buf.subarray(lho + 30 + lnl + lel, lho + 30 + lnl + lel + csize);
      return method === 0 ? data : zlib.inflateRawSync(data);
    }
    p += 46 + nlen + elen + clen;
  }
  return null;
}

function readManifest(jar) {
  const raw = readEntry(jar, 'fabric.mod.json');
  if (!raw) return null;
  try {
    const j = JSON.parse(raw.toString('utf8'));
    let icon = null;
    if (typeof j.icon === 'string') icon = j.icon; else if (j.icon && typeof j.icon === 'object') icon = j.icon[Object.keys(j.icon).sort((a, b) => b - a)[0]];
    return { id: j.id, version: String(j.version || '0'), depends: j.depends || {}, breaks: j.breaks || {}, name: j.name || j.id, icon };
  } catch { return null; }
}

function readIconDataUrl(jar, iconPath) {
  try {
    if (!iconPath) return null;
    const b = readEntry(jar, iconPath.replace(/^\//, ''));
    if (!b || b.length > 400 * 1024) return null;
    return 'data:image/png;base64,' + b.toString('base64');
  } catch { return null; }
}

function parseV(v) {
  const s = String(v).split('+')[0];
  const m = /^([0-9]+(?:\.[0-9xX*]+)*)(?:-(.*))?$/.exec(s);
  if (!m) return { nums: [0], pre: null };
  return { nums: m[1].split('.').map((x) => (/^[xX*]$/.test(x) ? 'x' : parseInt(x, 10))), pre: m[2] ?? null };
}
function cmpPre(a, b) {
  const x = a ? a.split('.') : []; const y = b ? b.split('.') : [];
  for (let i = 0; i < Math.max(x.length, y.length); i++) {
    if (x[i] === undefined) return -1;
    if (y[i] === undefined) return 1;
    if (x[i] === y[i]) continue;
    const p = /^\d+$/.test(x[i]); const q = /^\d+$/.test(y[i]);
    if (p && q) { if (+x[i] !== +y[i]) return +x[i] < +y[i] ? -1 : 1; continue; }
    if (p !== q) return p ? -1 : 1;
    return x[i] < y[i] ? -1 : 1;
  }
  return 0;
}
function cmp(a, b) {
  const x = parseV(a); const y = parseV(b);
  const n = Math.max(x.nums.length, y.nums.length);
  for (let i = 0; i < n; i++) {
    const p = x.nums[i] ?? 0; const q = y.nums[i] ?? 0;
    if (p !== q) return p < q ? -1 : 1;
  }
  if (x.pre === y.pre) return 0;
  if (x.pre === null) return 1;
  if (y.pre === null) return -1;
  return cmpPre(x.pre, y.pre);
}
function matchOne(version, cond) {
  cond = cond.trim();
  if (!cond || cond === '*') return true;
  const m = /^(>=|<=|>|<|=|~|\^)?\s*(.+)$/.exec(cond);
  const op = m[1] || '='; const ref = m[2];
  if (/[xX*]/.test(ref)) {
    const r = parseV(ref).nums; const v = parseV(version).nums;
    for (let i = 0; i < r.length; i++) if (r[i] !== 'x' && r[i] !== (v[i] ?? 0)) return false;
    return true;
  }
  const c = cmp(version, ref);
  switch (op) {
    case '>=': return c >= 0;
    case '<=': return c <= 0;
    case '>': return c > 0;
    case '<': return c < 0;
    case '~': { const r = parseV(ref).nums; const v = parseV(version).nums; return c >= 0 && v[0] === r[0] && v[1] === (r[1] ?? v[1]); }
    case '^': { const r = parseV(ref).nums; const v = parseV(version).nums; return c >= 0 && v[0] === r[0]; }
    default: return c === 0;
  }
}
function matches(version, range) {
  const opts = Array.isArray(range) ? range : [range];
  return opts.some((o) => String(o).trim().split(/\s+/).every((c) => matchOne(version, c)));
}

function findIssues(mods) {
  const byId = new Map(mods.map((m) => [m.id, m]));
  const issues = [];
  for (const m of mods) {
    for (const [id, range] of Object.entries(m.breaks)) {
      const o = byId.get(id);
      if (o && matches(o.version, range)) issues.push({ kind: 'breaks', mod: m.id, other: id, text: Tx`${m.name} ${m.version} verträgt sich nicht mit ${o.name} ${o.version}` });
    }
    for (const [id, range] of Object.entries(m.depends)) {
      const o = byId.get(id);
      if (o && !matches(o.version, range)) issues.push({ kind: 'depends', mod: m.id, other: id, text: Tx`${m.name} braucht ${o.name} ${JSON.stringify(range)}, installiert ist ${o.version}` });
    }
  }
  return issues;
}

async function autoFix(profile, deps, log = () => {}) {
  const dir = deps.dirOf(profile, 'mod');
  if (!fs.existsSync(dir)) return { issues: [], fixed: [], disabled: [], remaining: [] };
  const meta = deps.loadMeta(profile);
  const read = () => {
    const out = [];
    for (const f of fs.readdirSync(dir)) {
      if (!/\.jar$/i.test(f)) continue;
      try { const mf = readManifest(path.join(dir, f)); if (mf) out.push({ ...mf, file: f, projectId: meta.items.find((i) => i.file === f)?.projectId || null }); } catch {  }
    }
    return out;
  };
  let mods = read();
  const first = findIssues(mods);
  const fixed = [];
  let issues = first;

  if (issues.length) {
    const cache = new Map();
    const options = async (m) => {
      if (cache.has(m.projectId)) return cache.get(m.projectId);
      const list = [];
      try {
        const all = await deps.listVersions(m.projectId);
        const rank = (v) => (v.version_type === 'release' ? 0 : v.version_type === 'beta' ? 1 : 2);
        const vs = all.map((v, i) => ({ v, i })).sort((a, b) => rank(a.v) - rank(b.v) || a.i - b.i).map((x) => x.v).slice(0, 9);
        for (const v of vs) {
          const file = v.files.find((f) => f.primary) || v.files[0];
          const tmp = path.join(os.tmpdir(), 'aurora-compat-' + file.filename);
          try {
            await U.download(file.url, tmp, { sha1: file.hashes?.sha1, size: file.size });
            const mf = readManifest(tmp);
            if (mf) list.push({ ver: v, mf });
          } catch {  } finally { fs.rmSync(tmp, { force: true }); }
        }
      } catch {  }
      cache.set(m.projectId, list);
      return list;
    };
    let budget = 60;
    const search = async (state, changes, depth) => {
      const cur = findIssues(state);
      if (!cur.length) return changes;
      if (depth >= 4 || budget-- <= 0) return null;
      const issue = cur[0];
      const involved = [issue.mod, issue.other].map((id) => state.find((m) => m.id === id)).filter((m) => m && m.projectId && !changes.some((c) => c.projectId === m.projectId));
      for (const m of involved) {
        for (const o of await options(m)) {
          if (o.mf.version === m.version) continue;
          const next = state.map((x) => (x.id === m.id ? { ...o.mf, file: x.file, projectId: x.projectId } : x));
          const r = await search(next, [...changes, { projectId: m.projectId, name: m.name, ver: o.ver }], depth + 1);
          if (r) return r;
        }
      }
      return null;
    };
    const plan = await search(mods, [], 0);
    if (plan && plan.length) {
      for (const c of plan) {
        log(Tx`[Aurora] Mod-Konflikt: tausche ${c.name} auf ${c.ver.version_number}`);
        await deps.installVersion(c.projectId, c.ver);
        fixed.push(`${c.name} → ${c.ver.version_number}`);
      }
      mods = read();
      issues = findIssues(mods);
    }
  }

  const disabled = [];
  const PROTECTED = new Set(['sodium', 'lithium', 'fabric-api', 'fabricloader', 'ferritecore', 'immediatelyfast', 'entityculling', 'modernfix', 'aurora_boost', 'dynamic_fps', 'krypton']);
  for (let guard = 0; guard < 4 && issues.length; guard++) {
    const issue = issues[0];
    let victim = [issue.mod, issue.other].map((id) => mods.find((m) => m.id === id)).find((m) => m && !PROTECTED.has(m.id));
    if (!victim) victim = mods.find((m) => m.id === issue.other);
    if (!victim) break;
    try {
      fs.renameSync(path.join(dir, victim.file), path.join(dir, victim.file + '.disabled'));
      disabled.push({ name: victim.name, reason: issue.text });
      log(Tx`[Aurora] ${victim.name} abgeschaltet: ${issue.text}`);
    } catch { break; }
    mods = read();
    issues = findIssues(mods);
  }
  return { issues: first, fixed, disabled, remaining: issues };
}

module.exports = { readManifest, readIconDataUrl, readEntry, matches, findIssues, autoFix, cmp };
