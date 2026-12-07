"""3D-Gesichtsteile (siehe gen_models3d.py). Kopfraum wie bei Hueten: x/z -4..4, y -8..0, Gesicht bei z = -4
(die zweite Skin-Schicht reicht bis -4.5, daher liegen Brillen und Masken ab z = -4.7). Augen auf Hoehe y ~ -4."""
import random
from mesh3d import *

M = {}
F = -4.7
random.seed(41)


def face(name):
    m = Model('face')
    M[name] = m
    return m


def temples(m, y=-4.4, col='15151C', z0=F + 0.1, w=0.4):
    """Buegel an beiden Seiten bis hinter die Ohren."""
    for s in (-1, 1):
        m.box(s * 4.75 - w / 2, y - 0.35, z0, w, 0.7, 7.6, col, 0.1)


def strap_round(m, y, h, col, r=4.78):
    """Band rund um den Kopf (abgerundetes Quadrat)."""
    m.lathe([(r, y + h / 2), (r + 0.15, y), (r, y - h / 2)], col, 32, 5)


def shell(front=0.42, back=0.3):
    """Verformung fuer Drehkoerper: vorn flach gewoelbte Maske, hinten im Kopf versteckt."""
    return lambda r, y, th: (r / math.sqrt(math.cos(th) ** 2 + (math.sin(th) / (front if math.sin(th) < 0 else back)) ** 2), y)


def oval(cx, cy, rx, ry, n=24, p=0.6):
    sg = lambda v: 1 if v >= 0 else -1
    return [(cx + rx * sg(math.cos(a)) * abs(math.cos(a)) ** p, cy + ry * sg(math.sin(a)) * abs(math.sin(a)) ** p) for a in [TAU * k / n for k in range(n)]]


m = face('mustache')
m.group(0, 1)
for s in (-1, 1):
    pts = catmull([(s * 0.1, -1.9, F + 0.1), (s * 1.2, -2.1, F - 0.05), (s * 2.3, -1.7, F + 0.05), (s * 3.1, -2.2, F + 0.15), (s * 3.3, -2.9, F + 0.2)], 3)
    m.tube(pts, lambda t: 0.62 * math.sin(min(1, 0.25 + t) * math.pi) ** 0.6 + 0.08, lambda t, a: mix('2B1A0E', '5A3A22', 0.5 + 0.5 * math.cos(a)), 8)

m = face('monocle')
m.group(0.3, 1)
m.push((-2.0, -4.3, F - 0.1), rx=90)
m.torus((0, 0, 0), 1.6, 0.22, lambda a, b: mix('A0781E', 'F7DA7A', 0.5 + 0.5 * math.cos(a - 0.8)), 28, 6)
m.pop()
m.group(0.5, 1)
m.push((-2.0, -4.3, F - 0.05))
m.plate(oval(0, 0, 1.5, 1.5, 24, 1), 0, 0.05, alpha('DDF3FF', 90))
m.pop()
m.group(0.9, 0)
m.quad([(-2.8, -5.1, F - 0.12), (-2.3, -5.1, F - 0.12), (-2.7, -4.0, F - 0.12), (-3.0, -4.0, F - 0.12)], alpha('FFFFFF', 150), (0, 0, -1))
m.group(0.3, 1)
m.tube(catmull([(-3.5, -3.4, F), (-4.0, -1.5, F + 0.6), (-4.4, 0.6, F + 1.6), (-4.75, 0.6, -2.0)], 4), 0.1, 'D9B44A', 4)

m = face('pixelglasses')
m.group(0, 0)
for (x, y, w, h) in ((-4.6, -5.0, 9.2, 0.9), (-4.1, -4.1, 3.6, 0.9), (0.5, -4.1, 3.6, 0.9), (-3.6, -3.2, 2.7, 0.9), (1.0, -3.2, 2.7, 0.9)):
    m.box(x, y, F - 0.25, w, h, 0.5, '0A0A0F')
m.group(1, 0)
for x in (-3.2, 1.4):
    m.box(x, -4.0, F - 0.3, 0.8, 0.7, 0.1, 'FFFFFF')
m.group(0, 0)
temples(m, -4.55, '0A0A0F')

m = face('eyepatch')
m.group(0, 1)
m.push((1.9, -4.2, F))
m.plate(oval(0, 0, 1.6, 1.4, 24, 0.8), -0.25, 0.4, '141414', bev=0.15, edge=hx('050505'))
m.pop()
m.group(0, 0)
m.tube([(-4.75, -6.2, -2), (-4.6, -6.1, F + 0.4), (0, -5.5, F + 0.05), (0.8, -5.3, F)], 0.15, '1A1A1A', 4)
m.tube([(3.3, -3.4, F), (4.6, -2.6, F + 0.4), (4.75, -2.4, -2)], 0.15, '1A1A1A', 4)
m.group(0.4, 0)
m.box(1.4, -4.6, F - 0.32, 1.0, 0.8, 0.1, 'B91C1C')

m = face('goggles')
m.group(0, 1)
strap_round(m, -4.4, 1.4, lambda i, th: 'F97316' if int((th + 0.2) / 0.35) % 2 else '1F2937')
m.push((0, -4.4, F - 0.2))
m.plate(oval(0, 0, 4.6, 1.9, 32, 0.45), -0.5, 1.0, '1F2937', bev=0.12, edge=hx('111827'))
m.pop()
m.group(0.7, 0)


def mirror(p):
    return grad([(0, '06B6D4'), (0.45, '8B5CF6'), (0.75, 'EC4899'), (1, 'FBBF24')], (p[1] + 6.1) / 3.4)


pts = oval(0, -4.4, 4.0, 1.5, 32, 0.45)
cc = (0, -4.4)
for A, B in zip(pts, pts[1:] + pts[:1]):
    m.quad([(cc[0], cc[1], F - 0.95), (A[0], A[1], F - 0.75), (B[0], B[1], F - 0.75)], [mirror(cc), mirror(A), mirror(B)], (0, 0, -1))
m.group(1, 0)
m.quad([(-2.8, -5.5, F - 1.0), (-2.0, -5.5, F - 1.0), (-2.6, -3.6, F - 1.0), (-3.2, -3.6, F - 1.0)], alpha('FFFFFF', 120), (0, 0, -1))

m = face('ninja')
m.group(0, 1)
m.lathe([(4.65, -3.3), (4.75, -2.0), (4.7, -0.6), (4.6, -0.2)], lambda i, th: mix('111827', '334155', 0.3 + 0.3 * math.cos(th * 9)), 32, 5,
        mod=lambda r, y, th: (r + (0.25 if math.sin(th) < -0.6 and y > -3 else 0), y))
for s in (-1, 1):
    m.group(0, 1, 'sway', (0.6, -2.4, 4.9), 10)
    m.tube(catmull([(0.6, -2.4, 4.9), (0.9 + s * 0.6, -1.0, 6.0), (1.3 + s * 1.4, 1.4, 6.6), (1.5 + s * 1.8, 3.4, 6.9)], 3), lambda t: 0.5 * (1 - t) + 0.25, '1F2937', 6, flat=0.35)
m.group(0, 1)
m.lathe([(4.7, -6.6), (4.78, -6.1), (4.7, -5.6)], '991B1B', 32, 5)

m = face('gasmask')
m.group(0, 1)
m.lathe([(0, -6.0), (2.2, -5.9), (3.4, -4.6), (3.3, -2.8), (2.4, -1.0), (1.2, -0.3), (0, -0.2)], lambda i, th: mix('1F2937', '4B5563', 0.5 + 0.5 * math.cos(th + 1.57)), 24, 2, center=(0, -3.6), mod=shell())
strap_round(m, -4.8, 0.9, '111827', 4.7)
m.group(0.5, 0)
for s in (-1, 1):
    m.push((s * 1.6, -4.4, F - 0.6), rx=90)
    m.torus((0, 0, 0), 1.0, 0.28, '9CA3AF', 20, 5)
    m.pop()
    m.push((s * 1.6, -4.4, F - 0.55))
    m.plate(oval(0, 0, 0.95, 0.95, 20, 1), 0, 0.05, alpha('86EFAC', 170))
    m.pop()
m.group(0, 1)
m.push((0, -1.7, F - 0.4), rx=-90)
m.lathe([(1.0, 0), (1.35, 0.4), (1.5, 1.5), (1.4, 2.2), (0, 2.3)], lambda i, th: mix('374151', '6B7280', 0.5 + 0.5 * math.cos(th)), 18, 2)
m.group(0, 0)
for k in range(5):
    m.torus((0, 0.5 + k * 0.35, 0), 1.42, 0.08, '1F2937', 18, 4)
m.pop()

m = face('visor')
m.group(0, 1)
m.lathe([(4.7, -5.6), (4.95, -4.9), (5.0, -3.6), (4.75, -3.1)], lambda i, th: mix('0F172A', '334155', 0.5 + 0.5 * math.cos(th + 1.57)), 40, 5, a0=-math.pi - 0.95, a1=0.95)
m.group(1, 1, 'pulse')
m.lathe([(5.02, -4.9), (5.05, -4.3), (5.02, -3.75)], lambda i, th: mix('22D3EE', 'A855F7', 0.5 + 0.5 * math.sin(th * 3)), 40, 5, a0=-math.pi - 0.75, a1=0.75)
m.group(0.9, 0, 'spin', (0, 0, 0), 120)
m.push((0, 0, 0))
m.box(-0.4, -4.75, -5.15, 0.8, 0.8, 0.12, 'F0F9FF')
m.pop()
for s in (-1, 1):
    m.group(0, 1)
    m.push((s * 4.9, -4.3, 0), rz=s * 90)
    m.lathe([(0, -0.5), (1.0, -0.45), (1.1, 0.2), (0, 0.3)], '1E293B', 14, 2)
    m.pop()
    m.group(1, 0, 'pulse')
    m.box(s * 5.25 - 0.1, -4.6, -0.3, 0.2, 0.6, 0.6, '22D3EE')

m = face('vr')
m.group(0, 1)
m.box(-4.4, -6.2, F - 2.6, 8.8, 3.8, 2.6, 'F3F4F6', 1.0, 'FFFFFF', 'D1D5DB')
m.group(0, 1)
m.box(-4.0, -5.9, F - 2.75, 8.0, 3.2, 0.3, '111827', 0.6)
strap_round(m, -4.4, 1.2, 'E5E7EB', 4.75)
m.group(1, 0, 'pulse')
for k in range(3):
    m.box(-2.4 + k * 1.8, -4.4, F - 2.85, 1.0, 0.3, 0.1, ('22D3EE', 'A855F7', 'F472B6')[k])
m.group(0.6, 0)
for s in (-1, 1):
    m.ball((s * 3.0, -5.4, F - 2.7), 0.35, '60A5FA', 6, 4)

m = face('oni')
RED = lambda i, th: mix('7F1D1D', 'EF4444', (0.5 + 0.5 * math.cos(th + 1.57)) ** 1.4)
m.group(0, 1)
m.lathe([(0, -8.2), (2.6, -8.0), (4.0, -6.6), (4.3, -4.4), (4.1, -2.0), (3.2, 0.2), (1.6, 1.0), (0, 1.2)], RED, 28, 2, center=(0, -3.6), mod=shell())
m.group(0, 0)
for s in (-1, 1):
    m.push((s * 1.7, -4.6, F - 0.75))
    m.plate([(-1.2, 0.1), (1.0, -0.6), (1.3, 0.2), (0.2, 0.7)] if s > 0 else [(1.2, 0.1), (-1.0, -0.6), (-1.3, 0.2), (-0.2, 0.7)], -0.2, 0.3, '0A0A0A')
    m.pop()
    m.group(1, 0, 'pulse')
    m.ball((s * 1.7, -4.55, F - 0.95), 0.32, 'FDE047', 8, 5, (1, 0.7, 0.5))
    m.group(0, 0)
    m.tube(catmull([(s * 2.6, -6.4, F - 0.9), (s * 3.4, -7.4, F - 0.6), (s * 3.5, -9.5, F - 0.2), (s * 2.9, -11.0, F + 0.4)], 3), lambda t: 0.75 * (1 - t) + 0.05, lambda t, a: mix('F5F0E1', 'B8A782', t), 8)
    m.group(0, 0)
    m.tube([(s * 1.5, -6.4, F - 0.7), (s * 0.3, -5.8, F - 0.9)], 0.28, '2A0A0A', 5)
    m.shard((s * 1.4, -1.8, F - 0.55), (s * 1.6, -0.4, F - 0.6), 0.32, 'F5F0E1', 'FFFFFF', 4)
m.group(0, 1)
m.tube(catmull([(-2.4, -2.0, F - 0.45), (0, -1.5, F - 0.7), (2.4, -2.0, F - 0.45)], 4), 0.35, '0A0A0A', 6, flat=0.5)
m.group(0.25, 0)
m.lathe([(0, -4.0), (0.55, -3.6), (0.6, -2.6), (0, -2.4)], '991B1B', 10, 2, center=(0, F - 0.95))
m.group(0, 0)
for s in (-1, 1):
    m.tube([(s * 4.0, -4.6, F + 0.4), (s * 4.7, -4.6, -2.0)], 0.15, '1F2937', 4)

m = face('celestial')
m.group(0.35, 1)
m.push((0, -4.4, F - 0.15))
m.plate(oval(-2.2, 0, 2.3, 1.5, 24, 0.7) if False else [(-4.6, -0.6), (-3.4, -1.7), (-1.5, -1.5), (0, -0.6), (1.5, -1.5), (3.4, -1.7), (4.6, -0.6), (3.6, 1.2), (1.6, 1.4), (0, 0.6), (-1.6, 1.4), (-3.6, 1.2)], -0.3, 0.5, 'F7D774', center=(0, 0), bev=0.08, edge=hx('A67C1C'))
m.pop()
m.group(0, 0)
for s in (-1, 1):
    m.push((s * 1.9, -4.35, F - 0.5))
    m.plate(oval(0, 0, 1.05, 0.6, 18, 0.8), -0.1, 0.2, '0B0B12')
    m.pop()
for k in range(9):
    a = math.radians(-90 + (k - 4) * 19)
    L = 4.0 if k % 2 == 0 else 2.6
    b = (math.cos(a) * 1.5, -5.6 + math.sin(a) * 0.6, F - 0.2)
    m.group(1, 0, 'pulse')
    m.blade([b, (b[0] + math.cos(a) * L * 0.5, b[1] + math.sin(a) * L * 0.5, F - 0.25), (b[0] + math.cos(a) * L, b[1] + math.sin(a) * L, F - 0.3)], lambda t: 0.9 * (1 - t) + 0.05, 0.2, lambda t: mix('FFE08A', 'FFFFFF', t), side=(0, 0, -1))
m.group(1, 0, 'pulse')
m.gem((0, -6.0, F - 0.55), 0.6, 1.2, 'FFFFFF', 6, rx=90)
m.group(0.3, 0)
temples(m, -4.4, 'C9A227')

m = face('abyss')
m.group(0, 1)
m.lathe([(0, -7.4), (2.8, -7.2), (4.2, -5.8), (4.4, -3.6), (3.8, -1.4), (2.0, -0.4), (0, -0.3)], lambda i, th: mix('05030A', '2A1A3F', (0.5 + 0.5 * math.cos(th + 1.57)) ** 2), 28, 2, center=(0, -3.6), mod=shell())
for s in (-1, 1):
    m.group(1, 0, 'pulse')
    m.push((s * 1.7, -4.5, F - 0.75))
    m.plate([(-1.3 * s, -0.2), (1.1 * s, -0.7), (1.3 * s, 0.3), (-0.6 * s, 0.5)], -0.1, 0.2, 'E879F9')
    m.pop()
    m.group(0.9, 1, 'flame', (s * 2.4, -4.6, F - 0.8), 0.2)
    m.tube(catmull([(s * 2.6, -4.6, F - 0.8), (s * 3.6, -5.2, F - 0.2), (s * 4.6, -5.6, F + 1.4), (s * 5.4, -6.4, F + 3.4)], 3), lambda t: 0.35 * (1 - t) + 0.05, lambda t, a: alpha(mix('F0ABFC', '6B21A8', t), int(220 - 170 * t)), 6)
m.group(0.6, 0)
for k in range(5):
    m.box(-1.6 + k * 0.7, -2.0, F - 0.85, 0.2, 0.9, 0.1, 'A855F7')
m.group(0.4, 1, 'flame', (0, -0.5, F - 0.5), 0.15)
for k in range(5):
    x = -2.4 + k * 1.2
    m.tube([(x, -0.6, F - 0.3), (x * 1.2, 1.2, F - 0.2), (x * 1.4 + 0.3 * math.sin(k), 3.2, F + 0.2)], lambda t: 0.5 * (1 - t) + 0.08, lambda t, a: alpha(mix('3B0764', '0B0613', t), int(200 - 160 * t)), 5)

m = face('solar')
m.group(0.3, 1)
m.lathe([(0, -7.6), (2.6, -7.4), (4.1, -6.0), (4.3, -3.8), (3.9, -1.6), (2.3, -0.4), (0, -0.2)], lambda i, th: mix('B45309', 'FDE68A', (0.5 + 0.5 * math.cos(th + 1.57)) ** 1.3), 28, 2, center=(0, -3.6), mod=shell())
m.group(0, 0)
for s in (-1, 1):
    m.push((s * 1.7, -4.5, F - 0.75))
    m.plate(oval(0, 0, 1.0, 0.55, 18, 0.8), -0.1, 0.2, '1C0A02')
    m.pop()
    m.group(1, 0, 'pulse')
    m.ball((s * 1.7, -4.5, F - 0.95), 0.25, 'FFFBEB', 6, 4)
for k in range(14):
    a = TAU * k / 14
    b = (math.cos(a) * 4.2, -3.9 + math.sin(a) * 4.3, F - 0.1)
    L = 2.8 if k % 2 == 0 else 1.8
    m.group(1, 1, 'flame', b, 0.12)
    m.blade([b, (b[0] + math.cos(a) * L * 0.5, b[1] + math.sin(a) * L * 0.5, F), (b[0] + math.cos(a) * L, b[1] + math.sin(a) * L, F + 0.1)], lambda t: 1.0 * (1 - t) + 0.05, 0.3, lambda t: alpha(grad([(0, 'F59E0B'), (0.6, 'F97316'), (1, 'FDE047')], t), int(250 - 60 * t)), side=(0, 0, -1))
m.group(1, 0, 'pulse')
m.gem((0, -6.4, F - 0.9), 0.55, 1.2, 'FDE047', 6, rx=90)

ORDER = ['mustache', 'monocle', 'pixelglasses', 'eyepatch', 'goggles', 'ninja', 'gasmask', 'visor', 'vr', 'oni', 'celestial', 'abyss', 'solar']
