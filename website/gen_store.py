import json, os, subprocess
from PIL import Image, ImageDraw
R = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(R)
L = ROOT + '/mod/src/main/resources/assets/aurora_boost/lang/'
lang = {l: json.load(open(L + f, encoding='utf8')) for l, f in (('de', 'de_de.json'), ('en', 'en_us.json'))}
cat = json.loads(subprocess.check_output(['node', '-e', "process.env.ALLOW_OFFLINE='true';process.env.DATA_DIR=require('os').tmpdir()+'/gs'+Date.now();require('fs').mkdirSync(process.env.DATA_DIR,{recursive:true});const s=require('./hub/server');console.log(JSON.stringify(Object.keys(s.catalog())));process.exit(0)"], cwd=ROOT))
def name(l, k):
    c, i = k.split(':', 1)
    for key in (f'aurora_boost.cos.{c}.{i}', f'aurora_boost.emote.{i}'):
        if c == 'emote' and key.startswith('aurora_boost.cos'): continue
        if key in lang[l]: return lang[l][key]
    return i.capitalize()
items = {k: {'de': name('de', k), 'en': name('en', k)} for k in cat}
json.dump(items, open(R + '/assets/store-items.json', 'w', encoding='utf8'), ensure_ascii=False, separators=(',', ':'))
out = R + '/assets/img/store'; os.makedirs(out, exist_ok=True)
n = 0
for k in cat:
    c, i = k.split(':', 1)
    src = f'{ROOT}/renderer/assets/cosmetics/cape/{i}.png'
    if c != 'cape' or not os.path.exists(src): continue
    im = Image.open(src).convert('RGBA'); w, h = im.size; sx, sy = w / 64, h / 32
    im.crop((round(sx), round(sy), round(11 * sx), round(17 * sy))).resize((60, 96), Image.LANCZOS).save(f'{out}/cape-{i}.webp', quality=82)
    n += 1
print(len(items), 'Items,', n, 'Cape-Bilder')

import colorsys, math, shutil
ICONS = os.path.expanduser('~/AppData/Roaming/AuroraClient/instances/smoke-test/storeicons')
TITLES = ['', 'pro', 'legend', 'builder', 'pvp', 'dev', 'vip', 'mvp', 'king', 'ninja', 'sniper', 'speed', 'ghost', 'elite', 'fire', 'ice', 'champ']
SOLID = {'violet': 0xA78BFA, 'cyan': 0x22D3EE, 'gold': 0xFACC15, 'red': 0xF87171, 'green': 0x4ADE80, 'pink': 0xF472B6, 'white': 0xFFFFFF, 'orange': 0xFB923C, 'mint': 0x5EEAD4}
GRAD = {'rainbow': None, 'auroragrad': (0x8B5CF6, 0x22D3EE), 'sunfire': (0xFACC15, 0xEF4444), 'oceanwave': (0x0EA5E9, 0x99F6E4), 'goldshine': (0xB45309, 0xFEF08A), 'candyflow': (0xF472B6, 0x7DD3FC), 'nightfall': (0x6366F1, 0xF0ABFC), 'lavaflow': (0xDC2626, 0xFDBA74)}
TINT = {'gold': 0xFACC15, 'ice': 0x7DD3FC, 'fire': 0xF97316, 'pink': 0xF472B6, 'aurora': 0x8B5CF6, 'toxic': 0x84CC16, 'void': 0x7C3AED, 'rainbow': 0xF472B6, 'angel': 0xF8FAFC, 'dragon': 0xDC2626, 'butterfly': 0xF472B6, 'phoenix': 0xF97316, 'ender': 0xA855F7, 'bat': 0x6B7280, 'flame': 0xF97316, 'hearts': 0xF472B6, 'notes': 0x60A5FA, 'snow': 0xE0F2FE, 'stardust': 0xFDE68A, 'enchant': 0xC084FC, 'soul': 0x67E8F9, 'magic': 0xA78BFA, 'cherry': 0xFBCFE8, 'spark': 0xFACC15, 'bubbles': 0x7DD3FC, 'glow': 0xFEF08A}
def rgb(v): return (v >> 16 & 255, v >> 8 & 255, v & 255)
def mix(a, b, t): return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))
def save(im, name):
    im.save(f'{out}/{name}.webp', quality=86)
W, H = 160, 160
n = 0
for k in cat:
    c, i = k.split(':', 1)
    name = f'{c}-{i}'
    if c in ('wing3', 'hat', 'pet', 'aura', 'back', 'face'):
        p = f'{ICONS}/{c}-{i}.png'
        if os.path.exists(p):
            im = Image.open(p).convert('RGBA'); bb = im.getbbox()
            if bb: im = im.crop(bb)
            im.thumbnail((W - 8, H - 8), Image.LANCZOS)
            t = Image.new('RGBA', (W, H), (0, 0, 0, 0)); t.paste(im, ((W - im.width) // 2, (H - im.height) // 2), im); save(t, name); n += 1
    elif c == 'color':
        t = Image.new('RGBA', (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(t)
        for x in range(24, W - 24):
            u = (x - 24) / (W - 48)
            if i in SOLID: col = rgb(SOLID[i])
            elif i == 'rainbow': col = tuple(round(v * 255) for v in colorsys.hsv_to_rgb(u * 0.9, 0.65, 1))
            elif i in GRAD: a, b = GRAD[i]; col = mix(rgb(a), rgb(b), 0.5 + 0.5 * math.sin(u * 5))
            else: col = (200, 200, 220)
            d.line([(x, 56), (x, 104)], fill=col + (255,))
        t = t.convert('RGBA'); save(t, name); n += 1
    elif c == 'title':
        idx = TITLES.index(i) if i in TITLES else 0
        if idx > 0:
            atlas = Image.open(ROOT + '/mod/src/main/resources/assets/aurora_boost/textures/font/badges.png').convert('RGBA')
            row = atlas.crop((0, (idx - 1) * 8, atlas.width, idx * 8)); bb = row.getbbox()
            if bb:
                row = row.crop(bb); sc = max(1, min((W - 24) // row.width, 12)); row = row.resize((row.width * sc, row.height * sc), Image.NEAREST)
                t = Image.new('RGBA', (W, H), (0, 0, 0, 0)); t.paste(row, ((W - row.width) // 2, (H - row.height) // 2), row); save(t, name); n += 1
    elif c in ('halo', 'trail', 'wings', 'emote'):
        col = rgb(TINT.get(i, 0xA78BFA)); t = Image.new('RGBA', (W * 2, H * 2), (0, 0, 0, 0)); d = ImageDraw.Draw(t); cx, cy = W, H
        if c == 'halo':
            for r in range(10, 0, -1): d.ellipse([cx - 120 - r, cy - 40 - r // 2, cx + 120 + r, cy + 40 + r // 2], outline=col + (255 if r < 4 else 40,), width=2)
            d.ellipse([cx - 120, cy - 40, cx + 120, cy + 40], outline=col + (255,), width=14)
        elif c == 'trail':
            for j in range(9):
                x = 40 + j * 30; y = cy + int(math.sin(j * 0.9) * 50); r = 22 - j * 1.6
                d.ellipse([x - r, y - r, x + r, y + r], fill=col + (int(255 - j * 20),))
        elif c == 'wings':
            for sgn in (-1, 1):
                for j in range(5):
                    d.polygon([(cx + sgn * 14, cy - 10 + j * 14), (cx + sgn * (130 - j * 8), cy - 90 + j * 26), (cx + sgn * (150 - j * 10), cy - 60 + j * 34)], fill=col + (230 - j * 25,))
        else:
            d.ellipse([cx - 22, cy - 100, cx + 22, cy - 56], fill=col + (255,))
            d.line([(cx, cy - 56), (cx, cy + 20)], fill=col + (255,), width=14)
            d.line([(cx, cy - 36), (cx - 60, cy - 90)], fill=col + (255,), width=12); d.line([(cx, cy - 36), (cx + 60, cy - 70)], fill=col + (255,), width=12)
            d.line([(cx, cy + 20), (cx - 34, cy + 90)], fill=col + (255,), width=12); d.line([(cx, cy + 20), (cx + 34, cy + 90)], fill=col + (255,), width=12)
        t = t.resize((W, H), Image.LANCZOS); save(t, name); n += 1
print(n, 'weitere Bilder')
