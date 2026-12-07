(() => {
  const ORDER = [7, 19, 2, 14, 23, 10, 16, 5, 21, 12, 1, 18, 9, 24, 13, 4, 20, 8, 22, 3, 17, 11, 6, 15];
  const COLORS = [['#a3202b', '#7d141e'], ['#14532d', '#0c3a1f'], ['#b7872f', '#8c621a'], ['#1e3a5f', '#132742'], ['#7a2438', '#571627'], ['#0f5c55', '#0a413c']];
  const p = (d, extra = '') => `<path d="${d}" ${extra}/>`;
  const ORN = [
    p('M12 2.500l2.600 6.200 6.700.6-5 4.400 1.500 6.500L12 16.800l-5.800 3.400 1.500-6.500-5-4.400 6.700-.6z', 'fill="currentColor" fill-opacity=".28"'),
    p('M12 2l4.500 6h-2.300l4 5.200h-2.700L20 18.500H4l4.500-5.300H5.800l4-5.200H7.500z', 'fill="currentColor" fill-opacity=".28"') + p('M12 18.500V22'),
    p('M12 7.500a6.500 6.500 0 1 0 .01 0zM10.500 7.300V5h3v2.300M12 5V3M5.800 13c2 1.500 4 1.500 6.200 0s4.200-1.500 6.200 0', 'fill="currentColor" fill-opacity=".22"'),
    p('M12 3v18M4.200 7.500l15.600 9M19.800 7.500l-15.600 9M9.500 4.500L12 7l2.500-2.500M9.500 19.500L12 17l2.500 2.500M4 11l3.300-.9-.9-3.300M20 13l-3.300.9.9 3.300M20 11l-3.300-.9.9-3.300M4 13l3.300.9-.9 3.300'),
    p('M6 16V11a6 6 0 0 1 12 0v5l1.800 2.500H4.200zM10 18.500a2 2 0 0 0 4 0M12 5V3', 'fill="currentColor" fill-opacity=".22"'),
    p('M4 10h16v10H4zM3 7h18v3H3zM12 7v13M12 7C10 3 6.500 3 7 5.500 7.300 7 12 7 12 7zM12 7c2-4 5.500-4 5-1.500C16.700 7 12 7 12 7z', 'fill="currentColor" fill-opacity=".2"'),
    p('M9.500 22V9.500h5V22M12 9.500V8M12 7.500c2-1.800 1.300-3.600 0-5-1.300 1.400-2 3.200 0 5zM6 22h12', 'fill="currentColor" fill-opacity=".22"'),
    p('M8 21V9a4.500 4.500 0 0 1 9 0v1.500h-3V9a1.500 1.500 0 0 0-3 0v12zM8 17l3-2M8 12.500l3-2M11.500 5.200l1.800 2.300', 'fill="currentColor" fill-opacity=".2"'),
    p('M12 10.500a3.200 3.200 0 1 0 0-6.400 3.200 3.200 0 0 0 0 6.400zM12 21a5.200 5.200 0 1 0 0-10.400A5.200 5.200 0 0 0 12 21zM9 4.500h6M10 4.500V2h4v2.500M12 13.500v.01M12 16.500v.01M6.500 13L3 11M17.500 13l3.500-2', 'fill="currentColor" fill-opacity=".18"'),
    p('M8 3h6v9.500l4.500 3A2.500 2.500 0 0 1 17 20h-5.500A3.500 3.500 0 0 1 8 16.500zM7.500 3h7v3.200h-7z', 'fill="currentColor" fill-opacity=".2"'),
    p('M12 3.500a2.700 2.700 0 1 1 0 5.400 2.700 2.700 0 0 1 0-5.400zM9.500 9h5l5 1.200-.6 3-3.900-.8.6 8.100h-3l-.6-4.500-.6 4.500h-3l.6-8.100-3.900.8-.6-3z', 'fill="currentColor" fill-opacity=".24"'),
    p('M12 21c-5-1-7-5-6.500-10 4 0 6.500 3 6.500 10zM12 21c5-1 7-5 6.500-10-4 0-6.500 3-6.500 10zM12 8.800a2.200 2.200 0 1 0 0-4.400 2.200 2.200 0 0 0 0 4.400z', 'fill="currentColor" fill-opacity=".24"'),
  ];
  const ornSvg = (i) => `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.15" stroke-linecap="round" stroke-linejoin="round">${ORN[i % ORN.length]}</svg>`;
  const reduce = () => window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
  const cal = () => (typeof COSM !== 'undefined' ? COSM.eco?.calendar : null) || null;
  const inWindow = () => window.EventPacks?.available?.()?.id === 'advent';
  const state = { busy: 0, timer: 0, fresh: 0 };

  function open() {
    const c = cal(); if (!c) return 0;
    let n = 0; for (let d = 1; d <= c.today; d++) if (!c.opened[d]) n++;
    return n;
  }
  const todayOpen = () => { const c = cal(); return !!c && c.today > 0 && !c.opened[c.today]; };

  function itemName(item) {
    const [k, v] = item.split(':');
    const list = { cape: COSM.capes, color: COSM.colors, wings: COSM.wings, halo: COSM.halos, trail: COSM.trails }[k];
    if (k === 'title') return 'Badge ' + (COSM.badgeNames[v] || v);
    if (['hat', 'wing3', 'pet', 'aura', 'back', 'face'].includes(k)) return m3Name(k, v);
    const hit = list?.find((x) => x[0] === v);
    return hit ? hit[1] : v;
  }
  const KIND = { cape: Tx('Umhang'), title: 'Badge', color: Tx('Namensfarbe'), wings: Tx('Flügel'), halo: Tx('Heiligenschein'), trail: Tx('Spur'), hat: Tx('Hut'), wing3: Tx('Flügel'), pet: Tx('Begleiter'), aura: Tx('Aura'), back: Tx('Rückenteil'), face: Tx('Gesicht') };
  const daysTxt = (n) => (n === 1 ? Tx('1 Tag Aurora+') : Tx`${n} Tage Aurora+`);
  function itemPic(item, big) {
    const [k, v] = item.split(':');
    const model = ['hat', 'wing3', 'pet', 'aura', 'back', 'face'].includes(k); const w = model ? (big ? 576 : 288) : big ? 192 : 96; const h = w * 0.75;
    if (k === 'cape') return `<canvas class="calp" data-pic="${item}" width="${big ? 120 : 40}" height="${big ? 192 : 64}" style="${big ? '' : 'height:100%'}"></canvas>`;
    if (k === 'trail') return `<span class="cal-em">${esc(COSM.trails.find((x) => x[0] === v)?.[2] || '')}</span>`;
    return `<canvas class="calp" data-pic="${item}" width="${w}" height="${h}" style="${model ? `width:${big ? 288 : 96}px` : ''}"></canvas>`;
  }
  function paintPics(root) {
    root.querySelectorAll('canvas.calp').forEach((cv) => {
      const [k, v] = cv.dataset.pic.split(':');
      if (k === 'cape') drawCape(cv, v);
      else if (k === 'title') drawBadge(cv, v, cv.width > 100 ? 5 : 2);
      else if (k === 'wings') drawWingIcon(cv, v);
      else if (k === 'halo') drawHaloIcon(cv, v);
      else if (['hat', 'wing3', 'pet', 'aura', 'back', 'face'].includes(k)) cosSkin().then((skin) => drawModel(cv, m3Slot(k), v, skin));
    });
  }
  function inside(r) {
    if (!r) return '';
    const coins = r.coins ? `<b class="cal-c">${coinIcon(15)} ${fmtCoins(r.coins)}</b>` : '';
    if (r.item && !r.dup) return `<div class="cal-pic">${itemPic(r.item)}</div>${coins || `<b>${esc(itemName(r.item))}</b>`}`;
    if (r.days) return `<div class="cal-pic cal-plus">${icon('aplus', 34)}</div><b>${daysTxt(r.days)}</b>${coins}`;
    return `<div class="cal-pic">${coinIcon(44)}</div><b class="cal-c">+${fmtCoins(r.coins || 0)}</b>`;
  }
  const spoken = (r) => [r.coins ? `${fmtCoins(r.coins)} AuroraCoins` : '', r.item && !r.dup ? itemName(r.item) : '', r.days ? daysTxt(r.days) : ''].filter(Boolean).join(', ');

  function scene() {
    let s = 24; const rnd = () => { s = (s * 16807) % 2147483647; return s / 2147483647; };
    const f = (n) => n.toFixed(1);
    const stars = Array.from({ length: 70 }, () => `<circle cx="${f(rnd() * 1200)}" cy="${f(rnd() * 430)}" r="${f(0.6 + rnd() * 1.5)}" fill="#fff" opacity="${f(0.25 + rnd() * 0.65)}"/>`).join('');
    const fir = (x, y, h, c) => { const w = h * 0.5; let o = ''; for (let i = 0; i < 4; i++) { const t = y - h + (h * i) / 4.6; const b = t + h * 0.4; const ww = w * (0.32 + i * 0.23) / 1.02; o += `<path d="M${f(x)} ${f(t)}L${f(x + ww)} ${f(b)}Q${f(x)} ${f(b - h * 0.06)} ${f(x - ww)} ${f(b)}z" fill="${c}"/><path d="M${f(x)} ${f(t)}L${f(x + ww * 0.5)} ${f(t + (b - t) * 0.5)}Q${f(x)} ${f(t + (b - t) * 0.36)} ${f(x - ww * 0.5)} ${f(t + (b - t) * 0.5)}z" fill="#dbeafe" opacity=".55"/>`; } return o; };
    let back = ''; let front = '';
    for (let i = 0; i < 26; i++) back += fir(i * 48 + rnd() * 26, 560 + Math.sin(i / 3) * 18, 90 + rnd() * 80, '#12304a');
    for (let i = 0; i < 12; i++) front += fir((i < 6 ? i * 62 : 820 + (i - 6) * 72) + rnd() * 24, 690 + rnd() * 30, 150 + rnd() * 90, '#0d3324');
    return `<svg class="cal-scene" viewBox="0 0 1200 800" preserveAspectRatio="xMidYMax slice" aria-hidden="true">
      <defs><linearGradient id="calsky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#08122b"/><stop offset=".55" stop-color="#173a63"/><stop offset="1" stop-color="#4a6f96"/></linearGradient>
      <radialGradient id="calmoon"><stop offset="0" stop-color="#fff7dc" stop-opacity=".8"/><stop offset="1" stop-color="#fff7dc" stop-opacity="0"/></radialGradient>
      <linearGradient id="calsnow" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#f3f8ff"/><stop offset="1" stop-color="#a9c3e2"/></linearGradient></defs>
      <rect width="1200" height="800" fill="url(#calsky)"/>${stars}<circle cx="960" cy="130" r="150" fill="url(#calmoon)"/><circle cx="960" cy="130" r="48" fill="#fff6d8"/>
      <path d="M0 520Q200 430 420 500T820 480T1200 500V800H0z" fill="#8fb0d4"/>${back}
      <path d="M0 600Q260 520 560 600T1200 570V800H0z" fill="#c5d9ef"/>
      <g transform="translate(560 560)"><path d="M0 0h110v70H0z" fill="#5b3820"/><path d="M-14 4L55-52 124 4z" fill="#eef5ff"/><path d="M82-48h16v32H82z" fill="#6b4630"/><path d="M16 18h26v24H16zM68 18h26v24H68z" fill="#ffd166"/><path d="M46 34h18v36H46z" fill="#3a2212"/></g>
      ${front}<path d="M0 690Q300 620 640 690T1200 670V800H0z" fill="url(#calsnow)"/></svg>`;
  }
  function door(n, i) {
    const c = cal(); const [a, b] = COLORS[(i * 5 + Math.floor(i / 6)) % COLORS.length];
    const r = c?.opened[n]; const can = c && n <= c.today && !r;
    const cls = r ? 'open' : can ? (n === c.today ? 'can today' : 'can') : 'shut';
    const label = r ? Tx`Türchen ${n}, geöffnet: ${spoken(r)}` : can ? Tx`Türchen ${n} öffnen` : Tx`Türchen ${n}, öffnet am ${n}. Dezember`;
    return `<button class="cal-door ${cls} ${n === 24 ? 'big' : ''}" data-act="cal-open" data-n="${n}" aria-label="${esc(label)}" ${r ? `title="${esc(spoken(r))}"` : can ? '' : `title="${esc(Tx`Öffnet am ${n}. Dezember`)}"`} style="--c1:${a};--c2:${b};--i:${i}">
      <span class="cal-in">${inside(r)}</span>
      <span class="cal-lid"><span class="cal-orn">${ornSvg(n * 7 + i)}</span><span class="cal-num">${n}</span>${can || r ? '' : `<span class="cal-lock"><svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 11h12v9H6zM8.500 11V8a3.500 3.500 0 0 1 7 0v3"/></svg></span>`}</span></button>`;
  }
  function untilText(ts) {
    const m = Math.max(1, Math.ceil((ts - Date.now()) / 60000)); const h = Math.floor(m / 60);
    return h ? Tx`${h} Std. ${m % 60} Min.` : Tx`${m} Min.`;
  }
  function status() {
    const c = cal();
    if (!c) return `<p class="sub">${COSM.eco ? Tx('Der Kalender wird gerade vorbereitet. Schau gleich noch einmal vorbei.') : Tx('Der Aurora Hub ist nicht verbunden. Melde dich an, um Türchen zu öffnen.')}</p>`;
    const done = Object.keys(c.opened).length; const n = open();
    const msg = n ? (n === 1 ? (todayOpen() ? Tx('Dein heutiges Türchen wartet auf dich.') : Tx('Ein Türchen ist noch zu öffnen.')) : Tx`${n} Türchen sind noch zu öffnen.`)
      : c.today === 0 ? Tx('Am 1. Dezember geht es los.') : done >= 24 ? Tx('Alle Türchen geöffnet. Frohe Weihnachten!') : Tx('Für heute ist alles geöffnet.');
    const next = c.next > Date.now() ? Tx`Nächstes Türchen in <b>${untilText(c.next)}</b>` : c.today >= 24 && done < 24 ? Tx`Noch offen bis ${fmtDate(c.end - 1)}` : '';
    return Tx`<div class="cal-stat"><div><b>${msg}</b><span class="sub">${next}</span></div><div class="cal-prog"><span class="sub">${done} von 24 geöffnet</span><div class="pbar on"><i style="width:${(done / 24) * 100}%"></i></div></div></div>`;
  }
  async function view() {
    COSM.eco = (await api('coins:refresh').catch(() => null)) || COSM.eco || null;
    return Tx`<div class="head"><div><h1>Adventskalender</h1><p class="sub">Öffne jeden Tag ein Türchen. Verpasste Türchen kannst du bis zum 6. Januar nachholen.</p></div><div class="row"><div class="cos-bal" id="cal-bal"></div></div></div>
      <div id="cal-status"></div>
      <div class="cal-board" id="cal-board">${scene()}<div class="cal-grid">${ORDER.map(door).join('')}</div></div>`;
  }
  function after() {
    paintPics($('#cal-board') || document.body);
    drawStatus();
    clearInterval(state.timer);
    state.timer = setInterval(() => {
      if (S.view !== 'calendar') { clearInterval(state.timer); return; }
      drawStatus();
      const c = cal(); if (c?.next && Date.now() > c.next + 1500) api('coins:refresh').catch(() => {});
    }, 20000);
  }
  function drawStatus() {
    const s = $('#cal-status'); if (s) s.innerHTML = status();
    const b = $('#cal-bal'); if (b && COSM.eco) b.innerHTML = `${coinIcon(18)} <b>${fmtCoins(COSM.eco.coins)}</b>`;
  }
  function refresh() {
    if (S.view !== 'calendar') return;
    drawStatus();
    document.querySelectorAll('#cal-board .cal-door').forEach((el, i) => {
      const n = +el.dataset.n; if (n === state.fresh) return;
      const t = document.createElement('div'); t.innerHTML = door(n, i);
      if (t.firstElementChild.className.trim() !== el.className.trim()) { el.replaceWith(t.firstElementChild); paintPics(document.querySelector(`#cal-board .cal-door[data-n="${n}"]`)); }
    });
  }

  async function click(el) {
    const n = +el.dataset.n; const c = cal();
    if (!c) return toast(COSM.eco ? Tx('Der Kalender wird gerade vorbereitet.') : Tx('Der Aurora Hub ist nicht verbunden.'), 'err');
    if (c.opened[n]) { if (c.opened[n].item || c.opened[n].days) reveal(n, c.opened[n]); return; }
    if (n > c.today) { el.classList.remove('nope'); void el.offsetWidth; el.classList.add('nope'); toast(Tx`Dieses Türchen öffnet sich am ${n}. Dezember.`); return; }
    if (state.busy) return;
    state.busy = n; el.classList.add('wait');
    setTimeout(() => { if (state.busy === n) { state.busy = 0; el.classList.remove('wait'); } }, 8000);
    const ok = await guard(async () => { await api('calendar:open', n); return true; });
    if (!ok) { state.busy = 0; el.classList.remove('wait'); }
  }
  function opened({ day, reward }) {
    state.busy = 0;
    const c = cal(); if (c) c.opened[day] = reward;
    renderSide();
    const el = document.querySelector(`#cal-board .cal-door[data-n="${day}"]`);
    if (!el) return toast(Tx`Türchen ${day}: ${spoken(reward)}`, 'ok', 6000);
    state.fresh = day;
    el.querySelector('.cal-in').innerHTML = inside(reward); paintPics(el);
    el.title = spoken(reward);
    el.classList.remove('wait', 'can', 'today', 'nope'); el.classList.add('open', 'fresh');
    drawStatus();
    setTimeout(() => sparks(el), reduce() ? 0 : 350);
    setTimeout(() => {
      state.fresh = 0; el.classList.remove('fresh');
      if (reward.item || reward.days) reveal(day, reward);
      else toast(Tx`Türchen ${day}: ${spoken(reward)}`, 'ok', 5000);
    }, reduce() ? 100 : 1250);
  }
  function reveal(day, r) {
    const pic = r.item ? `<div class="cal-big">${itemPic(r.item, true)}</div>` : `<div class="cal-big cal-plus">${icon('aplus', 84)}</div>`;
    const title = r.item ? itemName(r.item) : daysTxt(r.days);
    const lines = [];
    if (r.item) lines.push(r.dup ? Tx`Das besitzt du schon, deshalb gibt es <b>${fmtCoins(r.coins)} AuroraCoins</b> dafür.` : Tx`${KIND[r.item.split(':')[0]]} · gehört dir jetzt dauerhaft.`);
    if (r.item && r.days) lines.push(`+ ${daysTxt(r.days)}`);
    if (r.coins && !r.dup) lines.push(Tx`Dazu gibt es <b>${fmtCoins(r.coins)} AuroraCoins</b>.`);
    if (r.days && !r.item) lines.push(Tx('Alle Vorteile von Aurora+ sind sofort aktiv.'));
    openModal(Tx`<span class="cal-kick">Türchen ${day}</span><h1>${esc(title)}</h1>${pic}<p class="sub" style="text-align:center">${lines.join('<br>')}</p>
      <div class="foot"><button class="btn" id="cal-x">Schließen</button>${r.item && !r.dup ? `<button class="btn pri" id="cal-go">${Tx('Zu den Cosmetics')}</button>` : ''}</div>`);
    paintPics($('#modal'));
    $('#cal-x').onclick = closeModal;
    if ($('#cal-go')) $('#cal-go').onclick = () => { closeModal(); go('cosmetics'); };
  }
  function sparks(el) {
    if (reduce() || !el.isConnected) return;
    const r = el.getBoundingClientRect(); const ox = r.left + r.width / 2; const oy = r.top + r.height / 2;
    const cols = ['#f4c24d', '#fff', '#ef4444', '#34d399', '#7dd3fc'];
    for (let i = 0; i < 38; i++) {
      const d = document.createElement('i'); d.className = 'cal-spark'; const z = 4 + Math.random() * 5;
      d.style.cssText = `left:${ox}px;top:${oy}px;width:${z}px;height:${z}px;background:${cols[i % cols.length]}`;
      document.body.append(d);
      const a = Math.random() * 6.283; const dist = 50 + Math.random() * 150;
      d.animate([{ transform: 'translate(0,0) scale(1)', opacity: 1 }, { transform: `translate(${Math.cos(a) * dist}px,${Math.sin(a) * dist + 60}px) scale(.2)`, opacity: 0 }], { duration: 850 + Math.random() * 600, easing: 'cubic-bezier(.15,.8,.3,1)' }).onfinish = () => d.remove();
    }
  }

  window.AdventCalendar = {
    available: inWindow, count: open, todayOpen, view, after, refresh, click, opened,
    icon: '<rect x="3" y="4" width="18" height="17" rx="2.500"/><path d="M12 4v17M3 12.500h18M16.500 8.200v.01M7.500 16.700v.01M7.500 8.200v.01"/>',
  };
})();
