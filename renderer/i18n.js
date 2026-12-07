(() => {
  const isNode = typeof module !== 'undefined' && module.exports;
  const DICTS = { en: isNode ? require('./lang-en.js') : window.AURORA_LANG_EN };
  const ATTR = /\b(title|placeholder|alt|aria-label|label)="([^"]*)"/g;
  const TOKEN = /(^[^<>]*">|<[^>]*>|<[^>]*$)|([^<]+)/g;
  const MARK = /\u0001(\d+)\u0002/g;
  let lang = 'de'; let dict = null; let cache = new Map(); let tpl = new WeakMap();

  function keyOf(raw) {
    const order = [];
    const key = raw.replace(/\s+/g, ' ').trim().replace(MARK, (_, d) => { let i = order.indexOf(d); if (i < 0) i = order.push(d) - 1; return `{${i}}`; });
    return { key, order };
  }
  function seg(raw) {
    if (!/\p{L}/u.test(raw)) return raw;
    const { key, order } = keyOf(raw);
    const t = dict[key];
    if (t === undefined) return raw;
    const core = t.replace(/\{(\d+)\}/g, (m, i) => (order[i] === undefined ? m : `\u0001${order[i]}\u0002`));
    return /^\s*/.exec(raw)[0] + core + /\s*$/.exec(raw)[0];
  }
  function tr(src) {
    const whole = seg(src);
    if (whole !== src) return whole;
    return src.replace(TOKEN, (_, tag, text) => (tag ? tag.replace(ATTR, (_m, a, v) => `${a}="${seg(v)}"`) : seg(text)));
  }
  function Tx(s, ...vals) {
    if (Array.isArray(s)) {
      if (!dict) { let o = s[0]; for (let i = 0; i < vals.length; i++) o += vals[i] + s[i + 1]; return o; }
      let parts = tpl.get(s);
      if (!parts) { parts = tr(s.reduce((a, x, i) => a + `\u0001${i - 1}\u0002` + x)).split(MARK); tpl.set(s, parts); }
      let o = parts[0]; for (let i = 1; i < parts.length; i += 2) o += vals[+parts[i]] + parts[i + 1];
      return o;
    }
    if (!dict || typeof s !== 'string') return s;
    let r = cache.get(s);
    if (r === undefined) { r = tr(s); if (s.length < 400) { if (cache.size > 2000) cache.clear(); cache.set(s, r); } }
    return r;
  }
  Tx.setLang = (l) => { lang = l === 'en' ? 'en' : 'de'; dict = DICTS[lang] || null; cache = new Map(); tpl = new WeakMap(); };
  Tx.keyOf = keyOf; Tx.TOKEN = TOKEN; Tx.ATTR = ATTR;
  Object.defineProperty(Tx, 'lang', { get: () => lang });
  Object.defineProperty(Tx, 'locale', { get: () => (lang === 'en' ? 'en-US' : 'de-DE') });
  if (isNode) module.exports = Tx;
  else { Tx.setLang(window.aurora?.lang); document.documentElement.lang = lang; window.Tx = Tx; }
})();
