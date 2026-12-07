"""3D-Begleiter (siehe gen_models3d.py). Ursprung = Halsansatz des Spielers wie bei Fluegeln (y nach unten, vorn = -z).
Begleiter schweben neben der linken Schulter um PET; das ganze Modell wippt (Model.mb), einzelne Teile haben eigene Bewegungen."""
import random
from mesh3d import *

M = {}
PET = (12.5, -6.5, 2.5)
random.seed(11)


def pet(name, mb=(1.1, 1.5, 5)):
    m = Model('pet')
    m.mb = list(mb) + list(PET)
    M[name] = m
    m.push(PET)
    return m


def at(v):
    return add(PET, v)


def eyes(m, z, y=-0.3, dx=0.9, r=0.42, col='0B0B12', shine=True, glow=0):
    for s in (-1, 1):
        m.group(glow, 1)
        m.ball((s * dx, y, z), r, col, 10, 6, (1, 1.25, 0.5))
        if shine:
            m.group(1, 0)
            m.ball((s * dx - 0.14, y - 0.2, z - 0.2), r * 0.32, 'FFFFFF', 6, 4)


def sparks(m, n, R, y, cols, speed=40, size=0.35, glow=1):
    for k in range(n):
        a = TAU * k / n
        c = (R * math.cos(a), y + 0.6 * math.sin(a * 3), R * math.sin(a))
        m.group(glow, 0, 'spin', at((0, 0, 0)), speed)
        m.gem(c, size, size * 3, cols[k % len(cols)], 4)


m = pet('wisp', (1.3, 1.7, 0))
m.group(1, 1, 'pulse')
m.ball((0, 0, 0), 1.25, lambda n: mix('FFFFFF', 'BFF6FF', 0.5 + 0.5 * n[1]), 14, 8)
m.group(0.9, 1)
m.ball((0, 0, 0), 2.3, lambda n: alpha(mix('67E8F9', 'A78BFA', 0.5 + 0.5 * n[1]), 96), 16, 10)
m.ball((0, 0, 0), 3.1, alpha('7DD3FC', 34), 16, 10)
m.group(0.9, 1, 'flame', at((0, 2.0, 0)), 0.12)
for k in range(5):
    a = TAU * k / 5
    m.tube([(math.cos(a) * 1.4, 1.2, math.sin(a) * 1.4), (math.cos(a) * 1.0, 3.0, math.sin(a) * 1.0), (math.cos(a + 0.5) * 0.4, 4.6, math.sin(a + 0.5) * 0.4)], lambda t: 0.55 * (1 - t) + 0.05, lambda t, b: alpha(mix('A5F3FC', '8B5CF6', t), int(170 - 120 * t)), 6)
sparks(m, 6, 3.8, 0, ['E0F2FE', 'C4B5FD', '67E8F9'], 70, 0.3)

m = pet('slime', (1.5, 2.2, 0))
m.group(0.15, 0)
m.box(-1.2, -1.3, -1.2, 2.4, 2.4, 2.4, '3E9C3A', 0.4, '5FCB4F', '2F7A2B')
m.group(0.1, 1)
m.box(-2.6, -2.7, -2.6, 5.2, 5.2, 5.2, alpha('7CDB6A', 120), 0.9, alpha('A3F08F', 130), alpha('4FAF45', 120))
m.group(0, 0)
for s in (-1, 1):
    m.box(s * 1.25 - 0.45, -1.2, -2.75, 0.9, 1.1, 0.2, '183A15')
m.box(-0.35, 0.55, -2.75, 0.7, 0.4, 0.2, '183A15')

m = pet('ghost', (1.2, 1.3, 8))
m.group(0.35, 1)
m.lathe([(0, -3.4), (1.3, -3.2), (2.3, -2.5), (2.8, -1.2), (2.9, 0.4), (2.8, 1.8)], lambda i, th: mix('FFFFFF', 'DDE3F5', i / 6), 28, 2, cap0=False)
m.group(0.35, 1, 'flame', at((0, 1.8, 0)), 0.16)
m.lathe([(2.8, 1.8), (2.7, 3.0), (2.3, 3.9)], lambda i, th: alpha(mix('EEF1FA', 'C7CEE6', i / 2), 230), 28, 2, mod=lambda r, y, th: (r, y + (0.9 * math.sin(th * 6) if y > 3 else 0)))
eyes(m, -2.65, -0.8, 1.0, 0.55, '15172A', True)
m.group(0, 1)
m.ball((0, 0.6, -2.75), 0.38, '2A2D45', 8, 5, (1, 1.2, 0.4))
for s in (-1, 1):
    m.group(0.3, 1, 'sway', at((s * 2.7, 0, 0)), 18)
    m.tube([(s * 2.6, -0.2, 0), (s * 3.6, 0.6, -0.4), (s * 4.0, 1.6, -0.8)], lambda t: 0.7 * (1 - t) + 0.25, 'F4F6FC', 7)

m = pet('bee', (1.0, 2.0, 4))
m.group(0, 1)
m.ball((0, 0, 0.3), 2.2, lambda n: '1A140C' if math.sin(n[2] * 7.5) > 0.25 else mix('FFC21A', 'FFE07A', 0.5 - 0.5 * n[1]), 20, 12, (1, 0.95, 1.25))
m.ball((0, -0.4, -2.3), 1.45, '231A10', 14, 8)
m.group(0, 0)
m.shard((0, 0, 3.0), (0, 0.3, 4.4), 0.32, '2A1E10', '0D0A06', 5)
eyes(m, -3.5, -0.6, 0.75, 0.42, '07070A')
for s in (-1, 1):
    m.group(0, 1)
    m.tube([(s * 0.5, -1.6, -2.6), (s * 0.9, -2.8, -3.1), (s * 1.3, -3.3, -3.6)], 0.12, '1A140C', 5)
    m.ball((s * 1.3, -3.35, -3.65), 0.3, '1A140C', 6, 4)
    m.group(0.45, 0, 'sway', at((s * 0.6, -1.9, 0.0)), 34)
    m.sheet([[(s * (0.6 + 3.2 * t), -1.9 - 2.4 * math.sin(t * math.pi) ** 0.7 * (1 if j == 0 else 0.15), 0.2 - 1.2 * j + 0.4 * t) for t in [i / 6 for i in range(7)]] for j in (0, 1)],
            [[alpha(mix('FFFFFF', 'BEE3FF', i / 6), 150) for i in range(7)] for j in (0, 1)], 0.08, (0, -1, 0))

m = pet('lantern', (1.0, 1.2, 10))
m.group(0.2, 1)
m.lathe([(0, -3.5), (1.4, -3.4), (2.2, -2.7), (2.4, -2.3), (0.8, -2.2)], lambda i, th: mix('8A5A12', 'F7D774', 0.5 + 0.5 * math.cos(th - 0.8)), 8, 2)
m.lathe([(0.8, 2.1), (2.4, 2.2), (2.2, 2.7), (0, 2.9)], lambda i, th: mix('8A5A12', 'F7D774', 0.5 + 0.5 * math.cos(th - 0.8)), 8, 2)
for k in range(8):
    a = TAU * (k + 0.5) / 8
    m.tube([(2.25 * math.cos(a), -2.3, 2.25 * math.sin(a)), (2.55 * math.cos(a), 0, 2.55 * math.sin(a)), (2.25 * math.cos(a), 2.2, 2.25 * math.sin(a))], 0.16, 'E8BF55', 5)
m.torus((0, -4.4, 0), 0.9, 0.18, 'E8BF55', 16, 6)
m.group(1, 1, 'pulse')
m.ball((0, 0, 0), 1.1, lambda n: mix('FFFFFF', 'FFE29A', 0.5 + 0.5 * n[1]), 12, 8)
m.group(0.8, 1, 'flame', at((0, 1.0, 0)), 0.1)
m.ball((0, -0.4, 0), 1.6, alpha('FFB547', 120), 12, 8, (1, 1.5, 1))
m.group(0.6, 1)
m.lathe([(2.3, -2.3), (2.5, 0), (2.3, 2.2)], alpha('FFE7A6', 60), 8, 2)
sparks(m, 4, 3.7, 0.5, ['FFE29A', 'FFF7D6'], 50, 0.28)

m = pet('drone', (0.8, 1.6, 3))
m.group(0, 1)
m.lathe([(0, -1.2), (1.9, -1.15), (2.5, -0.6), (2.6, 0.2), (2.1, 0.9), (0, 1.1)], lambda i, th: mix('2B3240', 'C9D3E2', (0.5 + 0.5 * math.cos(th - 0.8)) * (1 - i / 7)), 24, 2)
m.group(0.2, 0)
m.lathe([(2.65, -0.15), (2.75, 0.05), (2.65, 0.25)], '22D3EE', 24, 2)
for k in range(4):
    a = TAU * (k + 0.5) / 4
    c = (4.2 * math.cos(a), -0.7, 4.2 * math.sin(a))
    m.group(0, 1)
    m.tube([(2.2 * math.cos(a), -0.4, 2.2 * math.sin(a)), c], 0.3, '3B4352', 6)
    m.lathe([(0, -1.2), (0.7, -1.1), (0.75, 0), (0, 0.1)], '1C2029', 10, 2, center=(c[0], c[2]), mod=lambda r, y, th, c=c: (r, y + c[1]))
    m.group(0.25, 1, 'spin', at((c[0], 0, c[2])), 900)
    m.lathe([(1.9, -1.35), (2.0, -1.3), (1.9, -1.25)], alpha('A5B4C8', 110), 18, 2, center=(c[0], c[2]))
    for b in (0, 1):
        m.box(c[0] - 1.9, -1.4 + c[1] + 0.6, c[2] - 0.22, 3.8, 0.12, 0.44, '9AA6B8') if b == 0 else m.box(c[0] - 0.22, -1.4 + c[1] + 0.6, c[2] - 1.9, 0.44, 0.12, 3.8, '9AA6B8')
m.group(0, 1)
m.ball((0, 0.3, -1.9), 1.0, '141820', 12, 8)
m.group(1, 0, 'pulse')
m.ball((0, 0.3, -2.75), 0.5, 'FF3B5C', 10, 6, (1, 1, 0.4))
m.group(0.9, 0, 'pulse')
for s in (-1, 1):
    m.box(s * 1.6 - 0.25, 0.85, -2.25, 0.5, 0.25, 0.25, '22D3EE')

m = pet('jelly', (1.4, 1.1, 4))
m.group(0.7, 1, 'pulse')
m.lathe([(0, -3.0), (1.5, -2.8), (2.7, -1.9), (3.2, -0.6), (3.1, 0.3), (2.6, 0.5), (1.4, 0.1), (0, -0.1)], lambda i, th: alpha(mix('F0ABFC', '7DD3FC', i / 7 + 0.15 * math.sin(th * 4)), 150), 28, 2, mod=lambda r, y, th: (r + (0.25 * math.sin(th * 8) if y > 0 else 0), y))
m.group(1, 1)
m.ball((0, -1.3, 0), 1.1, alpha('FFFFFF', 200), 10, 6)
for k in range(8):
    a = TAU * k / 8
    r0 = 2.2 + 0.5 * (k % 2)
    m.group(0.8, 1, 'flame', at((r0 * math.cos(a), 0.4, r0 * math.sin(a))), 0.2)
    pts = [(r0 * math.cos(a) * (1 - 0.15 * t), 0.4 + t * (5.5 + (k % 3)), r0 * math.sin(a) * (1 - 0.15 * t) + 0.5 * math.sin(t * 5 + k)) for t in [i / 8 for i in range(9)]]
    m.tube(pts, lambda t: 0.28 * (1 - t) + 0.05, lambda t, b: alpha(mix('F5D0FE', '67E8F9', t), int(210 - 140 * t)), 5)

m = pet('ufo', (1.0, 1.3, 9))
m.group(0, 1)
m.lathe([(0, 0.6), (1.6, 0.55), (3.4, 0.15), (4.2, -0.2), (3.6, -0.6), (1.8, -0.9), (0, -0.95)], lambda i, th: mix('59606E', 'E2E8F0', (0.5 + 0.5 * math.cos(th - 0.7)) ** 1.5), 32, 2)
m.group(0.35, 1)
m.lathe([(0, -3.0), (0.9, -2.85), (1.6, -2.2), (1.85, -1.2), (1.8, -0.85)], alpha('A5F3FC', 150), 24, 2, cap1=False)
m.group(0.2, 0)
m.ball((0, -1.5, 0), 0.75, '6EE7B7', 10, 6)
for s in (-1, 1):
    m.group(0, 0)
    m.ball((s * 0.3, -1.75, -0.6), 0.2, '07070A', 6, 4)
for k in range(10):
    a = TAU * k / 10
    m.group(1, 0, 'spin', at((0, 0, 0)), 70)
    m.ball((3.75 * math.cos(a), -0.15, 3.75 * math.sin(a)), 0.3, ('FDE047', 'F472B6', '22D3EE')[k % 3], 6, 4)
m.group(0.8, 1, 'pulse')
m.lathe([(0.9, 0.7), (2.2, 5.5)], lambda i, th: alpha('A7F3D0', 70 - 50 * i), 24, 2, cap0=False, cap1=False)

m = pet('dragon', (1.2, 1.4, 6))
SC = [(0, '2A0A48'), (0.5, '6D28D9'), (1, 'A78BFA')]
body = catmull([(0, 0.6, 2.6), (0, 0.0, 0.8), (0, -0.4, -1.0), (0, -1.6, -2.4), (0, -2.6, -2.9)], 3)
m.group(0, 1)
m.tube(body, lambda t: 1.3 * math.sin(0.25 + 0.75 * t * math.pi) ** 0.6 + 0.35, lambda t, a: grad(SC, 0.35 + 0.5 * math.cos(a) ** 2 - 0.1 * t), 10)
m.ball((0, -2.9, -3.5), 1.35, lambda n: grad(SC, 0.55 - 0.4 * n[1]), 12, 8, (1, 0.9, 1.25))
m.tube([(0, -2.6, -4.2), (0, -2.4, -5.3)], lambda t: 0.85 - 0.35 * t, '7C3AED', 8)
m.group(0, 0)
for s in (-1, 1):
    m.shard((s * 0.6, -3.9, -3.2), (s * 1.0, -5.6, -2.2), 0.28, 'F5E6C8', 'FFFFFF', 5)
    m.group(1, 0)
    m.ball((s * 0.72, -3.2, -4.4), 0.26, 'FDE047', 6, 4, (1, 1, 0.5))
m.group(0, 1, 'sway', at((0, 0.9, 2.6)), 14)
tail = catmull([(0, 0.6, 2.6), (0, 1.6, 4.2), (0.8, 1.3, 5.8), (1.6, 0.2, 6.4), (1.2, -0.7, 6.2)], 3)
m.tube(tail, lambda t: 0.75 * (1 - t) + 0.08, lambda t, a: grad(SC, 0.4 + 0.3 * math.cos(a)), 8)
m.group(0.4, 0, 'sway', at((0, 0.9, 2.6)), 14)
m.gem(tail[-1], 0.5, 1.4, 'C084FC', 4, rz=-60)
for s in (-1, 1):
    m.group(0, 0, 'sway', at((s * 0.9, -1.0, -0.6)), 26)
    root = (s * 0.9, -1.0, -0.6)
    tips = [(s * 4.8, -4.6, 0.2), (s * 6.0, -2.0, 0.8), (s * 5.0, 0.2, 1.2), (s * 2.8, 0.6, 0.8)]
    rows = [[lerp(root, p, t) for p in [root] + tips] for t in (0.0, 0.5, 1.0)]
    rows = [[lerp(root, p, t) for p in tips] for t in (0.15, 0.6, 1.0)]
    m.sheet(rows, [[alpha(grad([(0, '4C1D95'), (1, 'F0ABFC')], t), 225) for _ in tips] for t in (0.15, 0.6, 1.0)], 0.12, (0, 0, 1))
    m.tube([root, tips[0]], lambda t: 0.3 - 0.2 * t, '3B0764', 6)
for k in range(4):
    m.group(0, 0)
    m.shard((0, -0.2 + k * 0.1 - 1.1 + k * 0.55, -0.6 + k * 1.1), (0, -1.8 + k * 0.5, -0.2 + k * 1.2), 0.22, 'C4B5FD', 'F5F3FF', 4)

m = pet('crystal', (1.2, 1.0, 0))
m.group(0.55, 0, 'pulse')
m.shard((0, 2.8, 0), (0, -3.6, 0), 1.3, '0E7490', 'CFFAFE', 6)
for k in range(5):
    a = TAU * k / 5 + 0.3
    m.shard((0.4 * math.cos(a), 1.8, 0.4 * math.sin(a)), (2.0 * math.cos(a), -0.8 - (k % 2), 2.0 * math.sin(a)), 0.6, '155E75', 'A5F3FC', 5)
m.group(1, 0, 'pulse')
m.ball((0, -0.2, 0), 0.7, 'ECFEFF', 8, 5)
for k in range(6):
    a = TAU * k / 6
    m.group(0.8, 0, 'spin', at((0, 0, 0)), -45)
    m.gem((4.0 * math.cos(a), 0.4 * math.sin(a * 2), 4.0 * math.sin(a)), 0.45, 1.6, ('67E8F9', 'C4B5FD', 'F0ABFC')[k % 3], 6)

m = pet('seraph', (1.2, 1.2, 0))
m.group(1, 1, 'pulse')
m.ball((0, 0, 0), 1.5, lambda n: mix('FFFFFF', 'FFE9A6', 0.5 + 0.5 * n[1]), 16, 10)
m.group(0.9, 1)
m.ball((0, 0, 0), 2.3, alpha('FFE7A0', 80), 16, 10)
m.group(0.3, 1)
m.torus((0, 0, 0), 1.9, 0.18, lambda a, b: mix('B9851F', 'FFF0B8', 0.5 + 0.5 * math.cos(a - 1)), 28, 6)
for k, (ang, L) in enumerate(((-38, 4.6), (0, 5.4), (38, 4.4))):
    for s in (-1, 1):
        m.group(0.55, 0, 'sway', at((s * 1.2, 0, 0.6)), 16 + k * 4)
        d = rot((s, 0, 0), rz=s * ang)
        base = (s * 1.2, 0, 0.6)
        for f in range(5):
            tip = add(base, add(mul(d, L * (1 - 0.13 * f)), (0, -1.1 + f * 0.5, 0.25 * f)))
            m.blade([base, lerp(base, tip, 0.5), tip], lambda t: 1.3 * math.sin(min(1, t * 0.9 + 0.1) * math.pi) ** 0.7 + 0.05, 0.16, lambda t: grad([(0, 'FFF7DA'), (0.7, 'FFE08A'), (1, 'FFFFFF')], t), side=(0, 0, 1))
m.group(1, 1, 'spin', at((0, -4.2, 0)), 40)
m.torus((0, -4.2, 0), 2.2, 0.28, lambda a, b: mix('FFD24A', 'FFFBE6', 0.5 + 0.5 * math.sin(a * 3)), 30, 8)
for k in range(12):
    a = TAU * k / 12
    m.gem((2.9 * math.cos(a), -4.2, 2.9 * math.sin(a)), 0.18, 0.7, 'FFF3C4', 4, rz=90, ry=-math.degrees(a))
sparks(m, 5, 4.2, 0.8, ['FFF7D6', 'FFE08A'], 35, 0.3)

m = pet('voidling', (1.0, 1.0, 6))
m.group(0, 1)
m.ball((0, 0, 0), 2.3, lambda n: mix('05030C', '2A1050', max(0, 0.4 + 0.6 * n[1])), 18, 10)
m.group(1, 0, 'pulse')
m.ball((0, -0.1, -2.05), 1.05, lambda n: mix('F0ABFC', 'A855F7', 0.5 + 0.5 * n[1]), 14, 8, (1, 1, 0.55))
m.group(0, 0)
m.ball((0, -0.1, -2.55), 0.42, '07030F', 8, 5, (0.55, 1.25, 0.4))
for k in range(7):
    a = TAU * k / 7 + 0.4
    r0 = (1.6 * math.cos(a), 1.2, 1.6 * math.sin(a))
    m.group(0.25, 1, 'flame', at((0, 1.5, 0)), 0.18)
    pts = [(r0[0] * (1 + 0.5 * t), r0[1] + 4.6 * t, r0[2] * (1 + 0.5 * t) + 0.8 * math.sin(t * 6 + k)) for t in [i / 8 for i in range(9)]]
    m.tube(pts, lambda t: 0.5 * (1 - t) + 0.06, lambda t, b: mix('140828', 'C026D3', t ** 1.5), 6)
m.group(1, 1, 'spin', at((0, 0, 0)), -50)
m.push((0, 0, 0), rx=68, rz=14)
m.torus((0, 0, 0), 3.8, 0.16, lambda a, b: mix('7C3AED', 'F0ABFC', 0.5 + 0.5 * math.sin(a * 4)), 36, 6)
for k in range(8):
    a = TAU * k / 8
    m.gem((3.8 * math.cos(a), 0, 3.8 * math.sin(a)), 0.32, 1.1, 'E9D5FF', 4)
m.pop()
m.group(0.9, 1)
m.ball((0, 0, 0), 3.0, alpha('6B21A8', 40), 14, 8)

m = pet('phoenixling', (1.1, 1.4, 6))
FC = [(0, 'B91C1C'), (0.45, 'F97316'), (0.8, 'FDE047'), (1, 'FFFBEB')]
m.group(0.6, 1)
m.ball((0, 0, 0.3), 1.9, lambda n: grad(FC, 0.35 + 0.45 * -n[1]), 16, 10, (1, 1, 1.25))
m.ball((0, -1.7, -1.8), 1.25, lambda n: grad(FC, 0.55 - 0.35 * n[1]), 12, 8)
m.group(0.3, 0)
m.shard((0, -1.5, -2.9), (0, -1.1, -4.1), 0.35, 'B45309', 'FDE68A', 4)
eyes(m, -2.85, -1.95, 0.6, 0.26, '1A0A04')
for k in range(5):
    m.group(1, 0, 'flame', at((0, -2.6, -1.6)), 0.12)
    m.blade([(0, -2.6, -1.6 + k * 0.35), (0.15 * (k - 2), -4.0 - 0.4 * (2 - abs(k - 2)), -1.2 + k * 0.5)], lambda t: 0.6 * (1 - t) + 0.05, 0.12, lambda t: grad(FC, 0.5 + 0.5 * t), side=(1, 0, 0))
for s in (-1, 1):
    m.group(0.8, 0, 'sway', at((s * 1.4, -0.4, 0)), 22)
    for f in range(6):
        b = (s * 1.4, -0.4, 0.2 * f - 0.4)
        tip = (s * (4.6 - 0.35 * f), -2.6 + 0.85 * f, 0.9 + 0.3 * f)
        m.blade([b, lerp(b, tip, 0.5), tip], lambda t: 1.0 * math.sin(min(1, t * 0.9 + 0.1) * math.pi) ** 0.7 + 0.05, 0.14, lambda t: grad(FC, 0.3 + 0.7 * t), side=(0, 0, 1))
for k in range(5):
    m.group(1, 0, 'flame', at((0, 0.6, 2.1)), 0.16)
    a = (k - 2) * 0.35
    pts = catmull([(0, 0.6, 2.1), (math.sin(a) * 1.4, 1.6, 3.6), (math.sin(a) * 2.6, 1.4, 5.2), (math.sin(a) * 3.2, 0.2, 6.6)], 3)
    m.blade(pts, lambda t: 0.9 * math.sin(min(1, t + 0.15) * math.pi) ** 0.5 + 0.05, 0.12, lambda t: grad(FC, 0.2 + 0.8 * t), side=(0, -1, 0))
sparks(m, 5, 3.6, 1.2, ['FDE047', 'FB923C', 'FFFBEB'], 60, 0.25)

ORDER = ['wisp', 'slime', 'ghost', 'bee', 'lantern', 'drone', 'jelly', 'ufo', 'dragon', 'crystal', 'seraph', 'voidling', 'phoenixling']
