from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
FLAME = Image.open(ROOT / 'renderer' / 'assets' / 'logo.png').convert('RGBA')
TILE = Image.open(ROOT / 'build' / 'icon.png').convert('RGBA')
FIG = ROOT / 'website' / 'assets' / 'fonts' / 'Figtree.woff2'


def save(img, path, size):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.resize((size, size), Image.LANCZOS).save(path, optimize=True)


def mod_assets(res):
    a = res / 'assets' / 'aurora_boost'
    save(TILE, a / 'icon.png', 256)
    save(FLAME, a / 'textures' / 'gui' / 'logo.png', 64)
    if (a / 'textures' / 'gui' / 'logo_hd.png').exists():
        save(FLAME, a / 'textures' / 'gui' / 'logo_hd.png', 256)
    pack = res / 'resourcepacks' / 'aurora_ui' / 'pack.png'
    if pack.parent.exists():
        save(TILE, pack, 128)


def og():
    w, h = 1200, 630
    img = Image.new('RGBA', (w, h), (2, 3, 9, 255))
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = (x / w) * 0.6 + (y / h) * 0.4
            r = int(46 * (1 - t) + 8 * t)
            g = int(22 * (1 - t) + 10 * t)
            b = int(110 * (1 - t) + 24 * t)
            px[x, y] = (r, g, b, 255)
    flame = FLAME.resize((300, 300), Image.LANCZOS)
    img.alpha_composite(flame, (140, 165))
    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(str(FIG), 96)
    f.set_variation_by_axes([800])
    s = ImageFont.truetype(str(FIG), 40)
    s.set_variation_by_axes([600])
    d.text((500, 215), 'Aurora', font=f, fill=(255, 255, 255, 255))
    d.text((500, 315), 'Client', font=f, fill=(255, 255, 255, 255))
    d.text((504, 440), 'Minecraft-Launcher', font=s, fill=(190, 200, 240, 255))
    return img.convert('RGB')


def main():
    for res in (ROOT / 'mod' / 'src' / 'main' / 'resources', ROOT / 'mod-1.20.1' / 'src' / 'main' / 'resources'):
        mod_assets(res)
    img = ROOT / 'website' / 'assets' / 'img'
    save(FLAME, img / 'logo-128.png', 128)
    save(TILE, img / 'favicon-32.png', 32)
    save(TILE, img / 'favicon-192.png', 192)
    save(TILE, img / 'apple-touch-icon.png', 180)
    og().save(img / 'og-image.png', optimize=True)
    TILE.save(ROOT / 'website' / 'favicon.ico', sizes=[(16, 16), (32, 32), (48, 48), (64, 64)])
    print('ok')


main()
