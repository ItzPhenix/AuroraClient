(function () {
  var EN = document.documentElement.lang === 'en';
  var T = EN ? {
    cats: { all: 'All', cape: 'Capes', wing3: 'Wings', wings: 'Wing effects', hat: 'Hats', pet: 'Pets', aura: 'Auras', back: 'Back items', face: 'Faces', halo: 'Halos', trail: 'Trails', color: 'Name colors', title: 'Badges', emote: 'Emotes' },
    rar: { all: 'All rarities', common: 'Common', rare: 'Rare', epic: 'Epic', legendary: 'Legendary', mythic: 'Mythic', divine: 'Divine' },
    buy: 'Buy', sure: 'Confirm purchase', owned: 'Owned', needPlus: 'Aurora+ only', free: 'Free', coins: 'Coins', hello: 'Signed in as ', plus: ' · Aurora+', none: 'Nothing found.', fail: 'Could not reach the server.', bought: 'Purchased!', short: 'Not enough coins'
  } : {
    cats: { all: 'Alle', cape: 'Capes', wing3: 'Flügel', wings: 'Flügel-Effekte', hat: 'Hüte', pet: 'Begleiter', aura: 'Auren', back: 'Rückenteile', face: 'Gesichter', halo: 'Heiligenscheine', trail: 'Spuren', color: 'Namensfarben', title: 'Badges', emote: 'Emotes' },
    rar: { all: 'Alle Seltenheiten', common: 'Gewöhnlich', rare: 'Selten', epic: 'Episch', legendary: 'Legendär', mythic: 'Mythisch', divine: 'Göttlich' },
    buy: 'Kaufen', sure: 'Kauf bestätigen', owned: 'Im Besitz', needPlus: 'Nur mit Aurora+', free: 'Gratis', coins: 'Coins', hello: 'Angemeldet als ', plus: ' · Aurora+', none: 'Nichts gefunden.', fail: 'Server nicht erreichbar.', bought: 'Gekauft!', short: 'Zu wenig Coins'
  };
  var API = '/auroraclient/hub/web/';
  var $ = function (id) { return document.getElementById(id); };
  var KEY = 'ac-store-token';
  var token = '', state = null, names = {}, cat = 'all', pending = '';
  var fmt = function (n) { return Number(n).toLocaleString(EN ? 'en-US' : 'de-DE'); };

  function post(path, body, tok) {
    var h = { 'Content-Type': 'application/json' };
    if (tok) h.Authorization = 'Bearer ' + tok;
    body = Object.assign({ lang: EN ? 'en' : 'de' }, body || {});
    return fetch(API + path, { method: 'POST', headers: h, body: JSON.stringify(body) }).then(function (r) { return r.json().then(function (j) { return { ok: r.ok, status: r.status, j: j }; }); });
  }
  function save(t) { try { if (t) sessionStorage.setItem(KEY, t); else sessionStorage.removeItem(KEY); } catch (e) {} }
  function err(msg) { var e = $('st-err'); e.textContent = msg || ''; e.hidden = !msg; }
  function show(st) {
    state = st; $('st-login').hidden = true; $('st-shop').hidden = false;
    $('st-name').textContent = T.hello + st.name; $('st-plus').textContent = st.premium && st.premium.active ? T.plus : '';
    $('st-coins').textContent = fmt(st.coins);
    render();
  }
  function logout() { if (token) post('logout', {}, token); token = ''; save(''); state = null; $('st-shop').hidden = true; $('st-login').hidden = false; err(''); }

  function rarities() {
    var s = $('st-r'); if (s.options.length) return;
    Object.keys(T.rar).forEach(function (k) { var o = document.createElement('option'); o.value = k; o.textContent = T.rar[k]; s.appendChild(o); });
  }
  function cats() {
    var box = $('st-cats'); box.textContent = '';
    var n = { all: 0 };
    Object.keys(state.catalog).forEach(function (k) {
      if (state.catalog[k].r === 'exclusive' && state.owned.indexOf(k) < 0) return;
      var kind = k.split(':')[0]; n[kind] = (n[kind] || 0) + 1; n.all++;
    });
    Object.keys(T.cats).forEach(function (k) {
      if (!n[k]) return;
      var b = document.createElement('button'); b.type = 'button'; b.className = 'st-cat' + (k === cat ? ' on' : '');
      var l = document.createElement('span'); l.textContent = T.cats[k];
      var c = document.createElement('small'); c.textContent = n[k];
      b.append(l, c);
      b.onclick = function () { cat = k; cats(); render(); }; box.appendChild(b);
    });
  }
  function item(k) {
    var c = state.catalog[k], kind = k.split(':')[0], id = k.split(':')[1];
    var owned = state.owned.indexOf(k) >= 0, plusOnly = !!c.plus && !(state.premium && state.premium.active);
    var el = document.createElement('div'); el.className = 'st-item r-' + c.r;
    var pv = document.createElement('div'); pv.className = 'st-pv';
    var im = new Image(); im.alt = ''; im.loading = 'lazy'; im.src = '/auroraclient/assets/img/store/' + kind + '-' + id + '.webp'; im.onerror = function () { im.remove(); pv.textContent = T.cats[kind] || kind; }; pv.appendChild(im);
    var meta = document.createElement('div'); meta.className = 'st-meta';
    var nm = document.createElement('h3'); nm.textContent = (names[k] && names[k][EN ? 'en' : 'de']) || id;
    var rb = document.createElement('span'); rb.className = 'st-rar'; rb.textContent = (state.rarities[c.r] && (EN ? T.rar[c.r] : state.rarities[c.r].name)) || c.r;
    meta.append(nm, rb);
    var btn = document.createElement('button'); btn.type = 'button'; btn.className = 'btn';
    if (owned) { btn.textContent = T.owned; btn.disabled = true; }
    else if (c.p === null) { btn.textContent = EN ? 'Exclusive' : 'Exklusiv'; btn.disabled = true; }
    else if (plusOnly) { btn.textContent = T.needPlus; btn.disabled = true; }
    else {
      var afford = state.coins >= c.p; btn.className += ' btn-primary';
      btn.textContent = pending === k ? T.sure + ' · ' + fmt(c.p) : T.buy + ' · ' + fmt(c.p);
      btn.disabled = !afford; if (!afford) btn.title = T.short;
      btn.onclick = function () { if (pending !== k) { pending = k; render(); return; } buy(k); };
    }
    if (owned) el.className += ' own';
    el.append(pv, meta, btn); return el;
  }
  function render() {
    if (!state) return;
    rarities(); cats();
    var q = $('st-q').value.trim().toLowerCase(), r = $('st-r').value || 'all', free = $('st-free').checked;
    var keys = Object.keys(state.catalog).filter(function (k) {
      var c = state.catalog[k]; if (c.r === 'exclusive' && state.owned.indexOf(k) < 0) return false;
      if (cat !== 'all' && k.split(':')[0] !== cat) return false;
      if (r !== 'all' && c.r !== r) return false;
      if (free && state.owned.indexOf(k) >= 0) return false;
      var n = ((names[k] && names[k][EN ? 'en' : 'de']) || k).toLowerCase();
      return !q || n.indexOf(q) >= 0;
    });
    var order = ['common', 'rare', 'epic', 'legendary', 'mythic', 'divine', 'exclusive'];
    keys.sort(function (a, b) { return (state.owned.indexOf(a) >= 0) - (state.owned.indexOf(b) >= 0) || order.indexOf(state.catalog[a].r) - order.indexOf(state.catalog[b].r) || ((names[a] && names[a].de) || a).localeCompare((names[b] && names[b].de) || b); });
    var g = $('st-grid'); g.textContent = '';
    if (!keys.length) { var p = document.createElement('p'); p.className = 'muted'; p.textContent = T.none; g.appendChild(p); return; }
    keys.forEach(function (k) { g.appendChild(item(k)); });
  }
  function buy(k) {
    pending = ''; var parts = k.split(':');
    post('buy', { k: parts[0], v: parts[1] }, token).then(function (r) {
      if (r.status === 401) { logout(); err(r.j.error); return; }
      var m = $('st-msg'); m.textContent = r.j.msg || ''; m.className = 'st-msg ' + (r.j.ok ? 'ok' : 'bad');
      if (r.j.coins !== undefined) show(r.j); else render();
    }).catch(function () { $('st-msg').textContent = T.fail; });
  }

  $('st-form').addEventListener('submit', function (e) {
    e.preventDefault(); err('');
    var code = $('st-code').value.replace(/\D/g, '');
    if (code.length !== 6) return err(EN ? 'Enter the 6-digit code.' : 'Bitte den 6-stelligen Code eingeben.');
    post('login', { code: code }).then(function (r) {
      if (!r.ok) return err(r.j.error || T.fail);
      token = r.j.token; save(token); $('st-code').value = ''; show(r.j);
    }).catch(function () { err(T.fail); });
  });
  $('st-code').addEventListener('input', function () { var d = this.value.replace(/\D/g, '').slice(0, 6); this.value = d.length > 3 ? d.slice(0, 3) + ' ' + d.slice(3) : d; });
  $('st-out').onclick = logout;
  ['st-q', 'st-r', 'st-free'].forEach(function (id) { $(id).addEventListener('input', render); $(id).addEventListener('change', render); });

  fetch('/auroraclient/assets/store-items.json').then(function (r) { return r.json(); }).then(function (j) {
    names = j;
    var t = ''; try { t = sessionStorage.getItem(KEY) || ''; } catch (e) {}
    if (t) post('state', {}, t).then(function (r) { if (r.ok) { token = t; show(r.j); } else save(''); });
  });
})();
