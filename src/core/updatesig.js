const crypto = require('crypto');

const KEYS = ['KdkpUjUs5ilDT0Yo6A07nYxMKeKs2y8RK/q72tVhNVI='];
const PREFIX = 'aurora-client-update-v1\n';
const SPKI = Buffer.from('302a300506032b6570032100', 'hex');

const message = (text) => Buffer.from(PREFIX + text, 'utf8');

function entry(f, extra = {}) {
  if (!f) return undefined;
  if (typeof f.file !== 'string' || !/^[A-Za-z0-9][A-Za-z0-9._+-]*$/.test(f.file)) throw new Error('Ungültiger Dateiname: ' + f.file);
  if (!/^[0-9a-f]{64}$/i.test(f.sha256 || '')) throw new Error('Prüfsumme fehlt: ' + f.file);
  return { file: f.file, size: f.size, sha256: f.sha256.toLowerCase(), ...extra };
}

const arches = (o) => ({ x64: entry(o && o.x64), arm64: entry(o && o.arm64) });

function manifest(rel) {
  if (!/^\d+\.\d+\.\d+$/.test(rel.version || '')) throw new Error('Ungültige Version: ' + rel.version);
  return {
    version: rel.version,
    channel: rel.channel || 'stable',
    ...entry(rel),
    payload: rel.payload ? entry(rel.payload, { electron: rel.payload.electron }) : undefined,
    linux: { ...arches(rel.linux), appimage: arches(rel.linux && rel.linux.appimage) },
    mac: arches(rel.mac),
  };
}

function verify(rel, keys = KEYS) {
  try {
    if (typeof rel.signed !== 'string' || typeof rel.sig !== 'string') return null;
    const sig = Buffer.from(rel.sig, 'base64');
    const ok = keys.some((k) => {
      const key = crypto.createPublicKey({ key: Buffer.concat([SPKI, Buffer.from(k, 'base64')]), format: 'der', type: 'spki' });
      return crypto.verify(null, message(rel.signed), key, sig);
    });
    if (!ok) return null;
    const m = manifest(JSON.parse(rel.signed));
    return m.version === rel.version ? m : null;
  } catch { return null; }
}

module.exports = { KEYS, message, manifest, verify };
