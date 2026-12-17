import hashlib
import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RUST = ROOT / 'rust'
MANIFEST = RUST / 'src-tauri' / 'Cargo.toml'
TARGET = sys.argv[1] if len(sys.argv) > 1 else 'x86_64-pc-windows-gnu'
TOOLCHAIN = sys.argv[2] if len(sys.argv) > 2 else '+stable-x86_64-pc-windows-gnu'

meta = json.loads(subprocess.check_output(
    ['cargo', TOOLCHAIN, 'metadata', '--format-version', '1', '--manifest-path', str(MANIFEST), '--filter-platform', TARGET],
    text=True, encoding='utf-8'))
by_id = {p['id']: p for p in meta['packages']}
nodes = {n['id']: n for n in meta['resolve']['nodes']}
root_id = meta['resolve']['root']

seen = set()
stack = [root_id]
while stack:
    i = stack.pop()
    if i in seen:
        continue
    seen.add(i)
    for d in nodes[i]['deps']:
        if any(k['kind'] in (None, 'build') for k in d['dep_kinds']):
            stack.append(d['pkg'])

crates = sorted((by_id[i] for i in seen if i != root_id), key=lambda p: (p['name'], p['version']))
names = ('LICENSE', 'LICENCE', 'COPYING', 'NOTICE', 'UNLICENSE')
texts = {}
rows = []
missing = []
for p in crates:
    d = Path(p['manifest_path']).parent
    found = []
    for f in sorted(d.iterdir()):
        if f.is_file() and f.name.upper().startswith(names):
            try:
                t = f.read_text(encoding='utf-8', errors='replace').strip()
            except OSError:
                continue
            if t:
                h = hashlib.sha256(t.encode('utf-8')).hexdigest()
                texts.setdefault(h, [t, []])[1].append(f"{p['name']} {p['version']}")
                found.append(h)
    if not found:
        missing.append(p['name'])
    rows.append((p['name'], p['version'], p['license'] or 'siehe Quelle', p.get('repository') or ''))

out = []
out.append('# Open-Source-Lizenzen der Aurora Client Rust Edition\n')
out.append('Aurora Client Rust Edition steht unter der GNU General Public License v3.0 (siehe LICENSE). Sie enthält die folgenden Bibliotheken unter ihren jeweiligen Lizenzen. Plattform: ' + TARGET + '.\n')
out.append('Die Oberfläche läuft in der WebView2-Laufzeit von Microsoft, die auf dem System installiert ist und nicht mitgeliefert wird. Minecraft, Fabric und Quilt sind keine Bestandteile dieses Pakets und werden erst beim Start vom Rechner der Nutzerin oder des Nutzers von den Servern der jeweiligen Anbieter geladen.\n')
out.append('## Bibliotheken\n')
out.append('| Name | Version | Lizenz | Quelle |\n|---|---|---|---|')
for n, v, l, r in rows:
    out.append(f'| {n} | {v} | {l} | {r} |')
out.append('\n## Lizenztexte\n')
for h, (t, who) in sorted(texts.items(), key=lambda kv: kv[1][1][0]):
    out.append('### ' + ', '.join(who[:12]) + (f' und {len(who) - 12} weitere' if len(who) > 12 else '') + '\n')
    out.append('```text\n' + t + '\n```\n')
dst = RUST / 'THIRD_PARTY_LICENSES.md'
dst.write_text('\n'.join(out), encoding='utf-8')
print(len(rows), 'Bibliotheken,', len(texts), 'Lizenztexte, ohne Datei:', len(missing))
print(sorted({r[2] for r in rows}))
if missing:
    print('ohne Lizenzdatei:', ', '.join(missing[:40]))
