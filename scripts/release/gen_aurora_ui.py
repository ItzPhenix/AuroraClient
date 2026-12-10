import json
import os
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'mod', 'src', 'main', 'resources', 'resourcepacks', 'aurora_ui')
GUI = os.path.join(ROOT, 'assets', 'minecraft', 'textures', 'gui')
SP = os.path.join(GUI, 'sprites')
K = 4
ACC = (139, 92, 246)
ACC2 = (34, 211, 238)


def rgba(c, a):
    return (c[0], c[1], c[2], int(round(a * 255)))


def save(img, rel, meta=None):
    p = os.path.join(SP if not rel.startswith('@') else GUI, rel.lstrip('@') + '.png')
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)
    m = p + '.mcmeta'
    if meta:
        with open(m, 'w', encoding='utf8') as f:
            json.dump(meta, f, indent=1)
    elif os.path.exists(m):
        os.remove(m)


def nine(w, h, border):
    return {'gui': {'scaling': {'type': 'nine_slice', 'width': w, 'height': h, 'border': border}}}


def box(w, h, radius, fill, line=None, top=None, inset=0.0, lw=1.0, gradient=None, corners=None):
    W, H = w * K, h * K
    big = Image.new('RGBA', (W * 2, H * 2), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)
    r = int(radius * K * 2)
    i = int(inset * K * 2)
    rect = [i, i, W * 2 - 1 - i, H * 2 - 1 - i]
    kw = {} if corners is None else {'corners': corners}
    if line:
        d.rounded_rectangle(rect, r, fill=line, **kw)
        t = int(lw * K * 2)
        inner = [rect[0] + t, rect[1] + t, rect[2] - t, rect[3] - t]
        d.rounded_rectangle(inner, max(0, r - t), fill=fill, **kw)
    else:
        d.rounded_rectangle(rect, r, fill=fill, **kw)
    if gradient:
        mask = Image.new('L', big.size, 0)
        md = ImageDraw.Draw(mask)
        t = int(lw * K * 2) if line else 0
        md.rounded_rectangle([rect[0] + t, rect[1] + t, rect[2] - t, rect[3] - t], max(0, r - t), fill=255, **kw)
        g = Image.new('RGBA', big.size, (0, 0, 0, 0))
        gd = ImageDraw.Draw(g)
        c0, c1 = gradient
        for y in range(big.size[1]):
            f = y / max(1, big.size[1] - 1)
            gd.line([(0, y), (big.size[0], y)], fill=tuple(int(c0[j] + (c1[j] - c0[j]) * f) for j in range(4)))
        big = Image.composite(g, big, mask)
    if top:
        hl = Image.new('RGBA', big.size, (0, 0, 0, 0))
        hd = ImageDraw.Draw(hl)
        t = int(lw * K * 2)
        hd.rounded_rectangle([rect[0] + t, rect[1] + t, rect[2] - t, rect[1] + t + int(K * 2 * 0.75)], max(0, r - t), fill=top, **kw)
        mask = Image.new('L', big.size, 0)
        ImageDraw.Draw(mask).rounded_rectangle([rect[0] + t, rect[1] + t, rect[2] - t, rect[3] - t], max(0, r - t), fill=255, **kw)
        hl.putalpha(Image.composite(hl.getchannel('A'), Image.new('L', big.size, 0), mask))
        big = Image.alpha_composite(big, hl)
    return big.resize((W, H), Image.LANCZOS)


BTN = nine(200, 20, 5)
save(box(200, 20, 4.5, rgba((22, 24, 44), .78), rgba((255, 255, 255), .13), rgba((255, 255, 255), .06)), 'widget/button', BTN)
save(box(200, 20, 4.5, rgba((60, 44, 120), .88), rgba((167, 139, 250), .95), rgba((255, 255, 255), .1), gradient=(rgba((92, 66, 190), .92), rgba((58, 42, 118), .9))), 'widget/button_highlighted', BTN)
save(box(200, 20, 4.5, rgba((22, 24, 44), .38), rgba((255, 255, 255), .05)), 'widget/button_disabled', BTN)
for n in ('realms_button', 'realms_button_highlighted', 'realms_button_disabled'):
    src = {'realms_button': 'widget/button', 'realms_button_highlighted': 'widget/button_highlighted', 'realms_button_disabled': 'widget/button_disabled'}[n]
    save(Image.open(os.path.join(SP, src + '.png')), 'widget/' + n, BTN)

SL = nine(200, 20, 5)
save(box(200, 20, 4.5, rgba((10, 11, 24), .72), rgba((255, 255, 255), .1)), 'widget/slider', SL)
save(box(200, 20, 4.5, rgba((14, 15, 32), .8), rgba((167, 139, 250), .8)), 'widget/slider_highlighted', SL)
HD = nine(8, 20, {'left': 3, 'top': 3, 'right': 3, 'bottom': 3})
save(box(8, 20, 3, rgba((236, 238, 250), .92), rgba((255, 255, 255), .0), inset=1.5), 'widget/slider_handle', HD)
save(box(8, 20, 3, rgba((196, 181, 253), 1), rgba((255, 255, 255), .0), inset=1.0), 'widget/slider_handle_highlighted', HD)

TF = nine(200, 20, 4)
save(box(200, 20, 3.5, rgba((5, 6, 14), .78), rgba((255, 255, 255), .14)), 'widget/text_field', TF)
save(box(200, 20, 3.5, rgba((7, 8, 18), .86), rgba((167, 139, 250), .95)), 'widget/text_field_highlighted', TF)

TAB = nine(130, 24, {'left': 5, 'top': 5, 'right': 5, 'bottom': 0})
tc = (True, True, False, False)
save(box(130, 24, 5, rgba((22, 24, 44), .55), rgba((255, 255, 255), .08), rgba((255, 255, 255), .03), corners=tc), 'widget/tab', TAB)
save(box(130, 24, 5, rgba((40, 40, 72), .7), rgba((255, 255, 255), .16), rgba((255, 255, 255), .05), corners=tc), 'widget/tab_highlighted', TAB)
sel = box(130, 24, 5, rgba((40, 32, 84), .85), rgba((167, 139, 250), .7), rgba((255, 255, 255), .08), corners=tc)
ImageDraw.Draw(sel).rectangle([0, 23 * K - 2 * K, 130 * K, 24 * K], fill=rgba(ACC, 1))
save(sel, 'widget/tab_selected', TAB)
sel2 = box(130, 24, 5, rgba((54, 42, 108), .9), rgba((196, 181, 253), .9), rgba((255, 255, 255), .1), corners=tc)
ImageDraw.Draw(sel2).rectangle([0, 23 * K - 2 * K, 130 * K, 24 * K], fill=rgba((167, 139, 250), 1))
save(sel2, 'widget/tab_selected_highlighted', TAB)

SC = nine(6, 32, 2)
save(box(6, 32, 2, rgba((255, 255, 255), .38), inset=1.0), 'widget/scroller', SC)
save(box(6, 32, 2, rgba((255, 255, 255), .06), inset=1.0), 'widget/scroller_background', SC)


def check(selected, hover):
    img = box(20, 20, 5, rgba((60, 44, 120), .95) if selected else rgba((10, 11, 24), .75), rgba((196, 181, 253), 1) if hover else (rgba((167, 139, 250), .9) if selected else rgba((255, 255, 255), .18)), inset=1)
    if selected:
        big = img.resize((80 * 2, 80 * 2), Image.LANCZOS)
        d = ImageDraw.Draw(big)
        s = 160 / 20
        d.line([(5.2 * s, 10.4 * s), (8.6 * s, 13.6 * s), (14.8 * s, 6.6 * s)], fill=(255, 255, 255, 255), width=int(2.2 * s), joint='curve')
        img = big.resize((80, 80), Image.LANCZOS)
    return img


save(check(False, False), 'widget/checkbox')
save(check(False, True), 'widget/checkbox_highlighted')
save(check(True, False), 'widget/checkbox_selected')
save(check(True, True), 'widget/checkbox_selected_highlighted')


def flat(color, size=16):
    return Image.new('RGBA', (size, size), color)


save(flat(rgba((7, 8, 18), .62)), '@menu_background')
save(flat(rgba((4, 5, 12), .5)), '@menu_list_background')
save(flat(rgba((6, 7, 16), .5)), '@inworld_menu_background')
save(flat(rgba((3, 4, 10), .4)), '@inworld_menu_list_background')
save(flat(rgba((10, 11, 24), .7)), '@tab_header_background')
for n in ('header_separator', 'footer_separator', 'inworld_header_separator', 'inworld_footer_separator'):
    sep = Image.new('RGBA', (32, 2), (0, 0, 0, 0))
    d = ImageDraw.Draw(sep)
    d.line([(0, 0 if 'header' in n else 1), (31, 0 if 'header' in n else 1)], fill=rgba((255, 255, 255), .1))
    d.line([(0, 1 if 'header' in n else 0), (31, 1 if 'header' in n else 0)], fill=rgba((0, 0, 0), .35))
    save(sep, '@' + n)

os.makedirs(ROOT, exist_ok=True)
with open(os.path.join(ROOT, 'pack.mcmeta'), 'w', encoding='utf8') as f:
    json.dump({'pack': {'description': 'Aurora Client UI', 'min_format': 84, 'max_format': 120}}, f, indent=1)
logo = Image.open(os.path.join(ROOT, '..', '..', 'assets', 'aurora_boost', 'textures', 'gui', 'logo_hd.png')).resize((128, 128), Image.LANCZOS)
logo.save(os.path.join(ROOT, 'pack.png'))
print('ok', ROOT)
