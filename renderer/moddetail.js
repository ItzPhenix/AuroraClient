const ModDetail = (() => {
  const PAGE = 50;
  const TAGS = new Set(['a', 'abbr', 'b', 'blockquote', 'br', 'caption', 'center', 'code', 'dd', 'del', 'details', 'div', 'dl', 'dt', 'em', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'hr', 'i', 'img', 'ins', 'kbd', 'li', 'mark', 'ol', 'p', 'pre', 's', 'span', 'strong', 'sub', 'summary', 'sup', 'table', 'tbody', 'td', 'tfoot', 'th', 'thead', 'tr', 'u', 'ul']);
  const DROP = new Set(['script', 'style', 'template', 'object', 'embed', 'form', 'svg', 'math', 'noscript', 'textarea', 'select', 'button']);
  const ATTRS = { img: ['src', 'alt', 'title', 'width', 'height'], a: ['href', 'title'], td: ['colspan', 'rowspan'], th: ['colspan', 'rowspan'], details: ['open'] };
  let st = null;
  let seq = 0;
  let busy = false;

  const safeUrl = (u) => { try { const x = new URL(u); return x.protocol === 'https:' ? x.href : ''; } catch { return ''; } };
  const youtube = (u) => (/(?:youtube(?:-nocookie)?\.com\/embed\/|youtu\.be\/|youtube\.com\/watch\?v=)([\w-]{6,20})/.exec(u || '') || [])[1];

  function video(node, into) {
    const src = safeUrl(node.getAttribute('src') || node.querySelector('source')?.getAttribute('src'));
    if (!src) return;
    const id = youtube(src);
    const a = document.createElement('a');
    a.setAttribute('href', id ? 'https://www.youtube.com/watch?v=' + id : src);
    a.className = 'mdv-video';
    if (id) {
      const img = document.createElement('img');
      img.src = `https://i.ytimg.com/vi/${id}/hqdefault.jpg`;
      img.alt = '';
      a.append(img);
    }
    const label = document.createElement('span');
    label.textContent = Tx('Video ansehen');
    a.append(label);
    into.append(a);
  }

  function clean(node, into) {
    for (const c of node.childNodes) {
      if (c.nodeType === 3) { into.append(c.textContent); continue; }
      if (c.nodeType !== 1) continue;
      const tag = c.localName;
      if (tag === 'iframe' || tag === 'video') { video(c, into); continue; }
      if (DROP.has(tag)) continue;
      if (!TAGS.has(tag)) { clean(c, into); continue; }
      const el = document.createElement(tag);
      for (const a of ATTRS[tag] || []) {
        if (!c.hasAttribute(a)) continue;
        let v = c.getAttribute(a);
        if (a === 'src' || a === 'href') v = safeUrl(v);
        if (v || a === 'open' || a === 'alt') el.setAttribute(a, v);
      }
      if (c.getAttribute('align') === 'center' || tag === 'center') el.className = 'mdv-center';
      if (tag === 'img') el.loading = 'lazy';
      clean(c, el);
      into.append(el);
    }
  }

  function html(target, source) {
    target.textContent = '';
    clean(new DOMParser().parseFromString(source, 'text/html').body, target);
    if (!target.textContent.trim() && !target.querySelector('img')) target.innerHTML = `<p class="sub">${esc(Tx('Keine Beschreibung vorhanden.'))}</p>`;
  }

  const profile = () => S.profiles.find((p) => p.id === st.profileId) || cur();
  const isPack = () => st.data.type === 'modpack';
  const loaderName = (l) => LOADERS[l] || l.charAt(0).toUpperCase() + l.slice(1);
  const profileLoaders = (p) => (p.loader === 'quilt' ? ['quilt', 'fabric'] : [p.loader]);
  const release = (v) => /^\d+(\.\d+)+$/.test(v);
  const mcSort = (a, b) => b.localeCompare(a, undefined, { numeric: true });
  const fits = (v) => {
    const p = profile();
    if (!p || !v.mc.includes(p.mc)) return false;
    return st.data.type !== 'mod' || profileLoaders(p).some((l) => v.loaders.includes(l));
  };
  const installed = () => st.installed.find((m) => m.projectId === st.data.id);
  const root = () => $('#modal .mdv');
  const alive = (n) => n === seq && !!root();

  function frame() {
    if (!root()) {
      openModal('');
      $('#modal .dialog').classList.add('sheet', 'mdv');
      root().addEventListener('click', onClick);
      root().addEventListener('change', onChange);
    }
    return root();
  }

  async function open(id, opts = {}) {
    const n = ++seq;
    const box = frame();
    box.innerHTML = `<div class="mdv-load">${spinner()}</div>`;
    let data;
    try { data = await api('project:get', id); }
    catch (e) {
      if (alive(n)) box.innerHTML = `<div class="mdv-load"><p>${esc(e.message)}</p><button class="btn" data-md="close">${esc(Tx('Schließen'))}</button></div>`;
      return;
    }
    if (!alive(n)) return;
    st = { data, stack: opts.stack || [], profileId: opts.profileId || cur()?.id, tab: opts.tab || 'desc', versions: null, error: '', installed: [], mc: '', loader: '', shown: PAGE };
    render();
    if (!isPack() && profile()) {
      const items = await api('mods:installed', profile().id).catch(() => []);
      if (!alive(n)) return;
      st.installed = items;
      head();
    }
    let list = [];
    let error = '';
    try { list = await api('project:versions', data.id); } catch (e) { error = e.message; }
    if (!alive(n)) return;
    st.versions = list;
    st.error = error;
    const p = profile();
    if (!isPack() && p) {
      if (list.some((v) => v.mc.includes(p.mc))) st.mc = p.mc;
      if (data.type === 'mod') st.loader = profileLoaders(p).find((l) => list.some((v) => v.loaders.includes(l))) || '';
    }
    head();
    if (st.tab === 'versions') body();
  }

  function render() {
    const count = st.data.gallery.length;
    root().innerHTML = `<div class="mdv-head"></div>
      <div class="mdv-tabs seg">
        <button data-md="tab" data-id="desc">${esc(Tx('Beschreibung'))}</button>
        ${count ? `<button data-md="tab" data-id="gallery">${esc(Tx('Galerie'))} (${count})</button>` : ''}
        <button data-md="tab" data-id="versions">${esc(Tx('Versionen'))}</button>
      </div>
      <div class="mdv-cols"><div class="mdv-main"></div><aside class="mdv-side">${side()}</aside></div>`;
    head();
    body();
  }

  function mainButton() {
    if (isPack()) {
      const latest = st.versions && (st.versions.find((v) => v.channel === 'release') || st.versions[0]);
      return `<button class="btn" data-md="tab" data-id="versions">${icon('layers', 15)} ${esc(Tx('Version wählen'))}</button>
        <button class="btn pri" data-md="install-pack" data-id="${latest ? esc(latest.id) : ''}" ${latest && !busy ? '' : 'disabled'}>${busy ? spinner() : icon('download', 15)} ${esc(Tx('Neueste installieren'))}</button>`;
    }
    const p = profile();
    if (!p) return '';
    if (installed()) return `<button class="btn" disabled>${icon('check', 15)} ${esc(Tx('Installiert'))}</button>`;
    const noLoader = st.data.type === 'mod' && (p.loader === 'vanilla' || p.loader === 'horizon');
    if (noLoader || (st.versions && !st.error && !st.versions.some(fits))) return `<button class="btn" disabled>${esc(Tx('Passt nicht zu diesem Profil'))}</button>`;
    return `<button class="btn pri" data-md="install">${icon('download', 15)} ${esc(Tx('Installieren'))}</button>`;
  }

  function head() {
    const box = root()?.querySelector('.mdv-head');
    if (!box) return;
    const d = st.data;
    const p = profile();
    box.innerHTML = `${st.stack.length ? `<button class="btn sm ghost" data-md="back">← ${esc(Tx('Zurück'))}</button>` : ''}
      ${d.icon ? `<img class="mdv-icon" src="${esc(d.icon)}" alt="">` : `<div class="noimg mdv-icon">${icon('puzzle', 30)}</div>`}
      <div class="mdv-title"><h1>${esc(d.title)}</h1><p>${esc(d.description)}</p>
        <div class="mdv-stats"><span>${icon('download', 13)} ${nfmt(d.downloads)}</span><span>${icon('heart', 13)} ${nfmt(d.follows)}</span><span>${icon('refresh', 13)} ${ago(Date.parse(d.updated))}</span>${!isPack() && p ? `<span>${esc(Tx('Profil'))}: <b>${esc(p.name)}</b> · ${esc(p.mc)} ${esc(loaderName(p.loader))}</span>` : ''}</div>
      </div>
      <div class="mdv-act">${mainButton()}<button class="btn" data-md="close">${esc(Tx('Schließen'))}</button></div>`;
  }

  function side() {
    const d = st.data;
    const env = { required: Tx('Erforderlich'), optional: Tx('Optional'), unsupported: Tx('Nicht unterstützt') };
    const block = (title, content) => (content ? `<div class="mdv-block"><h3>${esc(title)}</h3>${content}</div>` : '');
    const chips = (list) => list.map((x) => `<span class="mtag">${esc(x)}</span>`).join('');
    const link = (name, url) => (safeUrl(url) ? `<a href="${esc(safeUrl(url))}" data-md="link">${icon('globe', 14)} ${esc(name)}</a>` : '');
    const links = [link(Tx('Quellcode'), d.links.source), link(Tx('Fehler melden'), d.links.issues), link('Wiki', d.links.wiki), link('Discord', d.links.discord),
      ...d.links.donations.map((x) => link(x.name, x.url))].join('');
    return block(Tx('Plattformen'), chips(d.loaders.map(loaderName)))
      + block(Tx('Kategorien'), chips(d.categories.map((c) => MOD_CATS[d.type]?.[c] || MOD_CATS.mod[c] || c.replace(/-/g, ' '))))
      + block(Tx('Umgebung'), [env[d.client] ? `<div>${esc(Tx('Spiel'))}: ${esc(env[d.client])}</div>` : '', env[d.server] ? `<div>${esc(Tx('Server'))}: ${esc(env[d.server])}</div>` : ''].join(''))
      + block(Tx('Ersteller'), d.authors.map((a) => `<div>${esc(a.name)} <small>${esc(a.role)}</small></div>`).join(''))
      + block(Tx('Links'), links)
      + block(Tx('Details'), `${d.license ? `<div>${esc(Tx('Lizenz'))}: ${esc(d.license)}</div>` : ''}<div>${esc(Tx('Veröffentlicht'))}: ${new Date(d.published).toLocaleDateString(Tx.locale)}</div>`);
  }

  function body() {
    const box = root()?.querySelector('.mdv-main');
    if (!box) return;
    root().querySelectorAll('.mdv-tabs button').forEach((b) => b.classList.toggle('on', b.dataset.id === st.tab));
    if (st.tab === 'desc') {
      box.innerHTML = '<div class="mdv-md"></div>';
      html(box.firstChild, st.data.body);
    } else if (st.tab === 'gallery') {
      box.innerHTML = `<div class="mdv-gal">${st.data.gallery.map((g, i) => `<figure data-md="shot" data-id="${i}"><img src="${esc(g.url)}" loading="lazy" alt="">${g.title || g.description ? `<figcaption><b>${esc(g.title)}</b><span>${esc(g.description)}</span></figcaption>` : ''}</figure>`).join('')}</div>`;
    } else versions(box);
  }

  function versions(box) {
    if (!st.versions) { box.innerHTML = `<div class="mdv-load">${spinner()}</div>`; return; }
    if (st.error) { box.innerHTML = `<p class="sub">${esc(st.error)}</p>`; return; }
    const all = [...new Set(st.versions.flatMap((v) => v.mc))];
    const mcs = (all.some(release) ? all.filter(release) : all).sort(mcSort);
    const loaders = [...new Set(st.versions.flatMap((v) => v.loaders))];
    const option = (value, label, on) => `<option value="${esc(value)}" ${on ? 'selected' : ''}>${esc(label)}</option>`;
    const list = st.versions.filter((v) => (!st.mc || v.mc.includes(st.mc)) && (!st.loader || v.loaders.includes(st.loader)));
    const current = installed()?.versionId;
    const tag = { beta: '<span class="pill">Beta</span>', alpha: '<span class="pill">Alpha</span>' };
    const action = (v) => {
      if (isPack()) return `<button class="btn sm pri" data-md="install-pack" data-id="${esc(v.id)}" ${busy ? 'disabled' : ''}>${esc(Tx('Installieren'))}</button>`;
      if (current === v.id) return `<span class="pill acc">${esc(Tx('Installiert'))}</span>`;
      if (!fits(v)) return `<button class="btn sm" disabled title="${esc(Tx('Passt nicht zu diesem Profil'))}">${esc(Tx('Passt nicht'))}</button>`;
      return `<button class="btn sm pri" data-md="install-version" data-id="${esc(v.id)}">${esc(Tx('Installieren'))}</button>`;
    };
    const mcText = (v) => { const m = v.mc.filter(release).sort(mcSort); const x = m.length ? m : v.mc; return x.slice(0, 4).join(', ') + (x.length > 4 ? ` +${x.length - 4}` : ''); };
    box.innerHTML = `<div class="mdv-filter">
        <label>Minecraft <select data-filter="mc">${option('', Tx('Alle Versionen'), !st.mc)}${mcs.map((v) => option(v, v, st.mc === v)).join('')}</select></label>
        ${loaders.length > 1 ? `<label>Loader <select data-filter="loader">${option('', Tx('Alle'), !st.loader)}${loaders.map((l) => option(l, loaderName(l), st.loader === l)).join('')}</select></label>` : ''}
      </div>
      <p class="sub">${esc(isPack() ? Tx('Jede Installation legt ein neues Profil an.') : Tx('Eine gewählte Version bleibt bei „Alle aktualisieren“ erhalten.'))}</p>
      ${list.length ? list.slice(0, st.shown).map((v) => `<div class="mdv-ver card">
          <div class="mdv-vrow"><div class="info"><b>${esc(v.number)} ${tag[v.channel] || ''}</b><span>${esc(v.name || '')}</span><span>Minecraft ${esc(mcText(v))} · ${esc(v.loaders.map(loaderName).join(', '))} · ${new Date(v.date).toLocaleDateString(Tx.locale)} · ${icon('download', 12)} ${nfmt(v.downloads)}</span></div>
          <button class="btn sm ghost" data-md="log" data-id="${esc(v.id)}">${esc(Tx('Änderungen'))}</button>${action(v)}</div>
          <div class="mdv-md mdv-log" hidden></div>
        </div>`).join('') : `<p class="sub">${esc(Tx('Keine passenden Versionen gefunden.'))}</p>`}
      ${list.length > st.shown ? `<button class="btn" data-md="more">${esc(Tx('Mehr anzeigen'))}</button>` : ''}`;
  }

  function onChange(e) {
    const key = e.target.dataset.filter;
    if (!key) return;
    st[key] = e.target.value;
    st.shown = PAGE;
    body();
  }

  function onClick(e) {
    const anchor = e.target.closest('a[href]');
    if (anchor) {
      e.preventDefault();
      const href = anchor.getAttribute('href');
      const inner = /^https:\/\/(?:www\.)?modrinth\.com\/(?:mod|modpack|resourcepack|shader|plugin|datapack|project)\/([\w!@$().+,'-]+)\/?$/.exec(href);
      if (inner) open(inner[1], { profileId: st.profileId, stack: [...st.stack, st.data.id] });
      else if (safeUrl(href)) window.open(safeUrl(href), '_blank');
      return;
    }
    const el = e.target.closest('[data-md]');
    if (!el || el.disabled) return;
    const act = el.dataset.md;
    const id = el.dataset.id;
    if (act === 'close') closeModal();
    else if (act === 'back') open(st.stack[st.stack.length - 1], { profileId: st.profileId, stack: st.stack.slice(0, -1) });
    else if (act === 'tab') { st.tab = id; body(); }
    else if (act === 'more') { st.shown += PAGE; body(); }
    else if (act === 'shot') shot(+id);
    else if (act === 'log') log(el, id);
    else if (act === 'install-pack') installPack(el, id);
    else if (act === 'install') install(el, null);
    else if (act === 'install-version') install(el, id);
  }

  function shot(i) {
    const view = document.createElement('div');
    view.className = 'mdv-light';
    view.innerHTML = `<img src="${esc(st.data.gallery[i].full)}" alt="">`;
    view.addEventListener('click', (e) => { e.stopPropagation(); view.remove(); });
    root().append(view);
  }

  async function log(el, id) {
    const box = el.closest('.mdv-ver').querySelector('.mdv-log');
    box.hidden = !box.hidden;
    if (box.hidden || box.dataset.ready) return;
    box.innerHTML = spinner();
    try { html(box, await api('project:changelog', id)); box.dataset.ready = '1'; }
    catch (e) { box.textContent = e.message; }
  }

  async function install(el, versionId) {
    const p = profile();
    const d = st.data;
    const n = seq;
    el.disabled = true;
    el.innerHTML = `${spinner()} ${esc(Tx('Lädt …'))}`;
    const r = await guard(() => (versionId ? api('mods:installVersion', p.id, d.id, d.type, versionId) : api('mods:install', p.id, d.id, d.type)));
    if (r) {
      toast(r.installed.length ? Tx`${r.installed.join(', ')} installiert` : Tx('Version installiert'), 'ok');
      r.warnings.forEach((w) => toast(w, 'err', 7000));
    }
    if (S.view === 'mods') {
      await refreshInstalled();
      if (M.tab === 'installed' && M.type !== 'modpack') renderModBody();
      else if (r && p.id === cur().id) {
        const b = document.querySelector(`#results [data-act="install"][data-id="${d.id}"]`);
        if (b) { b.className = 'btn sm'; b.disabled = true; b.innerHTML = `${icon('check', 15)} ${esc(Tx('Installiert'))}`; }
      }
    } else if (S.view === 'instance') renderInstBody(true);
    if (!alive(n)) return;
    const items = await api('mods:installed', p.id).catch(() => st.installed);
    if (!alive(n)) return;
    st.installed = items;
    head();
    if (st.tab === 'versions') body();
  }

  async function installPack(el, versionId) {
    if (busy || !versionId) return;
    busy = true;
    const d = st.data;
    root().querySelectorAll('[data-md="install-pack"]').forEach((b) => { b.disabled = true; });
    el.innerHTML = `${spinner()} ${esc(Tx('Lädt …'))}`;
    const pid = await guard(() => api('mods:installPack', d.id, versionId));
    busy = false;
    if (pid) {
      toast(Tx('Modpack installiert, dein neues Profil ist fertig.'), 'ok');
      if (root()) closeModal();
      await reload();
      go('home');
    } else if (root()) { head(); body(); }
  }

  return { open };
})();
