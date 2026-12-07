"""3D-Auren (siehe gen_models3d.py): Effekte um den ganzen Spieler. Ursprung = Halsansatz, Fuesse bei y = 24, Kopf oben bei y = -8.
Fast alles leuchtet und dreht sich (spin um die senkrechte Achse durch C)."""
import random
from mesh3d import *

M = {}
FEET = 24.0
C = (0, FEET, 0)
random.seed(23)


def aura(name):
    m = Model('aura')
    M[name] = m
    return m


def ring(m, y, R, r, col, n=48, spin=0, glow=1, clear=1, tilt=(0, 0)):
    m.group(glow, clear, 'spin' if spin else None, (0, y, 0), spin or None)
    if tilt != (0, 0): m.push((0, y, 0), rx=tilt[0], rz=tilt[1]); m.torus((0, 0, 0), R, r, col, n, 6); m.pop()
    else: m.torus((0, y, 0), R, r, col, n, 6)


def disc(m, y, r0, r1, col, n=48, spin=0, glow=1):
    """Frueher eine flache Scheibe am Boden, jetzt magischer Nebel (siehe mist)."""
    mist(m, y, r0, r1, col, spin, glow)


_MIST_SEED = [0]


def mist(m, y, r0, r1, col, spin=0, glow=1, layers=3):
    """Magischer Nebel am Boden: mehrere uebereinanderliegende, weiche Schichten mit wolkigem Muster, die sich gegeneinander drehen
    (wirkt wabernd). Dichte = Band um (r0+r1)/2, nach aussen und innen weich auslaufend; Farbe aus col(i, Winkel) bzw. col, die
    Deckkraft kommt allein vom Nebel. Jede Schicht ist eine eigene Gruppe mit 'mist' (Mod: weicher Schatten-Shader ohne Abschneiden)."""
    _MIST_SEED[0] += 1
    rnd = random.Random(1000 + _MIST_SEED[0])
    pc = col if callable(col) else (lambda i, th, c=col: c)
    a0 = hx(pc(0, 0))[3] if isinstance(pc(0, 0), str) else pc(0, 0)[3]
    peak = max(70, min(150, a0 * 0.9 + 40))
    if r0 <= 0.5 and r1 > 8: peak = max(70, min(120, a0 * 0.7))
    rc, hw = (r0 + r1) / 2, max((r1 - r0) / 2, 2.6)
    outer, inner = rc + hw + 3.2, max(0.0, rc - hw - 3.2)
    if r0 <= 3.5: inner = 0.0
    NS = 36
    for L in range(layers):
        k = L / max(1, layers - 1)
        yl = y - 0.1 - 1.15 * L - 0.35 * L * L
        sc = 1.0 - 0.09 * L
        A = peak * (1.0 - 0.38 * L)
        sp = (spin or 10) * (1 if L % 2 == 0 else -1) * (0.7 + 0.45 * L)
        m.group(glow * (0.9 - 0.2 * k), 1, 'spin', (0, yl, 0), sp)
        m.cur['gr'] = 1
        m.cur['mist'] = 1
        ph = [rnd.uniform(0, TAU) for _ in range(6)]
        rin, rout = inner * sc, outer * sc
        NR = max(4, int(round((rout - rin) / 1.25)))
        def dens(r, th):
            u = (r - rc * sc) / (hw * sc + 2.2)
            band = math.exp(-u * u * 1.6)
            if inner == 0.0 and r < rc * sc: band = max(band, 0.55 + 0.45 * band) if r0 <= 0.5 else band
            edge = max(0.0, min(1.0, (rout - r) / 2.2)) * (1.0 if rin <= 0 else max(0.0, min(1.0, (r - rin) / 2.2)))
            q = r / max(1e-6, rout)
            nz = (0.55 * math.sin(3 * th + ph[0] + 4.1 * q) + 0.35 * math.sin(5 * th - ph[1] - 6.3 * q)
                  + 0.25 * math.sin(9 * th + ph[2] + 9.0 * q) + 0.18 * math.sin(14 * th - ph[3] + 12.0 * q))
            cloud = max(0.0, min(1.0, 0.55 + 0.42 * nz))
            return band * edge * (0.25 + 0.75 * cloud ** 1.4)
        def vcol(r, th):
            c = pc(1 if r > rc * sc else 0, th)
            c = hx(c) if isinstance(c, str) else c
            a = A * dens(r, th)
            q = lambda x: min(255, round(x / 12) * 12)
            return (q(c[0]), q(c[1]), q(c[2]), int(round(a / 6) * 6))
        for i in range(NR):
            ra, rb = rin + (rout - rin) * i / NR, rin + (rout - rin) * (i + 1) / NR
            for j in range(NS):
                t0, t1 = TAU * j / NS, TAU * (j + 1) / NS
                P = lambda r, t: (r * math.cos(t), yl, r * math.sin(t))
                vs = [P(ra, t0), P(rb, t0), P(rb, t1), P(ra, t1)]
                cs = [vcol(ra, t0), vcol(rb, t0), vcol(rb, t1), vcol(ra, t1)]
                if max(c[3] for c in cs) < 6: continue
                if ra < 1e-6: vs, cs = [vs[0], vs[1], vs[2]], [cs[0], cs[1], cs[2]]
                m.quad(vs, cs, (0, -1, 0))


def heart(cx, cy, s):
    return [(cx + s * 16 * math.sin(t) ** 3 / 17, cy - s * (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)) / 17) for t in [TAU * k / 28 for k in range(28)]]


def plate_at(m, poly2d, center, ang, d, col, bev=0.1):
    """Ebene Form (in XY) an Punkt center, um Y gedreht (nach aussen zeigend)."""
    m.push(center, ry=-math.degrees(ang) - 90)
    m.plate(poly2d, -d / 2, d, col, bev=bev)
    m.pop()


m = aura('hearts')
disc(m, FEET - 0.05, 8.5, 10.5, lambda i, th: alpha(mix('F9A8D4', 'FB7185', 0.5 + 0.5 * math.sin(th * 3)), 120), 48, 20, 0.9)
for k in range(8):
    a = TAU * k / 8
    y = 10 + 5 * math.sin(a * 2)
    m.group(0.85, 0, 'spin', (0, 0, 0), 38)
    plate_at(m, heart(0, 0, 1.6 + 0.5 * (k % 2)), (10.5 * math.cos(a), y, 10.5 * math.sin(a)), a, 0.5, ('FB7185', 'F472B6', 'FDA4AF')[k % 3])
for k in range(10):
    a = TAU * k / 10 + 0.3
    m.group(1, 0, 'bob', (k * 3.0, 0, k), 1.5)
    m.gem((8 * math.cos(a), 2 + 16 * (k / 10), 8 * math.sin(a)), 0.3, 1.0, 'FFE4EC', 4)

m = aura('leaves')
for k in range(22):
    t = k / 22
    a = TAU * t * 2.2
    R = 9.5 - 2.5 * t
    p = (R * math.cos(a), FEET - 1 - 30 * t, R * math.sin(a))
    m.group(0.3, 0, 'spin', (0, 0, 0), 30)
    d = (math.cos(a + 1.4), -0.3, math.sin(a + 1.4))
    m.blade([p, add(p, mul(d, 1.2)), add(p, mul(d, 2.6))], lambda u: 1.4 * math.sin(min(1, u * 0.9 + 0.1) * math.pi) ** 0.8 + 0.05, 0.12, lambda u, k=k: grad([(0, '166534'), (0.6, ('4ADE80', 'A3E635', '84CC16')[k % 3]), (1, 'D9F99D')], u), side=(0, -1, 0.3))
disc(m, FEET - 0.05, 7, 10, lambda i, th: alpha(mix('22C55E', 'BEF264', 0.5 + 0.5 * math.sin(th * 5)), 70), 40, -10, 0.6)

m = aura('frost')
disc(m, FEET - 0.05, 7.5, 11, lambda i, th: alpha(mix('BAE6FD', 'FFFFFF', 0.5 + 0.5 * math.sin(th * 9)), 110), 54, 0, 0.8)
for k in range(14):
    a = TAU * k / 14 + random.uniform(-0.1, 0.1)
    r = random.uniform(8.0, 10.5)
    m.group(0.6, 0)
    m.shard((r * math.cos(a), FEET, r * math.sin(a)), ((r + random.uniform(-0.6, 0.6)) * math.cos(a), FEET - random.uniform(1.8, 4.2), (r + random.uniform(-0.6, 0.6)) * math.sin(a)), random.uniform(0.4, 0.75), 'BAE6FD', 'F0F9FF', 5)
for k in range(6):
    a = TAU * k / 6
    c = (10.5 * math.cos(a), 6 + 6 * (k % 2), 10.5 * math.sin(a))
    m.group(0.9, 0, 'spin', (0, 0, 0), -26)
    for j in range(6):
        b = TAU * j / 6
        m.push(c, ry=-math.degrees(a) - 90)
        m.blade([(0, 0, 0), (1.1 * math.cos(b), 1.1 * math.sin(b), 0), (2.0 * math.cos(b), 2.0 * math.sin(b), 0)], lambda u: 0.35 * (1 - u) + 0.08, 0.15, lambda u: mix('E0F2FE', 'FFFFFF', u), side=(0, 0, 1))
        m.blade([(1.1 * math.cos(b), 1.1 * math.sin(b), 0), (1.1 * math.cos(b) + 0.7 * math.cos(b + 0.8), 1.1 * math.sin(b) + 0.7 * math.sin(b + 0.8), 0)], 0.2, 0.12, 'F0F9FF', side=(0, 0, 1))
        m.pop()

m = aura('ember')
disc(m, FEET - 0.05, 8, 10.5, lambda i, th: alpha(mix('F97316', 'FDE047', 0.5 + 0.5 * math.sin(th * 7)), 150), 48, 30, 1)
for k in range(16):
    a = TAU * k / 16
    b = (9.2 * math.cos(a), FEET, 9.2 * math.sin(a))
    h = 3 + 2.5 * (k % 3)
    m.group(1, 1, 'flame', b, 0.12)
    m.blade([b, add(b, (0, -h * 0.5, 0)), add(b, (0.4 * math.sin(k), -h, 0.4 * math.cos(k)))], lambda u: 1.6 * (1 - u) ** 0.8 + 0.05, 0.6, lambda u: alpha(grad([(0, 'DC2626'), (0.4, 'F97316'), (0.8, 'FDE047'), (1, 'FFFBEB')], u), int(230 - 90 * u)), side=(math.cos(a), 0, math.sin(a)))
for k in range(12):
    a = TAU * k / 12 + 0.2
    m.group(1, 0, 'bob', (k * 2.3, 0, k * 1.7), 2.5)
    m.gem((7 * math.cos(a), FEET - 6 - 10 * (k % 4) / 3, 7 * math.sin(a)), 0.28, 0.9, ('FDBA74', 'FDE047')[k % 2], 4)

m = aura('storm')
for y, R, sp, tilt in ((FEET - 1, 10, 60, (0, 0)), (12, 11, -80, (12, 6)), (2, 10.5, 100, (-10, -8))):
    ring(m, y, R, 0.18, lambda a, b: mix('60A5FA', 'F0F9FF', 0.5 + 0.5 * math.sin(a * 9)), 48, sp, 1, 0, tilt)
for k in range(6):
    a = TAU * k / 6
    y0 = FEET - 2 - 6 * (k % 3)
    pts = []
    for j in range(6):
        t = j / 5
        pts.append(((10 + (0.9 if j % 2 else -0.9)) * math.cos(a + t * 0.25), y0 - 7 * t, (10 + (0.9 if j % 2 else -0.9)) * math.sin(a + t * 0.25)))
    m.group(1, 0, 'spin', (0, 0, 0), 60)
    m.tube(pts, 0.16, 'DBEAFE', 4)
mist(m, FEET - 0.05, 5, 11, lambda i, th: alpha(mix('60A5FA', 'DBEAFE', 0.5 + 0.5 * math.sin(th * 4)), 200), 40, 0.8)

m = aura('runes')
disc(m, FEET - 0.05, 10.3, 11, alpha('C084FC', 200), 60, 18, 1)
disc(m, FEET - 0.06, 6.5, 6.9, alpha('E9D5FF', 200), 48, -24, 1)
m.group(1, 1, 'spin', (0, FEET, 0), 18)
for k in range(6):
    a, b = TAU * k / 6, TAU * (k + 2) / 6
    A, B = (10.3 * math.cos(a), FEET - 0.08, 10.3 * math.sin(a)), (10.3 * math.cos(b), FEET - 0.08, 10.3 * math.sin(b))
    d = norm(sub(B, A)); nrm = (d[2] * 0.15, 0, -d[0] * 0.15)
    m.quad([add(A, nrm), add(B, nrm), sub(B, nrm), sub(A, nrm)], alpha('D8B4FE', 210), (0, -1, 0))
    m.quad([sub(A, nrm), sub(B, nrm), add(B, nrm), add(A, nrm)], alpha('D8B4FE', 210), (0, 1, 0))
GLY = [[(0, -1), (0, 1)], [(-0.7, -1), (0.7, 0), (-0.7, 1)], [(-0.7, 1), (0, -1), (0.7, 1)], [(0, -1), (0, 1), (0.7, 0.2)], [(-0.6, -1), (0.6, -1), (-0.6, 1), (0.6, 1)], [(-0.7, 0), (0, -1), (0.7, 0), (0, 1), (-0.7, 0)]]
for k in range(8):
    a = TAU * k / 8
    c = (11.5 * math.cos(a), 8 + 3 * math.sin(a * 3), 11.5 * math.sin(a))
    m.group(0.25, 0, 'spin', (0, 0, 0), -22)
    plate_at(m, [(-1.3, -1.9), (1.3, -1.9), (1.5, 1.9), (-1.5, 1.9)], c, a, 0.4, '2E1065')
    m.group(1, 0, 'spin', (0, 0, 0), -22)
    g = GLY[k % len(GLY)]
    m.push(c, ry=-math.degrees(a) - 90)
    for p, q in zip(g, g[1:]):
        m.tube([(p[0] * 0.9, p[1] * 1.3, -0.3), (q[0] * 0.9, q[1] * 1.3, -0.3)], 0.13, 'E9D5FF', 4)
    m.pop()

m = aura('galaxy')
m.group(1, 1, 'spin', (0, 8, 0), 14)
m.push((0, 8, 0), rx=14, rz=-10)
for k in range(260):
    arm = k % 3
    t = random.random()
    a = arm * TAU / 3 + t * 4.2 + random.uniform(-0.25, 0.25)
    R = 6 + t * 8.5
    c = mix('C4B5FD', 'F0ABFC', t) if arm else mix('93C5FD', 'FFFFFF', t)
    m.gem((R * math.cos(a), random.uniform(-0.4, 0.4), R * math.sin(a)), random.uniform(0.12, 0.3), 0.6, c, 4)
m.pop()
m.group(0.7, 1, 'spin', (0, 8, 0), 14)
m.push((0, 8, 0), rx=14, rz=-10)
m.lathe([(6, 0), (14.5, 0)], lambda i, th: alpha(mix('4C1D95', '0EA5E9', 0.5 + 0.5 * math.sin(th * 3)), 45), 48, 2, cap0=False, cap1=False)
m.lathe([(14.5, 0.02), (6, 0.02)], lambda i, th: alpha(mix('4C1D95', '0EA5E9', 0.5 + 0.5 * math.sin(th * 3)), 45), 48, 2, cap0=False, cap1=False)
m.pop()
for k, (R, y, col, r, sp) in enumerate(((13, 2, ('F59E0B', 'FDE68A'), 1.1, 30), (12, 14, ('38BDF8', '1E3A8A'), 0.9, -40), (14, 20, ('F472B6', '7C3AED'), 0.75, 55))):
    m.group(0.5, 1, 'spin', (0, 0, 0), sp)
    m.ball((R, y, 0), r, lambda n, col=col: mix(col[0], col[1], 0.5 + 0.5 * n[1]), 12, 8)
    if k == 0:
        m.torus((R, y, 0), 1.8, 0.12, alpha('FDE68A', 160), 20, 4)

m = aura('celestial')
GOLD = lambda a, b: mix('C8901E', 'FFF6D0', 0.5 + 0.5 * math.sin(a * 6))
for (y, R, sp, tilt) in ((7, 12.5, 40, (68, 0)), (7, 12, -32, (68, 60)), (7, 11.5, 26, (68, -60))):
    ring(m, y, R, 0.32, GOLD, 64, sp, 1, 1, tilt)
for k in range(12):
    a = TAU * k / 12
    m.group(1, 0, 'spin', (0, FEET, 0), 12)
    m.gem((12.6 * math.cos(a), FEET - 0.4, 12.6 * math.sin(a)), 0.5, 1.8, 'FFE9A6', 4)
disc(m, FEET - 0.05, 11.5, 13.5, lambda i, th: alpha(mix('FDE68A', 'FFFFFF', 0.5 + 0.5 * math.sin(th * 12)), 160), 72, 12, 1)
disc(m, FEET - 0.06, 3, 11.5, alpha('FFF3C4', 38), 48, 0, 1)
m.group(0.9, 1, 'pulse')
for k in range(4):
    a = TAU * k / 4 + TAU / 8
    m.lathe([(0.5, FEET), (0.4, FEET - 12), (0, FEET - 26)], alpha('FFF7D6', 45), 12, 2, center=(14 * math.cos(a), 14 * math.sin(a)), cap0=False)
for k in range(9):
    a = TAU * k / 9
    m.group(0.8, 0, 'bob', (k * 4.1, 0, k), 1.8)
    c = (9 * math.cos(a), -2 + 22 * (k % 3) / 3, 9 * math.sin(a))
    m.blade([c, add(c, (0.4, 1.2, 0)), add(c, (0.9, 2.6, 0.2))], lambda u: 0.9 * math.sin(min(1, u + 0.1) * math.pi) ** 0.7 + 0.05, 0.1, lambda u: mix('FFFFFF', 'FFE08A', u), side=(math.cos(a), 0, math.sin(a)))

m = aura('abyss')
for j in range(4):
    m.group(0.4 + 0.2 * j, 1, 'spin', (0, FEET, 0), -40 - 25 * j)
    pts = [((3 + 9 * t) * math.cos(j * TAU / 4 + t * 5), FEET - 0.1 - 0.05 * j, (3 + 9 * t) * math.sin(j * TAU / 4 + t * 5)) for t in [i / 24 for i in range(25)]]
    m.tube(pts, lambda t: 0.25 + 0.6 * t, lambda t, b, j=j: alpha(mix('C026D3', '1E0533', t), int(220 - 100 * t)), 5, flat=0.25, up=(0, 1, 0))
mist(m, FEET - 0.04, 0, 12.5, lambda i, th: alpha(mix('1E0533', '6D28D9', 0.5 + 0.5 * math.sin(th * 3)) if i == 0 else mix('581C87', 'A855F7', 0.5 + 0.5 * math.sin(th * 5)), 150), -30, 0.5)
for k in range(3):
    a0 = TAU * k / 3
    m.group(0.6, 0, 'spin', (0, 0, 0), 34 if k % 2 else -34)
    for j in range(18):
        t = j / 18
        a = a0 + t * 4.4
        c = (11 * math.cos(a), FEET - 2 - 26 * t, 11 * math.sin(a))
        m.push(c, ry=-math.degrees(a), rx=90 * (j % 2))
        m.torus((0, 0, 0), 0.75, 0.2, lambda x, y: mix('4C1D95', 'D8B4FE', 0.5 + 0.5 * math.sin(x * 2)), 10, 4, 4)
        m.pop()
for k in range(10):
    a = TAU * k / 10
    m.group(1, 0, 'bob', (k * 1.9, 0, k * 2.3), 2.2)
    b = (8 * math.cos(a), 4 + 14 * (k % 3) / 2, 8 * math.sin(a))
    m.shard(b, add(b, (0.6 * math.cos(a), -2.6, 0.6 * math.sin(a))), 0.45, '3B0764', 'F0ABFC', 4)
m.group(0.9, 1, 'pulse')
m.lathe([(12, FEET), (9, FEET - 12), (7, FEET - 30)], alpha('7E22CE', 10), 32, 2, cap0=False, cap1=False)

m = aura('solar')
disc(m, FEET - 0.05, 10, 13, lambda i, th: alpha(mix('F97316', 'FDE047', 0.5 + 0.5 * math.sin(th * 10)), 190), 64, 24, 1)
for k in range(24):
    a = TAU * k / 24
    b = (11.5 * math.cos(a), FEET, 11.5 * math.sin(a))
    h = 3.5 + 3 * ((k * 7) % 3) / 2
    m.group(1, 1, 'flame', b, 0.14)
    m.blade([b, add(b, (0, -h * 0.5, 0)), add(b, (0, -h, 0))], lambda u: 1.3 * (1 - u) ** 0.8 + 0.05, 0.5, lambda u: alpha(grad([(0, 'EA580C'), (0.5, 'FBBF24'), (1, 'FFFBEB')], u), int(240 - 100 * u)), side=(math.cos(a), 0, math.sin(a)))
ring(m, -1, 11, 0.4, lambda a, b: mix('F59E0B', 'FFF7D6', 0.5 + 0.5 * math.sin(a * 8)), 56, 50, 1, 1, (8, 0))
for k in range(3):
    a = TAU * k / 3
    c = (12.5 * math.cos(a), 6, 12.5 * math.sin(a))
    m.group(1, 1, 'spin', (0, 0, 0), 70)
    m.ball(c, 1.3, lambda n: mix('FFFBEB', 'FDE047', 0.5 + 0.5 * n[1]), 12, 8)
    m.group(0.9, 1, 'spin', (0, 0, 0), 70)
    m.ball(c, 2.1, alpha('F97316', 90), 12, 8)
    for j in range(5):
        t = (j + 1) / 6
        b = a - t * 0.55
        m.ball((12.5 * math.cos(b), 6, 12.5 * math.sin(b)), 1.2 * (1 - t), alpha(mix('FDE047', 'DC2626', t), int(200 * (1 - t))), 8, 5)
m.group(0.9, 1, 'pulse')
m.lathe([(13, FEET), (11, FEET - 10), (9.5, FEET - 22)], alpha('FB923C', 12), 40, 2, cap0=False, cap1=False)

for _m in M.values():
    for _g in _m.groups:
        if _g['q'] and all(v[1] >= FEET - 1.3 for a, _ in _g['q'] for v in a): _g['gr'] = 1

ORDER = ['hearts', 'leaves', 'frost', 'ember', 'storm', 'runes', 'galaxy', 'celestial', 'abyss', 'solar']
