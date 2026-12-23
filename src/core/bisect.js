'use strict';
const zlib = require('zlib');

const BUILTIN = new Set(['minecraft', 'java', 'fabricloader', 'fabric-loader', 'quilt_loader', 'forge', 'neoforge', 'fml', 'mixinextras', 'javafml', 'lowcodefml']);

function unzip(buf) {
  const out = new Map();
  let e = -1;
  for (let i = buf.length - 22; i >= Math.max(0, buf.length - 65557); i--) if (buf.readUInt32LE(i) === 0x06054b50) { e = i; break; }
  if (e < 0) return out;
  const count = buf.readUInt16LE(e + 10);
  let p = buf.readUInt32LE(e + 16);
  for (let n = 0; n < count && p + 46 <= buf.length && buf.readUInt32LE(p) === 0x02014b50; n++) {
    const method = buf.readUInt16LE(p + 10); const size = buf.readUInt32LE(p + 20); const nl = buf.readUInt16LE(p + 28);
    const at = buf.readUInt32LE(p + 42);
    out.set(buf.toString('utf8', p + 46, p + 46 + nl), () => {
      const s = at + 30 + buf.readUInt16LE(at + 26) + buf.readUInt16LE(at + 28);
      const d = buf.subarray(s, s + size);
      return method === 0 ? d : zlib.inflateRawSync(d);
    });
    p += 46 + nl + buf.readUInt16LE(p + 30) + buf.readUInt16LE(p + 32);
  }
  return out;
}

const lax = (b) => JSON.parse(b.toString('utf8').replace(/^\uFEFF/, '').replace(/[\u0000-\u001f]+/g, ' '));

function toml(text) {
  const out = { ids: [], deps: [], name: '', loader: '' };
  let sec = ''; let dep = null;
  const flush = () => { if (dep?.id && dep.need) out.deps.push(dep.id); dep = null; };
  for (const raw of text.split(/\r?\n/)) {
    const line = raw.trim();
    const h = /^\[\[?\s*([^\]]+?)\s*\]\]?/.exec(line);
    if (h) { flush(); sec = h[1].replace(/["']/g, ''); if (/^dependencies\b/.test(sec)) dep = { id: '', need: true }; continue; }
    const kv = /^([A-Za-z]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^#\s]+))/.exec(line);
    if (!kv) continue;
    const k = kv[1]; const v = kv[2] ?? kv[3] ?? kv[4] ?? '';
    if (dep) {
      if (k === 'modId') dep.id = v;
      else if (k === 'mandatory') dep.need = v === 'true';
      else if (k === 'type') dep.need = v.toLowerCase() === 'required';
    } else if (sec === 'mods') {
      if (k === 'modId') out.ids.push(v);
      else if (k === 'displayName' && !out.name) out.name = v;
    } else if (!sec && k === 'modLoader') out.loader = v;
  }
  flush();
  return out;
}

function readMod(buf, loader, depth = 0) {
  const r = { ids: new Set(), deps: new Set(), name: '' };
  let z;
  try { z = unzip(buf); } catch { return r; }
  const get = (n) => { try { return z.has(n) ? z.get(n)() : null; } catch { return null; } };
  const inner = [];
  const add = (x) => { if (typeof x === 'string') r.ids.add(x); else if (x && typeof x.id === 'string') r.ids.add(x.id); };
  const forge = loader === 'forge' || loader === 'neoforge';
  let hit = false;
  if (!forge) {
    const q = loader === 'quilt' ? get('quilt.mod.json') : null;
    if (q) try {
      const j = lax(q).quilt_loader || {};
      hit = true; add(j.id); (j.provides || []).forEach(add); r.name = String(j.metadata?.name || '');
      for (const d of j.depends || []) if (typeof d === 'string') r.deps.add(d.split(':').pop()); else if (d && !Array.isArray(d) && !d.optional && typeof d.id === 'string') r.deps.add(d.id.split(':').pop());
      for (const f of j.jars || []) inner.push(f);
    } catch {  }
    const f = hit ? null : get('fabric.mod.json');
    if (f) try {
      const j = lax(f);
      add(j.id); (j.provides || []).forEach(add); r.name = String(j.name || '');
      for (const d of Object.keys(j.depends || {})) r.deps.add(d);
      for (const x of j.jars || []) if (x?.file) inner.push(x.file);
    } catch {  }
  } else {
    const t = (loader === 'neoforge' && get('META-INF/neoforge.mods.toml')) || get('META-INF/mods.toml');
    if (t) {
      const m = toml(t.toString('utf8'));
      m.ids.forEach(add); m.deps.forEach((d) => r.deps.add(d)); r.name = m.name;
      if (m.loader && !BUILTIN.has(m.loader)) r.deps.add(m.loader);
    }
    const jj = get('META-INF/jarjar/metadata.json');
    if (jj) try { for (const x of lax(jj).jars || []) if (x?.path) inner.push(x.path); } catch {  }
  }
  if (depth < 3) for (const n of inner) {
    const b = get(n);
    if (b) for (const id of readMod(b, loader, depth + 1).ids) r.ids.add(id);
  }
  return r;
}

function graph(mods) {
  const by = new Map();
  for (const m of mods) for (const id of m.ids) { if (!by.has(id)) by.set(id, []); by.get(id).push(m.file); }
  const plain = mods.filter((m) => !m.ids.length).map((m) => m.file);
  const deps = new Map();
  for (const m of mods) {
    const set = new Set();
    for (const id of m.deps) {
      if (BUILTIN.has(id) || m.ids.includes(id)) continue;
      const own = by.get(id);
      if (own) own.forEach((f) => set.add(f)); else plain.forEach((f) => set.add(f));
    }
    set.delete(m.file);
    deps.set(m.file, set);
  }
  const walk = (seed, next) => { const s = new Set(seed); const q = [...s]; while (q.length) for (const d of next(q.pop())) if (!s.has(d)) { s.add(d); q.push(d); } return s; };
  const up = new Map(mods.map((m) => [m.file, []]));
  for (const [f, s] of deps) for (const d of s) up.get(d).push(f);
  const order = []; const seen = new Set();
  const visit = (f) => { if (seen.has(f)) return; seen.add(f); [...deps.get(f)].sort().forEach(visit); order.push(f); };
  mods.map((m) => m.file).sort((a, b) => a.localeCompare(b, 'en')).forEach(visit);
  return { order, needs: (l) => walk(l, (f) => deps.get(f) || []), users: (l) => walk(l, (f) => up.get(f) || []), known: (id) => by.has(id) };
}

const key = (l) => [...l].sort().join('\n');

function* hunt(g) {
  const memo = new Map([[key(g.order), 'bad']]);
  const ask = function* (files, phase, left) {
    const k = key(files);
    if (!memo.has(k)) memo.set(k, yield { on: g.order.filter((f) => files.has(f)), phase, left });
    return memo.get(k);
  };
  const found = []; let gone = new Set(); let emptyOk = false;
  const steps = (n) => Math.ceil(Math.log2(Math.max(1, n)));
  for (;;) {
    const pool = g.order.filter((f) => !gone.has(f));
    const C = []; let U = pool; let sure = true;
    for (;;) {
      if (C.length) {
        const v = yield* ask(g.needs(C), 'alone', 1);
        if (v === 'skip') sure = false;
        if (v !== 'ok' || !U.length) break;
      }
      let lo = 0; let hi = U.length; let passed = C.length > 0 || emptyOk; const tried = new Set();
      while (hi - lo > 1) {
        const half = (lo + hi) / 2; let mid = 0;
        for (let i = lo + 1; i < hi; i++) if (!tried.has(i) && (!mid || Math.abs(i - half) < Math.abs(mid - half))) mid = i;
        if (!mid) return { kind: 'range', found, files: U.slice(lo, hi) };
        const v = yield* ask(g.needs([...C, ...U.slice(0, mid)]), 'half', steps(hi - lo) + 1);
        if (v === 'ok') { lo = mid; passed = true; } else if (v === 'bad') hi = mid; else tried.add(mid);
      }
      if (!passed) {
        const v = yield* ask(new Set(), 'none', 1);
        if (v === 'bad') return { kind: 'none', found };
        if (v === 'skip') sure = false;
      }
      emptyOk = true;
      C.push(U[hi - 1]); U = U.slice(0, hi - 1);
    }
    const drop = [...C].sort((a, b) => g.users([a]).size - g.users([b]).size)[0];
    const off = g.users([drop]);
    const hit = { files: C, drop, also: [...off].filter((f) => f !== drop), sure };
    const next = new Set([...gone, ...off]);
    const rest = new Set(g.order.filter((f) => !next.has(f)));
    const v = rest.size ? yield* ask(rest, 'check', 1) : 'ok';
    found.push(hit); gone = next;
    if (v !== 'bad') return { kind: 'found', found, confirmed: v === 'ok' && sure };
  }
}

function replay(g, answers) {
  const it = hunt(g);
  let r = it.next();
  for (const a of answers) { if (r.done) break; r = it.next(a); }
  return r.done ? { done: true, ...r.value } : { done: false, ...r.value };
}

module.exports = { readMod, graph, replay, toml };
