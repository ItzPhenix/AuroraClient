const fs = require('fs');
const P = require('./paths');
const U = require('./util');

const defaults = () => ({
  profiles: [],
  selectedProfile: null,
  accounts: [],
  selectedAccount: null,
  servers: [],
  settings: { minimizeOnLaunch: false, defaultRam: 4096, autoInstallMod: true },
});

let cfg = null;

const read = (f) => {
  const v = JSON.parse(fs.readFileSync(f, 'utf8'));
  if (!v || typeof v !== 'object' || Array.isArray(v)) throw new Error('config');
  return v;
};

function load() {
  const bak = P.config + '.bak';
  try {
    const raw = read(P.config);
    try { fs.copyFileSync(P.config, bak); } catch {  }
    return raw;
  } catch (e) {
    if (e.code !== 'ENOENT') { try { fs.copyFileSync(P.config, `${P.config}.defekt-${Date.now()}`); } catch {  } }
    try { return read(bak); } catch { return {}; }
  }
}

function get() {
  if (!cfg) {
    const raw = load();
    const d = defaults();
    cfg = { ...d, ...raw, settings: { ...d.settings, ...(raw.settings || {}) } };
    cfg.accounts = (cfg.accounts || []).filter((a) => a.type !== 'offline');
    if (!cfg.accounts.some((a) => a.id === cfg.selectedAccount)) cfg.selectedAccount = cfg.accounts[0]?.id || null;
    delete cfg.settings.devOffline;
    cfg.servers = (cfg.servers || []).filter((s) => s.id !== 'aurorasmp');
    cfg.servers.unshift({ id: 'aurorasmp', name: 'AuroraSMP', address: 'mc.irgendwas.net', pinned: true });
  }
  return cfg;
}

function save() {
  U.writeJson(P.config, get());
}

module.exports = { get, save };
