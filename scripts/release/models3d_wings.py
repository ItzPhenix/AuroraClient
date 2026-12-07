"""3D-Fluegel (siehe gen_models3d.py). Gezeichnet wird nur die rechte Haelfte (x > 0), die linke wird gespiegelt."""
from mesh3d import *

M = {}


def wing(name, flap=(7, 18), fp=(1.5, 4, 2.4)):
    m = Model('wing', True, list(fp), list(flap))
    M[name] = m
    return m


def polar(a, r):
    return (r * math.cos(math.radians(a)), -r * math.sin(math.radians(a)))


def feather_spine(x, y, z, ang, L, droop=0.0, back=0.0, n=5):
    """Federkiel ab (x, y, z) in Richtung ang (Grad, 0 = nach aussen, 90 = nach oben); droop biegt nach unten, back nach hinten."""
    out = []
    for i in range(n + 1):
        t = i / n
        dx, dy = polar(ang - droop * t, L * t)
        out.append((x + dx, y + dy, z + back * t * t))
    return out


def feather_width(w):
    return lambda t: w * (0.45 + 0.55 * min(1, t * 3)) * (1 if t < 0.72 else max(0.0, 1 - ((t - 0.72) / 0.28) ** 1.6))


ARM = [(1.2, 1.5, 2.5), (5.0, -4.5, 2.9), (10.0, -9.0, 3.5), (15.0, -9.6, 4.2), (18.0, -7.6, 4.8)]


def feathered(m, prim, sec, cov, size=1.0, jag=False, glow=(0, 0, 0), flame=False, widths=(3.5, 3.0, 2.4)):
    """Drei Federlagen an einem Armknochen: lange Schwungfedern, mittlere Reihe, kurze Deckfedern."""
    arm = catmull(ARM, 8)
    N = len(arm) - 1

    def at(t):
        return arm[max(0, min(N, round(t * N)))]

    def jagged(w):
        return lambda t: w * (0.5 + 0.5 * min(1, t * 2.6)) * (1.0 + 0.22 * math.sin(t * 21)) * (1 if t < 0.55 else max(0.0, 1 - ((t - 0.55) / 0.45) ** 1.25))

    W = jagged if jag else feather_width
    for i in range(13):
        t = i / 12
        p = at(1.0 - t * 0.93)
        ang = 52 - t * 128 - 8 * t * t
        L = (23.5 - 10.5 * t + 4.5 * math.sin(t * math.pi)) * size
        if flame:
            m.group(glow[0], 0, 'flame', p, 0.055)
        else:
            m.group(glow[0], 0)
        sp = feather_spine(p[0], p[1], p[2] + 0.35 + i * 0.07, ang, L, 14 + 10 * t, 1.6, 6)
        m.blade(sp, W(widths[0]), lambda u: 0.85 * (1 - u * 0.6), lambda u, t=t: grad(prim, u * 0.86 + t * 0.14))
    m.group(glow[1], 0)
    for i in range(11):
        t = i / 10
        p = at(0.97 - t * 0.9)
        sp = feather_spine(p[0], p[1], p[2] + 1.15 + i * 0.05, 40 - t * 112, (13.5 - 4.5 * t + 2 * math.sin(t * math.pi)) * size, 16, 1.0, 4)
        m.blade(sp, W(widths[1]), 0.8, lambda u: grad(sec, u))
    m.group(glow[2], 0)
    for row in range(2):
        for i in range(10 - row):
            t = (i + row * 0.5) / 10
            p = at(0.96 - t * 0.88)
            sp = feather_spine(p[0], p[1] - 0.2, p[2] + 1.75 + row * 0.45, 26 - t * 96, (7.2 - 2.2 * row - 1.6 * t) * size, 18, 0.5, 3)
            m.blade(sp, feather_width(widths[2]), 0.75, lambda u: grad(cov, u))
    return arm


def spark(m, c, r, col, w=0.5):
    """Schwebender Funke."""
    m.group(1, 0, 'bob', c, w)
    m.gem(c, r, r * 3.4, col, 4)


m = wing('angel', (6, 15))
arm = feathered(m, [(0, 'FFFFFF'), (0.55, 'F3F7FF'), (0.85, 'D3E2FF'), (1, 'A9C4F5')], [(0, 'FFFFFF'), (0.7, 'FBF8EE'), (1, 'E9DDB8')], [(0, 'FFF6DC'), (0.6, 'FFFFFF'), (1, 'F2E9D0')], glow=(0.3, 0.36, 0.42))
m.group(0.35, 1)
m.tube(arm, lambda t: 0.95 - 0.5 * t, lambda t, a: mix('F7D774', 'B9862A', 0.5 + 0.5 * math.sin(a)), 8)
m.group(0.5, 1)
for t in (0.2, 0.42, 0.64):
    m.torus(arm[round(t * (len(arm) - 1))], 1.05 - 0.45 * t, 0.26, 'FFE9A6', 12, 6)
m.group(1, 0, 'pulse')
m.gem((arm[16][0], arm[16][1] - 0.1, arm[16][2] - 0.9), 0.9, 2.6, '8FD3FF', 6)
for c in ((21.5, -23, 6.5), (13, -20.5, 5), (27, -12, 7), (24, 3, 6)):
    spark(m, c, 0.42, 'FFF0B8', 0.9)

m = wing('phoenix', (8, 20))
arm = feathered(m, [(0, '7A0B00'), (0.25, 'D92500'), (0.55, 'FF6A00'), (0.82, 'FFC02E'), (1, 'FFF3B0')], [(0, '8A0C00'), (0.5, 'E23C00'), (1, 'FFA82E')],
                [(0, 'B81C00'), (0.5, 'F05A00'), (1, 'FFB52E')], 1.06, True, (0.82, 0.7, 0.6), True, (4.3, 3.6, 2.6))
m.group(0.8, 1)
m.tube(arm, lambda t: 1.05 - 0.55 * t, lambda t, a: grad([(0, '5A0800'), (0.5, 'C42300'), (1, 'FFB020')], t), 8)
for t, L, a in ((1.0, 8, 78), (0.82, 9, 92), (0.64, 8, 100), (0.46, 6.5, 108), (0.3, 5, 112)):
    p = arm[round(t * (len(arm) - 1))]
    m.group(1, 0, 'flame', p, 0.11)
    m.blade(feather_spine(p[0], p[1], p[2], a, L, -26, 0.8, 6), lambda u: 2.6 * (0.6 + 0.8 * u) * (1 - u) ** 0.8 + 0.02, 0.8,
            lambda u: alpha(grad([(0, 'FF5A00'), (0.5, 'FFB52E'), (1, 'FFF6C8')], u), 235 - 60 * u))
m.group(0.95, 0, 'flame', (1.2, 9, 3), 0.06)
m.blade([(1.1, 8, 3.0), (1.9, 13, 3.8), (3.4, 18, 5.0), (4.2, 23, 5.6), (4.0, 28, 5.4)], lambda u: 0.1 + 1.1 * (1 - u) + 2.9 * math.sin(min(1, u * 0.9 + 0.02) * math.pi) ** 0.7 * (1 - u ** 6), 0.7,
        lambda u: grad([(0, '9A1400'), (0.4, 'FF5A00'), (0.75, 'FFC83A'), (1, 'FFF3B0')], u))
m.group(1, 0, 'pulse')
m.gem((4.0, 25.2, 5.1), 0.9, 2.8, '4FD8FF', 6)
for c in ((20, -27, 6), (11, -23, 4.5), (28, -17, 7), (30, -3, 7), (25, 9, 6)):
    spark(m, c, 0.36, 'FFD45A', 1.5)

m = wing('aurora', (6, 15))
arm = feathered(m, [(0, '2A1466'), (0.3, '7C4DF2'), (0.62, '4B8DFF'), (0.85, '22D3EE'), (1, 'B8FFF4')], [(0, '4C1D95'), (0.5, '8B5CF6'), (1, '67E8F9')],
                [(0, '6D3FE0'), (0.5, 'A78BFA'), (1, 'CFC4FF')], 1.02, False, (0.62, 0.55, 0.45), False, (3.3, 2.9, 2.3))
m.group(0.6, 1)
m.tube(arm, lambda t: 1.0 - 0.55 * t, lambda t, a: grad([(0, 'F5F3FF'), (0.5, 'A78BFA'), (1, '22D3EE')], t), 8)
m.group(1, 0, 'pulse')
m.gem((arm[10][0], arm[10][1] - 0.2, arm[10][2] - 1.0), 1.05, 3.4, 'E9D5FF', 6)
m.gem((arm[20][0], arm[20][1], arm[20][2] - 0.8), 0.8, 2.6, '99F6E4', 6)
for i, (c, L, a) in enumerate([((24.5, -21, 6.2), 5.5, 62), ((18, -25, 5.4), 4.6, 78), ((11, -22, 4.6), 3.6, 92), ((30, -13, 7), 5, 34), ((31, -3, 7), 4, 4), ((27.5, 6, 6.4), 3.2, -28)]):
    m.group(1, 0, 'bob', c, 0.7 + i * 0.12)
    m.shard(c, add(c, (*polar(a, L), 0.4)), 0.62, alpha(grad([(0, '8B5CF6'), (1, '22D3EE')], i / 5), 225), alpha('E6FFFB', 235), 5)


def bat(m, bone, mem, tip_col, vein=None, size=1.0, claw='E8DCC0', fingers=((62, 22), (34, 25), (6, 23.5), (-24, 20), (-54, 15.5))):
    S, E, W = (1.2, 1.2, 2.5), (6.0, -6.0, 2.8), (12.0, -11.5, 3.4)
    armp = catmull([S, (3.2, -3.2, 2.6), E, (9.4, -8.2, 3.1), W], 5)
    curves = []
    for i, (a, L) in enumerate(fingers):
        o = W if i < 4 else lerp(E, W, 0.35)
        L *= size
        tip = add(o, (*polar(a, L), 2.2 + i * 0.25))
        bow = add(lerp(o, tip, 0.5), (*polar(a + 90, L * (0.17 - 0.01 * i)), 0.9))
        curves.append(curve([o, bow, tip], 10))
    chain = curves + [curve([(1.3, 2.0, 2.6), (1.0, 7, 2.7), (2.4, 12.5, 3.1)], 10)]

    def pos(A, B, t, s):
        kk = t * 10
        i0 = min(9, int(kk))
        f = kk - i0
        p = lerp(lerp(A[i0], A[i0 + 1], f), lerp(B[i0], B[i0 + 1], f), s)
        sag = math.sin(s * math.pi)
        p = lerp(p, lerp(A[0], B[0], s), 0.24 * sag * t * t)
        return (p[0], p[1], p[2] + sag * 1.1 * t)

    m.group(0, 0)
    for A, B in zip(chain, chain[1:]):
        rows, cols = [], []
        for k in range(11):
            rows.append([pos(A, B, k / 10, j / 4) for j in range(5)])
            cols.append([shade(grad(mem, k / 10 * (1 - 0.15 * math.sin(j / 4 * math.pi)) + 0.06 * math.sin(k * 1.7 + j)), 0.9 + 0.22 * math.sin(j / 4 * math.pi)) for j in range(5)])
        m.sheet(rows, cols, 0.28, both=lambda c: shade(c, 0.82))
    if vein:
        for i, (A, B) in enumerate(zip(chain, chain[1:])):
            for s, t1 in ((0.36, 0.78), (0.66, 0.62)):
                m.group(1, 1, 'pulse')
                pts = [pos(A, B, 0.12 + (t1 - 0.12) * k / 7, s + 0.07 * math.sin(k * 2.1 + i)) for k in range(8)]
                m.tube(pts, lambda t: 0.27 * (1 - t) + 0.03, lambda t, a: grad(vein, t), 5, False)
    m.group(0, 1)
    m.tube(armp, lambda t: 1.35 - 0.5 * t, lambda t, a: mix(bone[0], bone[1], 0.5 - 0.5 * math.sin(a)), 8)
    for c in curves:
        m.tube(c, lambda t: 0.72 * (1 - t) + 0.16, lambda t, a: mix(bone[0], grad([(0, bone[1]), (1, tip_col)], t), 0.5 - 0.5 * math.sin(a)), 7)
    for p, r in ((E, 1.55), (W, 1.35)):
        m.ball(p, r, lambda v: mix(bone[0], bone[1], 0.5 - 0.5 * v[1]), 10, 6)
    m.group(0, 0)
    for c in curves:
        d, e = norm(sub(c[-1], c[-2])), c[-1]
        m.blade([e, add(e, add(mul(d, 1.3), (0, 0.2, 0))), add(e, add(mul(d, 2.4), (0, 0.9, 0)))], lambda t: 0.75 * (1 - t) + 0.02, lambda t: 0.6 * (1 - t) + 0.02, claw)
    m.group(0, 1)
    m.tube(curve([W, add(W, (-1.5, -4.0, -0.6)), add(W, (1.8, -6.6, -1.2))], 7), lambda t: 0.95 * (1 - t) + 0.03, lambda t, a: grad([(0, bone[1]), (0.35, claw), (1, 'FFF9E8')], t), 7, False)
    return armp, curves


m = wing('demon', (6, 16))
armp, cv = bat(m, ('1A0509', '4A1018'), [(0, '7E0D22'), (0.45, 'B0152C'), (0.8, '5E0916'), (1, '2A0309')], '1C0508', [(0, 'FFE08A'), (0.4, 'FF7A1A'), (1, 'D81E05')])
m.group(0, 0)
for i in range(6):
    p = armp[3 + i * 3]
    m.blade([p, add(p, (-0.5, -1.7, -0.6)), add(p, (0.2, -3.2 - 0.2 * i, -1.0))], lambda t: 1.1 * (1 - t) + 0.02, lambda t: 0.9 * (1 - t) + 0.02, lambda t: grad([(0, '2A0A0E'), (1, 'C23B22')], t))
m.group(1, 0, 'pulse')
m.gem((12.0, -11.5, 1.9), 0.95, 2.6, 'FF5A1F', 6)
m.gem((6.0, -6.0, 1.3), 0.8, 2.2, 'FF5A1F', 6)
for c in ((24, -23, 6), (31, -9, 6.5), (28, 4, 6), (19, 13, 5)):
    spark(m, c, 0.34, 'FF8A3A', 1.4)

m = wing('dragon', (6, 16))
armp, cv = bat(m, ('0B2E24', '1F7A57'), [(0, '0E5A41'), (0.4, '1E9E6C'), (0.8, '3FD08F'), (1, 'E7C65A')], 'D9B64A', None, 1.06, 'F3E7C4')
m.group(0, 0)
for i in range(17):
    p = armp[min(len(armp) - 1, 1 + i)]
    q = armp[2 + i] if 2 + i < len(armp) else add(p, (0.6, -0.5, 0))
    d = norm(sub(q, p))
    up = norm((d[1], -d[0], 0))
    for s, z in ((1, 1.0), (0.15, 1.3)):
        b = add(p, add(mul(up, 0.95 * s), (0, 0, z)))
        m.blade([sub(b, mul(d, 0.7)), add(b, mul(d, 0.2)), add(b, mul(d, 1.25))], lambda t: 1.5 * max(0, math.sin(min(1, t * 1.0 + 0.12) * math.pi)) ** 0.8 + 0.03, 0.4,
                lambda t: grad([(0, '136A4B'), (0.6, '2FBF82'), (1, 'A6F0C8')], t))
for i in range(8):
    p = armp[1 + i * 2]
    h = 2.6 + 2.4 * math.sin((i + 1) / 9 * math.pi)
    m.group(0, 1)
    m.tube(curve([p, add(p, (-0.9, -h * 0.6, 0)), add(p, (0.5, -h, -0.2))], 4), lambda t: 0.62 * (1 - t) + 0.03, lambda t, a: grad([(0, '8F7A48'), (0.5, 'E9D9A6'), (1, 'FFFBEA')], t), 6, False)
m.group(1, 0, 'pulse')
m.gem((12.2, -12.0, 1.8), 1.0, 3.0, '7CFFB8', 6)
m.gem((6.0, -6.2, 1.2), 0.85, 2.4, 'FFE07A', 6)
for c in ((25, -24, 6), (32, -8, 6.5), (27, 6, 6)):
    spark(m, c, 0.32, '8BFFC4', 1.2)

m = wing('fairy', (12, 26))


def lobe(m, root, pts, stops, veins, rim):
    out = catmull(pts, 4)
    n = len(out) - 1
    rows, cols = [], []
    for k in range(6):
        t = k / 5
        rows.append([(root[0] + (p[0] - root[0]) * t, root[1] + (p[1] - root[1]) * t, root[2] + (p[2] - root[2]) * t + 0.9 * math.sin(t * 2.4)) for p in out])
        cols.append([alpha(grad(stops, t * 0.86 + 0.14 * math.sin(j / n * math.pi)), 205 - 70 * math.sin(t * math.pi)) for j in range(n + 1)])
    m.group(0.55, 0)
    m.sheet(rows, cols, 0.16)
    m.group(1, 1)
    m.tube(rows[-1], lambda t: 0.2 + 0.26 * math.sin(t * math.pi), lambda t, a: grad(rim, t), 6, False)
    for s in veins:
        j = round(s * n)
        m.tube([rows[k][j] for k in range(6)], lambda t: 0.24 * (1 - t) + 0.05, lambda t, a: mix('FFFFFF', grad(rim, s), t * 0.8), 5, False)
    for s in veins[1:-1]:
        m.group(1, 0, 'pulse')
        m.ball(rows[5][round(s * n)], 0.5, 'FFFFFF', 7, 4)


lobe(m, (1.3, 2.5, 2.6), [(1.3, 2.5, 2.6), (3.5, -9, 3.2), (10, -19.5, 4.4), (18.5, -22.5, 5.4), (22.5, -17, 5.8), (20.5, -8.5, 5.2), (14, -1.5, 4.2), (6.5, 2.6, 3.2), (1.3, 2.5, 2.6)],
     [(0, 'FFE3FA'), (0.35, 'FF8FD8'), (0.68, 'B07CFF'), (1, '5CE1FF')], [0.14, 0.28, 0.4, 0.5, 0.62, 0.74, 0.86], [(0, 'FF9BE6'), (0.5, '8BE9FF'), (1, 'FFB3EC')])
lobe(m, (1.3, 4.0, 2.8), [(1.3, 4.0, 2.8), (8, 4.6, 3.4), (14.5, 7.5, 4.4), (15.5, 13, 4.8), (11.5, 17, 4.6), (9.8, 22.5, 4.8), (7.2, 17.5, 4.2), (3.2, 12, 3.4), (1.3, 4.0, 2.8)],
     [(0, 'E6FBFF'), (0.4, '7CE3FF'), (0.75, 'A98BFF'), (1, 'FF9BE6')], [0.16, 0.3, 0.44, 0.6, 0.78], [(0, '8BE9FF'), (0.6, 'FFB3EC'), (1, '8BE9FF')])
m.group(0.8, 1)
m.tube(curve([(0.9, -1, 2.3), (1.2, 4, 2.6), (0.8, 11, 2.4)], 6), lambda t: 0.75 * math.sin((t * 0.8 + 0.15) * math.pi) + 0.1, 'FFF3C9', 8)
for c in ((25, -24, 6), (13, -25, 5), (26, -6, 6), (18.5, 10, 5.5), (12, 25, 5)):
    spark(m, c, 0.34, 'FFF6C8', 1.1)

m = wing('crystal', (4, 10))
FAN = [(82, 13, 1.5), (68, 20, 2.0), (53, 25.5, 2.4), (38, 27.5, 2.5), (23, 25.5, 2.3), (8, 22, 2.1), (-9, 18, 1.8), (-27, 14.5, 1.6), (-46, 11.5, 1.35), (-66, 9.5, 1.1)]
for i, (a, L, r) in enumerate(FAN):
    t = i / (len(FAN) - 1)
    b = add((1.6, 1.6, 2.7 + 0.1 * (i % 2)), (*polar(a, 2.2), 0))
    e = add((1.6, 1.6, 4.6 - 0.5 * (i % 2)), (*polar(a, L), 0))
    c0, c1 = grad([(0, '6D28D9'), (0.5, '3B82F6'), (1, '0EA5E9')], t), grad([(0, 'E9D5FF'), (0.5, 'BFE3FF'), (1, 'A5F3FC')], t)
    m.group(0.45, 0)
    m.shard(b, e, r, alpha(c0, 226), alpha(c1, 214), 6, 0.58)
    m.group(1, 0, 'pulse')
    m.shard(lerp(b, e, 0.08), lerp(b, e, 0.8), r * 0.3, shade(c1, 1.1), 'FFFFFF', 4, 0.5)
    if i % 2 == 0:
        m.group(0.5, 0)
        m.shard(lerp(b, e, 0.1), add(lerp(b, e, 0.52), (*polar(a + 24, 4.2), 0.9)), r * 0.5, alpha(c0, 232), alpha(c1, 220), 5, 0.55)
    if 1 <= i <= 6:
        q = add((1.6, 1.6, 4.8), (*polar(a + 4, L + 3.2), 0.4))
        m.group(1, 0, 'bob', q, 0.7 + 0.15 * (i % 3))
        m.shard(q, add(q, (*polar(a + 6, 2.6), 0.1)), 0.5, alpha(c0, 235), 'FFFFFF', 5)
m.push((1.9, 1.4, 2.3), rx=90)
m.group(0.15, 1)
m.torus((0, 0, 0), 2.1, 0.5, lambda a, b: mix('3A4763', 'C9D6EE', 0.5 + 0.5 * math.sin(b)), 18, 8)
m.group(1, 0, 'pulse')
m.gem((0, 0.2, 0), 1.6, 2.6, '9BE8FF', 8)
m.pop()
