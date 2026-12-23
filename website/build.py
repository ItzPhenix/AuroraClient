"""Baut die zweisprachige Website: website/de (deutsche Quelle) + en.json -> website/out (DE unter /, EN unter /en/).
Danach scripts/release/up_site.py zum Hochladen. Fehlende Uebersetzungen werden aufgelistet."""
import json, os, re, shutil
R = os.path.dirname(os.path.abspath(__file__)); V = '19'
D = json.load(open(R + '/en.json', encoding='utf8'))
BASE = 'https://irgendwas.net/auroraclient/'
PAGES = ['', 'features/', 'mod/', 'download/', 'store/', 'docs/', 'faq/', 'changelog/', 'kontakt/']
miss = set()
KEEP = re.compile(r'^[\W\d]*$')
def seg(t, pre=False):
    k = ' '.join(t.split())
    if KEEP.match(k): return t
    if k not in D:
        miss.add(k); return t
    e = D[k]; a = re.match(r'\s*', t)[0]; z = re.search(r'\s*$', t)[0]
    if e[0] in '.,:;)': a = ''
    if k[0] == '-' and e[0] != '-': a = ' '
    return a + e + z
def english(h):
    out = []; skip = 0
    for part in re.split(r'(<!--.*?-->|<[^>]+>)', h, flags=re.S):
        if part.startswith('<'):
            m = re.match(r'<(/?)(script|style)\b', part)
            if m and not part.endswith('/>'): skip += -1 if m[1] else 1
            part = re.sub(r'\b(alt|title|aria-label|placeholder)="([^"]+)"', lambda m: f'{m[1]}="{seg(m[2])}"', part)
            if part.startswith('<meta') and not re.search('viewport|theme-color|robots|og:(url|image"|type|locale)|charset', part):
                part = re.sub(r'content="([^"]+)"', lambda m: f'content="{seg(m[1])}"', part)
        elif not skip: part = seg(part)
        out.append(part)
    return ''.join(out)
def finish(h, page, en):
    if en:
        h = re.sub(r'href="/auroraclient/(?!assets/|downloads/|favicon|en/)', 'href="/auroraclient/en/', h)
        h = h.replace('<html lang="de"', '<html lang="en"').replace('content="de_DE"', 'content="en_US"')
        h = h.replace('-de.webp', '-en.webp')
        for tag in ('rel="canonical" href="', 'property="og:url" content="'): h = h.replace(tag + BASE, tag + BASE + 'en/')
    if page is not None:
        alt = ''.join(f'<link rel="alternate" hreflang="{l}" href="{u}">\n' for l, u in (('de', BASE + page), ('en', BASE + 'en/' + page), ('x-default', BASE + 'en/' + page)))
        h = h.replace('<link rel="icon"', alt + '<link rel="icon"', 1)
        cur = lambda on: ' aria-current="true"' if on else ''
        sw = f'<div class="lang" role="group" aria-label="{"Language" if en else "Sprache"}"><a href="/auroraclient/{page}" hreflang="de" lang="de" data-setlang="de"{cur(not en)}>DE</a><a href="/auroraclient/en/{page}" hreflang="en" lang="en" data-setlang="en"{cur(en)}>EN</a></div>'
        assert '<button class="nav-toggle"' in h
        i = h.index('</ul>', h.index('id="nav-menu"')) + 5
        h = h[:i] + sw + h[i:]
    else: h = h.replace('<html lang="de"', '<html lang="de" data-nolang')
    for f in ('boot', 'main', 'platforms', 'store'): h = re.sub(rf'/assets/js/{f}\.js(\?v=\d+)?"', f'/assets/js/{f}.js?v={V}"', h)
    h = re.sub(r'(/assets/img/(?:launcher|game)-[a-z-]+[.]webp)([?]v=[0-9]+)?', lambda m: m[1] + '?v=' + V, h)
    h = h.replace('</body>', ''.join(f'<script src="/auroraclient/assets/js/{f}.js?v={V}" defer></script>\n' for f in ('sky', 'skybg', 'liquidglass')) + '</body>', 1)
    return re.sub(r'style\.css(\?v=\d+)?"', f'style.css?v={V}"', h)
O = R + '/out'; shutil.rmtree(O, ignore_errors=True)
HEAD = open(R + '/de/_header.html', encoding='utf8').read(); FOOT = open(R + '/de/_footer.html', encoding='utf8').read()
def source(p):
    h = open(f'{R}/de/{p}', encoding='utf8').read()
    link = f'<a href="/auroraclient/{p[:-10]}"' if p.endswith('/index.html') else None
    head = HEAD.replace(link, link + ' aria-current="page"', 1) if link else HEAD
    h = h.replace('{{header}}', head).replace('{{footer}}', FOOT)
    return h if p == 'index.html' else h.replace('<html lang="de">', '<html lang="de" class="sky-sub">')
def put(p, s):
    p = f'{O}/{p}'; os.makedirs(os.path.dirname(p), exist_ok=True); open(p, 'w', encoding='utf8', newline='\n').write(s)
for pg in PAGES:
    h = source(pg + 'index.html')
    put(pg + 'index.html', finish(h, pg, False)); put('en/' + pg + 'index.html', finish(english(h), pg, True))
put('404.html', finish(source('404.html'), None, False))
for f in ('boot.js', 'main.js', 'platforms.js', 'store.js', 'sky.js', 'skybg.js', 'liquidglass.js'): put('assets/js/' + f, open(f'{R}/assets/{f}', encoding='utf8').read())
put('assets/store-items.json', open(R + '/assets/store-items.json', encoding='utf8').read())
put('assets/css/style.css', open(R + '/assets/style.css', encoding='utf8').read())
for d in ('fonts', 'img'): shutil.copytree(f'{R}/assets/{d}', f'{O}/assets/{d}')
put('favicon.ico', open(R + '/favicon.ico', 'rb').read()) if False else shutil.copy(f'{R}/favicon.ico', f'{O}/favicon.ico')
put('sitemap.xml', '<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n' + ''.join(f'<url><loc>{BASE}{l}{p}</loc></url>\n' for p in PAGES for l in ('', 'en/')) + '</urlset>\n')
print('ohne Uebersetzung (gewollt: Namen/Code):'); [print(' ', m) for m in sorted(miss)]
