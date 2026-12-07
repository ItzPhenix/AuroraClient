"""Elytren zu den Umhaengen (siehe gen_models3d.py): sechs Formen, jede wird mit dem Bild des Umhangs bezogen.

Raum wie beim Vanilla-Modell, gezeichnet wird der linke Fluegel des Spielers (x nach aussen): Drehpunkt 0,0,0 an der Schulter,
der Fluegel haengt nach unten (y 0..22) und reicht nach innen (x -11..1); z positiv = sichtbare Rueckseite. Beim Gleiten dreht
Minecraft ihn nach aussen, dann ist die Kante bei x = 0 die Vorderkante.
Gruppen mit tex=1 bekommen das Umhangbild (Farbe = nur Helligkeit), tok(0..2) sind die Farben des Umhangs: Rahmen, Spitze, Leuchten.
"""
from mesh3d import *

M = {}
W = (255, 255, 255, 255)


def elytra(name):
    m = Model('elytra', True)
    M[name] = m
    return m


def g(v):
    return (255 * v, 255 * v, 255 * v, 255)


def out(a, L):
    """Richtung in der Fluegelflaeche: a = 0 nach innen (-x), 90 nach unten (+y)."""
    return (-L * math.cos(math.radians(a)), L * math.sin(math.radians(a)), 0)


LEAD = [(0.2, 0.1, 1.0), (0.9, 5.5, 1.25), (0.8, 12.5, 1.35), (-0.3, 18.6, 1.5)]


def lead(n=6):
    return catmull(LEAD, n)


def at(pts, t):
    k = t * (len(pts) - 1)
    i = min(len(pts) - 2, int(k))
    return lerp(pts[i], pts[i + 1], k - i)


def quill(p, a, L, droop=10, back=0.5, n=4):
    """Federkiel ab p in Richtung a, biegt sich nach unten."""
    res = []
    for i in range(n + 1):
        t = i / n
        d = out(a + droop * t, L * t)
        res.append((p[0] + d[0], p[1] + d[1], p[2] + back * t * t))
    return res


def fw(w, sharp=1.6):
    return lambda t: w * (0.5 + 0.5 * min(1, t * 3)) * (1 if t < 0.7 else max(0.0, 1 - ((t - 0.7) / 0.3) ** sharp))


def strut(m, r=0.62, glow=0.1):
    m.group(glow, 1)
    m.tube(lead(5), lambda t: r * (1 - 0.55 * t), lambda t, a: tok(0, 0.72 + 0.28 * math.sin(a)), 8)


def feathers(m, n, w, L0, L1, a0, a1, dz, glow=0.0, tex=True, shape=fw, t0=0.0, t1=1.0, flame=0.0, col=None):
    pts = lead()
    for i in range(n):
        t = i / (n - 1)
        p = at(pts, t0 + (t1 - t0) * t)
        L = (L0 + (L1 - L0) * t) * (1 + 0.18 * math.sin(t * math.pi))
        if flame:
            m.group(glow, 0, 'flame', p, flame)
        else:
            m.group(glow, 0)
        if tex: m.tex()
        m.blade(quill((p[0], p[1], p[2] + dz + 0.05 * i), a0 + (a1 - a0) * t, L), shape(w), 0.55, col or (lambda u: g(0.82 + 0.18 * u)), ridge=1.12, edge=0.84)


m = elytra('feather')
feathers(m, 11, 3.6, 8.6, 5.2, 6, 78, 0.0)
feathers(m, 9, 3.0, 5.6, 3.4, 4, 74, 0.55, t1=0.92)
feathers(m, 9, 2.3, 3.1, 2.0, 4, 70, 1.0, glow=0.2, tex=False, t1=0.9, col=lambda u: tok(0, 0.75 + 0.25 * u))
feathers(m, 11, 0.9, 8.9, 5.5, 6, 78, 0.35, glow=0.5, tex=False, shape=lambda w: (lambda t: 0.0 if t < 0.76 else w * (1 - (t - 0.76) / 0.24) + 0.02), col=lambda u: tok(1, 1))
strut(m)
m.group(1, 0, 'pulse')
m.gem((0.75, 5.5, 2.1), 0.6, 1.6, tok(2, 1), 6)


m = elytra('bat')
S, K = (0.2, 0.1, 1.0), (0.95, 6.2, 1.35)
TIPS = [(-0.2, 21.4, 1.8), (-3.6, 22.0, 2.0), (-7.0, 20.0, 2.0), (-9.8, 15.8, 1.8), (-11.0, 9.6, 1.5)]
curves = [curve([K, add(lerp(K, t, 0.5), (0.9, -0.4, 0.5)), t], 8) for t in TIPS] + [curve([S, (-4.5, 0.6, 1.1), (-10.2, 2.2, 1.2)], 8)]
m.group(0, 0)
m.tex()
for A, B in zip(curves, curves[1:]):
    rows, cols = [], []
    for k in range(9):
        t = k / 8
        row, cr = [], []
        for j in range(6):
            s = j / 5
            sag = math.sin(s * math.pi)
            p = lerp(A[k], B[k], s)
            p = lerp(p, lerp(A[0], B[0], s), 0.2 * sag * t * t)
            row.append((p[0], p[1], p[2] + 0.5 * sag * t))
            cr.append(g(0.7 + 0.2 * sag + 0.1 * t))
        rows.append(row)
        cols.append(cr)
    m.sheet(rows, cols, 0.22, both=lambda c: shade(c, 0.85))
m.group(0, 1)
for c in curves:
    m.tube(c, lambda t: 0.42 * (1 - t) + 0.1, lambda t, a: tok(0, 0.7 + 0.3 * math.sin(a)), 6)
m.tube(catmull([S, (0.8, 3.0, 1.2), K], 4), 0.62, lambda t, a: tok(0, 0.72 + 0.28 * math.sin(a)), 8)
m.ball(K, 0.95, tok(0, 1), 10, 6)
m.group(0.3, 0)
for c in curves[:5]:
    d = norm(sub(c[-1], c[-2]))
    m.blade([c[-1], add(c[-1], mul(d, 0.8)), add(c[-1], mul(d, 1.7))], lambda t: 0.5 * (1 - t) + 0.02, 0.35, tok(1, 1))
m.tube(curve([K, add(K, (1.5, -1.2, 0.3)), add(K, (1.1, 1.8, 0.8))], 5), lambda t: 0.5 * (1 - t) + 0.03, tok(1, 1), 6, False)
for A, B, s, e in ((curves[0], curves[1], 0.5, 0.75), (curves[1], curves[2], 0.45, 0.7), (curves[2], curves[3], 0.5, 0.72), (curves[3], curves[4], 0.5, 0.66)):
    m.group(1, 1, 'pulse')
    m.tube([add(lerp(A[k], B[k], s + 0.07 * math.sin(k * 2.2)), (0, 0, 0.35 + 0.05 * k)) for k in range(1, 1 + round(8 * e))], lambda t: 0.17 * (1 - t) + 0.02, tok(2, 1), 5, False)
m.group(1, 0, 'pulse')
m.gem((K[0], K[1], K[2] + 0.95), 0.55, 1.5, tok(2, 1), 6)


m = elytra('tech')
pts = lead()
for i, (t, a, L, w) in enumerate([(0.0, 6, 9.8, 3.9), (0.2, 24, 11.2, 3.9), (0.4, 42, 11.0, 3.8), (0.6, 58, 9.8, 3.6), (0.8, 72, 7.6, 3.2), (1.0, 84, 4.4, 2.6)]):
    p = at(pts, t)
    q = [(p[0], p[1], p[2] + 0.1 * i)]
    for k in (0.25, 0.6, 0.86, 1.0):
        d = out(a, L * k)
        q.append((p[0] + d[0], p[1] + d[1], p[2] + 0.1 * i + 0.25 * k))
    m.group(0, 0)
    m.tex()
    m.blade(q, lambda u: w * (0.62 + 0.38 * min(1, u * 4)) * (1 if u < 0.8 else 1 - 0.72 * (u - 0.8) / 0.2), 0.7, lambda u: g(0.86 + 0.14 * u), ridge=1.08, edge=0.72)
    m.group(1, 0, 'pulse')
    m.blade([add(x, (0, 0, 0.36)) for x in q[1:4]], lambda u: 0.34 * (1 - 0.5 * u), 0.16, tok(2, 1))
    m.group(0.25, 0)
    m.blade([lerp(q[3], q[4], 0.25), add(q[4], mul(norm(sub(q[4], q[3])), 0.9))], lambda u: w * 0.5 * (1 - u) + 0.06, 0.55, tok(1, 1))
m.group(0.1, 0)
for a, b in zip(pts[::3], pts[3::3]):
    d = sub(b, a)
    m.push(a, rz=math.degrees(math.atan2(d[1], d[0])) - 90)
    m.box(-0.75, 0.06, -0.55, 1.5, length(d) - 0.12, 1.2, tok(0, 1), 0.22, tok(0, 1.1), tok(0, 0.7))
    m.pop()
m.group(1, 0, 'pulse')
for t in (0.18, 0.5, 0.8):
    p = at(pts, t)
    m.gem((p[0], p[1], p[2] + 0.75), 0.32, 0.6, tok(2, 1), 6)


m = elytra('flame')
jag = lambda w: (lambda t: w * (0.5 + 0.5 * min(1, t * 2.6)) * (1 + 0.2 * math.sin(t * 19)) * (1 if t < 0.5 else max(0.0, 1 - ((t - 0.5) / 0.5) ** 1.3)))
feathers(m, 11, 4.1, 9.4, 6.0, 4, 80, 0.0, glow=0.25, shape=jag, flame=0.035)
feathers(m, 8, 3.3, 5.8, 3.6, 4, 74, 0.6, glow=0.3, shape=jag, t1=0.9, flame=0.03)
pts = lead()
for i in range(11):
    t = i / 10
    p = at(pts, t)
    q = quill((p[0], p[1], p[2] + 0.3 + 0.05 * i), 4 + 76 * t, (9.6 - 3.4 * t) * (1 + 0.18 * math.sin(t * math.pi)), n=6)
    m.group(1, 0, 'flame', p, 0.04)
    m.blade(q[3:], lambda u: 1.5 * (1 - u) ** 0.8 + 0.02, 0.5, lambda u: tok(1, 0.8 + 0.2 * u))
for i in range(6):
    p = at(pts, 0.1 + 0.16 * i)
    m.group(1, 0, 'flame', p, 0.12)
    m.blade([p, add(p, (1.0, 0.6, 0.1)), add(p, (1.7, 2.0, 0.2)), add(p, (2.0, 3.6, 0.1))], lambda u: 1.2 * (0.6 + u) * (1 - u) + 0.02, 0.5, lambda u: tok(2, 0.85 + 0.15 * u))
strut(m, 0.6, 0.5)


m = elytra('petal')
leaf = lambda w: (lambda t: 0.25 + w * max(0.0, math.sin(min(1, t * 0.94 + 0.06) * math.pi)) ** 0.75)
pts = lead()
for i in range(8):
    t = i / 7
    p = at(pts, t)
    q = quill((p[0], p[1], p[2] + 0.12 * (i % 2) + 0.06 * i), 4 + 78 * t, (9.4 - 3.6 * t) * (1 + 0.2 * math.sin(t * math.pi)), 8, 0.7, 6)
    m.group(0, 0)
    m.tex()
    m.blade(q, leaf(4.4), 0.45, lambda u: g(0.82 + 0.18 * u), ridge=1.06, edge=0.9)
    m.group(0.35, 1)
    m.tube([add(x, (0, 0, 0.26)) for x in q], lambda u: 0.2 * (1 - u) + 0.03, tok(0, 1), 5, False)
for i in range(6):
    t = i / 5
    p = at(pts, t * 0.9)
    q = quill((p[0], p[1], p[2] + 0.8 + 0.05 * i), 6 + 70 * t, 4.6 - 1.4 * t, 8, 0.4, 5)
    m.group(0.15, 0)
    m.blade(q, leaf(2.5), 0.4, lambda u: tok(1, 0.8 + 0.2 * u))
for c in ((-3.2, 5.0, 2.6), (-6.6, 10.5, 2.4), (-2.4, 14.5, 2.8)):
    m.group(1, 0, 'bob', c, 0.35)
    m.gem(c, 0.28, 1.0, tok(2, 1), 4)
strut(m, 0.5, 0.2)
m.group(0.6, 1)
for k in range(5):
    a = TAU * k / 5
    m.ball((0.5 + 0.62 * math.cos(a), 1.2 + 0.62 * math.sin(a), 1.75), 0.48, tok(1, 1), 7, 4, (1, 1, 0.5))
m.ball((0.5, 1.2, 2.0), 0.42, tok(2, 1), 7, 4)


m = elytra('crystal')
pts = lead()
for i in range(10):
    t = i / 9
    p = at(pts, t)
    L = (9.8 - 4.0 * t) * (1 + 0.2 * math.sin(t * math.pi))
    d = out(5 + 78 * t, L)
    a = (p[0], p[1], p[2] + 0.1 * (i % 2))
    b = add(a, (d[0], d[1], 0.5))
    m.group(0.25, 0)
    m.tex()
    m.push((0, 0, a[2]), scale=(1, 1, 0.42))
    m.shard((a[0], a[1], 0), (b[0], b[1], 1.0), 1.45 - 0.35 * t, g(0.82), g(1.0), 6, 0.6)
    m.pop()
    m.group(1, 0, 'pulse')
    m.shard(add(lerp(a, b, 0.06), (0, 0, 0.5)), add(lerp(a, b, 0.72), (0, 0, 0.45)), 0.26, tok(2, 1), tok(2, 1), 4, 0.4)
for i in range(6):
    t = i / 5
    p = at(pts, t * 0.92)
    m.group(0.35, 0)
    m.shard((p[0], p[1], p[2] + 0.6), add((p[0], p[1], p[2] + 1.0), out(10 + 66 * t, 4.0 - 1.2 * t)), 0.62, tok(1, 0.8), tok(1, 1.15), 5, 0.5)
strut(m, 0.5, 0.2)
for c in ((1.6, 8.0, 2.0), (1.4, 14.0, 2.2), (-1.0, 20.8, 2.4)):
    m.group(1, 0, 'bob', c, 0.4)
    m.gem(c, 0.26, 1.2, tok(2, 1), 5)

CAPES = {
    'aurora': ('feather', 'C4B5FD', '22D3EE', '67E8F9'), 'flame': ('flame', '9A3412', 'FFD23C', 'FFF0A0'), 'ocean': ('feather', '155E75', '7DD3FC', '22D3EE'),
    'forest': ('petal', '5B3A1E', '84CC16', 'FACC15'), 'sakura': ('petal', '7A3B2E', 'FFD6E8', 'FFF1F7'), 'gold': ('feather', 'FFE08A', 'FFF3C4', 'FFFFFF'),
    'void': ('bat', '1E1033', '7C3AED', 'A855F7'), 'galaxy': ('feather', '312E81', 'C084FC', 'F0ABFC'), 'rainbow': ('feather', 'F8FAFC', 'F472B6', '22D3EE'),
    'lava': ('flame', '3B0A05', 'FF7A1A', 'FFD23C'), 'frost': ('crystal', 'BAE6FD', 'E0F2FE', '7DD3FC'), 'sunset': ('flame', '6D28D9', 'FDBA74', 'FDE68A'),
    'matrix': ('tech', '0B2A18', '22C55E', '4ADE80'), 'neon': ('tech', '1E1B4B', 'F0ABFC', '22D3EE'), 'toxic': ('bat', '1A2E05', 'A3E635', 'BEF264'),
    'candy': ('petal', 'F472B6', 'FFFFFF', 'FDE047'), 'carbon': ('tech', '374151', '9CA3AF', '38BDF8'), 'royal': ('feather', 'E8B93C', 'FDE68A', '93C5FD'),
    'ember': ('flame', '431407', 'F97316', 'FDBA74'), 'midnight': ('bat', '0B1230', '60A5FA', '93C5FD'), 'cherry': ('petal', '14532D', 'FB7185', 'FECDD3'),
    'emerald': ('crystal', '064E3B', '6EE7B7', 'A7F3D0'), 'steel': ('tech', '64748B', 'CBD5E1', 'E2E8F0'), 'pixel': ('tech', '4C1D95', '22D3EE', 'E879F9'),
    'monster': ('bat', '1F2937', 'E5E7EB', '38BDF8'), 'spezi': ('flame', '4C1D95', 'FDBA74', 'FDE047'), 'advent2026': ('feather', 'F4C24D', 'FFE9A6', 'FFF6D8'),
    'crafti08': ('tech', '141210', 'FF7A00', 'FFB02E'), 'storm': ('bat', '1B2747', '8FB4FF', 'CFE0FF'), 'honey': ('petal', '5A2A04', 'FFD978', 'FFE9A8'),
    'alpen': ('feather', '4C2A66', 'FFB071', 'FFD9C2'), 'koi': ('petal', '052028', 'FF8A4C', 'FFD45A'), 'synthwave': ('tech', '1D0A4A', '22E6FF', 'FF5FA2'),
    'scales': ('bat', '3C0710', 'FFB02E', 'FF8A1F'), 'eclipse': ('feather', '1A1230', 'FFCF94', 'FFE7C2'), 'holo': ('crystal', 'D9CCFF', 'F6F3FF', 'B9F3FF'),
}
try:
    import gen_anim_capes
    for _k, (_f, *_e) in gen_anim_capes.MOTIFS.items(): CAPES[_k] = tuple(_e)
except ImportError:
    pass
