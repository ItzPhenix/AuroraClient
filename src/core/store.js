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

function get() {
  if (!cfg) {
    let raw = {};
    try { raw = JSON.parse(fs.readFileSync(P.config, 'utf8')); } catch {  }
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
