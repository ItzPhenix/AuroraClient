"""Erzeugt die glatten Schriften und Symbole fuer das Clean-Design der Mod (mod/.../font/clean).

Aufruf: python gen_clean_fonts.py <Ordner mit Figtree.ttf, lucide.ttf, DejaVuSans.ttf, OFL.txt, LUCIDE, DEJAVU>
Braucht fonttools. Pro GUI-Groesse gibt es eine eigene Schriftdefinition (oversample), damit jede Glyphe genau auf
den Bildschirmpixeln liegt. coverage.txt nennt die enthaltenen Zeichen; alles andere kommt aus der Minecraft-Schrift.
"""
import json, re, sys
from pathlib import Path
from fontTools.ttLib import TTFont
from fontTools.subset import Subsetter, Options
from fontTools.varLib.instancer import instantiateVariableFont

src = Path(sys.argv[1])
out = Path(__file__).resolve().parents[2] / 'mod/src/main/resources/assets/aurora_boost/font/clean'
out.mkdir(parents=True, exist_ok=True)


def subset(font, cps, file):
    o = Options()
    o.layout_features = []
    o.hinting = False
    o.name_IDs = [0, 1, 2, 13, 14]
    s = Subsetter(o)
    s.populate(unicodes=cps)
    s.subset(font)
    font.save(out / file)
    return set(font.getBestCmap())


latin = list(range(0x20, 0x7F)) + list(range(0xA0, 0x250)) + list(range(0x2010, 0x2060)) + list(range(0x20A0, 0x20C0)) + [0x2122]
have = set()
for name, w in (('regular', 450), ('bold', 650)):
    f = instantiateVariableFont(TTFont(src / 'Figtree.ttf'), {'wght': w})
    have |= subset(f, latin, name + '.ttf')
extra = latin + list(range(0x370, 0x530)) + list(range(0x1E00, 0x1F00)) + list(range(0x2190, 0x2200)) + list(range(0x2200, 0x2270)) \
    + list(range(0x2500, 0x2600)) + list(range(0x2600, 0x27C0)) + list(range(0x2B00, 0x2B60))
have |= subset(TTFont(src / 'DejaVuSans.ttf'), [c for c in extra if c not in have], 'extra.ttf')

ICONS = ['gauge', 'layout-dashboard', 'sparkles', 'map', 'crosshair', 'shirt', 'puzzle', 'users', 'info', 'search', 'x', 'check',
         'chevron-left', 'chevron-right', 'palette', 'triangle', 'moon', 'zap',
         'map-pin', 'house', 'skull', 'star', 'flag', 'pickaxe', 'swords', 'gem', 'castle', 'tree-pine', 'heart', 'anchor', 'flame', 'box',
         'eye', 'eye-off', 'trash-2', 'pencil', 'copy', 'navigation', 'plus']
luc = TTFont(src / 'lucide.ttf')
by = {v: k for k, v in luc.getBestCmap().items()}
pick = {n: by[n] for n in ICONS}
for t in luc['cmap'].tables:
    if t.isUnicode():
        t.cmap = {0xE200 + i: n for i, n in enumerate(ICONS)}
have |= subset(luc, [0xE200 + i for i in range(len(ICONS))], 'icons.ttf')



def center(file):
    """Jede Form genau in die Mitte ihres Felds (0.5 em) legen und den linken Rand passend eintragen.
    Lucide liefert ueberall Rand 0; FreeType schiebt die Form dann um xMin nach links."""
    font = TTFont(file)
    glyf, hmtx = font['glyf'], font['hmtx']
    for n in font.getGlyphOrder():
        gl = glyf[n]
        if gl.numberOfContours <= 0:
            continue
        gl.coordinates.translate((500 - round((gl.xMin + gl.xMax) / 2), 500 - round((gl.yMin + gl.yMax) / 2)))
        gl.recalcBounds(glyf)
        hmtx[n] = (hmtx[n][0], gl.xMin)
    font.save(file)


center(out / 'icons.ttf')
(out / 'coverage.txt').write_text(','.join('%x' % c for c in sorted(have)), encoding='ascii')
SIZES = {'regular': ('regular', 9.0), 'bold': ('bold', 9.0), 'title': ('bold', 14.0), 'small': ('regular', 7.5), 'icon': ('icons', 12.0), 'mark': ('icons', 10.0)}
for old in out.glob('*.json'):
    old.unlink()
for key, (file, size) in SIZES.items():
    for s in (1, 2, 3, 4, 5, 6, 8):
        prov = [{'type': 'ttf', 'file': 'aurora_boost:clean/%s.ttf' % file, 'size': size, 'oversample': float(s), 'shift': [0.0, 0.0]}]
        if file != 'icons':
            prov.append({'type': 'ttf', 'file': 'aurora_boost:clean/extra.ttf', 'size': size * 0.94, 'oversample': float(s), 'shift': [0.0, 0.0]})
        (out / ('%s_%d.json' % (key, s))).write_text(json.dumps({'providers': prov}), encoding='ascii')
lic = ['Clean-Design fonts of Aurora Boost (subsets)\n', '== Figtree (regular.ttf, bold.ttf) ==\n', (src / 'OFL.txt').read_text(encoding='utf8'),
       '\n== Lucide icons (icons.ttf) ==\n', (src / 'LUCIDE').read_text(encoding='utf8'),
       '\n== DejaVu Sans (extra.ttf) ==\n', (src / 'DEJAVU').read_text(encoding='utf8', errors='replace')]
(out / 'licenses.txt').write_text('\n'.join(lic), encoding='utf8')
print(len(have), 'Zeichen', {f.name: f.stat().st_size for f in out.glob('*.ttf')})
