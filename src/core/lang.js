'use strict';
const { app } = require('electron');
const S = require('./store');
const Tx = require('../../renderer/i18n');

const GERMAN = ['DE', 'AT', 'CH', 'LI', 'LU'];
const SOURCES = [
  ['https://www.cloudflare.com/cdn-cgi/trace', (t) => (/^loc=([A-Z]{2})$/m.exec(t) || [])[1]],
  ['https://api.country.is/', (t) => JSON.parse(t).country],
];

async function country() {
  for (const [url, parse] of SOURCES) {
    try {
      const r = await fetch(url, { signal: AbortSignal.timeout(4000), headers: { 'User-Agent': 'Mozilla/5.0' } });
      const c = r.ok ? parse(await r.text()) : '';
      if (/^[A-Z]{2}$/.test(c || '') && c !== 'XX' && c !== 'T1') return c;
    } catch {  }
  }
  return '';
}

function resolve() {
  const st = S.get().settings;
  if (st.lang === 'de' || st.lang === 'en') return st.lang;
  if (st.langCountry) return GERMAN.includes(st.langCountry) ? 'de' : 'en';
  return /^de/i.test(app.getLocale() || '') ? 'de' : 'en';
}

async function init(wait = 2500) {
  const st = S.get().settings;
  if (st.lang !== 'de' && st.lang !== 'en') {
    const p = country().then((c) => { if (c && c !== st.langCountry) { st.langCountry = c; S.save(); } });
    if (!st.langCountry) await Promise.race([p, new Promise((r) => setTimeout(r, wait))]);
  }
  Tx.setLang(resolve());
}

module.exports = { init, resolve, country };
