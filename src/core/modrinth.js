const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const P = require('./paths');
const U = require('./util');

const API = 'https://api.modrinth.com/v2';
const DIRS = { mod: 'mods', resourcepack: 'resourcepacks', shader: 'shaderpacks' };
const EXT = { mod: /\.jar(\.disabled)?$/i, resourcepack: /\.zip$/i, shader: /\.zip$/i };

const loaders = (profile, type) => {
  if (type !== 'mod') return null;
  return profile.loader === 'quilt' ? ['quilt', 'fabric'] : [profile.loader];
};

const metaFile = (profile) => path.join(P.instance(profile.id), 'aurora-mods.json');
function loadMeta(profile) {
  try { return JSON.parse(fs.readFileSync(metaFile(profile), 'utf8')); } catch { return { items: [] }; }
}
const saveMeta = (profile, m) => U.writeJson(metaFile(profile), m);
const dirOf = (profile, type) => path.join(P.instance(profile.id), DIRS[type]);

async function search(profile, { query = '', type = 'mod', sort = 'relevance', offset = 0, category = '' }) {
  if (type === 'mod' && (profile.loader === 'vanilla' || profile.loader === 'horizon')) return { hits: [], total: 0, needsLoader: true };
  const facets = [[`project_type:${type}`]];
  if (type !== 'modpack') facets.push([`versions:${profile.mc}`]);
  const l = loaders(profile, type);
  if (l) facets.push(l.map((x) => `categories:${x}`));
  if (category) facets.push([`categories:${category}`]);
  const q = new URLSearchParams({ query, facets: JSON.stringify(facets), limit: '20', offset: String(offset), index: sort });
  const r = await U.getJson(`${API}/search?${q}`);
  return {
    total: r.total_hits,
    hits: r.hits.map((h) => ({
      id: h.project_id, slug: h.slug, title: h.title, description: h.description, icon: h.icon_url,
      downloads: h.downloads, follows: h.follows || 0, author: h.author, categories: h.display_categories || [],
      updated: Date.parse(h.date_modified) || 0, gallery: h.featured_gallery || (h.gallery && h.gallery[0]) || null, color: h.color ?? null,
    })),
  };
}

async function pickVersion(profile, projectId, type, forced = null) {
  if (forced) return forced;
  const q = new URLSearchParams({ game_versions: JSON.stringify([profile.mc]) });
  const l = loaders(profile, type);
  if (l) q.set('loaders', JSON.stringify(l));
  const vs = await U.getJson(`${API}/project/${projectId}/version?${q}`);
  return vs.find((v) => v.version_type === 'release') || vs.find((v) => v.version_type === 'beta') || vs[0] || null;
}

async function installProject(profile, projectId, type = 'mod', ctx = null, auto = false) {
  const byUser = !ctx && !auto;
  ctx = ctx || { seen: new Set(), installed: [], warnings: [] };
  if (ctx.seen.has(projectId)) return ctx;
  ctx.seen.add(projectId);
  const pinned = loadMeta(profile).items.find((i) => i.pinned && (i.projectId === projectId || (i.slug && i.slug === projectId)));
  if (pinned && !byUser && !ctx.force?.[projectId] && [pinned.file, pinned.file + '.disabled'].some((f) => fs.existsSync(path.join(dirOf(profile, type), f)))) return ctx;

  const ver = await pickVersion(profile, projectId, type, ctx.force?.[projectId] || null);
  if (!ver) throw new Error(Tx`Keine kompatible Version für ${profile.mc}${loaders(profile, type) ? ' / ' + profile.loader : ''}`);

  const meta = loadMeta(profile);
  const pid = ver.project_id || projectId;
  const sameProject = (i) => i.projectId === projectId || i.projectId === pid || (i.slug && i.slug === projectId);
  const existing = meta.items.find(sameProject);
  const dir = dirOf(profile, type);
  if (existing && existing.versionId === ver.id &&
      (fs.existsSync(path.join(dir, existing.file)) || fs.existsSync(path.join(dir, existing.file + '.disabled')))) {
    return ctx;
  }
  const file = ver.files.find((f) => f.primary) || ver.files[0];
  const wasOff = !!existing && !fs.existsSync(path.join(dir, existing.file)) && fs.existsSync(path.join(dir, existing.file + '.disabled'));
  fs.mkdirSync(dir, { recursive: true });
  await U.download(file.url, path.join(dir, file.filename), { sha1: file.hashes?.sha1, size: file.size });

  const dupes = meta.items.filter(sameProject);
  if (dupes.length) {
    meta.items = meta.items.filter((i) => !sameProject(i));
    for (const d of dupes) {
      if (d.file !== file.filename) {
        for (const f of [d.file, d.file + '.disabled']) try { fs.unlinkSync(path.join(dir, f)); } catch {  }
      }
    }
  }
  if (wasOff) fs.renameSync(path.join(dir, file.filename), path.join(dir, file.filename + '.disabled'));
  let info = {};
  try { info = await U.getJson(`${API}/project/${projectId}`); } catch {  }
  meta.items.push({
    projectId: pid, versionId: ver.id, versionNumber: ver.version_number, type, file: file.filename,
    title: info.title || ver.name, icon: info.icon_url || null, slug: info.slug || projectId,
    auto: existing ? !!(existing.auto && auto) : auto, installedAt: Date.now(),
    ...(ctx.pin && !auto ? { pinned: true } : {}),
  });
  saveMeta(profile, meta);
  ctx.installed.push(info.title || ver.name);

  for (const dep of ver.dependencies || []) {
    if (dep.dependency_type !== 'required' || !dep.project_id) continue;
    try { await installProject(profile, dep.project_id, 'mod', ctx, true); }
    catch (e) { ctx.warnings.push(Tx`Abhängigkeit ${dep.project_id}: ${e.message}`); }
  }
  return ctx;
}

async function installBySlug(profile, slug, type = 'mod', ctx) {
  return installProject(profile, slug, type, ctx);
}

const jarCache = new Map();
function jarInfo(file) {
  try {
    const st = fs.statSync(file);
    const k = file + '|' + st.mtimeMs;
    if (jarCache.has(k)) return jarCache.get(k);
    const Compat = require('./compat');
    let mf = Compat.readManifest(file);
    if (!mf) {
      for (const n of ['META-INF/neoforge.mods.toml', 'META-INF/mods.toml']) {
        const raw = Compat.readEntry(file, n);
        if (!raw) continue;
        const t = raw.toString('utf8');
        const name = (/displayName\s*=\s*"([^"]+)"/.exec(t) || [])[1];
        let ver = (/^\s*version\s*=\s*"([^"]+)"/m.exec(t) || [])[1] || '';
        if (/\$\{/.test(ver)) ver = '';
        const logo = (/logoFile\s*=\s*"([^"]+)"/.exec(t) || [])[1] || null;
        if (name) { mf = { name, version: ver, icon: logo }; break; }
      }
    }
    const info = mf ? { name: mf.name, version: mf.version.split('+')[0], icon: Compat.readIconDataUrl(file, mf.icon) } : null;
    jarCache.set(k, info);
    return info;
  } catch { return null; }
}

function listInstalled(profile) {
  const meta = loadMeta(profile);
  const out = [];
  for (const type of Object.keys(DIRS)) {
    const dir = dirOf(profile, type);
    if (!fs.existsSync(dir)) continue;
    const files = fs.readdirSync(dir).filter((f) => EXT[type].test(f));
    for (const f of files) {
      const enabled = !f.endsWith('.disabled');
      const base = enabled ? f : f.slice(0, -'.disabled'.length);
      const m = meta.items.find((i) => i.type === type && i.file === base);
      let title = m?.title || base.replace(/\.(jar|zip)$/i, '');
      let icon = m?.icon || null;
      let version = m?.versionNumber || '';
      if (!m && type === 'mod') {
        const info = jarInfo(path.join(dir, f));
        if (info) { title = info.name || title; icon = info.icon || null; version = info.version || ''; }
      }
      out.push({
        type, file: base, enabled, managed: !!m,
        title, icon, version, projectId: m?.projectId || null, versionId: m?.versionId || null, auto: !!m?.auto,
      });
    }
  }
  return out.sort((a, b) => a.title.localeCompare(b.title));
}

function importFiles(profile, files) {
  const Compat = require('./compat');
  const done = []; const skipped = [];
  for (const src of files) {
    const name = path.basename(src);
    let type = null;
    if (/\.jar$/i.test(name)) type = 'mod';
    else if (/\.zip$/i.test(name)) {
      let pack = false;
      try { pack = !!Compat.readEntry(src, 'pack.mcmeta'); } catch {  }
      type = pack ? 'resourcepack' : 'shader';
    }
    if (!type) { skipped.push({ name, reason: Tx('Nur .jar (Mods) und .zip (Resourcepacks, Shader) werden unterstützt.') }); continue; }
    if (type === 'mod' && (profile.loader === 'vanilla' || profile.loader === 'horizon')) { skipped.push({ name, reason: Tx('Dieses Profil hat keinen Mod-Loader.') }); continue; }
    const dir = dirOf(profile, type);
    fs.mkdirSync(dir, { recursive: true });
    const dest = path.join(dir, name);
    if (fs.existsSync(dest) || fs.existsSync(dest + '.disabled')) { skipped.push({ name, reason: Tx('Gibt es in dieser Instanz schon.') }); continue; }
    try { fs.copyFileSync(src, dest); done.push({ name, type }); } catch (e) { skipped.push({ name, reason: e.message }); }
  }
  return { imported: done, skipped };
}

const isBoost = (f) => /^aurora-boost(-forge|-neoforge)?-mc/.test(f);
function boostFlag(profile, off) {
  profile.boostOff = off;
  require('./store').save();
}

function remove(profile, type, file) {
  if (type === 'mod' && isBoost(file)) boostFlag(profile, true);
  const dir = dirOf(profile, type);
  for (const f of [file, file + '.disabled']) try { fs.unlinkSync(path.join(dir, f)); } catch {  }
  const meta = loadMeta(profile);
  meta.items = meta.items.filter((i) => !(i.type === type && i.file === file));
  saveMeta(profile, meta);
}

function toggle(profile, file) {
  const dir = dirOf(profile, 'mod');
  const on = path.join(dir, file);
  const off = on + '.disabled';
  if (fs.existsSync(on)) { fs.renameSync(on, off); if (isBoost(file)) boostFlag(profile, true); }
  else if (fs.existsSync(off)) { fs.renameSync(off, on); if (isBoost(file)) boostFlag(profile, false); }
}

async function updateAll(profile) {
  const meta = loadMeta(profile);
  let updated = 0;
  const warnings = [];
  for (const it of [...meta.items]) {
    if (it.pinned) continue;
    try {
      const ver = await pickVersion(profile, it.projectId, it.type);
      if (ver && ver.id !== it.versionId) {
        await installProject(profile, it.projectId, it.type, { seen: new Set(), installed: [], warnings });
        updated++;
      }
    } catch (e) { warnings.push(`${it.title}: ${e.message}`); }
  }
  return { updated, warnings };
}

const projectUrl = (id) => `${API}/project/${encodeURIComponent(id)}`;

function markdown(text) {
  const { marked } = require('marked');
  return marked.parse(String(text || ''), { gfm: true, breaks: false });
}

async function details(projectId) {
  const p = await U.getJson(projectUrl(projectId));
  const members = await U.getJson(projectUrl(projectId) + '/members').catch(() => []);
  return {
    id: p.id, slug: p.slug, type: p.project_type, title: p.title, description: p.description, body: markdown(p.body),
    icon: p.icon_url, downloads: p.downloads, follows: p.followers || 0, categories: [...(p.categories || []), ...(p.additional_categories || [])],
    loaders: p.loaders || [], license: p.license?.id?.replace(/^LicenseRef-/, '') || '', published: p.published, updated: p.updated,
    client: p.client_side, server: p.server_side,
    links: { source: p.source_url, issues: p.issues_url, wiki: p.wiki_url, discord: p.discord_url, donations: (p.donation_urls || []).map((d) => ({ name: d.platform, url: d.url })) },
    gallery: (p.gallery || []).sort((a, b) => (b.featured - a.featured) || ((a.ordering || 0) - (b.ordering || 0))).map((g) => ({ url: g.url, full: g.raw_url || g.url, title: g.title || '', description: g.description || '' })),
    authors: (members || []).sort((a, b) => (a.ordering || 0) - (b.ordering || 0)).map((m) => ({ name: m.user?.username || '', role: m.role || '' })).filter((m) => m.name),
  };
}

async function allVersions(projectId) {
  const vs = await U.getJson(projectUrl(projectId) + '/version?include_changelog=false');
  return vs.map((v) => ({
    id: v.id, number: v.version_number, name: v.name, channel: v.version_type, date: v.date_published,
    mc: v.game_versions || [], loaders: v.loaders || [], downloads: v.downloads || 0,
  }));
}

async function changelog(versionId) {
  const v = await getVersion(versionId);
  return markdown(v.changelog);
}

async function installModpack(projectId, createProfile, progress, versionId = null) {
  const AdmZip = require('adm-zip');
  const os = require('os');
  const info = await U.getJson(`${API}/project/${projectId}`);
  let ver;
  if (versionId) {
    ver = await getVersion(versionId);
    if (ver && ver.project_id !== info.id) throw new Error(Tx('Diese Version gehoert nicht zu dem Inhalt.'));
  } else {
    const vs = await U.getJson(`${API}/project/${projectId}/version`);
    ver = vs.find((v) => v.version_type === 'release') || vs[0];
  }
  if (!ver) throw new Error(Tx('Keine Modpack-Version gefunden'));
  const f = ver.files.find((x) => x.primary) || ver.files[0];
  const tmp = path.join(os.tmpdir(), `aurora-${Date.now()}.mrpack`);
  await U.download(f.url, tmp, { sha1: f.hashes?.sha1 });
  const zip = new AdmZip(fs.readFileSync(tmp));
  fs.rmSync(tmp, { force: true });
  const idx = JSON.parse(zip.readAsText('modrinth.index.json'));
  const d = idx.dependencies || {};
  const loader = d['fabric-loader'] ? 'fabric' : d['quilt-loader'] ? 'quilt' : d.neoforge ? 'neoforge' : d.forge ? 'forge' : 'vanilla';
  const profile = createProfile({ name: info.title || idx.name, mc: d.minecraft, loader, loaderVersion: d['fabric-loader'] || d['quilt-loader'] || d.neoforge || d.forge || null });
  const root = path.resolve(P.instance(profile.id));
  const safe = (rel) => {
    const out = path.resolve(root, rel);
    if (!out.startsWith(root + path.sep)) throw new Error(Tx`Unsicherer Pfad im Modpack: ${rel}`);
    return out;
  };
  const files = (idx.files || []).filter((x) => x.env?.client !== 'unsupported');
  let done = 0;
  await U.pool(files, 6, async (x) => {
    await U.download(x.downloads[0], safe(x.path), { sha1: x.hashes?.sha1, size: x.fileSize });
    progress(++done, files.length);
  });
  for (const e of zip.getEntries()) {
    const m = e.entryName.match(/^(?:client-)?overrides\/(.+)$/);
    if (!m || e.isDirectory) continue;
    const out = safe(m[1]);
    fs.mkdirSync(path.dirname(out), { recursive: true });
    fs.writeFileSync(out, e.getData());
  }
  return profile;
}

async function checkUpdates(profile) {
  const meta = loadMeta(profile);
  const out = {};
  const items = meta.items.filter((i) => i.projectId && !i.disabledCheck && !i.pinned);
  let idx = 0;
  const worker = async () => {
    while (idx < items.length) {
      const it = items[idx++];
      try {
        const v = await pickVersion(profile, it.projectId, it.type);
        if (v && v.id !== it.versionId) out[it.file] = v.version_number;
      } catch {  }
    }
  };
  await Promise.all([worker(), worker(), worker(), worker()]);
  return out;
}

async function getVersion(versionId) {
  return U.getJson(`${API}/version/${encodeURIComponent(versionId)}`);
}

async function listVersions(profile, projectId, type = 'mod') {
  const q = new URLSearchParams({ game_versions: JSON.stringify([profile.mc]) });
  const l = loaders(profile, type);
  if (l) q.set('loaders', JSON.stringify(l));
  return U.getJson(`${API}/project/${projectId}/version?${q}`);
}

async function versionChoices(profile, projectId, type = 'mod') {
  const meta = loadMeta(profile);
  const cur = meta.items.find((i) => i.projectId === projectId || i.slug === projectId);
  const vs = await listVersions(profile, projectId, type);
  return vs.slice(0, 80).map((v) => ({
    id: v.id, number: v.version_number, name: v.name, channel: v.version_type, date: v.date_published,
    current: !!cur && cur.versionId === v.id,
  }));
}

async function installVersion(profile, projectId, type, versionId) {
  const ver = await getVersion(versionId);
  if (!ver || ver.project_id !== projectId && ver.project_id !== (loadMeta(profile).items.find((i) => i.slug === projectId) || {}).projectId) throw new Error(Tx('Diese Version gehoert nicht zu dem Inhalt.'));
  const ctx = { seen: new Set(), installed: [], warnings: [], force: { [projectId]: ver, [ver.project_id]: ver }, pin: true };
  await installProject(profile, ver.project_id, type, ctx);
  return { installed: ctx.installed, warnings: ctx.warnings };
}

async function fixCompat(profile, log) {
  const Compat = require('./compat');
  return Compat.autoFix(profile, {
    dirOf, loadMeta,
    listVersions: (id) => listVersions(profile, id),
    installVersion: (id, ver) => installProject(profile, id, 'mod', { seen: new Set(), installed: [], warnings: [], force: { [id]: ver } }, false),
  }, log);
}

module.exports = { details, allVersions, changelog, getVersion, versionChoices, installVersion, listVersions, fixCompat, checkUpdates, installModpack, search, installProject, installBySlug, listInstalled, importFiles, remove, toggle, updateAll, dirOf, loadMeta };
