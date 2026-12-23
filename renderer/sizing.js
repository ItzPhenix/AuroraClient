(() => {
  const STEPS = [0.8, 0.9, 1, 1.1, 1.25, 1.5];
  const DENSITY = { compact: Tx('Kompakt'), normal: Tx('Normal'), roomy: Tx('Luftig') };
  const WIDTH = { normal: Tx('Normal'), wide: Tx('Breit'), full: Tx('Ganzes Fenster') };
  let Z = { value: 1, factor: 1 };
  const pct = (v) => Math.round(v * 100) + ' %';
  const pick = (map, v) => (Object.hasOwn(map, v) ? v : 'normal');
  const density = () => pick(DENSITY, S.settings?.density);
  const width = () => pick(WIDTH, S.settings?.viewWidth);
  const chips = (act, list, on) => `<span class="row sz-chips">${list.map(([id, label]) => `<button class="btn sm ${String(on) === String(id) ? 'pri' : 'ghost'}" data-act="${act}" data-id="${id}" aria-pressed="${String(on) === String(id)}">${label}</button>`).join('')}</span>`;

  function apply() {
    const r = document.documentElement;
    r.dataset.density = density(); r.dataset.width = width();
  }
  const note = () => (Z.factor < Z.value ? Tx`Dein Fenster ist gerade zu klein dafür, darum sind es im Moment ${pct(Z.factor)}.` : Tx('Gilt für den ganzen Launcher. Schneller geht es mit Strg + und Strg −, Strg 0 setzt zurück.'));
  function html() {
    return `<h2>${icon('image', 15)} ${Tx('Größe & Dichte')}</h2>
      ${srow(Tx('Größe'), note(), chips('ui-scale', STEPS.map((v) => [v, pct(v)]), Z.value))}
      ${srow(Tx('Dichte'), Tx('Wie eng Karten und Listen stehen. Kompakt zeigt mehr auf einmal.'), chips('ui-density', Object.entries(DENSITY), density()))}
      ${srow(Tx('Breite'), Tx('Wie viel Platz die Seiten auf großen Bildschirmen nutzen.'), chips('ui-width', Object.entries(WIDTH), width()))}`;
  }
  const card = () => `<div class="scard" id="sz-card">${html()}</div>`;
  function draw() { const el = $('#sz-card'); if (el) el.innerHTML = html(); }

  function onScale(s) {
    if (!s) return;
    Z = s;
    document.documentElement.style.setProperty('--zf', s.factor);
    if (S.settings) S.settings.uiScale = s.value;
    draw();
    if (s.key) hint();
  }
  let timer = 0;
  function hint() {
    let el = $('#sz-hint');
    if (!el) { el = document.createElement('div'); el.id = 'sz-hint'; el.setAttribute('role', 'status'); document.body.append(el); }
    el.textContent = pct(Z.factor); el.classList.add('on');
    clearTimeout(timer); timer = setTimeout(() => el.classList.remove('on'), 1100);
  }

  async function save(patch) {
    Object.assign(S.settings, patch);
    apply(); draw();
    await guard(() => api('settings:save', patch));
  }
  Object.assign(actions, {
    'ui-scale': (el) => save({ uiScale: +el.dataset.id }),
    'ui-density': (el) => save({ density: el.dataset.id }),
    'ui-width': (el) => save({ viewWidth: el.dataset.id }),
  });
  aurora.on('ui-scale', onScale);
  api('ui:scale').then(onScale).catch(() => {});
  window.Sizing = { apply, card };
  apply();
})();
