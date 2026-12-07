"""3D-Huete (siehe gen_models3d.py). Kopf: x/z -4..4, y -8..0; die zweite Skin-Schicht reicht bis 4.5, daher Radien ab ~4.7
und abgerundet-quadratische Drehkoerper (sq = 4 bis 5)."""
import random
from mesh3d import *

M = {}
random.seed(7)


def hat(name):
    m = Model('hat')
    M[name] = m
    return m


def sqk(th, p=4.0):
    """Faktor, um den ein abgerundetes Quadrat in Richtung th weiter reicht als der Kreis."""
    return 1 / (abs(math.cos(th)) ** p + abs(math.sin(th)) ** p) ** (1 / p)


def around(n, r, y, p=4.0, off=0.0):
    """n Punkte rund um den Kopf: (Punkt, Winkel)."""
    out = []
    for k in range(n):
        th = TAU * (k + off) / n
        out.append(((r * sqk(th, p) * math.cos(th), y, r * sqk(th, p) * math.sin(th)), th))
    return out


def band(r=4.9, lift=2.8, pw=0.5, n=16, base=-6.0):
    return [(math.cos(t * math.pi) * r, base - math.sin(t * math.pi) ** pw * lift, 0) for t in [i / n for i in range(n + 1)]]


def star(cx, cy, r, k=0.45, n=5):
    return [(cx + (r if i % 2 == 0 else r * k) * math.cos(math.radians(-90 + i * 180 / n)), cy + (r if i % 2 == 0 else r * k) * math.sin(math.radians(-90 + i * 180 / n))) for i in range(2 * n)]


def spark(m, c, r, col, w=0.5):
    m.group(1, 0, 'bob', c, w)
    m.gem(c, r, r * 3.4, col, 4)


def light(th):
    return max(0, math.cos(th - 0.9))


m = hat('tophat')
m.group(0, 1)
m.lathe([(4.6, -7.9), (7.6, -8.1), (8.0, -8.6), (7.7, -9.1), (5.2, -8.9), (5.1, -9.2)], lambda i, th: mix('14141D', '3B3B50', 0.5 + 0.5 * math.sin(i * 1.1)), 40, 4,
        mod=lambda r, y, th: (r, y - (0.9 * abs(math.cos(th)) ** 3 if r > 6.5 else 0)))
m.lathe([(5.05, -9.0), (4.85, -11.5), (4.85, -14.5), (5.25, -18.0), (5.35, -18.7), (5.1, -19.1), (4.6, -19.0), (0, -18.7)], lambda i, th: mix('12121B', '44445C', light(th) ** 3), 40, 4)
m.lathe([(5.15, -9.1), (5.18, -11.9), (4.9, -12.1)], lambda i, th: mix('7A0F1C', 'D92D3E', light(th) ** 2), 40, 4)
m.group(0.35, 1)
m.lathe([(5.2, -11.8), (5.3, -12.0), (5.2, -12.2)], 'F2CB5E', 40, 4)
m.group(0.3, 0)
for a, b, w, h in ((-1.3, -11.7, 2.6, 0.45), (-1.3, -9.75, 2.6, 0.45), (-1.3, -11.7, 0.45, 2.4), (0.85, -11.7, 0.45, 2.4)):
    m.box(a, b, -5.75, w, h, 0.5, 'F7D774', 0.1, 'FFE9A6', 'C4922C')
m.group(0, 0)
for k in range(2):
    m.blade([(4.9, -10.4, -2.2 + k), (5.7, -13.5, -1.4 + k * 1.3), (5.7, -17.0, 0.2 + k * 1.6), (4.6, -20.5 + k * 1.6, 1.8 + k * 2)], lambda t: 0.5 + 2.0 * math.sin(min(1, t * 0.9 + 0.1) * math.pi) ** 0.8, 0.3,
            lambda t, k=k: grad([(0, 'F8FAFC'), (0.6, ('E11D48', 'F2CB5E')[k]), (1, ('7F1D1D', '8A601A')[k])], t), side=(1, 0, 0.2))

m = hat('crown')
m.group(0.12, 1)
m.lathe([(4.75, -7.6), (5.25, -7.7), (5.35, -8.2), (5.1, -8.5), (5.05, -9.9), (5.3, -10.2), (5.25, -10.7), (4.7, -10.7), (4.65, -8.0)], lambda i, th: mix('9C6B15', 'FFE48A', 0.5 + 0.5 * math.cos(th * 2 - 0.7)), 48, 5)
m.group(0, 1)
m.lathe([(4.7, -10.2), (4.6, -12.6), (4.0, -14.0), (2.6, -14.9), (0, -15.2)], lambda i, th: mix('6B0F24', 'C81E45', 0.35 + 0.5 * math.cos(th * 4) ** 2 - 0.06 * i), 32, 4)
for k, (b, th) in enumerate(around(8, 5.0, -10.4, 5)):
    big = k % 2 == 0
    n = (math.cos(th), 0, math.sin(th))
    top = add(b, add(mul(n, 0.55), (0, -(4.6 if big else 3.0), 0)))
    m.group(0.14, 0)
    m.blade([b, lerp(b, top, 0.25), lerp(b, top, 0.7), top], lambda t: 2.9 * (1 - t) ** 0.75 + 0.35, lambda t: 0.75 * (1 - t) + 0.35, lambda t: grad([(0, 'C08A22'), (0.6, 'F7D056'), (1, 'FFF0B0')], t), side=n)
    m.group(0.3, 1)
    m.ball(add(top, (0, -0.35, 0)), 0.62 if big else 0.45, 'FFF2BE', 10, 6)
    m.group(0.85, 0, 'pulse')
    m.push(add(b, add(mul(n, 0.42), (0, 1.15, 0))), ry=90 - math.degrees(th), rx=90)
    m.gem((0, 0, 0), 0.85 if big else 0.4, 1.3 if big else 0.7, ('F43F5E', '22D3EE', 'A855F7', '34D399')[k // 2 % 4] if big else 'FFFFFF', 8 if big else 4)
    m.pop()
for s in (0, 1):
    pts = [(math.cos(t * math.pi) * 4.7, -10.8 - math.sin(t * math.pi) ** 0.8 * 5.4, 0) for t in [i / 14 for i in range(15)]]
    if s: pts = [(0, p[1], p[0]) for p in pts]
    m.group(0.14, 1)
    m.tube(pts, 0.42, lambda t, a: mix('A97418', 'FFE48A', 0.5 + 0.5 * math.sin(a)), 8)
m.group(0.2, 1)
m.ball((0, -17.0, 0), 1.0, lambda v: mix('FFE48A', 'A97418', 0.5 + 0.5 * v[1]), 14, 8)
m.group(0.5, 0)
m.box(-0.22, -20.0, -0.22, 0.44, 2.3, 0.44, 'FFE9A6', 0.06)
m.box(-0.85, -19.4, -0.22, 1.7, 0.44, 0.44, 'FFE9A6', 0.06)

m = hat('wizard')
CL = [(0, '1B1250'), (0.4, '34229A'), (0.75, '5B3BD6'), (1, '8F6BFF')]
m.group(0, 1)
m.lathe([(4.6, -7.5), (9.2, -7.7), (9.6, -8.1), (9.1, -8.5), (5.2, -8.9), (5.0, -9.2)], lambda i, th: grad(CL, (0.1, 0.16, 0.55, 0.5, 0.3, 0.25)[i] + 0.08 * math.cos(th * 3)), 44, 2.6,
        mod=lambda r, y, th: (r, y + (0.55 * math.sin(th * 3 + 0.6) * ((r - 5) / 4) if r > 5 else 0)))
spine = catmull([(0, -8.8, 0), (0, -12.2, 0.2), (0.4, -15.4, 0.9), (1.4, -18.2, 2.3), (3.2, -20.4, 4.4), (5.4, -20.9, 6.4)], 5)
m.tube(spine, lambda t: 5.4 * (1 - t) ** 1.05 + 0.16, lambda t, a: shade(grad(CL, 0.2 + t * 0.8), 0.86 + 0.2 * math.cos(a * 5 + t * 16)), 26, False)
m.group(0.35, 1)
m.lathe([(5.55, -8.9), (5.45, -10.6), (5.0, -10.8)], lambda i, th: mix('B07C1C', 'FFE48A', 0.5 + 0.5 * math.cos(th * 3)), 36, 2.6)
m.group(0.4, 0)
m.box(-1.5, -11.1, -6.25, 3.0, 2.6, 0.7, 'F7D774', 0.25, 'FFF0B8', 'B9862A')
m.group(1, 0, 'pulse')
m.push((0, -9.8, -6.4), rx=90)
m.gem((0, 0, 0), 0.85, 1.2, '67E8F9', 6)
m.pop()
for ang, y, R, r in ((-32, -12.4, 4.0, 0.95), (28, -13.6, 3.5, 0.7), (180, -12.6, 4.0, 0.9), (110, -12.0, 4.2, 0.75), (-100, -13.4, 3.7, 0.85), (-4, -15.6, 2.6, 0.75)):
    m.push((0.25 if y < -15 else 0, y, 0.6 if y < -15 else 0.1), ry=ang)
    m.plate(star(0, 0, r), -R - 0.75, 0.9, 'FFF1A8')
    m.pop()
m.group(1, 0, 'sway', (5.4, -20.9, 6.4), 14)
m.plate([(p[0] + 5.6, p[1] - 19.2) for p in star(0, 0, 1.5)], 6.1, 0.6, 'FFF3A0', bev=0.45)
for i in range(6):
    m.group(1, 0, 'spin', (0, -14, 0), 46)
    a = math.radians(i * 60)
    m.gem((8.4 * math.cos(a), -14 + 2.2 * math.sin(i * 2.1), 8.4 * math.sin(a)), 0.28, 1.3, ('A5F3FC', 'E9D5FF', 'FFF1A8')[i % 3], 4)

m = hat('cap')
m.group(0, 1)
m.lathe([(4.75, -6.6), (4.95, -6.8), (4.98, -8.2), (4.85, -9.6), (4.35, -11.0), (3.3, -12.0), (1.8, -12.6), (0, -12.8)],
        lambda i, th: shade(mix('4A2BC0', '7C5CF6', 0.5 + 0.5 * math.cos(th - 0.9)), 0.72 if abs((th / TAU * 6) % 1 - 0.5) > 0.465 else 1.0), 60, 4)
m.lathe([(4.8, -6.5), (5.12, -6.6), (5.12, -7.4), (4.9, -7.5)], '22D3EE', 48, 4)
rows, cols = [], []
for k in range(7):
    t = k / 6
    xs = [-4.7 + 9.4 * j / 12 for j in range(13)]
    rows.append([(x * (1 - 0.22 * t * t * abs(x) / 4.7), -7.1 + 0.55 * t + 0.9 * (x / 4.7) ** 2 * (0.4 + t * 0.6), -4.6 - 5.4 * t * math.sqrt(max(0, 1 - (x / 5.6) ** 2))) for x in xs])
    cols.append([mix('22D3EE', '0E7FA6', t * 0.7 + 0.15 * abs(j - 6) / 6) for j in range(13)])
m.group(0, 0)
m.sheet(rows, cols, 0.55, (0, -1, 0), both=lambda c: shade(c, 0.6))
m.group(0, 1)
m.ball((0, -12.85, 0), 0.7, 'A5F3FC', 10, 6, (1, 0.6, 1))
m.group(0.95, 0)
m.push((0, 0, 0), rx=-6)
for pts in ([(-1.9, -8.2), (-1.1, -8.2), (0.2, -11.2), (-0.5, -11.2)], [(1.9, -8.2), (1.1, -8.2), (-0.2, -11.2), (0.5, -11.2)], [(-0.9, -9.0), (0.9, -9.0), (0.75, -9.6), (-0.75, -9.6)]):
    m.plate(pts, -6.3, 1.2, 'E8FBFF', edge=hx('67E8F9'))
m.pop()

m = hat('cowboy')
LEA = [(0, '3A2010'), (0.5, '7A4A22'), (1, 'B57A42')]


def curl(r, y, th):
    if r < 5.2: return r, y
    k = (r - 5) / 3.6
    return r * (1 + 0.16 * abs(math.sin(th)) ** 3), y - 3.1 * abs(math.cos(th)) ** 5 * max(0, k) ** 1.5 + 0.7 * abs(math.sin(th)) ** 4 * k


def pinch(r, y, th):
    return (r * (1 - (0.30 * max(0, -math.sin(th)) ** 2 * abs(math.cos(th)) if y < -11 else 0)), y + (1.9 * math.exp(-((math.cos(th) * r) / 1.5) ** 2) if y < -13.6 else 0))


m.group(0, 1)
m.lathe([(4.7, -7.6), (6.5, -7.7), (8.6, -7.8), (8.85, -8.05), (8.55, -8.3), (6.6, -8.3), (5.2, -8.5), (5.0, -8.9)], lambda i, th: grad(LEA, (0.1, 0.2, 0.35, 0.6, 0.75, 0.6, 0.4, 0.3)[i] + 0.1 * math.cos(th * 2)), 56, 3.2, mod=curl)
m.lathe([(5.05, -8.4), (4.9, -10.0), (4.7, -12.2), (4.3, -14.0), (3.4, -14.9), (1.8, -14.6), (0, -14.4)], lambda i, th: grad(LEA, 0.34 + 0.08 * i + 0.22 * light(th)), 48, 3.4, mod=pinch)
m.lathe([(5.25, -8.6), (5.12, -10.1), (4.85, -10.2)], '24130A', 44, 3.6)
m.group(0.35, 0)
for p, th in around(16, 5.22, -9.35, 3.6, 0.5):
    m.push(p, ry=90 - math.degrees(th), rx=90)
    m.gem((0, 0, 0), 0.36, 0.5, 'F6D877', 4)
    m.pop()
m.group(0.5, 0)
m.plate(star(0, -11.3, 1.75), -5.75, 1.0, 'FFE08A', bev=0.5)

m = hat('pirate')
BLK = [(0, '08080D'), (0.6, '1E1E2A'), (1, '3C3C50')]
m.group(0, 1)
m.lathe([(4.9, -7.6), (5.0, -9.0), (4.7, -11.2), (3.8, -12.6), (2.0, -13.3), (0, -13.4)], lambda i, th: grad(BLK, 0.3 + 0.5 * light(th)), 40, 4)
for k in range(3):
    a0 = -90 + 120 * k
    rows, cols = [], []
    for i in range(6):
        t = i / 5
        row, cr = [], []
        for j in range(15):
            u = -1 + 2 * j / 14
            th = math.radians(a0 + u * 60)
            r = 4.95 * sqk(th) + (1.5 + 2.6 * abs(u) ** 2.2) * t + 0.6 * math.sin(t * math.pi)
            row.append((r * math.cos(th), -7.8 - (5.6 - 3.2 * abs(u) ** 2.4) * t ** 1.15, r * math.sin(th)))
            cr.append(grad(BLK, 0.25 + 0.5 * t + 0.12 * math.cos(u * 3)))
        rows.append(row)
        cols.append(cr)
    m.group(0, 0)
    m.sheet(rows, cols, 0.4, (math.cos(math.radians(a0)), -0.2, math.sin(math.radians(a0))))
    m.group(0.35, 1)
    m.tube(rows[-1], 0.32, lambda t, a: mix('B9862A', 'FFE9A6', 0.5 + 0.5 * math.sin(a)), 7)
m.push((0, -2.1, 1.55), rx=19)
m.group(0.3, 0)
m.plate([(2.0 * math.cos(math.radians(a)), -10.9 + 1.75 * math.sin(math.radians(a))) for a in range(0, 360, 24)], -5.3, 0.6, 'F4EFE2', bev=0.35)
m.plate([(-1.05, -9.6), (1.05, -9.6), (0.85, -8.4), (-0.85, -8.4)], -5.28, 0.5, 'F4EFE2', bev=0.2)
m.group(0, 0)
for s in (-1, 1):
    m.plate([(s * 0.82 + 0.58 * math.cos(math.radians(a)), -10.7 + 0.62 * math.sin(math.radians(a))) for a in range(0, 360, 36)], -5.4, 0.14, '0B0B10')
m.plate([(0, -10.1), (0.32, -9.5), (-0.32, -9.5)], -5.4, 0.14, '0B0B10')
for x in (-0.45, 0, 0.45):
    m.plate([(x - 0.07, -9.3), (x + 0.07, -9.3), (x + 0.07, -8.5), (x - 0.07, -8.5)], -5.38, 0.14, '0B0B10')
m.group(0.2, 1)
for s in (-1, 1):
    m.tube([(-3.0 * s, -8.0, -4.85), (3.0 * s, -12.4, -4.85)], 0.34, 'E9E1CC', 7)
    m.ball((-3.0 * s, -8.0, -4.85), 0.55, 'F4EFE2', 8, 5)
    m.ball((3.0 * s, -12.4, -4.85), 0.55, 'F4EFE2', 8, 5)
m.pop()
m.group(0, 0, 'sway', (4.4, -10, 1.5), 4)
for i in range(3):
    m.blade(catmull([(4.6, -9.6, 1.0 + i * 0.4), (6.6, -13.5, 2.0 + i * 0.6), (7.2, -17.5, 4.2 + i), (5.6, -19.8 + i, 7.6 + i)], 4), lambda t, i=i: 0.4 + (2.9 - i * 0.5) * math.sin(min(1, t * 0.9 + 0.08) * math.pi) ** 0.7, 0.35,
            lambda t: grad([(0, '6D0F1B'), (0.5, 'DC2638'), (1, 'FF8A7A')], t), side=(1, 0, 0.3))

m = hat('santa')
RED = [(0, '7F0D17'), (0.5, 'CF1F2E'), (1, 'F2505C')]


def fluff(m, pts, r, col='C9D8EC'):
    for p in pts:
        k = r * random.uniform(0.82, 1.18)
        m.ball(add(p, (random.uniform(-.15, .15), random.uniform(-.25, .25), random.uniform(-.15, .15))), k, lambda v: mix('FFFFFF', col, 0.5 + 0.5 * v[1]), 8, 5)


m.group(0, 1)
m.lathe([(5.0, -7.4), (5.1, -9.2), (4.5, -10.8)], lambda i, th: grad(RED, 0.4 + 0.25 * light(th)), 32, 4)
m.tube(catmull([(0, -9.4, 0), (0, -11.8, 0.1), (0.5, -14.6, 0.5), (2.4, -17.0, 1.6), (5.4, -16.8, 3.0), (7.6, -13.6, 3.8)], 6), lambda t: 5.1 * (1 - t) ** 0.92 + 0.75,
       lambda t, a: shade(grad(RED, 0.45 + 0.25 * math.sin(a) - 0.1 * t), 0.9 + 0.14 * math.cos(a * 4 + t * 20)), 26, False)
m.group(0.12, 1)
fluff(m, [p for p, _ in around(26, 5.0, -7.9)], 1.25)
m.group(0.15, 1, 'sway', (6.6, -15.4, 3.4), 12)
fluff(m, [(7.8, -12.6, 3.9)], 1.9)
fluff(m, [add((7.8, -12.6, 3.9), mul(norm((math.cos(i * 2.4), math.sin(i * 1.7), math.sin(i * 2.4))), 1.25)) for i in range(10)], 0.95)
m.push((3.7, -8.9, -5.9))
m.group(0, 0)
for s in (-1, 1):
    m.blade([(0, 0, 0), (s * 1.1, -0.8, -0.4), (s * 2.3, -0.4, -0.2)], lambda t: 1.5 * math.sin(min(1, t * 0.9 + 0.1) * math.pi) ** 0.6 + 0.05, 0.4, lambda t: mix('2FA85F', '0C4A2A', t))
m.group(0.5, 1)
for p in ((0, 0.2, -0.6), (0.55, -0.4, -0.6), (-0.5, -0.4, -0.6)):
    m.ball(p, 0.5, lambda v: mix('FF6A6A', 'A10F1E', 0.5 + 0.5 * v[1]), 8, 5)
m.pop()

m = hat('party')
P5 = ['F472B6', 'FACC15', '22D3EE', '8B5CF6', '4ADE80']
m.group(0.15, 1)
m.lathe([(4.2 * (1 - i / 14) + 0.12, -8.0 - 11.5 * i / 14) for i in range(15)], lambda i, th: P5[int((th / TAU * 5 + i * 0.36) % 5)], 40)
m.group(0.2, 1)
for k in range(22):
    th = TAU * k / 22
    m.ball((4.2 * math.cos(th), -8.2, 4.2 * math.sin(th)), 0.62, P5[k % 5], 7, 4)
m.group(0.5, 0, 'sway', (0, -19, 0), 9)
for k in range(26):
    d = norm((math.sin(k * 2.4), -0.2 - random.random() * 1.2, math.cos(k * 2.4)))
    m.blade([(0, -19.2, 0), add((0, -19.4, 0), mul(d, 1.6)), add((0, -19.0, 0), add(mul(d, 2.9), (0, 0.6, 0)))], lambda t: 0.42 * (1 - t) + 0.05, 0.16, P5[k % 5])
m.group(1, 0, 'pulse')
for k, y in ((0, -10.5), (1.3, -12.6), (2.7, -10.8), (3.9, -13.4), (5.1, -11.2)):
    m.push((0, y, 0), ry=math.degrees(k))
    m.plate(star(0, 0, 0.75), -(4.2 * (1 - (-8.0 - y) / 11.5) + 0.35), 0.4, 'FFFFFF')
    m.pop()
for i in range(9):
    m.group(0.7, 0, 'spin', (0, -14, 0), 60)
    a = math.radians(i * 40)
    m.box(7.0 * math.cos(a) - 0.3, -16 + (i * 37 % 9), 7.0 * math.sin(a) - 0.1, 0.6, 0.6, 0.2, P5[i % 5])

m = hat('viking')
BR = lambda th: mix('7A5214', 'F0C765', 0.5 + 0.5 * math.cos(th * 2 - 0.8))
m.group(0, 1)
m.lathe([(4.9, -7.0), (5.0, -9.0), (4.75, -10.8), (4.0, -12.4), (2.6, -13.5), (0.8, -14.1), (0, -14.2)], lambda i, th: mix('4B5563', 'D5DCE6', 0.25 + 0.6 * light(th) - 0.03 * i), 40, 4)
m.group(0.1, 1)
m.lathe([(4.9, -6.7), (5.4, -6.8), (5.45, -8.3), (5.0, -8.5)], lambda i, th: BR(th), 44, 4)
for s in (0, 1):
    pts = [(math.cos(t * math.pi) * 5.05, -8.3 - math.sin(t * math.pi) ** 0.72 * 6.0, 0) for t in [i / 16 for i in range(17)]]
    if s: pts = [(0, p[1], p[0]) for p in pts]
    m.tube(pts, 0.55, lambda t, a: mix('8A601A', 'F0C765', 0.5 + 0.5 * math.sin(a)), 8)
m.group(0.2, 1)
for p, _ in around(20, 5.42, -7.55, 4, 0.5):
    m.ball(p, 0.36, 'FFE9B8', 7, 4)
m.ball((0, -14.6, 0), 0.8, 'F0C765', 10, 6)
m.group(0, 0)
m.box(-0.85, -8.6, -5.95, 1.7, 5.6, 0.8, 'AEB8C6', 0.25, 'E5EAF1', '6B7686')
for sd in (-1, 1):
    c = catmull([(sd * 4.6, -9.2, 0), (sd * 7.4, -9.0, -0.2), (sd * 9.6, -11.2, -0.8), (sd * 10.0, -14.4, -1.8), (sd * 8.6, -17.4, -3.0)], 5)
    m.group(0, 1)
    m.tube(c, lambda t: 1.55 * (1 - t) ** 0.8 + 0.06, lambda t, a: shade(grad([(0, '6E5638'), (0.3, 'D8C49A'), (0.75, 'FBF3DC'), (1, '4A3A28')], t), 0.9 + 0.12 * math.cos(t * 60)), 10, False)
    m.group(0.15, 1)
    for t in (0.04, 0.3):
        p, q = c[round(t * 20)], c[round(t * 20) + 1]
        d = norm(sub(q, p))
        m.push(p, rz=math.degrees(math.atan2(d[1], d[0])) - 90)
        m.torus((0, 0, 0), 1.45 - 1.2 * t, 0.32, 'E7BC58', 14, 6)
        m.pop()

m = hat('bunny')
m.group(0.1, 1)
m.tube(band(), 0.5, lambda t, a: mix('F9A8D4', 'BE4F8C', 0.5 + 0.5 * math.sin(a)), 8)
EARS = {-1: catmull([(-2.2, -8.4, 0), (-2.9, -12.4, -0.3), (-3.6, -16.4, -0.1), (-4.0, -19.6, 0.6)], 5), 1: catmull([(2.2, -8.4, 0), (2.9, -12.4, -0.3), (3.9, -15.8, -0.6), (6.6, -16.6, -1.6), (8.4, -14.6, -2.2)], 4)}
for s, pts in EARS.items():
    W = lambda t: 0.15 + 3.6 * math.sin(min(1, 0.16 + t * 0.84) * math.pi) ** 0.7 * (1 - 0.12 * t)
    m.group(0.08, 1, 'sway', (s * 2.2, -8.4, 0), 5 * s)
    m.blade(pts, W, lambda t: 0.2 + 1.4 * (1 - t ** 3), lambda t: grad([(0, 'E8ECF4'), (0.5, 'FFFFFF'), (1, 'F4F0FF')], t), ridge=1.0, edge=0.9)
    m.group(0.3, 0, 'sway', (s * 2.2, -8.4, 0), 5 * s)
    m.blade([add(p, (0, 0, -0.62)) for p in pts], lambda t: max(0.05, W(t) * 0.55), 0.6, lambda t: grad([(0, 'F472B6'), (0.6, 'FBA9D0'), (1, 'FFD6E8')], t), ridge=1.08, edge=0.9)
m.group(0.35, 1)
m.push((-3.2, -8.7, -1.6))
for k in range(5):
    a = TAU * k / 5
    m.ball((0.95 * math.cos(a), 0.95 * math.sin(a), 0), 0.72, 'FFFFFF', 8, 5, (1, 1, 0.5))
m.ball((0, 0, -0.3), 0.6, 'FACC15', 8, 5, (1, 1, 0.6))
m.pop()

m = hat('cat')
m.group(0, 1)
m.tube(band(4.9, 2.7), 0.48, lambda t, a: mix('15151C', '4A4A5C', 0.5 + 0.5 * math.sin(a)), 8)


def ear(s, k, zf, dz):
    tip, a, b = (s * 4.6, -14.6, -0.3), (s * 0.7, -8.6, 0), (s * 5.2, -7.6, 0)
    rows = []
    for i in range(9):
        t = i / 8
        row = []
        for j in range(9):
            u = j / 8
            e = lerp(a, b, 0.5 + (u - 0.5) * k)
            p = lerp(e, tip, t * (0.93 if k < 1 else 1))
            bul = math.sin(u * math.pi) * (1 - t) ** 0.6
            row.append((p[0] + 0.45 * math.sin(t * math.pi) * (s if u > 0.5 else -s) * abs(u - 0.5) * 2, p[1], p[2] + zf * bul + dz))
        rows.append(row)
    return rows


for s in (-1, 1):
    an = ('sway', (s * 3.0, -8.4, 0), 6 * s)
    m.group(0, 0, *an)
    m.sheet(ear(s, 1.0, 1.7, 0.0), [[mix('1A1A22', '4A4A5E', i / 8)] * 9 for i in range(9)], 0.3)
    m.sheet(ear(s, 1.0, 0.75, -0.15), [[mix('2A2A36', '4A4A5E', i / 8)] * 9 for i in range(9)], 0.25)
    m.group(0.45, 0, *an)
    m.sheet(ear(s, 0.66, 0.35, -0.55), [[mix('DB4F92', 'FF9CC8', i / 8)] * 9 for i in range(9)], 0.2)
    m.group(0, 0, *an)
    for k in range(5):
        m.blade([(s * (1.6 + k * 0.5), -8.8, -0.8), (s * (1.9 + k * 0.5), -10.6 - (k % 2), -1.2)], lambda t: 0.5 * (1 - t) + 0.02, 0.2, 'F3F0FA')
m.push((3.4, -7.8, -3.6))
m.group(0.4, 1, 'sway', (3.4, -7.8, -3.6), 10)
m.ball((0, 1.0, -1.6), 1.05, lambda v: mix('FFF0B0', 'B7801E', 0.5 + 0.5 * v[1]), 12, 8)
m.group(0, 0, 'sway', (3.4, -7.8, -3.6), 10)
m.box(-1.0, 1.1, -2.6, 2.0, 0.2, 2.0, '6B4A12', 0.05)
m.group(0.25, 0)
for s in (-1, 1):
    m.blade([(0, 0.1, -1.6), (s * 1.2, -0.4, -1.6), (s * 2.1, 0.1, -1.6)], lambda t: 0.4 + 1.5 * min(1, t * 1.4), 0.5, lambda t: mix('E11D63', 'FF7FB0', t))
m.pop()

m = hat('propeller')
C6 = ['EF4444', 'FACC15', '3B82F6', '22C55E', 'F97316', 'A855F7']
m.group(0, 1)
m.lathe([(4.85, -7.2), (4.95, -8.4), (4.75, -9.8), (4.1, -11.1), (2.9, -12.0), (1.4, -12.5), (0, -12.6)], lambda i, th: shade(C6[int(th / TAU * 6 + 1e-6) % 6], 0.82 + 0.3 * light(th)), 48, 4)
m.lathe([(4.8, -6.9), (5.2, -7.0), (5.2, -8.0), (4.9, -8.1)], 'F8FAFC', 44, 4)
m.tube([(0, -12.4, 0), (0, -15.2, 0)], 0.36, lambda t, a: mix('6B7280', 'E5E7EB', 0.5 + 0.5 * math.sin(a)), 8)
m.group(0.3, 1)
m.ball((0, -12.6, 0), 0.8, 'FACC15', 10, 6, (1, 0.6, 1))
for k in range(4):
    m.group(0.35, 0, 'spin', (0, -15.2, 0), 620)
    a = TAU * k / 4
    d = (math.cos(a), 0, math.sin(a))
    m.blade([add((0, -15.2, 0), mul(d, t)) for t in (0.5, 2.0, 4.0, 5.8, 6.6)], lambda t: 0.8 + 1.9 * math.sin(min(1, t * 0.8 + 0.15) * math.pi), 0.3, lambda t, k=k: mix(C6[k], 'FFFFFF', 0.15 + 0.5 * (t > 0.8)),
            side=norm((-math.sin(a) * 0.45, -1, math.cos(a) * 0.45)))
m.group(0.5, 1, 'spin', (0, -15.2, 0), 620)
m.ball((0, -15.3, 0), 0.75, 'FFFFFF', 10, 6)

m = hat('headphones')
bd = [(math.cos(t * math.pi) * 5.5, -4.6 - math.sin(t * math.pi) ** 0.62 * 5.6, 0) for t in [i / 22 for i in range(23)]]
m.group(0, 1)
m.tube(bd, 0.62, lambda t, a: mix('14141B', '4B4B5E', 0.5 + 0.5 * math.sin(a)), 8, flat=1.9, up=(0, 0, 1))
m.group(1, 1, 'pulse')
m.tube([add(p, mul(norm((p[0], p[1] + 5, 0)), 0.75)) for p in bd[3:20]], 0.2, lambda t, a: grad([(0, '22D3EE'), (0.5, 'A855F7'), (1, 'F472B6')], t), 6)
for s in (-1, 1):
    m.push((s * 4.6, -4.2, 0), rz=-90 if s < 0 else 90)
    m.group(0, 1)
    m.lathe([(2.2, 0.1), (3.1, 0.0), (3.35, -0.5), (3.1, -1.0)], lambda i, th: mix('1C1C25', '3A3A4A', i / 3), 28)
    m.lathe([(3.2, -0.9), (3.3, -1.6), (3.0, -2.4), (2.3, -2.7), (1.9, -2.6), (0, -2.5)], lambda i, th: mix('23232E', '6A6A80', 0.2 + 0.6 * max(0, math.cos(th - 1.2))), 28)
    m.group(1, 1, 'pulse')
    m.torus((0, -2.55, 0), 2.15, 0.26, lambda a, b: grad([(0, '22D3EE'), (0.33, '8B5CF6'), (0.66, 'F472B6'), (1, '22D3EE')], (a / TAU) % 1), 28, 6)
    m.group(1, 0, 'pulse')
    m.gem((0, -2.6, 0), 1.1, 1.0, '67E8F9', 8)
    m.pop()
m.group(0, 1)
m.tube(catmull([(-6.2, -2.6, -0.8), (-6.4, -0.6, -2.6), (-5.2, 0.3, -4.8), (-2.8, 0.1, -5.6)], 5), 0.22, '2B2B38', 6)
m.ball((-2.6, 0.1, -5.6), 0.6, '15151C', 8, 5, (1.4, 1, 1))
m.group(1, 0, 'pulse')
m.ball((-3.6, 0.0, -5.75), 0.2, 'F43F5E', 6, 4)

m = hat('halo3d')
HC = (0, -12.6, 0)
m.group(1, 1, 'bob', HC, 0.45)
m.torus(HC, 4.9, 0.52, lambda a, b: mix('FFE38A', 'FFFBE6', 0.5 + 0.5 * math.sin(b)), 40, 10)
m.group(0.9, 1, 'bob', HC, 0.45)
m.torus(HC, 6.2, 0.16, 'FFD04A', 40, 6)
m.torus(HC, 4.9, 1.15, alpha('FFDF80', 46), 32, 8)
for k in range(24):
    a = TAU * k / 24
    L = 1.7 if k % 2 == 0 else 0.8
    d = (math.cos(a), 0, math.sin(a))
    m.group(1, 0, 'spin', HC, 24)
    m.blade([add(HC, mul(d, 6.3)), add(HC, mul(d, 6.3 + L * 0.3)), add(HC, mul(d, 6.3 + L))], lambda t: 0.7 * (1 - t) + 0.04, 0.22, lambda t: mix('FFE38A', 'FFF8DC', t), side=(0, -1, 0))
for k in range(8):
    a = TAU * (k + 0.5) / 8
    m.group(1, 0, 'spin', HC, -34)
    m.gem((5.55 * math.cos(a), HC[1], 5.55 * math.sin(a)), 0.3, 1.5, 'FFFFFF', 4)
for c in ((3.4, -15.2, -2.6), (-3.8, -15.8, 1.4), (1.2, -16.6, 3.2), (-1.8, -14.8, -3.8)):
    spark(m, c, 0.24, 'FFF6D8', 0.8)

m = hat('devil')
for s in (-1, 1):
    c = catmull([(s * 2.9, -7.2, -1.6), (s * 4.6, -10.6, -2.0), (s * 6.9, -12.6, -1.4), (s * 7.6, -15.4, -0.4), (s * 6.2, -18.4, -0.8), (s * 4.4, -19.8, -1.8)], 5)
    m.group(0, 1)
    m.tube(c, lambda t: (1.75 * (1 - t) ** 0.85 + 0.05) * (1 + 0.09 * math.sin(t * 62)), lambda t, a: shade(grad([(0, '1A0306'), (0.3, '5E0A14'), (0.7, 'C41E2E'), (1, 'FF7A4A')], t), 0.85 + 0.2 * math.cos(t * 62)), 10, False)
    m.group(1, 0, 'pulse')
    m.blade(c[-7:], lambda t: 0.8 * (1 - t) + 0.02, lambda t: 0.8 * (1 - t) + 0.02, lambda t: grad([(0, 'FF5A1F'), (1, 'FFF0A8')], t))
    m.group(0.1, 1)
    m.push((s * 3.1, -8.4, -1.65), rz=s * 24)
    m.torus((0, 0, 0), 1.7, 0.42, lambda a, b: mix('3A2A12', 'E2B04A', 0.5 + 0.5 * math.sin(b)), 16, 6)
    m.pop()
for x, z, L in ((0, -2.6, 4.6), (-1.3, -1.8, 3.2), (1.3, -1.8, 3.2), (0.4, -0.6, 3.6), (-0.6, 0.4, 2.8)):
    m.group(1, 0, 'flame', (x, -8.2, z), 0.1)
    m.blade(catmull([(x, -8.2, z), (x * 1.25, -8.2 - L * 0.4, z), (x * 0.7, -8.2 - L * 0.75, z + 0.2), (x * 0.9, -8.2 - L, z)], 3), lambda t: 1.7 * (0.5 + t) * (1 - t) ** 0.9 + 0.02, lambda t: 0.9 * (1 - t) + 0.05,
            lambda t: alpha(grad([(0, 'C81E05'), (0.45, 'FF7A1A'), (1, 'FFF0A8')], t), 240))
for c in ((2.2, -15.6, -2.6), (-2.6, -14.4, 0.6), (0.2, -17.2, -0.8)):
    spark(m, c, 0.22, 'FF9A4A', 1.3)

m = hat('shades')
for s in (-1, 1):
    sg = lambda v: 1 if v >= 0 else -1
    lens = [(s * 2.15 + 1.95 * sg(math.cos(a)) * abs(math.cos(a)) ** 0.55, -4.0 + 1.35 * sg(math.sin(a)) * abs(math.sin(a)) ** 0.6) for a in [TAU * k / 28 for k in range(28)]]
    c = (s * 2.15, -4.0)
    m.group(0, 0)
    m.plate([(c[0] + (p[0] - c[0]) * 1.17, c[1] + (p[1] - c[1]) * 1.22) for p in lens], -5.15, 0.6, '15151C', bev=0.06, edge=hx('0A0A0F'))
    m.group(0.55, 0)

    def tint(p):
        return grad([(0, '7C3AED'), (0.45, 'EC4899'), (0.75, 'FB923C'), (1, 'FDE047')], (p[1] + 5.4) / 2.7)

    for A, B in zip(lens, lens[1:] + lens[:1]):
        m.quad([(c[0], c[1], -5.36), (A[0], A[1], -5.2), (B[0], B[1], -5.2)], [tint(c), tint(A), tint(B)], (0, 0, -1))
    m.group(0.9, 0)
    m.quad([(c[0] - 1.0, -4.9, -5.42), (c[0] - 0.4, -4.9, -5.42), (c[0] - 0.95, -3.5, -5.42), (c[0] - 1.25, -3.5, -5.42)], alpha('FFFFFF', 130), (0, 0, -1))
    m.group(0, 0)
    m.box(s * 4.75 - 0.2, -5.1, -5.1, 0.4, 0.75, 8.2, '15151C', 0.1, '2E2E3A', '0A0A0F')
    m.group(0.4, 0)
    m.box(s * 4.8 - 0.24, -4.95, -4.6, 0.48, 0.4, 1.1, 'F2CB5E', 0.06)
m.group(0.25, 1)
m.tube([(-0.6, -4.6, -5.1), (0, -4.95, -5.25), (0.6, -4.6, -5.1)], 0.22, 'F2CB5E', 7)
m.group(0, 1)
m.tube([(-4.4, -5.2, -5.0), (0, -5.45, -5.15), (4.4, -5.2, -5.0)], 0.24, '15151C', 7)

m = hat('auroracrown')
m.group(0.25, 1)
m.lathe([(4.8, -7.9), (5.35, -8.0), (5.5, -8.7), (5.3, -9.4), (4.8, -9.5)], lambda i, th: mix('1E1147', '7C5CF6', 0.5 + 0.5 * math.cos(th * 2 - 0.7)), 44, 5)
m.group(1, 1, 'pulse')
m.lathe([(5.42, -8.45), (5.62, -8.7), (5.42, -8.95)], lambda i, th: grad([(0, '22D3EE'), (0.5, 'A855F7'), (1, '22D3EE')], (th / TAU) % 1), 44, 5)
for k, (b, th) in enumerate(around(14, 4.9, -9.2, 5)):
    big = k % 2 == 0
    H = (8.2 if k % 4 == 0 else 6.4) if big else 3.8
    e = add(b, (1.1 * math.cos(th), -H, 1.1 * math.sin(th)))
    u = 0.5 + 0.5 * math.cos(th)
    c0, c1 = mix('6D28D9', '0891B2', u), mix('DDD6FE', 'A5F3FC', u)
    m.group(0.6, 0)
    m.shard(b, e, 0.95 if big else 0.65, alpha(c0, 230), alpha(c1, 218), 6, 0.45)
    m.group(1, 0, 'pulse')
    m.shard(lerp(b, e, 0.1), lerp(b, e, 0.78), 0.28, c1, 'FFFFFF', 4, 0.4)
for k in range(6):
    a = TAU * k / 6
    m.group(1, 0, 'spin', (0, -14, 0), 42)
    m.gem((7.6 * math.cos(a), -13.4 + 1.2 * math.sin(k * 2), 7.6 * math.sin(a)), 0.46, 2.4, ('A5F3FC', 'C4B5FD')[k % 2], 5)
m.group(1, 0, 'bob', (0, -19, 0), 0.6)
m.gem((0, -18.6, 0), 1.15, 4.4, 'C4B5FD', 8)
m.group(0.9, 0, 'spin', (0, -18.6, 0), 80)
m.push((0, -18.6, 0), rz=18)
m.torus((0, 0, 0), 2.0, 0.13, '67E8F9', 28, 5)
m.pop()
