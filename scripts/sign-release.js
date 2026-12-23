const fs = require('fs');
const os = require('os');
const path = require('path');
const crypto = require('crypto');
const Sig = require('../src/core/updatesig');

const FILE = process.env.AURORA_SIGN_KEY || path.join(os.homedir(), '.aurora-signing', 'update-ed25519.pem');
const rawPublic = (key) => crypto.createPublicKey(key).export({ type: 'spki', format: 'der' }).subarray(-32).toString('base64');

if (process.argv[2] === 'keygen') {
  fs.mkdirSync(path.dirname(FILE), { recursive: true });
  const { privateKey } = crypto.generateKeyPairSync('ed25519');
  fs.writeFileSync(FILE, privateKey.export({ type: 'pkcs8', format: 'pem' }), { flag: 'wx', mode: 0o600 });
  console.log(rawPublic(privateKey));
} else {
  const key = crypto.createPrivateKey(fs.readFileSync(FILE));
  if (!Sig.KEYS.includes(rawPublic(key))) throw new Error('Der Signaturschlüssel passt zu keinem Schlüssel in src/core/updatesig.js');
  const rel = JSON.parse(fs.readFileSync(0, 'utf8'));
  rel.signed = JSON.stringify(Sig.manifest(rel));
  rel.sig = crypto.sign(null, Sig.message(rel.signed), key).toString('base64');
  if (!Sig.verify(rel)) throw new Error('Signatur ließ sich nicht prüfen');
  process.stdout.write(JSON.stringify(rel));
}
