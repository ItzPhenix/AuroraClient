"""3D-Rueckenteile (siehe gen_models3d.py). Koerperraum: x -4..4, y 0..12 (Schultern oben), Ruecken bei z = +2 (Jacke bis 2.25).
Alles liegt ab z = 2.4 nach hinten; mit Umhang schiebt der Mod das Teil weiter nach hinten."""
import random
from mesh3d import *

M = {}
Z = 2.45
random.seed(31)


def back(name):
    m = Model('back')
    M[name] = m
    return m


def strap(m, x, col='3F2A1A'):
    """Riemen ueber die Schulter: vorn und hinten am Koerper."""
    m.group(0, 0)
    m.box(x - 0.7, -0.25, -2.35, 1.4, 0.45, 4.7, col, 0.1)
    m.box(x - 0.7, 0, -2.35, 1.4, 7.5, 0.3, col, 0.1)


def diag(m, a, b, ang=0):
    """Transformation: Teil entlang der Strecke a->b (Y-Achse des Teils = Richtung)."""
    d = sub(b, a)
    m.push(a, rz=math.degrees(math.atan2(-d[0], d[1])))


m = back('backpack')
for s in (-1, 1): strap(m, s * 2.6, '5B3A1E')
m.group(0, 1)
m.box(-3.6, 0.8, Z, 7.2, 9.4, 3.6, '8B5A2B', 0.9, 'A36B35', '6B4220')
m.box(-3.1, 5.6, Z + 3.4, 6.2, 4.0, 1.4, '7A4E25', 0.6)
m.box(-3.8, 0.4, Z + 0.4, 7.6, 1.6, 3.0, '6B4220', 0.6)
m.group(0, 0)
m.box(-0.5, 5.2, Z + 4.7, 1.0, 2.4, 0.3, '3F2A1A', 0.1)
m.group(0.3, 0)
m.box(-0.35, 7.0, Z + 4.85, 0.7, 0.6, 0.2, 'E2B850', 0.05)
for s in (-1, 1):
    m.group(0, 1)
    m.box(s * 3.9 - 0.9, 4.2, Z + 0.6, 1.8, 4.0, 2.4, '7A4E25', 0.5)
m.group(0, 0)
m.lathe([(0.9, 0), (0.9, 7.0)], lambda i, th: mix('2F6B3A', '4D9C5A', 0.5 + 0.5 * math.cos(th)), 12, 2, center=(0, Z + 1.8), mod=lambda r, y, th: (r, y - 1.2 if y > 1 else y - 1.2))

m = back('quiver')
m.group(0, 0)
m.box(-4.2, 0.1, -2.35, 1.2, 0.4, 4.7, '5B3A1E', 0.1)
diag(m, (2.6, 11.0, Z + 1.6), (-2.2, -1.5, Z + 1.6))
m.group(0, 1)
m.lathe([(1.55, 0), (1.7, 3), (1.6, 10.5), (1.5, 11.5), (0, 11.4)], lambda i, th: mix('5B3A1E', 'A0703A', 0.5 + 0.5 * math.cos(th - 0.6)), 16, 2)
m.group(0.25, 1)
for y in (1.0, 10.2):
    m.torus((0, y, 0), 1.72, 0.22, 'D4A747', 16, 5)
m.group(0, 0)
for k in range(5):
    a = TAU * k / 5
    p = (0.8 * math.cos(a), 11.0, 0.8 * math.sin(a))
    m.tube([p, add(p, (0, 4.5 + 0.4 * (k % 2), 0))], 0.12, 'C8A070', 4)
    for s in (-1, 1):
        q = [add(p, (0, 3.0, 0)), add(p, (0, 4.6, 0)), add(p, (s * 0.8, 4.9, 0)), add(p, (s * 0.8, 3.3, 0))]
        m.quad(q, ('F43F5E', 'FFFFFF', '22D3EE')[k % 3], (0, 0, -1))
        m.quad(q, ('F43F5E', 'FFFFFF', '22D3EE')[k % 3], (0, 0, 1))
m.pop()

m = back('sword')
m.group(0, 0)
m.box(-4.2, 0.1, -2.35, 1.2, 0.4, 4.7, '3F2A1A', 0.1)
diag(m, (-3.2, -3.5, Z + 1.0), (3.4, 13.5, Z + 1.0))
m.group(0.15, 0)
m.blade([(0, 4.2, 0), (0, 10, 0), (0, 16.5, 0), (0, 18.2, 0)], lambda t: 2.0 * (1 - t ** 4) + 0.05, 0.5, lambda t: grad([(0, 'B8C2D0'), (0.5, 'E8EEF5'), (1, 'FFFFFF')], t), side=(0, 0, 1), ridge=1.25)
m.group(0.3, 1)
m.box(-2.6, 3.5, -0.6, 5.2, 0.9, 1.2, 'D4A747', 0.3, 'F2CF6B', 'A67C1C')
m.group(0, 1)
m.tube([(0, 3.5, 0), (0, -0.6, 0)], 0.5, lambda t, a: '3B2414' if int(t * 8) % 2 else '5B3A1E', 8)
m.group(0.3, 1)
m.ball((0, -1.1, 0), 0.75, 'F2CF6B', 10, 6)
m.group(0.9, 0, 'pulse')
m.gem((0, 4.0, -0.65), 0.45, 0.9, 'EF4444', 6, rx=90)
m.pop()

m = back('guitar')
strap(m, -2.7, '1F2937')
diag(m, (-0.8, 1.6, Z + 1.3), (2.4, 9.5, Z + 1.3))
m.push((0, 0, 0), ry=180)
m.group(0, 1)
body = [(0, 0), (2.3, 0.1), (3.3, 1.0), (3.4, 2.4), (2.6, 3.5), (2.4, 4.4), (3.0, 5.6), (2.6, 7.0), (1.2, 7.6), (0, 7.7)]
outline = [(p[0], p[1]) for p in body] + [(-p[0], p[1]) for p in reversed(body[1:-1])]
m.push((0, 0, 0), rx=0)
m.plate([(x, y) for x, y in outline], -0.8, 1.6, 'C2410C', center=(0, 3.8), edge=hx('3B1606'))
m.pop()
m.group(0, 0)
m.push((0, 3.0, -0.85))
m.plate([(1.0 * math.cos(a), 1.0 * math.sin(a)) for a in [TAU * k / 20 for k in range(20)]], 0, 0.05, '120C08')
m.pop()
m.box(-0.55, -9.0, -0.4, 1.1, 9.3, 0.8, '7C4A1E', 0.1)
m.box(-0.8, -11.0, -0.45, 1.6, 2.2, 0.9, '2A1A0E', 0.2)
m.group(0.4, 0)
for k in range(6):
    x = -0.4 + k * 0.16
    m.box(x - 0.02, -9.0, -0.98, 0.04, 14.6, 0.04, 'E5E7EB')
for s in (-1, 1):
    for j in range(3):
        m.box(s * 0.8 + (0 if s < 0 else -0.3), -10.6 + j * 0.65, -0.2, 0.3, 0.3, 0.4, 'E5E7EB')
m.group(0, 0)
m.box(-1.3, 5.6, -1.0, 2.6, 0.5, 0.25, '1C1209')
m.pop(2)

m = back('shield')
m.group(0, 1)
m.push((0, 6.0, Z + 0.4), rx=-90)
m.lathe([(0, 0.0), (5.4, 0.0), (5.6, -0.4), (5.3, -0.9), (4.2, -1.2), (0, -1.35)], lambda i, th: ['9A6A35', '9A6A35', 'C9CED6', 'A9B0BB', '9A6A35', 'B77A3E'][i], 40, 2)
m.group(0.25, 1)
m.torus((0, -0.75, 0), 5.25, 0.32, lambda a, b: mix('8E96A3', 'E5E7EB', 0.5 + 0.5 * math.cos(a - 0.8)), 40, 6)
m.lathe([(0, -1.4), (1.3, -1.35), (1.55, -1.0), (0, -0.9)], 'D4D8DE', 20, 2)
m.group(0, 0)
for k in range(8):
    a = TAU * k / 8
    m.ball((4.4 * math.cos(a), -1.3, 4.4 * math.sin(a)), 0.3, 'D4D8DE', 6, 4)
m.group(0.2, 0)
for k in range(4):
    a = TAU * k / 4 + TAU / 8
    m.box(-0.35 + 2.6 * math.cos(a) - 0.0, -1.3, 2.6 * math.sin(a) - 0.35, 0.7, 0.1, 0.7, 'B91C1C')
m.pop()

m = back('katanas')
for s in (-1, 1):
    diag(m, (-s * 3.8, -3.0, Z + 0.8 + (0.6 if s > 0 else 0)), (s * 3.6, 13.0, Z + 0.8 + (0.6 if s > 0 else 0)))
    m.group(0, 1)
    m.tube(curve([(0, 3.8, 0), (0, 10, -0.2), (0, 17.5, -0.9)], 12), lambda t: 0.62, lambda t, a: mix('111827', '374151', 0.5 + 0.5 * math.cos(a)), 6, flat=0.5)
    m.group(0.3, 1)
    m.torus((0, 3.6, 0), 1.2, 0.25, 'C9A227', 16, 5, 4)
    m.group(0, 1)
    m.tube([(0, 3.4, 0), (0, -1.5, 0)], 0.48, lambda t, a: 'F5F5F4' if (int(t * 10) + int(a * 2)) % 2 else '111827', 8)
    m.group(0.4, 0, 'pulse')
    m.ball((0, -1.9, 0), 0.4, 'DC2626', 8, 5)
    m.pop()

m = back('jetpack')
for s in (-1, 1): strap(m, s * 2.7, '1F2937')
m.group(0, 1)
m.box(-2.4, 1.2, Z, 4.8, 6.4, 1.6, '4B5563', 0.4, '6B7280', '374151')
for s in (-1, 1):
    c = (s * 2.4, 0, Z + 2.2)
    m.lathe([(0, 0.6), (1.4, 0.8), (1.75, 1.8), (1.8, 7.6), (1.5, 8.6), (1.2, 9.3), (1.5, 10.2), (0, 10.2)], lambda i, th: mix('B45309' if i < 2 else '9CA3AF', 'F3F4F6', (0.5 + 0.5 * math.cos(th - 0.6)) ** 2), 20, 2, center=(c[0], c[2]))
    m.group(0.6, 1)
    m.lathe([(1.82, 3.0), (1.86, 3.8), (1.82, 4.6)], 'F59E0B', 20, 2, center=(c[0], c[2]))
    m.group(1, 1, 'flame', (c[0], 10.4, c[2]), 0.16)
    m.lathe([(1.15, 10.3), (1.0, 12.0), (0.5, 14.5), (0, 16.5)], lambda i, th: alpha(grad([(0, 'FFFFFF'), (0.3, '7DD3FC'), (0.6, 'FBBF24'), (1, 'F97316')], i / 3), 230 - 50 * i), 16, 2, center=(c[0], c[2]), cap0=False)
    m.group(0.9, 1, 'flame', (c[0], 10.4, c[2]), 0.2)
    m.lathe([(1.5, 10.2), (1.6, 13), (0.9, 16.5), (0, 19.5)], alpha('F97316', 90), 14, 2, center=(c[0], c[2]), cap0=False)
    m.group(0, 1)
m.group(0.9, 0, 'pulse')
m.box(-1.2, 2.2, Z + 1.55, 2.4, 0.8, 0.3, '22D3EE', 0.1)
m.box(-1.2, 3.4, Z + 1.55, 1.6, 0.5, 0.3, '4ADE80', 0.1)

m = back('crystalblade')
m.group(0.2, 0, 'bob', (0, 0, 0), 0.5)
diag(m, (0.0, -6.0, Z + 2.2), (0.0, 14.5, Z + 2.2))
m.shard((0, 3.0, 0), (0, 19.5, 0), 2.1, '1E3A8A', 'BFDBFE', 6, 0.12)
m.pop()
m.group(0.9, 0, 'bob', (0, 0, 0), 0.5)
diag(m, (0.0, -6.0, Z + 2.2), (0.0, 14.5, Z + 2.2))
m.shard((0, 2.6, 0), (0, 16.5, 0), 0.9, '60A5FA', 'FFFFFF', 4, 0.2)
m.pop()
m.group(0.4, 1, 'bob', (0, 0, 0), 0.5)
diag(m, (0.0, -6.0, Z + 2.2), (0.0, 14.5, Z + 2.2))
for s in (-1, 1):
    m.shard((0, 2.4, 0), (s * 3.8, 1.0, 0), 0.75, '1E40AF', 'DBEAFE', 5)
m.tube([(0, 2.4, 0), (0, -2.6, 0)], 0.5, lambda t, a: mix('0F172A', '334155', 0.5 + 0.5 * math.cos(a)), 8)
m.group(1, 0, 'pulse')
m.gem((0, -3.2, 0), 0.8, 1.8, '93C5FD', 6)
m.pop()
for k in range(6):
    m.group(1, 0, 'spin', (0, 0, Z + 2.2), 40)
    a = TAU * k / 6
    m.gem((4.5 * math.cos(a), 4 + 3 * math.sin(a), Z + 2.2 + 1.5 * math.sin(a)), 0.3, 1.0, 'BFDBFE', 4)

m = back('clockwork')


def gear(m, c, R, teeth, th, col0, col1, sp):
    m.group(0.15, 1, 'roll', c, sp)
    m.push(c)
    n = teeth * 4
    pts = []
    for k in range(n):
        a = TAU * k / n
        r = R + (0.9 if (k % 4) in (1, 2) else 0)
        pts.append((r * math.cos(a), r * math.sin(a)))
    m.plate(pts, -th / 2, th, col0, center=(0, 0), bev=0.04, edge=hx(col1))
    m.pop()
    m.group(0.15, 1, 'roll', c, sp)
    m.push(c, rx=90)
    m.torus((0, 0, 0), R * 0.5, 0.3, col1, 20, 5)
    m.lathe([(0, -th), (R * 0.22, -th), (R * 0.22, th), (0, th)], col1, 12, 2)
    m.pop()


gear(m, (0, 4.0, Z + 0.9), 4.2, 12, 0.8, 'C9A227', '7C5E12', 36)
gear(m, (5.4, 0.2, Z + 1.7), 2.6, 8, 0.7, 'B87333', '6B3F17', -56)
gear(m, (-4.9, 8.6, Z + 1.7), 2.9, 9, 0.7, 'A1A1AA', '52525B', -50)
gear(m, (-3.6, -0.4, Z + 2.3), 1.8, 6, 0.6, 'C9A227', '7C5E12', 84)
m.group(1, 0, 'pulse')
m.ball((0, 4.0, Z + 1.6), 0.7, '67E8F9', 10, 6)
m.group(0, 1)
for s in (-1, 1): strap(m, s * 2.6, '3F2A1A')

m = back('celestial')
HC = (0, 2.0, Z + 3.0)
m.group(1, 1, 'roll', HC, 22)
m.push(HC, rx=90)
m.torus((0, 0, 0), 6.5, 0.35, lambda a, b: mix('E0B84A', 'FFF8DC', 0.5 + 0.5 * math.sin(a * 6)), 48, 6)
for k in range(16):
    a = TAU * k / 16
    m.gem((7.6 * math.cos(a), 0, 7.6 * math.sin(a)), 0.25, 1.2 if k % 2 else 0.6, 'FFF3C4', 4, rz=90, ry=-math.degrees(a))
m.pop()
m.group(0.9, 1)
m.push(HC, rx=90)
m.torus((0, 0, 0), 6.5, 1.3, alpha('FFE7A0', 40), 40, 6)
m.pop()
for k in range(5):
    ang = (k - 2) * 26
    d = rot((0, -1, 0), rz=ang)
    base = add(HC, mul(d, 1.2))
    tip = add(HC, mul(d, 13.5 - abs(k - 2) * 1.6))
    m.group(1, 0, 'bob', (k * 1.3, 0, k), 0.5)
    m.blade([base, lerp(base, tip, 0.25), lerp(base, tip, 0.8), tip], lambda t: 1.7 * (1 - t ** 3) + 0.05, 0.4, lambda t: grad([(0, 'FFE08A'), (0.5, 'FFF8DC'), (1, 'FFFFFF')], t), side=(0, 0, 1), ridge=1.3)
    m.group(0.6, 0, 'bob', (k * 1.3, 0, k), 0.5)
    m.box(base[0] - 1.2, base[1] - 0.2, base[2] - 0.3, 2.4, 0.5, 0.6, 'C9A227', 0.15)
m.group(1, 1, 'pulse')
m.ball(HC, 1.3, 'FFFFFF', 12, 8)

m = back('abyss')
m.group(0, 0)
m.box(-4.2, 0.1, -2.35, 1.2, 0.4, 4.7, '1A1025', 0.1)
diag(m, (3.6, 14.5, Z + 1.0), (-3.4, -6.0, Z + 1.0))
m.group(0, 1)
m.tube([(0, 0, 0), (0, 8, 0), (0, 21.5, 0)], 0.5, lambda t, a: mix('0B0613', '2E1A47', 0.5 + 0.5 * math.cos(a) + (0.3 if int(t * 16) % 3 == 0 else 0)), 8)
m.group(0.6, 1)
for y in (0.0, 7.5, 21.0):
    m.torus((0, y, 0), 0.6, 0.18, 'A855F7', 12, 4)
m.group(0.9, 0, 'pulse')
blade = catmull([(0, 20.6, 0), (-4.0, 19.8, 0.2), (-9.0, 17.0, 0.3), (-12.0, 12.2, 0.2), (-12.6, 8.8, 0)], 3)
m.blade(blade, lambda t: 3.2 * (1 - t) ** 0.8 + 0.08, 0.5, lambda t: grad([(0, '3B0764'), (0.4, '7E22CE'), (0.8, 'D946EF'), (1, 'FCE7F3')], t), side=(0, 0, 1), ridge=1.3)
m.group(1, 0, 'pulse')
m.blade([add(p, (0.3, -0.9, 0)) for p in blade], lambda t: 0.4 * (1 - t) + 0.04, 0.55, 'F5D0FE', side=(0, 0, 1))
m.group(0.3, 1, 'flame', (0, 20, 0), 0.08)
for k in range(5):
    m.tube([(0.3, 21.5, 0), (0.6 + k * 0.2, 23.5 + k * 0.4, 0.3 * k - 0.6), (1.2 * math.sin(k), 25.5 + k * 0.6, 0.4 * k - 0.8)], lambda t: 0.4 * (1 - t) + 0.05, lambda t, a: alpha(mix('6B21A8', '0B0613', t), int(200 - 150 * t)), 5)
m.pop()

m = back('solar')
SC = (0, 4.5, Z + 2.2)
m.group(1, 1, 'pulse')
m.push(SC, rx=90)
m.lathe([(0, -0.3), (3.6, -0.25), (4.0, 0), (3.6, 0.25), (0, 0.3)], lambda i, th: mix('FFFBEB', 'FBBF24', i / 4), 32, 2)
m.pop()
m.group(1, 1, 'roll', SC, 30)
m.push(SC, rx=90)
for k in range(16):
    a = TAU * k / 16
    L = 8.5 if k % 2 == 0 else 6.3
    m.blade([(4.0 * math.cos(a), 0, 4.0 * math.sin(a)), (L * 0.7 * math.cos(a + 0.08), 0, L * 0.7 * math.sin(a + 0.08)), (L * math.cos(a + 0.18), 0, L * math.sin(a + 0.18))], lambda t: 1.6 * (1 - t) + 0.05, 0.3, lambda t: grad([(0, 'FDE047'), (0.6, 'F97316'), (1, 'DC2626')], t), side=(0, 1, 0))
m.pop()
m.group(0.9, 1, 'roll', SC, -18)
m.push(SC, rx=90)
m.torus((0, 0, 0), 9.6, 0.22, lambda a, b: mix('F59E0B', 'FFF7D6', 0.5 + 0.5 * math.sin(a * 10)), 56, 5)
m.torus((0, 0, 0), 5.2, 2.4, alpha('FB923C', 36), 40, 6)
m.pop()
for k in range(8):
    a = TAU * k / 8
    m.group(1, 0, 'roll', SC, -18)
    m.push(SC, rx=90)
    m.gem((9.6 * math.cos(a), 0, 9.6 * math.sin(a)), 0.5, 1.6, 'FFF7D6', 4)
    m.pop()

ORDER = ['backpack', 'quiver', 'sword', 'guitar', 'shield', 'katanas', 'jetpack', 'crystalblade', 'clockwork', 'celestial', 'abyss', 'solar']
