const ID = /^g[a-z0-9]{4,16}$/;

function cleanGroups(list) {
  const seen = new Set(); const out = [];
  for (const g of Array.isArray(list) ? list : []) {
    const name = String(g?.name ?? '').replace(/\s+/g, ' ').trim().slice(0, 40);
    if (!ID.test(g?.id) || seen.has(g.id) || !name) continue;
    seen.add(g.id); out.push({ id: g.id, name, closed: !!g.closed });
    if (out.length >= 40) break;
  }
  return out;
}

function arrange(cfg, patch) {
  if (patch.groups) cfg.settings.profileGroups = cleanGroups(patch.groups);
  const ids = new Set((cfg.settings.profileGroups || []).map((g) => g.id));
  for (const p of cfg.profiles) {
    const v = patch.place && Object.hasOwn(patch.place, p.id) ? patch.place[p.id] : null;
    if (v && 'pin' in v) { if (v.pin) p.pin = true; else delete p.pin; }
    if (v && 'group' in v) { if (ids.has(v.group)) p.group = v.group; else delete p.group; }
    if (patch.groups && p.group && !ids.has(p.group)) delete p.group;
  }
  if (Array.isArray(patch.order)) {
    const at = new Map(patch.order.map((id, i) => [id, i]));
    const was = new Map(cfg.profiles.map((p, i) => [p, i]));
    cfg.profiles.sort((a, b) => (at.get(a.id) ?? 1e6 + was.get(a)) - (at.get(b.id) ?? 1e6 + was.get(b)));
  }
}

module.exports = { arrange, cleanGroups };
