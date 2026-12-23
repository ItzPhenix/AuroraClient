(() => {
  const FEATURED = [
    { name: 'Hypixel', address: 'mc.hypixel.net', cats: ['minigames', 'pvp'], lang: 'en' },
    { name: 'GommeHD.net', address: 'gommehd.net', cats: ['minigames', 'pvp', 'survival'], lang: 'de' },
    { name: 'GrieferGames', address: 'griefergames.net', cats: ['survival'], lang: 'de' },
    { name: 'CubeCraft', address: 'play.cubecraft.net', cats: ['minigames'], lang: 'en' },
    { name: 'Wynncraft', address: 'play.wynncraft.com', cats: ['rpg'], lang: 'en' },
    { name: 'MCC Island', address: 'play.mccisland.net', cats: ['minigames'], lang: 'en' },
    { name: 'ManaCube', address: 'play.manacube.com', cats: ['survival', 'minigames'], lang: 'en' },
    { name: 'BlocksMC', address: 'blocksmc.com', cats: ['minigames', 'pvp'], lang: 'en' },
    { name: 'Minemen Club', address: 'minemen.club', cats: ['pvp'], lang: 'en' },
    { name: '2b2t', address: '2b2t.org', cats: ['anarchy'], lang: 'en' },
  ];
  const CATS = { '': Tx('Alle'), mine: Tx('Meine Server'), minigames: Tx('Minispiele'), pvp: 'PvP', survival: Tx('Survival'), rpg: 'RPG', anarchy: Tx('Anarchie') };
  const V = { cat: '', q: '', sort: 'players', st: {}, mine: [], seq: 0 };

  const list = () => {
    const mine = V.mine.map((s) => ({ name: s.name, address: s.address, cats: ['mine'], lang: '', id: s.id }));
    const known = new Set(mine.map((s) => s.address.toLowerCase()));
    return [...mine, ...FEATURED.filter((f) => !known.has(f.address))];
  };
  const shown = () => {
    const q = V.q.trim().toLowerCase();
    const l = list().filter((s) => (!V.cat || s.cats.includes(V.cat)) && (!q || s.name.toLowerCase().includes(q) || s.address.includes(q)));
    const st = (s) => V.st[s.address];
    const by = {
      players: (a, b) => (st(b)?.players?.online ?? -1) - (st(a)?.players?.online ?? -1),
      ping: (a, b) => (st(a)?.ping ?? 1e9) - (st(b)?.ping ?? 1e9),
      name: (a, b) => a.name.localeCompare(b.name),
    }[V.sort];
    return l.sort((a, b) => (a.cats.includes('mine') ? 0 : 1) - (b.cats.includes('mine') ? 0 : 1) || by(a, b));
  };
  const pingCls = (p) => (p == null ? '' : p < 60 ? 'good' : p < 150 ? 'mid' : 'bad');
  const bars = (p) => `<span class="sv-bars ${pingCls(p)}">${[1, 2, 3, 4].map((k) => `<i style="height:${3 + k * 3}px" class="${p != null && p < [400, 150, 90, 50][k - 1] ? 'on' : ''}"></i>`).join('')}</span>`;
  const motdHtml = (m) => (m || []).map(([t, c]) => `<span${c ? ` style="color:${esc(c)}"` : ''}>${esc(t)}</span>`).join('');

  function row(s) {
    const st = V.st[s.address];
    const mine = s.cats.includes('mine');
    const off = st && !st.online;
    return `<div class="card mrow sv-row ${off ? 'off' : ''}">
      ${st?.icon ? `<img class="sv-ic" src="${esc(st.icon)}" alt="">` : `<div class="sv-ic noimg">${icon('server', 26)}</div>`}
      <div class="sv-main">
        <div class="sv-t"><b>${esc(s.name)}</b><span class="sv-addr" data-act="srv" data-do="copy" data-addr="${esc(s.address)}" title="${Tx('Adresse kopieren')}">${esc(s.address)} ${icon('copy', 11)}</span>${s.lang ? `<span class="pill">${s.lang.toUpperCase()}</span>` : ''}${mine ? `<span class="pill acc">${Tx('Meine')}</span>` : ''}</div>
        <div class="sv-motd">${st ? (st.online ? motdHtml(st.motd) || `<span class="sub">${esc(st.version || '')}</span>` : Tx('<span class="sub">Nicht erreichbar</span>')) : `<span class="sub">${spinner()} ${Tx('Frage an …')}</span>`}</div>
        <div class="sv-tags">${s.cats.filter((c) => c !== 'mine').map((c) => `<span class="mtag" data-act="srv" data-do="cat" data-id="${c}">${esc(CATS[c])}</span>`).join('')}${st?.version ? `<span class="sv-ver" title="${Tx('Version')}">${esc(st.version)}</span>` : ''}</div>
      </div>
      <div class="sv-side">
        <div class="sv-num">${st?.online ? `<b>${icon('users', 14)} ${Intl.NumberFormat(Tx.locale).format(st.players.online)}</b><span>/ ${Intl.NumberFormat(Tx.locale, { notation: 'compact' }).format(st.players.max)}</span>` : '<b>–</b>'}</div>
        <div class="sv-ping">${bars(st?.ping)}<span>${st?.ping != null ? `${st.ping} ms` : ''}</span></div>
        <div class="row" style="gap:6px;flex-wrap:nowrap">
          ${mine ? `<button class="btn sm danger" data-act="srv" data-do="remove" data-id="${esc(s.id)}" title="${Tx('Entfernen')}">${icon('trash', 14)}</button>` : `<button class="btn sm ghost" data-act="srv" data-do="add" data-name="${esc(s.name)}" data-addr="${esc(s.address)}" title="${Tx('Zu meinen Servern')}">${icon('plus', 14)}</button>`}
          <button class="btn sm ghost" data-act="sc-server" data-name="${esc(s.name)}" data-addr="${esc(s.address)}" title="${Tx('Verknüpfung auf dem Desktop')}">${icon('desktop', 14)}</button>
          <button class="btn sm pri" data-act="join" data-addr="${esc(s.address)}" ${off ? 'disabled' : ''}>${icon('play', 14)} ${Tx('Beitreten')}</button>
        </div>
      </div>
    </div>`;
  }
  function paint() { const box = $('#sv-list'); if (box) box.innerHTML = shown().map(row).join('') || Tx('<div class="empty"><p>Keine Server gefunden.</p></div>'); }
  async function refresh(force) {
    const seq = ++V.seq; const todo = list().filter((s) => force || !V.st[s.address]);
    if (force) for (const s of todo) delete V.st[s.address];
    paint();
    let i = 0;
    const worker = async () => { while (i < todo.length && seq === V.seq) { const s = todo[i++]; V.st[s.address] = await api('servers:ping', s.address).catch(() => ({ online: false })); if (seq === V.seq) paint(); } };
    await Promise.all(Array.from({ length: 6 }, worker));
  }

  async function view() {
    V.mine = await api('servers:list').catch(() => []);
    const p = cur();
    return Tx`<div class="head"><div><h1>Server</h1><p class="sub">Beliebte Server und deine eigenen, mit Ping von deinem PC aus. „Beitreten“ startet ${p ? `<b>${esc(p.name)}</b> (${esc(p.mc)})` : Tx('dein Profil')} und verbindet direkt.</p></div>
      <div class="row">${profileSelect()}<button class="btn" data-act="srv" data-do="refresh">${icon('refresh', 15)} Aktualisieren</button><button class="btn pri" data-act="srv" data-do="new">${icon('plus', 15)} Server hinzufügen</button></div></div>
      <div class="row" style="margin-bottom:12px"><div class="search">${icon('search', 16)}<input type="search" id="sv-q" placeholder="${Tx('Server suchen …')}" value="${esc(V.q)}"></div>
        <select id="sv-sort"><option value="players">${Tx('Meiste Spieler')}</option><option value="ping">${Tx('Bester Ping')}</option><option value="name">${Tx('Name')}</option></select></div>
      <div class="mcats">${Object.entries(CATS).map(([k, l]) => `<button class="chip ${V.cat === k ? 'on' : ''}" data-act="srv" data-do="cat" data-id="${k}">${esc(l)}</button>`).join('')}</div>
      <div class="list mlist" id="sv-list"></div>
      <p class="sub" style="margin-top:14px;font-size:12px">${Tx('Die Liste ist eine Auswahl bekannter Server; Aurora Client gehört zu keinem davon. Ob ein Server deine Minecraft-Version unterstützt, steht unter „Version“.')}</p>`;
  }
  function after() {
    $('#sv-sort').value = V.sort;
    $('#sv-sort').onchange = (e) => { V.sort = e.target.value; paint(); };
    $('#sv-q').oninput = (e) => { V.q = e.target.value; paint(); };
    refresh(false);
  }
  const DO = {
    refresh: () => refresh(true),
    cat: (el) => { V.cat = V.cat === el.dataset.id ? '' : el.dataset.id; document.querySelectorAll('.mcats .chip').forEach((b) => b.classList.toggle('on', b.dataset.id === V.cat)); paint(); },
    copy: (el) => navigator.clipboard.writeText(el.dataset.addr).then(() => toast(Tx('Adresse kopiert'), 'ok')),
    async add(el) { await guard(() => api('servers:add', el.dataset.name, el.dataset.addr), Tx('Zu deinen Servern hinzugefügt')); V.mine = await api('servers:list'); paint(); },
    async remove(el) { await guard(() => api('servers:remove', el.dataset.id)); V.mine = await api('servers:list'); paint(); },
    new() {
      openModal(Tx`<h1>Server hinzufügen</h1><div class="field"><label class="f">Name</label><input type="text" id="sv-n" placeholder="Mein Server"></div><div class="field"><label class="f">Adresse</label><input type="text" id="sv-a" placeholder="play.example.net"></div>
        <div class="foot"><button class="btn" id="sv-x">Abbrechen</button><button class="btn pri" id="sv-y">Hinzufügen</button></div>`);
      $('#sv-x').onclick = closeModal;
      $('#sv-y').onclick = async () => { try { await api('servers:add', $('#sv-n').value, $('#sv-a').value); } catch (e) { toast(e.message, 'err'); return; } closeModal(); V.mine = await api('servers:list'); refresh(false); };
    },
  };
  window.ServerBrowser = { view, after, iconOf: (a) => V.st[a]?.icon || '', act: (el) => DO[el.dataset.do]?.(el) };
})();
