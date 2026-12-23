const FIT = { list: [], hover: null };
const FIT_SLOTS = ['cape', 'wing3', 'hat', 'pet', 'aura', 'back', 'face', 'wings', 'halo', 'trail', 'color', 'title'];
const FIT_NAMES = () => ({ cape: Tx('Umhang'), wing3: Tx('Flügel'), hat: Tx('Hut'), pet: Tx('Begleiter'), aura: Tx('Aura'), back: Tx('Rückenteil'), face: Tx('Gesicht') });
const FIT_SETS = [
  { cape: 'soulking', wing3: 'soulwing', hat: 'lichcrown', pet: 'reaper', aura: 'souls', back: 'scythe', face: 'lichmask' },
  { cape: 'moonlight', wing3: 'moonwing', hat: 'mooncrown', pet: 'moonrabbit', aura: 'moonphase', back: 'moonblade', face: 'moonveil' },
  { cape: 'bladestorm', wing3: 'swordwing', hat: 'bladecrown', pet: 'livingsword', aura: 'swordring', back: 'runeblade', face: 'knighthelm' },
  { cape: 'frostking', wing3: 'icewing', hat: 'icecrown', pet: 'penguin', aura: 'blizzard', back: 'icestaff', face: 'frostmask' },
  { cape: 'cosmos', wing3: 'starwing', hat: 'saturn', pet: 'planet', aura: 'nebula', back: 'comet', face: 'starvisor' },
  { cape: 'dragonfire', wing3: 'dragonlord', hat: 'dragonhorns', pet: 'wyvern', aura: 'hellfire', back: 'dragonblade', face: 'dragonmask' },
  { cape: 'deepsea', wing3: 'manta', hat: 'coralcrown', pet: 'octopus', aura: 'tide', back: 'trident', face: 'pearlmask' },
  { cape: 'chrono', wing3: 'gearwing', hat: 'steamhat', pet: 'clockbot', aura: 'chrono', back: 'hourglass', face: 'steamgoggles' },
  { cape: 'grove', wing3: 'leafwing', hat: 'leafcrown', pet: 'firefly', aura: 'grove', back: 'vinebow', face: 'leafmask' },
  { cape: 'sugarland', wing3: 'candywing', hat: 'cupcake', pet: 'gummybear', aura: 'sweets', back: 'lollipop', face: 'candyglasses' },
  { cape: 'pharaoh', wing3: 'scarab', hat: 'pharaoh', pet: 'scarab', aura: 'sandstorm', back: 'ankh', face: 'goldmask' },
  { cape: 'shadowclan', wing3: 'shadowwing', hat: 'ninjaband', pet: 'crow', aura: 'inkstorm', back: 'kunai', face: 'shadowmask' },
  { cape: 'rainbowsky', wing3: 'rainbowwing', hat: 'cloudcrown', pet: 'pony', aura: 'rainbow', back: 'starwand', face: 'starglasses' },
  { cape: 'bloodmoon', wing3: 'vampwing', hat: 'vampcrown', pet: 'skull', aura: 'bloodmoon', back: 'coffin', face: 'vampfangs' },
  { cape: 'reactor', wing3: 'jetwing', hat: 'antenna', pet: 'robodog', aura: 'hologrid', back: 'railgun', face: 'robovisor' },
  { cape: 'shogun', wing3: 'sakura', hat: 'kabuto', pet: 'kitsune', aura: 'sakura', back: 'shogun', face: 'kitsune' },
  { cape: 'tempest', wing3: 'storm', pet: 'thunderbird', aura: 'tempest', back: 'stormhammer', face: 'tempest' },
  { cape: 'celestial', pet: 'seraph', aura: 'celestial', back: 'celestial', face: 'celestial' },
  { cape: 'abyss', pet: 'voidling', aura: 'abyss', back: 'abyss', face: 'abyss' },
  { cape: 'solar', pet: 'phoenixling', aura: 'solar', back: 'solar', face: 'solar' },
];
const fitSetName = (s) => COSM.capes.find(([id]) => id === s.cape)?.[1] || s.cape;
const fitFull = (look) => Object.fromEntries(FIT_SLOTS.map((k) => [k, look[k] || '']));
const fitSetLook = (s) => ({ ...fitFull(s), color: COSM.cur.color || '', title: COSM.cur.title || '', trail: COSM.cur.trail || '', halo: s.hat ? '' : COSM.cur.halo || '' });
const fitMissing = (look) => FIT_SLOTS.filter((k) => look[k]).map((k) => ({ k, v: look[k], it: cosItem(k, look[k]) })).filter((x) => x.it && !x.it.owned);
const fitBuyable = (look) => fitMissing(look).filter((x) => x.it.p != null && !x.it.plusLock);
const fitSame = (look) => FIT_SLOTS.every((k) => (look[k] || '') === (COSM.cur[k] || ''));

function fitSection() {
  const mine = FIT.list.map((o) => `<div class="card lift cos-fit ${fitSame(o.look) ? 'on' : ''}" data-act="fit-wear" data-id="${esc(o.id)}"><canvas data-fit="m:${esc(o.id)}" width="300" height="380"></canvas>
      <div class="cf-t"><b>${esc(o.name)}</b><button class="btn ghost sm" data-act="fit-more" data-id="${esc(o.id)}" title="${Tx('Mehr')}">${icon('more', 16)}</button></div></div>`).join('');
  const sets = FIT_SETS.map((s, i) => {
    const look = fitSetLook(s); const miss = fitMissing(s); const price = fitBuyable(s).reduce((n, x) => n + x.it.p, 0); const all = FIT_SLOTS.filter((k) => s[k]).length;
    const state = !COSM.eco ? Tx`${all} Teile` : miss.length ? `${coinIcon(11)} ${fmtCoins(price)} · ${all - miss.length}/${all}` : Tx('Vollständig');
    return `<div class="card lift cos-fit ${fitSame(look) ? 'on' : ''} ${miss.length ? 'locked' : ''}" data-act="fit-set" data-i="${i}"><canvas data-fit="s:${i}" width="300" height="380"></canvas><div class="cf-t"><b>${esc(fitSetName(s))}</b><span class="sub">${state}</span></div></div>`;
  }).join('');
  return `<section class="st-sec" data-cat="outfit"${(COSM.cat || 'cape') === 'outfit' ? '' : ' hidden'}>
    <div class="st-sh"><h2>${Tx('Meine Outfits')}</h2><p class="sub">${Tx('Ganze Looks speichern und mit einem Klick wechseln, im Spiel über die Taste H.')}</p></div>
    <div class="row cf-acts"><button class="btn pri sm" data-act="fit-save">${icon('plus', 15)} ${Tx('Aktuellen Look speichern')}</button><button class="btn sm" data-act="fit-random">${icon('refresh', 15)} ${Tx('Zufallslook')}</button></div>
    <div class="cos-fits">${mine || `<p class="sub">${Tx('Noch keine Outfits gespeichert.')}</p>`}</div>
    <div class="st-sh"><h2>${Tx('Fertige Sets')}</h2><p class="sub">${Tx('Klick = anprobieren.')}</p></div>
    <div class="cos-fits">${sets}</div></section>`;
}
const fitOf = (ref) => { const [t, id] = ref.split(':'); return t === 's' ? FIT_SETS[+id] : FIT.list.find((o) => o.id === id)?.look; };
async function fitDraw(cv, skin, yaw = 26) {
  const l = fitOf(cv.dataset.fit); if (!l) return;
  const an = l.cape ? (await capeAnims())[l.cape] || null : null;
  const cape = l.cape ? await cosImg2(`assets/cosmetics/cape/${l.cape}${an ? '_anim' : ''}.png`) : null;
  if (!cv.isConnected) return;
  const models = ['aura', 'back', 'wing3', 'hat', 'face', 'pet'].map((k) => m3Model(k, l[k]));
  Model3D.draw(cv, models, { full: true, alwaysDummy: true, skin: skin.img, slim: skin.slim, cape, capeAnim: an, yaw, pitch: 8, scale: cv.height / 62, cx: cv.width / 2, cy: cv.height / 2, focus: [0, 5, 0], flap: 14, t: 1.3 });
}
async function fitDrawAll() {
  const cvs = [...document.querySelectorAll('canvas[data-fit]')].filter((c) => !c.dataset.done && c.offsetParent);
  if (!cvs.length) return;
  const skin = await cosSkin();
  for (const c of cvs) {
    if (!c.isConnected) return;
    c.dataset.done = '1';
    await fitDraw(c, skin);
    const card = c.parentElement;
    card.onpointerenter = () => fitDraw(c, skin, 205);
    card.onpointerleave = () => fitDraw(c, skin);
    await new Promise((r) => requestAnimationFrame(r));
  }
}
function fitRefresh() {
  const sec = $('#st-main .st-sec[data-cat="outfit"]'); if (!sec) return;
  sec.outerHTML = fitSection();
  fitDrawAll();
}
function fitMark() {
  document.querySelectorAll('.cos-fit').forEach((el) => {
    const look = el.dataset.id ? FIT.list.find((o) => o.id === el.dataset.id)?.look : fitSetLook(FIT_SETS[+el.dataset.i]);
    el.classList.toggle('on', !!look && fitSame(look));
  });
  document.querySelectorAll('[data-act="cos-pick"]').forEach((n) => { if (n.dataset.k !== 'emote') n.classList.toggle('on', (COSM.cur[n.dataset.k] || '') === n.dataset.v); });
}
function fitBar() {
  const box = $('#cos-try'); if (!box) return;
  const t = COSM.try;
  box.hidden = !t;
  if (!t) { box.innerHTML = ''; return; }
  const buy = fitBuyable(t.look); const miss = fitMissing(t.look); const sum = buy.reduce((n, x) => n + x.it.p, 0); const lack = sum - (COSM.eco?.coins || 0);
  box.innerHTML = `<div class="ct-h"><span class="sub">${Tx('Anprobe')}</span><b>${esc(t.name)}</b></div>
    ${buy.length ? `<div class="sub">${buy.length === 1 ? Tx('Es fehlt 1 Teil') : Tx`Es fehlen ${buy.length} Teile`} · ${coinIcon(12)} ${fmtCoins(sum)}${lack > 0 ? `<br>${Tx`Dir fehlen noch ${fmtCoins(lack)} Coins.`}` : ''}</div>` : ''}
    <div class="ct-b">${buy.length && lack <= 0 ? `<button class="btn pri sm" data-act="fit-buy">${Tx('Kaufen & anziehen')}</button>` : ''}${miss.length < FIT_SLOTS.filter((k) => t.look[k]).length && !t.single ? `<button class="btn ${buy.length && lack <= 0 ? '' : 'pri'} sm" data-act="fit-wear-try">${miss.length ? Tx('Vorhandenes anziehen') : Tx('Anziehen')}</button>` : ''}<button class="btn ghost sm" data-act="fit-back">${Tx('Zurück')}</button></div>`;
}
function fitTry(name, look, single = false) {
  COSM.try = { name, look: { ...COSM.cur, ...look }, single };
  fitBar(); cosRefreshPreview();
}
function fitTryEnd() { if (!COSM.try) return; COSM.try = null; fitBar(); }
async function fitWear(look) {
  COSM.try = null;
  COSM.cur = await api('cosmetics:set', { ...COSM.cur, ...fitFull(look) }).catch(() => COSM.cur);
  fitBar(); fitMark(); cosRefreshPreview();
}
async function fitBuyAll(look) {
  for (const x of fitBuyable(look)) {
    await api('coins:buy', x.k, x.v);
    const end = Date.now() + 6000;
    while (!cosItem(x.k, x.v)?.owned && Date.now() < end) await new Promise((r) => setTimeout(r, 120));
    if (!cosItem(x.k, x.v)?.owned) { toast(Tx('Der Kauf wurde nicht bestätigt. Es wurde nichts weiter gekauft.'), 'err', 7000); return false; }
  }
  return true;
}
function fitNameDialog(title, value, done) {
  openModal(`<h1>${title}</h1><input type="text" id="fit-n" maxlength="24" value="${esc(value)}" placeholder="${Tx('Name des Outfits')}" style="width:100%;margin-top:14px"><div class="foot"><button class="btn" id="fit-c">${Tx('Abbrechen')}</button><button class="btn pri" id="fit-y">${Tx('Speichern')}</button></div>`);
  const i = $('#fit-n'); const go2 = () => { const v = i.value.trim(); if (!v) { i.focus(); return; } closeModal(); done(v); };
  $('#fit-c').onclick = closeModal; $('#fit-y').onclick = go2; i.onkeydown = (e) => { if (e.key === 'Enter') go2(); };
  setTimeout(() => { i.focus(); i.select(); }, 50);
}
const fitDo = async (...a) => { const r = await guard(() => api(...a)); if (r) { FIT.list = r; fitRefresh(); } return r; };
Object.assign(actions, {
  'fit-save': () => fitNameDialog(Tx('Outfit speichern'), Tx`Look ${FIT.list.length + 1}`, (n) => fitDo('outfits:add', n, fitFull(COSM.cur))),
  'fit-wear': (el) => { const o = FIT.list.find((x) => x.id === el.dataset.id); if (o) fitWear(o.look); },
  'fit-more': (el) => popMenu(el, [
    { act: 'fit-rename', icon: 'edit', label: Tx('Umbenennen'), data: { id: el.dataset.id } },
    { act: 'fit-over', icon: 'refresh', label: Tx('Mit aktuellem Look überschreiben'), data: { id: el.dataset.id } },
    '-',
    { act: 'fit-del', icon: 'trash', label: Tx('Löschen'), data: { id: el.dataset.id } },
  ]),
  'fit-rename': (el) => { const o = FIT.list.find((x) => x.id === el.dataset.id); if (o) fitNameDialog(Tx('Outfit umbenennen'), o.name, (n) => fitDo('outfits:update', o.id, { name: n })); },
  'fit-over': (el) => fitDo('outfits:update', el.dataset.id, { look: fitFull(COSM.cur) }),
  'fit-del': async (el) => { const o = FIT.list.find((x) => x.id === el.dataset.id); if (o && await confirmDialog(Tx('Outfit löschen?'), Tx`„${esc(o.name)}“ wird entfernt. Deine Cosmetics bleiben erhalten.`, { danger: true })) fitDo('outfits:delete', o.id); },
  'fit-set': (el) => { const s = FIT_SETS[+el.dataset.i]; fitTry(fitSetName(s), fitSetLook(s)); },
  'fit-back': () => { fitTryEnd(); cosRefreshPreview(); },
  'fit-wear-try': () => { if (COSM.try) fitWear(COSM.try.look); },
  'fit-buy': async () => {
    const t = COSM.try; if (!t) return;
    const buy = fitBuyable(t.look); const names = FIT_NAMES(); const sum = buy.reduce((n, x) => n + x.it.p, 0);
    if (!await confirmDialog(Tx`${esc(t.name)} kaufen?`, `${buy.map((x) => `${names[x.k] || x.k}: ${coinIcon(12)} ${fmtCoins(x.it.p)}`).join('<br>')}<br><br>${Tx`Zusammen ${fmtCoins(sum)} AuroraCoins.`}`)) return;
    if (await fitBuyAll(t.look)) { await fitWear(t.look); fitRefresh(); toast(Tx('Gekauft und angezogen.'), 'ok'); }
  },
  'fit-random': async () => {
    const chance = { cape: 1, wing3: 0.65, hat: 0.8, pet: 0.8, aura: 0.6, back: 0.35, face: 0.35 }; const look = {};
    const ids = (k) => (k === 'cape' ? COSM.capes.map(([id]) => id) : Object.keys(COS3D.models[m3Slot(k) + 's'] || {})).filter((id) => id && !(COS_CODE_ONLY.has(`${k}:${id}`) || COS_PERSONAL.has(`${k}:${id}`)) && (!COSM.eco || cosItem(k, id)?.owned));
    for (const [k, p] of Object.entries(chance)) { const l = ids(k); look[k] = l.length && Math.random() < p ? l[Math.floor(Math.random() * l.length)] : ''; }
    await fitWear({ ...COSM.cur, ...look, wings: look.wing3 ? '' : COSM.cur.wings });
  },
});
