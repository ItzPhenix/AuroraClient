(() => {
  const W = { d: null, all: false };
  const n = (v) => Math.round(v).toLocaleString(Tx.locale);
  const dt = (t) => new Date(t).toLocaleString(Tx.locale, { dateStyle: 'medium', timeStyle: 'short' });
  const span = (ms) => { const m = Math.floor(ms / 60000); return m < 60 ? Tx`${m} Min.` : m < 6000 ? Tx`${Math.floor(m / 60)} Std. ${m % 60} Min.` : Tx`${n(m / 60)} Std.`; };
  const dist = (m) => (m < 1000 ? `${n(m)} m` : `${(m / 1000).toLocaleString(Tx.locale, { maximumFractionDigits: 1 })} km`);
  const MODE = () => ({ survival: Tx('Überleben'), creative: Tx('Kreativ'), adventure: Tx('Abenteuer'), spectator: Tx('Zuschauer') });
  const LEVEL = () => ({ peaceful: Tx('Friedlich'), easy: Tx('Einfach'), normal: Tx('Normal'), hard: Tx('Schwer') });
  const KIND = () => ({ normal: Tx('Normal'), flat: Tx('Flachland'), amplified: Tx('Zerklüftet'), large_biomes: Tx('Große Biome'), debug: 'Debug' });
  const SKY = () => ({ clear: Tx('klar'), rain: Tx('Regen'), thunder: Tx('Gewitter') });
  const dim = (x) => ({ overworld: Tx('Oberwelt'), the_nether: Tx('Nether'), the_end: Tx('Ende') }[x] || String(x).replace(/^.*:/, '').replace(/_/g, ' '));
  const btn = (a, l, c = '', ic = '', extra = '') => `<button class="btn ${c}" data-wd="${a}" ${extra}>${ic ? icon(ic, 15) : ''}${l ? ' ' + l : ''}</button>`;
  const tile = (v, l) => `<div><b>${v}</b><span>${l}</span></div>`;
  const line = (l, v, copy = '') => (v ? `<div class="wd-l"><span>${l}</span><b>${v}</b>${copy ? `<button data-wd="copy" data-v="${esc(copy)}" title="${Tx('Kopieren')}">${icon('copy', 14)}</button>` : ''}</div>` : '');
  const at = (p) => p.join(' ');
  const place = (p, d) => (p ? `${at(p)}${d ? ` <small>${esc(dim(d))}</small>` : ''}` : '');

  function html(d) {
    const s = d.stats; const p = d.player; const list = W.all ? d.backups : d.backups.slice(0, 3);
    const tags = d.readable ? [MODE()[d.mode], d.hardcore ? Tx('Hardcore') : '', d.cheats ? Tx('Cheats an') : ''].filter(Boolean) : [];
    return `<div class="wd-head">${d.icon ? `<img src="${esc(d.icon)}" alt="">` : `<div class="wd-no">${icon('globe', 30)}</div>`}
        <div class="wd-t"><h1>${esc(d.title)}</h1><div class="wd-tags">${tags.map((t) => `<i class="ip-tag">${t}</i>`).join('')}</div>
          <span>${d.version ? `Minecraft ${esc(d.version)} · ` : ''}${Tx`zuletzt gespielt ${dt(d.mtime)}`}</span></div>
        <button class="wd-x" data-wd="close" title="${Tx('Schließen')}">${icon('x', 16)}</button></div>
      ${d.readable ? '' : `<p class="wd-warn">${Tx('Die Weltdatei (level.dat) lässt sich nicht lesen. Vielleicht ist sie beschädigt. Ein Backup kann helfen.')}</p>`}
      ${d.old ? `<p class="wd-warn">${Tx('Die Weltdatei (level.dat) ist beschädigt. Diese Angaben stammen aus der Sicherung, die Minecraft selbst anlegt.')}</p>` : ''}
      ${s ? `<div class="wd-tiles">${tile(span(s.time), Tx('Spielzeit'))}${tile(n(s.deaths), Tx('Tode'))}${tile(n(s.kills), Tx('Mobs besiegt'))}${tile(n(s.mined), Tx('Blöcke abgebaut'))}${tile(dist(s.walked), Tx('Zurückgelegt'))}${tile(n(d.done), Tx('Fortschritte'))}</div>` : ''}
      <div class="wd-cols"><div><h3>${Tx('Welt')}</h3>
          ${line('Seed', d.seed ? `<code>${esc(d.seed)}</code>` : '', d.seed)}${line(Tx('Schwierigkeit'), LEVEL()[d.difficulty])}${line(Tx('Welttyp'), KIND()[d.kind])}${line(Tx('Spieltag'), d.day ? `${n(d.day)} <small>${SKY()[d.rain]}</small>` : '')}
          ${line(Tx('Startpunkt'), place(d.spawn), d.spawn ? at(d.spawn) : '')}${line(Tx('Inventar behalten'), d.readable ? (d.keep ? Tx('Ja') : Tx('Nein')) : '')}${line(Tx('Enderdrache'), d.readable ? (d.dragon ? Tx('Besiegt') : Tx('Lebt noch')) : '')}
          ${line(Tx('Spieler bisher'), d.players ? n(d.players) : '')}${line(Tx('Datenpakete'), d.packs?.length ? `<small>${d.packs.map(esc).join(', ')}</small>` : '')}${line(Tx('Größe'), fmtBytes(d.size))}${line(Tx('Ordner'), d.title !== d.name ? esc(d.name) : '')}</div>
        ${p ? `<div><h3>${Tx('Dein Spieler')}</h3>${line(Tx('Position'), place(p.pos, p.dim), p.pos ? at(p.pos) : '')}${line(Tx('Letzter Tod'), place(p.death, p.deathDim), p.death ? at(p.death) : '')}
          ${line(Tx('Leben'), p.health === null ? '' : `${(Math.round(p.health) / 2).toLocaleString(Tx.locale)} / 10`)}${line(Tx('Hunger'), p.food === null ? '' : `${(p.food / 2).toLocaleString(Tx.locale)} / 10`)}${line('Level', p.xp === null ? '' : n(p.xp))}</div>` : ''}</div>
      <div class="wd-bk"><h3>${Tx('Backups')}${btn('backup', Tx('Jetzt sichern'), 'sm', 'plus')}</h3>
        ${list.map((b) => `<div class="wd-b"><span>${dt(b.mtime)}<small>${fmtBytes(b.size)}</small></span>${btn('restore', Tx('Wiederherstellen'), 'sm', 'refresh', `data-f="${esc(b.file)}"`)}${btn('drop', '', 'sm ghost', 'trash', `data-f="${esc(b.file)}" title="${Tx('Löschen')}"`)}</div>`).join('') || `<p class="sub">${Tx('Noch kein Backup von dieser Welt.')}</p>`}
        ${d.backups.length > list.length ? btn('all', Tx`${d.backups.length - list.length} ältere zeigen`, 'sm ghost') : ''}</div>
      <div class="foot">${btn('folder', Tx('Ordner'), 'ghost', 'folder')}${btn('short', Tx('Verknüpfung'), 'ghost', 'desktop')}${btn('play', Tx('Spielen'), 'pri', 'play')}</div>`;
  }
  function draw() {
    const box = $('#modal .wd');
    if (box) { const y = box.closest('.dialog').scrollTop; box.innerHTML = html(W.d); box.closest('.dialog').scrollTop = y; } else openModal(`<div class="wd">${html(W.d)}</div>`);
  }
  async function open(pid, name, keep = false) {
    if (!keep) { W.all = false; openModal(`<div class="wd"><div class="skel"></div></div>`); }
    const box = $('#modal .wd');
    try { W.d = await api('worlds:detail', pid, name); } catch (e) { if (box && box === $('#modal .wd')) closeModal(); toast(e.message, 'err'); return; }
    if (keep || box === $('#modal .wd')) draw();
  }
  const relist = () => { if (S.view === 'worlds') go('worlds'); else if (S.view === 'instance' && INST.tab === 'worlds') renderInstBody(false); };

  const DO = {
    close: closeModal,
    all: () => { W.all = true; draw(); },
    copy: async (b) => { try { await navigator.clipboard.writeText(b.dataset.v); toast(Tx('Kopiert'), 'ok'); } catch (e) { toast(e.message, 'err'); } },
    folder: () => api('profile:folder', W.d.pid, 'saves/' + W.d.name),
    short: () => actions['sc-world']({ dataset: { id: W.d.pid, name: W.d.name } }),
    play: () => { const { pid, name } = W.d; closeModal(); window.Palette.start(pid, { world: name }); },
    backup: async (b) => { const { pid, name } = W.d; b.disabled = true; b.innerHTML = `${spinner()} ${Tx('Sichere …')}`; await guard(() => api('worlds:backup', pid, name), Tx('Backup erstellt')); if ($('#modal .wd')) await open(pid, name, true); relist(); },
    restore: async (b) => {
      const { pid, name } = W.d; const f = b.dataset.f;
      if (await confirmDialog(Tx('Backup wiederherstellen?'), Tx('Die aktuelle Welt wird nicht gelöscht, sondern umbenannt (…_vor_wiederherstellung).'))) { await guard(() => api('worlds:restore', pid, f), Tx('Wiederhergestellt')); relist(); }
      open(pid, name);
    },
    drop: async (b) => {
      const { pid, name } = W.d; const f = b.dataset.f;
      if (await confirmDialog(Tx('Backup löschen?'), Tx('Dieses Backup wird endgültig von deinem Rechner entfernt.'), { danger: true })) { await guard(() => api('worlds:deleteBackup', pid, f)); relist(); }
      open(pid, name);
    },
  };
  document.addEventListener('click', (e) => { const b = e.target.closest?.('#modal .wd [data-wd]'); if (b && !b.disabled) DO[b.dataset.wd](b); });
  document.addEventListener('keydown', (e) => { if ((e.key === 'Enter' || e.key === ' ') && e.target.matches?.('[data-act="world-info"]')) { e.preventDefault(); e.target.click(); } });
  actions['world-info'] = (el) => open(el.dataset.id, el.dataset.name);
  window.WorldInfo = { open };
})();
