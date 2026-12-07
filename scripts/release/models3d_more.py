"""3D-Cosmetics ab 0.6.47: vier Fluegel und sechs Huete (siehe gen_models3d.py)."""
import random
from mesh3d import *
from models3d_wings import ARM, feather_spine, feathered, lobe, polar, spark
import models3d_wings
from models3d_hats import around, band, light, star

M = {}


def wing(name, flap=(7, 18)):
    m = Model('wing', True, [1.5, 4, 2.4], list(flap)); M[name] = m; return m


def hat(name):
    m = Model('hat'); M[name] = m; return m


m = wing('raven', (7, 18))
arm = feathered(m, [(0, '08080F'), (0.45, '15162A'), (0.75, '2A2F66'), (1, '4B3B8F')], [(0, '0B0B14'), (0.6, '1B1D3A'), (1, '34509C')], [(0, '12121E'), (0.6, '20223F'), (1, '3A3470')], 1.04, False, (0.04, 0.06, 0.05), False, (3.6, 3.1, 2.5))
m.group(0, 1)
m.tube(arm, lambda t: 1.0 - 0.55 * t, lambda t, a: mix('06060B', '2C2F55', 0.5 + 0.5 * math.sin(a)), 8)
m.group(1, 0, 'pulse')
m.gem((arm[14][0], arm[14][1] - 0.1, arm[14][2] - 0.9), 0.8, 2.4, '7C6BFF', 6)
for i, c in enumerate(((24, -20, 6), (29, -6, 7), (23, 8, 6), (14, -22, 5))):
    m.group(0.15, 0, 'sway', c, 16)
    m.blade(feather_spine(c[0], c[1], c[2], -62 + i * 14, 4.6, 26, 0.6, 4), lambda t: 1.5 * math.sin(min(1, t * 0.9 + 0.1) * math.pi) ** 0.7 + 0.04, 0.3, lambda t: grad([(0, '0B0B14'), (1, '4B3B8F')], t))

m = wing('monarch', (14, 28))
RIM = [(0, '16100C'), (1, '16100C')]
for root, pts, stops, veins in (
    ((1.3, 2.5, 2.6), [(1.3, 2.5, 2.6), (4.0, -10, 3.2), (12, -20.5, 4.4), (21.5, -21.5, 5.6), (24.0, -15, 5.8), (20.0, -7.5, 5.2), (13.5, -1.0, 4.2), (6.5, 2.8, 3.2), (1.3, 2.5, 2.6)], [(0, 'FFC247'), (0.4, 'FF9416'), (0.74, 'F0640A'), (0.82, '1C130D'), (1, '0E0906')], [0.14, 0.27, 0.4, 0.52, 0.64, 0.76, 0.88]),
    ((1.3, 4.0, 2.8), [(1.3, 4.0, 2.8), (8, 4.2, 3.4), (15.5, 6.5, 4.4), (17.5, 13, 4.9), (14.0, 18.5, 4.8), (8.2, 19.5, 4.4), (3.4, 13, 3.4), (1.3, 4.0, 2.8)], [(0, 'FFCF6B'), (0.45, 'FF9A1F'), (0.76, 'E8620C'), (0.84, '1C130D'), (1, '0E0906')], [0.18, 0.32, 0.46, 0.6, 0.76])):
    out = catmull(pts, 4); n = len(out) - 1; rows, cols = [], []
    for k in range(7):
        t = k / 6
        rows.append([(root[0] + (p[0] - root[0]) * t, root[1] + (p[1] - root[1]) * t, root[2] + (p[2] - root[2]) * t + 0.9 * math.sin(t * 2.4)) for p in out])
        cols.append([hx(grad(stops, t)) if isinstance(grad(stops, t), str) else grad(stops, t) for _ in range(n + 1)])
    m.group(0.28, 0); m.sheet(rows, cols, 0.2)
    m.group(0, 1); m.tube(rows[-1], lambda t: 0.24 + 0.3 * math.sin(t * math.pi), '100A07', 6, False)
    for s in veins:
        j = round(s * n); m.tube([add(rows[k][j], (0, 0, 0.0)) for k in range(7)], lambda t: 0.3 - 0.1 * t, '1A110B', 5, False)
    m.group(0.5, 1)
    for j in range(2, n - 1, 3):
        p = lerp(rows[5][j], rows[6][j], 0.5)
        for z in (-0.16, 0.16): m.ball(add(p, (0, 0, z)), 0.46, 'FFF6E4', 6, 4, (1, 1, 0.5))
m.group(0, 1)
m.tube(curve([(0.9, -1, 2.3), (1.2, 4, 2.6), (0.8, 11, 2.4)], 6), lambda t: 0.8 * math.sin((t * 0.8 + 0.15) * math.pi) + 0.1, '1A110B', 8)
for c in ((26, -23, 6), (27, -5, 6), (20, 12, 5.5)): spark(m, c, 0.3, 'FFD08A', 1.0)

m = wing('frost', (6, 14))
arm = feathered(m, [(0, '1C5C93'), (0.35, '4FA6DC'), (0.7, 'A8E1FF'), (1, 'F4FDFF')], [(0, '2F7FB8'), (0.6, '8ED5FA'), (1, 'E6F8FF')], [(0, '7CC4EC'), (0.6, 'D6F2FF'), (1, 'FFFFFF')], 1.0, True, (0.34, 0.36, 0.42), False, (3.2, 2.8, 2.3))
m.group(0.4, 1)
m.tube(arm, lambda t: 1.0 - 0.55 * t, lambda t, a: mix('3C8FC4', 'F4FDFF', 0.5 + 0.5 * math.sin(a)), 8)
for t, L, a, r in ((1.0, 9.5, 64, .85), (0.86, 8.5, 82, .8), (0.7, 7.8, 96, .78), (0.54, 6.6, 104, .7), (0.4, 5.6, 112, .62), (0.24, 4.4, 118, .55)):
    p = arm[round(t * (len(arm) - 1))]
    m.group(0.55, 0)
    m.shard(p, add(p, (*polar(a, L), 0.5)), r, alpha(hx('4FA6DC'), 225), alpha(hx('F4FDFF'), 235), 6, 0.5)
m.group(1, 0, 'pulse')
m.gem((arm[16][0], arm[16][1] - 0.2, arm[16][2] - 1.0), 1.0, 3.0, 'BFF1FF', 6)
for i, c in enumerate(((24, -24, 6), (30, -11, 7), (27, 4, 6.4), (14, -25, 5))):
    m.group(1, 0, 'spin', c, 40 + 12 * i)
    for k in range(3):
        a = k * math.pi / 3
        m.tube([(c[0] - math.cos(a) * 1.3, c[1] - math.sin(a) * 1.3, c[2]), (c[0] + math.cos(a) * 1.3, c[1] + math.sin(a) * 1.3, c[2])], 0.16, 'F4FDFF', 4)

m = wing('mecha', (3, 7))
STEEL = [(0, '20262F'), (0.5, '4A5566'), (1, '98A6BA')]
for i in range(9):
    t = i / 8; p = lerp((2.2, 1.2, 2.8), (14.5, -10.2, 3.9), 1 - t); a = 50 - t * 112; L = 22 - 8.5 * t + 3 * math.sin(t * math.pi)
    sp = feather_spine(p[0], p[1], p[2] + 0.3 + i * 0.16, a, L, 4, 0.6, 5)
    W = lambda u: 3.1 if u < 0.62 else max(0.02, 3.1 * (1 - (u - 0.62) / 0.38))
    m.group(0, 0); m.blade(sp, W, 1.0, lambda u: grad(STEEL, 0.15 + 0.6 * u), ridge=1.3, edge=0.7)
    m.group(1, 0, 'pulse')
    m.blade([add(x, (0, 0, 0.5)) for x in sp[1:5]], 0.42, 0.34, 'FF8A1F' if i % 2 else 'FFC23A')
    m.blade([add(x, (0, 0, -0.5)) for x in sp[1:5]], 0.42, 0.34, 'FF8A1F' if i % 2 else 'FFC23A')
for i in range(6):
    t = i / 5; p = lerp((3.0, 0.4, 3.6), (13.5, -10.0, 4.8), 1 - t)
    m.group(0, 0); m.blade(feather_spine(p[0], p[1], p[2] + 0.9, 34 - t * 96, 10.5 - 3 * t, 6, 0.5, 3), lambda u: 2.9 if u < 0.55 else max(0.02, 2.9 * (1 - (u - 0.55) / 0.45)), 0.8, lambda u: grad([(0, '2B3340'), (0.7, '7C899C'), (1, 'E0E7F0')], u), ridge=1.25, edge=0.72)
m.group(0, 1)
m.tube([(1.2, 1.6, 2.5), (6.2, -4.6, 3.0), (14.6, -10.4, 3.8)], lambda t: 1.35 - 0.35 * t, lambda t, a: mix('1B2028', '8B99AD', 0.5 + 0.5 * math.sin(a)), 10)
for p, r in (((6.2, -4.6, 3.0), 2.0), ((14.6, -10.4, 3.8), 1.7), ((1.6, 1.6, 2.6), 1.8)):
    m.push(p, rx=90); m.lathe([(r * .7, -1.2), (r, -0.9), (r, 0.9), (r * .7, 1.2), (0, 1.2)], lambda i, th: mix('2B3340', 'C6D1DF', 0.5 + 0.5 * math.cos(th - 0.8)), 16); m.pop()
    m.group(1, 0, 'pulse'); m.ball(add(p, (0, 0, 1.2)), r * 0.42, 'FFC23A', 8, 5); m.ball(add(p, (0, 0, -1.2)), r * 0.42, 'FFC23A', 8, 5); m.group(0, 1)
m.push((3.2, 5.6, 3.8)); m.lathe([(0.9, -3.0), (1.25, -2.4), (1.2, 0.6), (1.6, 2.2), (1.3, 2.4), (0.9, 1.6)], lambda i, th: mix('20262F', '98A6BA', 0.5 + 0.5 * math.cos(th - 0.8)), 16); m.pop()
m.group(1, 0, 'flame', (3.2, 7.6, 3.8), 0.07)
m.blade([(3.2, 7.4, 3.8), (3.2, 10, 3.9), (3.2, 13, 4.1), (3.2, 16, 4.3)], lambda u: 2.0 * (1 - u) ** 0.8 + 0.02, lambda u: 1.6 * (1 - u) + 0.02, lambda u: alpha(hx('FFF1B0') if u < 0.2 else hx(grad([(0, 'FFD45A'), (1, 'FF5A00')], u)) if isinstance(grad([(0, 'FFD45A'), (1, 'FF5A00')], u), str) else grad([(0, 'FFD45A'), (1, 'FF5A00')], u), 235 - 90 * u))

m = hat('beanie')
m.group(0, 1)
m.lathe([(4.8, -7.0), (5.1, -9.0), (4.9, -10.6), (4.1, -12.0), (2.6, -13.0), (0, -13.4)], lambda i, th: shade(mix('E06A10', 'FFA23A', 0.4 + 0.6 * light(th)), 0.86 + 0.14 * math.cos(th * 22)), 88, 4)
m.lathe([(4.9, -6.4), (5.45, -6.5), (5.5, -8.4), (5.0, -8.7)], lambda i, th: shade(mix('1C1917', '44403C', light(th)), 0.82 + 0.18 * math.cos(th * 26)), 104, 4)
m.group(0.08, 1)
random.seed(5)
for i in range(26):
    d = norm((random.uniform(-1, 1), random.uniform(-1, 1), random.uniform(-1, 1))); m.ball(add((0, -14.4, 0), mul(d, 0.95)), random.uniform(0.65, 0.95), mix('FFE14D', 'F9B800', random.random()), 7, 4)

m = hat('chef')
m.group(0.06, 1)
m.lathe([(4.7, -7.4), (5.0, -7.5), (5.0, -11.6), (4.8, -11.8)], lambda i, th: shade(mix('D5DBE6', 'FFFFFF', 0.35 + 0.65 * light(th)), 0.95 + 0.05 * math.cos(th * 20)), 80, 4)
for k in range(9):
    a = TAU * k / 9; m.ball((3.5 * math.cos(a), -14.0 - 0.5 * (k % 2), 3.5 * math.sin(a)), 3.0, lambda v: mix('FFFFFF', 'C9D1E0', 0.5 + 0.5 * v[1]), 12, 8)
m.ball((0, -15.4, 0), 4.0, lambda v: mix('FFFFFF', 'CDD5E3', 0.5 + 0.5 * v[1]), 14, 8)

m = hat('graduate')
m.group(0, 1)
m.lathe([(4.75, -6.8), (5.0, -7.0), (5.0, -9.6), (4.5, -10.2)], lambda i, th: mix('0F1322', '2F3A5C', light(th)), 40, 4)
m.push((0, -10.3, 0), ry=45); m.group(0, 0); m.box(-6.6, -0.8, -6.6, 13.2, 0.8, 13.2, '1B2340', 0.12, '2C3763', '0B0F1E'); m.pop()
m.group(0.25, 1); m.ball((0, -11.2, 0), 0.75, 'FFD45A', 10, 6)
m.tube(curve([(0, -11.2, 0), (5.2, -11.6, -2.0), (7.0, -10.6, -2.6)], 6), 0.2, 'FFD45A', 6)
m.group(0.25, 0, 'sway', (7.0, -10.8, -2.6), 14)
m.tube([(7.0, -10.8, -2.6), (7.1, -7.6, -2.6)], 0.2, 'FFD45A', 6)
m.blade([(7.1, -7.8, -2.6), (7.1, -6.2, -2.6), (7.15, -3.6, -2.6)], lambda t: 0.5 + 1.1 * t, lambda t: 0.5 + 0.9 * t, lambda t: grad([(0, 'FFE9A6'), (1, 'C98A12')], t))

m = hat('flowers')
m.group(0, 1)
R = [p for p, _ in around(40, 5.0, -7.4, 5)]
m.tube(R + [R[0]], 0.5, lambda t, a: mix('1F5A2A', '4FA84F', 0.5 + 0.5 * math.sin(a)), 7, False)
m.group(0, 0)
for k, (p, th) in enumerate(around(26, 5.2, -7.4, 5)):
    n = (math.cos(th), 0, math.sin(th)); s = -1 if k % 2 else 1
    m.blade([p, add(p, add(mul(n, 0.6), (0, 0.8 * s, 0))), add(p, add(mul(n, 0.9), (-n[2] * 0.9, 1.7 * s, n[0] * 0.9)))], lambda t: 1.0 * math.sin(min(1, t * 0.85 + 0.15) * math.pi) + 0.04, 0.2, lambda t: grad([(0, '2E7D32'), (1, '8BD06B')], t), side=n)
PET = [('FF8FC0', 'FFD6E8'), ('FFB02E', 'FFE7A8'), ('B48CFF', 'E9DCFF'), ('FFFFFF', 'FFF3D6'), ('FF6B6B', 'FFC2B8'), ('7CC8FF', 'DDF2FF')]
for k, (p, th) in enumerate(around(12, 5.3, -7.5, 5)):
    big = 1.15 if k % 2 == 0 else 0.8; n = (math.cos(th), 0, math.sin(th)); c0, c1 = PET[k % 6]; side = (-n[2], 0, n[0])
    m.group(0.16, 1)
    for j in range(6):
        a = TAU * j / 6; o = add(mul(side, math.cos(a) * big * 1.05), (0, math.sin(a) * big * 1.05, 0)); m.ball(add(p, add(o, mul(n, 0.45))), 0.82 * big, lambda v, c0=c0, c1=c1: mix(c1, c0, 0.5 + 0.5 * v[1]), 6, 4)
    m.group(0.4, 1); m.ball(add(p, mul(n, 1.05)), 0.62 * big, 'FFD23C', 8, 5)

m = hat('antlers')
m.group(0, 1)
m.tube(band(), 0.5, lambda t, a: mix('3A2414', '7A4E2C', 0.5 + 0.5 * math.sin(a)), 8)
BONE = lambda t, a: grad([(0, '5A3A1E'), (0.5, '9C7143'), (1, 'EBD3A6')], t)
for s in (-1, 1):
    main = catmull([(s * 2.4, -8.4, 0), (s * 4.6, -11.6, 1.0), (s * 7.6, -13.6, 1.4), (s * 9.0, -17.2, 0.6), (s * 8.0, -20.6, -0.6)], 6)
    m.tube(main, lambda t: 0.86 * (1 - t) ** 0.7 + 0.08, BONE, 8)
    for t, e in ((0.22, (1.6, -3.0, -2.4)), (0.48, (-0.4, -4.4, -1.4)), (0.64, (2.6, -2.8, -0.6)), (0.8, (2.0, -3.2, 0.4))):
        p = main[round(t * (len(main) - 1))]; q = add(p, (s * e[0], e[1], e[2])); m.tube(curve([p, add(lerp(p, q, 0.5), (s * 0.6, 0.5, 0)), q], 5), lambda u: 0.52 * (1 - u) + 0.06, BONE, 7)
    m.group(0.3, 1); m.ball((s * 2.6, -8.6, -0.8), 0.85, 'E11D48', 10, 6); m.ball((s * 3.5, -8.1, -0.9), 0.65, 'F43F5E', 10, 6)
    m.group(0, 0); m.blade([(s * 2.4, -8.6, -0.7), (s * 1.2, -9.6, -1.0), (s * 0.2, -9.6, -0.9)], lambda t: 1.3 * math.sin(min(1, t * 0.9 + 0.1) * math.pi) + 0.04, 0.3, lambda t: mix('2FA85F', '0C4A2A', t)); m.group(0, 1)

m = hat('unicorn')
m.group(0.1, 1)
m.tube(band(), 0.46, lambda t, a: mix('FFFFFF', 'E9D5FF', 0.5 + 0.5 * math.sin(a)), 8)
H = [(0, -8.6, -2.2), (0, -11.5, -3.4), (0, -14.4, -4.5), (0, -18.2, -6.0)]
m.group(0.35, 1)
m.tube(catmull(H, 8), lambda t: 1.35 * (1 - t) + 0.06, lambda t, a: mix('FFF3C4', 'F0B429', 0.5 + 0.5 * math.sin(a * 1 + t * 34)), 14)
m.group(0.55, 1)
for k in range(1):
    P = catmull(H, 8); pts = []
    for i in range(49):
        t = i / 48; p = P[min(len(P) - 1, int(t * (len(P) - 1)))]; r = 1.32 * (1 - t) + 0.06; a = t * TAU * 5; pts.append((p[0] + r * math.cos(a), p[1], p[2] + r * math.sin(a)))
    m.tube(pts, lambda t: 0.24 * (1 - t) + 0.05, 'FFFBEA', 5, False)
for s in (-1, 1):
    m.group(0.08, 1); m.blade(catmull([(s * 3.4, -8.0, 0), (s * 4.4, -10.6, -0.2), (s * 4.5, -12.8, -0.3)], 4), lambda t: 2.3 * math.sin(min(1, t * 0.82 + 0.18) * math.pi) ** 0.8 + 0.05, 1.0, lambda t: mix('FFFFFF', 'E9D5FF', t), ridge=1.0, edge=0.92)
    m.group(0.25, 0); m.blade(catmull([(s * 3.5, -8.4, -0.5), (s * 4.4, -10.4, -0.7), (s * 4.5, -11.9, -0.7)], 4), lambda t: 1.2 * math.sin(min(1, t * 0.82 + 0.18) * math.pi) + 0.04, 0.4, 'FBA9D0')
for k, c in enumerate(('FF8FC0', 'B48CFF', '7CC8FF', '7BE0C3', 'FFD86B')):
    m.group(0.2, 0, 'sway', (0, -8.8, 0), 4)
    x = (k - 2) * 0.75; m.blade(catmull([(x * 0.6, -8.7, -1.0), (x * 1.2, -10.6 + abs(x) * .3, 1.4), (x * 1.5, -9.2, 4.6), (x * 1.7, -5.4, 6.0), (x * 1.9, -1.2 + abs(x) * 0.4, 6.1 + 0.4 * (k % 2))], 4), lambda t: 1.9 * math.sin(min(1, t * 0.86 + 0.14) * math.pi) ** 0.7 + 0.04, 0.9, lambda t, c=c: mix(c, 'FFFFFF', 0.35 * t), side=(1, 0, 0.3))
for c in ((2.6, -17, -5), (-2.4, -14.6, -5.4), (1.6, -20, -5)): spark(m, c, 0.26, 'FFF1B0', 0.7)

GLIDE = {
    'angel': [24, 0.75, 0.45, 0.07, 5], 'demon': [30, 1.0, 0.3, 0.06, 6], 'dragon': [36, 0.6, 0.3, 0.075, 7], 'fairy': [24, 4.2, 0.0, 0.03, 12],
    'phoenix': [30, 0.85, 0.15, 0.085, 6], 'crystal': [5, 0.45, 0.0, 0.02, 4], 'aurora': [18, 0.5, 0.0, 0.16, 5], 'raven': [32, 1.3, 0.5, 0.06, 5],
    'monarch': [38, 1.9, 0.35, 0.035, 14], 'frost': [20, 0.55, 0.35, 0.06, 5], 'mecha': [3, 1.6, 0.0, 0.0, 3],
}
ELYTRA_GLIDE = {'feather': [15, 0.8, 0.45, 0.09, 0], 'bat': [20, 1.05, 0.3, 0.07, 0], 'flame': [17, 0.9, 0.2, 0.11, 0], 'petal': [14, 1.2, 0.25, 0.08, 0], 'crystal': [5, 0.5, 0.0, 0.03, 0], 'tech': [3, 1.4, 0.0, 0.0, 0]}
