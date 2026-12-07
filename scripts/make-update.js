const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

const ROOT = path.join(__dirname, '..');
const pkg = require(path.join(ROOT, 'package.json'));
const res = path.join(ROOT, 'dist', 'win-unpacked', 'resources');
const files = [];
(function walk(dir, rel) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    const r = rel ? rel + '/' + e.name : e.name;
    if (e.isDirectory()) { if (e.name !== 'locales') walk(p, r); continue; }
    if (e.name === 'app.asar' || r.startsWith('bundled-mods/')) files.push({ path: r, data: fs.readFileSync(p) });
  }
})(res, '');
const head = Buffer.from(JSON.stringify({ files: files.map((f) => ({ path: f.path, size: f.data.length, sha256: crypto.createHash('sha256').update(f.data).digest('hex') })) }));
const len = Buffer.alloc(4); len.writeUInt32BE(head.length);
const out = Buffer.concat([len, head, ...files.map((f) => f.data)]);
const name = `AuroraClient-update-${pkg.version}.aupd`;
fs.writeFileSync(path.join(ROOT, 'dist', name), out);
const electron = require(path.join(ROOT, 'node_modules', 'electron', 'package.json')).version;
console.log(JSON.stringify({ file: name, size: out.length, sha256: crypto.createHash('sha256').update(out).digest('hex'), electron }));
