'use strict';
const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const Mod = require('./modrinth');

const FILE_RE = /^[\w .()+\[\]-]{1,120}\.(jar|zip)$/;
const CUSTOM_MAX = 64 * 1024 * 1024;
const shaCache = new Map();
function sha1Of(file) {
  const st = fs.statSync(file);
  const k = file + '|' + st.mtimeMs + '|' + st.size;
  if (!shaCache.has(k)) shaCache.set(k, crypto.createHash('sha1').update(fs.readFileSync(file)).digest('hex'));
  return shaCache.get(k);
}

const ID_RE = /^[A-Za-z0-9_-]{2,64}$/;
const MC_RE = /^[0-9A-Za-z._-]{2,32}$/;
const TYPES = new Set(['mod', 'resourcepack', 'shader']);

function exportPack(profile) {
  const items = Mod.listInstalled(profile)
    .filter((m) => m.managed && m.projectId && m.enabled)
    .map((m) => ({ projectId: m.projectId, versionId: m.versionId || null, versionNumber: m.version || '', title: m.title, type: m.type, auto: !!m.auto }));
  for (const m of Mod.listInstalled(profile)) {
    if (m.managed || !m.enabled || !FILE_RE.test(m.file) || /^aurora-boost(-forge)?-mc/.test(m.file)) continue;
    try {
      const fp = path.join(Mod.dirOf(profile, m.type), m.file);
      const size = fs.statSync(fp).size;
      if (size <= 0 || size > CUSTOM_MAX) continue;
      items.push({ custom: true, file: m.file, sha1: sha1Of(fp), size, fileId: null, versionNumber: m.version || '', title: m.title, type: m.type, auto: false });
    } catch {  }
  }
  return { name: profile.name, mc: profile.mc, loader: profile.loader, loaderVersion: profile.loaderVersion || null, items };
}

function validate(pack) {
  if (!pack || typeof pack !== 'object') throw new Error(Tx('Ungültiges Modpack'));
  if (!MC_RE.test(String(pack.mc || ''))) throw new Error(Tx('Ungültige Minecraft-Version'));
  if (!['fabric', 'quilt', 'forge', 'neoforge'].includes(pack.loader)) throw new Error(Tx('Nicht unterstützter Loader: ') + pack.loader);
  const items = Array.isArray(pack.items) ? pack.items : [];
  if (items.length > 400) throw new Error(Tx('Zu viele Mods im Paket'));
  for (const i of items) {
    if (i.custom) {
      if (!FILE_RE.test(String(i.file || '')) || !TYPES.has(i.type) || !/^[0-9a-f]{40}$/.test(String(i.sha1 || '')) || !(i.size > 0 && i.size <= CUSTOM_MAX)) throw new Error(Tx('Ungültige eigene Datei im Modpack'));
      if (i.fileId != null && !/^[0-9a-f]{32}$/.test(String(i.fileId))) throw new Error(Tx('Ungültige Datei-Id im Modpack'));
      continue;
    }
    if (!ID_RE.test(String(i.projectId || '')) || !TYPES.has(i.type)) throw new Error(Tx('Ungültiger Eintrag im Modpack'));
    if (i.versionId != null && !ID_RE.test(String(i.versionId))) throw new Error(Tx('Ungültige Versions-Id im Modpack'));
  }
  const lv = typeof pack.loaderVersion === 'string' && /^[A-Za-z0-9._+-]{1,40}$/.test(pack.loaderVersion) ? pack.loaderVersion : null;
  const clean = items.map((i) => i.custom
    ? { custom: true, file: String(i.file), sha1: String(i.sha1), size: Number(i.size), fileId: i.fileId ? String(i.fileId) : null, versionNumber: String(i.versionNumber || '').slice(0, 60), title: String(i.title || i.file).slice(0, 80), type: i.type, auto: false }
    : { projectId: String(i.projectId), versionId: i.versionId ? String(i.versionId) : null, versionNumber: String(i.versionNumber || '').slice(0, 60), title: String(i.title || '').slice(0, 80), type: i.type, auto: !!i.auto });
  return { name: String(pack.name || 'Modpack').slice(0, 40), mc: pack.mc, loader: pack.loader, loaderVersion: lv, items: clean };
}

async function installItems(profile, items, progress, download) {
  const ctx = { seen: new Set(), installed: [], warnings: [], force: {} };
  let done = 0;
  const failed = [];
  const exact = new Set();
  progress?.(0, items.length, Tx('Versionen pruefen'));
  await Promise.all(items.filter((it) => !it.custom && it.versionId).map(async (it) => {
    try {
      const v = await Mod.getVersion(it.versionId);
      if (v && v.project_id) { ctx.force[it.projectId] = v; ctx.force[v.project_id] = v; exact.add(it.projectId); }
    } catch (e) { failed.push(Tx`${it.title || it.projectId} ${it.versionNumber || ''}: exakte Version nicht verfuegbar (${e.message})`); }
  }));
  for (const it of items) {
    if (it.custom) {
      progress?.(done, items.length, it.title || it.file);
      try {
        if (!it.fileId || !download) throw new Error(Tx('Datei wurde vom Absender nicht hochgeladen'));
        const dest = path.join(Mod.dirOf(profile, it.type), it.file);
        let have = false;
        try { have = sha1Of(dest) === it.sha1; } catch {  }
        if (!have) { fs.mkdirSync(path.dirname(dest), { recursive: true }); await download(it, dest); ctx.installed.push(it.file); }
      } catch (e) { failed.push(`${it.title || it.file}: ${e.message}`); }
      progress?.(++done, items.length, it.title || it.file);
      continue;
    }
    const name = `${it.title || it.projectId}${it.versionNumber ? ' ' + it.versionNumber : ''}`;
    progress?.(done, items.length, name);
    if (it.versionId && !exact.has(it.projectId)) { done++; continue; }
    try { await Mod.installProject(profile, it.projectId, it.type, ctx, !!it.auto); } catch (e) { failed.push(`${it.title || it.projectId}: ${e.message}`); }
    progress?.(++done, items.length, name);
  }
  return { installed: ctx.installed.length, failed };
}

async function importPack(rawPack, createProfile, progress, download) {
  const pack = validate(rawPack);
  const profile = createProfile({ name: pack.name, mc: pack.mc, loader: pack.loader, loaderVersion: pack.loaderVersion });
  const r = await installItems(profile, pack.items, progress, download);
  return { profile, installed: r.installed, failed: r.failed };
}

const key = (i) => i.custom ? `file:${i.type}:${i.file}` : `${i.type}:${i.projectId}`;
function diff(rawPack, profile) {
  const pack = validate(rawPack);
  const loaderOk = profile.mc === pack.mc && profile.loader === pack.loader && (!pack.loaderVersion || !profile.loaderVersion || profile.loaderVersion === pack.loaderVersion);
  const have = new Map(Mod.listInstalled(profile).filter((m) => m.managed && m.projectId && m.enabled).map((m) => [`${m.type}:${m.projectId}`, m]));
  const missing = pack.items.filter((i) => {
    if (i.custom) { try { return sha1Of(path.join(Mod.dirOf(profile, i.type), i.file)) !== i.sha1; } catch { return true; } }
    const h = have.get(key(i)); return !h || (i.versionId && h.versionId && h.versionId !== i.versionId); });
  const extra = [...have.values()].filter((m) => !pack.items.some((i) => !i.custom && key(i) === `${m.type}:${m.projectId}`));
  return { pack, loaderOk, missing, extra };
}

async function syncPack(rawPack, profile, progress, download) {
  const d = diff(rawPack, profile);
  for (const m of d.extra) Mod.remove(profile, m.type, m.file);
  const todo = d.missing;
  for (const i of todo) { if (i.custom) continue;
    const old = Mod.listInstalled(profile).find((m) => m.managed && m.projectId === i.projectId && m.type === i.type);
    if (old) Mod.remove(profile, old.type, old.file);
  }
  const r = await installItems(profile, todo, progress, download);
  return { installed: r.installed, failed: r.failed, removed: d.extra.length };
}

async function uploadCustom(pack, profile, hub) {
  const items = [];
  for (const i of pack.items) {
    if (!i.custom) { items.push(i); continue; }
    try { items.push({ ...i, fileId: await hub.uploadPackFile(path.join(Mod.dirOf(profile, i.type), i.file), i.sha1) }); }
    catch { items.push({ ...i, fileId: null }); }
  }
  return { ...pack, items };
}

module.exports = { uploadCustom, exportPack, importPack, validate, diff, syncPack };
