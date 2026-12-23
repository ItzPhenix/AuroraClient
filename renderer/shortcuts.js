(() => {
  const N = 256;
  ICON.desktop = '<rect x="3" y="4" width="18" height="12" rx="2"/><path d="M8 20h8M12 16v4"/>';

  const load = (src) => new Promise((res) => {
    const im = new Image();
    im.onload = () => res(im);
    im.onerror = () => res(null);
    im.src = src;
  });
  const glyph = (name) => load('data:image/svg+xml;charset=utf-8,' + encodeURIComponent(icon(name, 132).replace('<svg ', '<svg xmlns="http://www.w3.org/2000/svg" ').replace(/currentColor/g, '#fff')));

  async function paint(p, picture, fallback) {
    const c = document.createElement('canvas');
    c.width = c.height = N;
    const g = c.getContext('2d');
    g.save();
    g.beginPath();
    g.roundRect(8, 8, N - 16, N - 16, 58);
    g.clip();
    g.fillStyle = /^#[0-9a-f]{3,8}$/i.test(p.color || '') ? p.color : '#8b5cf6';
    g.fillRect(0, 0, N, N);
    const shade = g.createLinearGradient(0, 0, 0, N);
    shade.addColorStop(0, 'rgba(255,255,255,.16)');
    shade.addColorStop(1, 'rgba(0,0,0,.28)');
    const img = picture && await load(picture);
    if (img) {
      g.imageSmoothingEnabled = img.width > 128;
      const s = Math.min(img.width, img.height);
      g.drawImage(img, (img.width - s) / 2, (img.height - s) / 2, s, s, 8, 8, N - 16, N - 16);
    } else {
      g.fillStyle = shade;
      g.fillRect(0, 0, N, N);
      const own = (p.icon || '').startsWith('p:') ? p.icon.slice(2) : '';
      const name = fallback || (ICON[own] ? own : '');
      const sym = name && await glyph(name);
      if (sym) g.drawImage(sym, (N - 132) / 2, (N - 132) / 2, 132, 132);
      else {
        g.fillStyle = '#fff';
        g.font = '700 136px "Segoe UI", system-ui, sans-serif';
        g.textAlign = 'center';
        g.textBaseline = 'middle';
        g.fillText((p.name || '?')[0].toUpperCase(), N / 2, N / 2 + 8);
      }
    }
    g.restore();
    const logo = await load('assets/app-icon.png');
    if (logo) g.drawImage(logo, N - 92, N - 92, 88, 88);
    return c.toDataURL('image/png');
  }

  async function make(target, name, picture, fallback) {
    const p = S.profiles.find((x) => x.id === target.id);
    if (!p) return;
    const file = await guard(async () => api('shortcut:create', target, name, await paint(p, picture, fallback)));
    if (file) toast(Tx`„${file}“ liegt auf deinem Desktop`, 'ok');
  }

  Object.assign(actions, {
    'sc-profile': (el) => {
      const p = S.profiles.find((x) => x.id === el.dataset.id);
      if (p) return make({ id: p.id }, p.name, (p.icon || '').startsWith('data:image/') ? p.icon : '');
    },
    'sc-world': async (el) => {
      const { id, name } = el.dataset;
      const list = await api('worlds:list', id).catch(() => null);
      return make({ id, world: name }, name, list?.worlds.find((w) => w.name === name)?.icon, 'globe');
    },
    'sc-server': (el) => {
      const p = cur();
      if (p) return make({ id: p.id, server: el.dataset.addr }, el.dataset.name, window.ServerBrowser.iconOf(el.dataset.addr), 'server');
    },
  });

  async function play(t) {
    if (!t) return;
    if (!S.profiles.some((p) => p.id === t.id)) { toast(Tx('Das Profil dieser Verknüpfung gibt es nicht mehr.'), 'err', 7000); return; }
    if (t.world && !(await api('worlds:names', t.id).catch(() => [])).some((w) => w.name === t.world)) { toast(Tx`Die Welt „${t.world}“ gibt es nicht mehr.`, 'err', 7000); return; }
    if ($('#modal').classList.contains('open')) closeModal();
    await guard(() => window.Palette.start(t.id, { ...(t.world && { world: t.world }), ...(t.server && { addr: t.server }) }));
  }

  aurora.on('shortcut-play', play);
  window.Shortcuts = { boot: async () => play(await api('shortcut:pending').catch(() => null)) };
})();
