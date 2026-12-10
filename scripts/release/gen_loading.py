import os
from PIL import Image, ImageDraw, ImageFont

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'mod', 'src', 'main', 'resources', 'assets', 'aurora_boost')
FONT = os.path.join(R, 'font', 'clean')
FIG = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'website', 'assets', 'fonts', 'Figtree.woff2')
OUT = os.path.join(R, 'textures', 'gui', 'loading.png')

W, H = 512, 256
img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
logo = Image.open(os.path.join(R, 'textures', 'gui', 'logo_hd.png')).convert('RGBA').resize((192, 192), Image.LANCZOS)
img.paste(logo, (0, 0), logo)

d = ImageDraw.Draw(img)
def fig(size, weight):
    f = ImageFont.truetype(FIG, size)
    f.set_variation_by_axes([weight])
    return f


bold = fig(58, 800)
reg = fig(22, 600)


def spaced(draw, xy, text, font, spacing, fill):
    x, y = xy
    for ch in text:
        draw.text((x, y), ch, font=font, fill=fill)
        x += draw.textlength(ch, font=font) + spacing
    return x


def width(draw, text, font, spacing):
    return sum(draw.textlength(ch, font=font) for ch in text) + spacing * (len(text) - 1)


box = Image.new('RGBA', (320, 64), (0, 0, 0, 0))
bd = ImageDraw.Draw(box)
w = width(bd, 'AURORA', bold, 6)
spaced(bd, ((320 - w) / 2, -4), 'AURORA', bold, 6, (255, 255, 255, 255))
img.paste(box, (192, 0), box)

box = Image.new('RGBA', (320, 32), (0, 0, 0, 0))
bd = ImageDraw.Draw(box)
w = width(bd, 'CLIENT', reg, 9)
spaced(bd, ((320 - w) / 2, 2), 'CLIENT', reg, 9, (255, 255, 255, 255))
img.paste(box, (192, 64), box)

digits = fig(30, 700)
for i, ch in enumerate('0123456789%'):
    cell = Image.new('RGBA', (28, 40), (0, 0, 0, 0))
    cd = ImageDraw.Draw(cell)
    tw = cd.textlength(ch, font=digits)
    cd.text(((28 - tw) / 2, 0), ch, font=digits, fill=(255, 255, 255, 255))
    img.paste(cell, (i * 28, 200), cell)

glow = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
gp = glow.load()
for y in range(128):
    for x in range(128):
        dx, dy = (x - 63.5) / 64, (y - 63.5) / 64
        r = (dx * dx + dy * dy) ** 0.5
        a = max(0.0, 1 - r) ** 2.2
        gp[x, y] = (255, 255, 255, int(a * 255))
img.paste(glow, (384, 96), glow)
img.save(OUT)
print(OUT)
