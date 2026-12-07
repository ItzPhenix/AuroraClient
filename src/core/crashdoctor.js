'use strict';
const Tx = require('../../renderer/i18n');
const fs = require('fs');
const path = require('path');
const Compat = require('./compat');
const Mod = require('./modrinth');

const MAX_READ = 400 * 1024;

function tail(file, n = MAX_READ) {
  try {
    const st = fs.statSync(file);
    const fd = fs.openSync(file, 'r');
    const len = Math.min(st.size, n);
    const buf = Buffer.alloc(len);
    fs.readSync(fd, buf, 0, len, st.size - len);
    fs.closeSync(fd);
    return buf.toString('utf8');
  } catch { return ''; }
}

function findReport(gameDir, since) {
  const dir = path.join(gameDir, 'crash-reports');
  try {
    const files = fs.readdirSync(dir).filter((f) => f.endsWith('.txt')).map((f) => ({ f, t: fs.statSync(path.join(dir, f)).mtimeMs })).sort((a, b) => b.t - a.t);
    if (files[0] && files[0].t >= since - 5000) return path.join(dir, files[0].f);
  } catch {  }
  return null;
}

function installedMods(profile) {
  const dir = Mod.dirOf(profile, 'mod');
  const list = Mod.listInstalled(profile).filter((m) => m.type === 'mod');
  const out = new Map();
  for (const m of list) {
    const jar = path.join(dir, m.enabled ? m.file : m.file + '.disabled');
    const mf = Compat.readManifest(jar);
    const id = mf?.id || m.file.replace(/\.jar$/i, '');
    out.set(id, { id, name: mf?.name || m.title, version: mf?.version || m.version, file: m.file, projectId: m.projectId, managed: m.managed, enabled: m.enabled });
  }
  return out;
}

const act = (type, label, extra = {}) => ({ type, label, ...extra });
const modActions = (m) => {
  if (!m) return [];
  const a = [];
  if (m.projectId) a.push(act('update', Tx`${m.name} aktualisieren`, { projectId: m.projectId }));
  if (m.enabled) a.push(act('disable', Tx`${m.name} deaktivieren`, { file: m.file }));
  return a;
};

function diagnose(text, profile, mods) {
  const byId = (id) => mods.get(id) || [...mods.values()].find((m) => m.id.toLowerCase() === String(id).toLowerCase());
  let m;

  if ((m = /UnsupportedClassVersionError[^\n]*?class file version (\d+)/i.exec(text)) || (m = /requires (?:Java|JRE) (\d+)/i.exec(text))) {
    const need = /class file version/.test(m[0]) ? Number(m[1]) - 44 : Number(m[1]);
    return { kind: 'java', title: Tx('Falsche Java-Version'), text: Tx`Ein Mod braucht Java ${need}. Normalerweise wählt Aurora Java selbst. Schau mal, ob im Profil ein eigener Java-Pfad eingetragen ist, und leere ihn.`, actions: [act('clear-java', Tx('Eigenen Java-Pfad entfernen'))] };
  }
  if (/OutOfMemoryError|Java heap space|GC overhead limit exceeded/.test(text)) {
    return { kind: 'ram', title: Tx('Nicht genug Arbeitsspeicher'), text: Tx`Minecraft hatte mit ${profile.ram} MB nicht genug RAM. Mehr RAM zuweisen löst das meistens.`, actions: [act('ram', Tx`RAM auf ${Math.min(16384, (profile.ram || 4096) + 2048)} MB erhöhen`, { ram: Math.min(16384, (profile.ram || 4096) + 2048) })] };
  }

  const dep = /Mod '([^']+)' \(([^)]+)\) (\S+) requires (?:any version|version [^\n]*?) of (?:mod )?'?([^'(]+?)'? \(([^)]+)\)([^\n]*)/.exec(text);
  if (dep) {
    const [, name, id, , depName, depId, rest] = dep;
    const have = byId(depId);
    const requirer = byId(id);
    if (/missing/.test(rest) || !have) {
      return { kind: 'dep-missing', title: Tx`Es fehlt ${depName.trim()}`, text: Tx`${name} braucht ${depName.trim()}, das nicht installiert ist.`, mod: requirer?.name || name, actions: [act('install', Tx`${depName.trim()} installieren`, { slug: depId })] };
    }
    return { kind: 'dep-version', title: Tx`${depName.trim()} hat die falsche Version`, text: Tx`${name} braucht eine andere Version von ${depName.trim()} (installiert: ${have.version}).`, mod: requirer?.name || name,
      actions: [...(have.projectId ? [act('update', Tx`${have.name} aktualisieren`, { projectId: have.projectId })] : []), ...modActions(requirer)] };
  }
  const miss = /Could not find required mod: ([\w.-]+) requires \{([\w.-]+)/.exec(text) || /Unmet dependency listing:[\s\S]*?- Mod ([\w.-]+)[^\n]*requires[^\n]*?([\w.-]+)/.exec(text);
  if (miss) {
    return { kind: 'dep-missing', title: Tx`Es fehlt ${miss[2]}`, text: Tx`${miss[1]} braucht ${miss[2]}, das nicht installiert ist.`, mod: miss[1], actions: [act('install', Tx`${miss[2]} installieren`, { slug: miss[2] })] };
  }

  if (/Duplicate mods? found|Duplicate mod/i.test(text)) {
    const ids = [...text.matchAll(/(?:Mod ID|mod id)[: ]+'?([\w.-]+)'?/gi)].map((x) => x[1]);
    const d = ids.map(byId).find(Boolean);
    return { kind: 'duplicate', title: Tx('Ein Mod ist doppelt installiert'), text: d ? Tx`${d.name} liegt mehrfach im mods-Ordner.` : Tx('Ein Mod liegt mehrfach im mods-Ordner.'), mod: d?.name, actions: [act('folder', Tx('mods-Ordner öffnen'))] };
  }

  const mixin = /Mixin (?:apply|transformation)[^\n]*?([\w.-]+)\.mixins?\.json|Critical injection failure[^\n]*?([\w.-]+)\.mixins?\.json|\[([\w.-]+)\.mixins?\.json[^\]]*\]/.exec(text) || /from mod ([\w.-]+)/.exec(text);
  if (mixin) {
    const cfg = (mixin[1] || mixin[2] || mixin[3] || '').replace(/^mixins?\./, '');
    const hit = byId(cfg) || byId(cfg.split('.')[0]) || [...mods.values()].find((x) => cfg && (cfg.includes(x.id) || x.id.includes(cfg)));
    if (hit) return { kind: 'mixin', title: Tx`${hit.name} passt nicht zu dieser Umgebung`, text: Tx`${hit.name} ${hit.version} konnte sich nicht ins Spiel einklinken. Meistens passt er nicht zu einem anderen Mod oder ist veraltet.`, mod: hit.name, actions: modActions(hit) };
  }

  const sus = /Suspected Mods?:\s*([^\n]+(?:\n\t[^\n]+)*)/.exec(text);
  if (sus && !/None/.test(sus[1].split('\n')[0])) {
    const cands = [...sus[1].matchAll(/\(([\w.-]+)\)/g)].map((x) => byId(x[1])).filter(Boolean).filter((x) => !/^(fabric|minecraft|java)/.test(x.id));
    if (cands.length) {
      const c = cands[0];
      return { kind: 'suspect', title: Tx`Absturz vermutlich durch ${c.name}`, text: Tx`Der Absturzbericht nennt ${cands.map((x) => x.name).join(', ')} als Verdächtige.`, mod: c.name, actions: cands.flatMap(modActions).slice(0, 4) };
    }
  }

  if (/GLFW error|WGL:|OpenGL|pixel format|EXCEPTION_ACCESS_VIOLATION/i.test(text)) {
    return { kind: 'gpu', title: Tx('Problem mit der Grafikkarte/dem Treiber'), text: Tx('Der Absturz kommt aus der Grafik. Aktualisiere den Grafiktreiber und deaktiviere testweise Shader und Grafik-Mods.'), actions: [] };
  }
  return null;
}

function analyze(profile, gameDir, since = 0) {
  const report = findReport(gameDir, since);
  const text = (report ? tail(report) : '') + '\n' + tail(path.join(gameDir, 'logs', 'latest.log'), 200 * 1024);
  let mods = new Map();
  try { mods = installedMods(profile); } catch {  }
  const diagnosis = diagnose(text, profile, mods);
  return { diagnosis, report };
}

module.exports = { analyze, diagnose, findReport, installedMods };
