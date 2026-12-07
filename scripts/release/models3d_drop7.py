"""3D-Cosmetics "Drop 7" (Launcher 0.6.55 / Boost 1.30.5): Steampunk-Set Zeitmagier (goettlich) und drei Einzelteile."""
import random
from mesh3d import *
from models3d_wings import feather_spine, polar, spark
from models3d_hats import around, light
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag, gear
from models3d_faces import F, temples, strap_round

random.seed(2031)
WINGS, HATS, PETS, AURAS, BACKS, FACES = {}, {}, {}, {}, {}, {}


def wing(name, flap=(7, 18)):
    m = Model('wing', True, [1.5, 4, 2.4], list(flap)); WINGS[name] = m; return m


def hat(name):
    m = Model('hat'); HATS[name] = m; return m


def pet(name, mb=(1.1, 1.5, 5)):
    m = Model('pet'); m.mb = list(mb) + list(PET); PETS[name] = m; m.push(PET); return m


def at(v):
    return add(PET, v)


def aura(name):
    m = Model('aura'); AURAS[name] = m; return m


def back(name):
    m = Model('back'); BACKS[name] = m; return m


def face(name):
    m = Model('face'); FACES[name] = m; return m


BRASS = [(0, '78350F'), (0.5, 'B45309'), (0.8, 'F59E0B'), (1, 'FDE68A')]
COPPER = [(0, '7C2D12'), (0.6, 'C2410C'), (1, 'FDBA74')]


def cog(m, c, R, teeth, th, col, sp, rx=0, ry=0, anim='roll'):
    """Zahnrad in der XY-Ebene (drehend)."""
    if rx or ry: anim = None
    m.group(0.2, 1, anim, c, sp if anim else None)
    m.push(c, rx=rx, ry=ry)
    pts = []
    n = teeth * 4
    for k in range(n):
        a = TAU * k / n
        r = R + (0.7 if (k % 4) in (1, 2) else 0)
        pts.append((r * math.cos(a), r * math.sin(a)))
    m.plate(pts, -th / 2, th, col, center=(0, 0), bev=0.05, edge=shade(hx(col), 0.6))
    m.pop()


m = wing('gearwing', (4, 9))
for i in range(9):
    t = i / 8
    p = lerp((2.2, 1.0, 2.8), (14.0, -10.0, 3.9), 1 - t)
    a = 52 - t * 114
    L = 21 - 8 * t + 3 * math.sin(t * math.pi)
    sp = feather_spine(p[0], p[1], p[2] + 0.3 + i * 0.16, a, L, 6, 0.6, 5)
    m.group(0.15, 0)
    m.blade(sp, lambda u: 2.8 if u < 0.65 else max(0.03, 2.8 * (1 - (u - 0.65) / 0.35)), 0.7, lambda u, t=t: grad(BRASS if i % 2 else COPPER, 0.3 + 0.6 * u), ridge=1.3, edge=0.7)
    m.group(0.5, 0)
    m.tube([add(x, (0, 0, -0.4)) for x in sp[1:5]], 0.12, '1C1917', 4, False)
m.group(0.1, 1)
m.tube([(1.2, 1.6, 2.5), (6.2, -4.6, 3.0), (14.4, -10.2, 3.8)], lambda t: 1.2 - 0.3 * t, lambda t, a: grad(BRASS, 0.4 + 0.4 * math.sin(a)), 10)
for c, R, n, sp in (((6.2, -4.6, 2.2), 2.4, 10, 50), ((14.4, -10.2, 3.0), 2.0, 8, -70), ((10, -14, 4.5), 1.4, 6, 90)):
    cog(m, c, R, n, 0.6, 'D97706', sp)
m.group(1, 0, 'pulse')
m.ball((6.2, -4.6, 1.6), 0.6, '67E8F9', 8, 5)

m = hat('steamhat')
m.group(0, 1)
m.lathe([(4.6, -7.9), (7.4, -8.1), (7.8, -8.6), (7.5, -9.0), (5.1, -8.9)], lambda i, th: mix('292524', '57534E', light(th)), 40, 4)
m.lathe([(5.05, -9.0), (4.85, -11.5), (5.1, -16.5), (5.2, -17.2), (0, -17.0)], lambda i, th: mix('1C1917', '44403C', light(th) ** 2), 40, 4)
m.lathe([(5.15, -9.1), (5.2, -11.0), (4.95, -11.2)], lambda i, th: mix('7C2D12', 'C2410C', light(th)), 40, 4)
m.group(0.3, 1)
for s in (-1, 1):
    m.push((s * 1.9, -10.2, -5.1), rx=90)
    m.torus((0, 0, 0), 1.25, 0.35, lambda a, b: grad(BRASS, 0.4 + 0.5 * math.sin(b)), 18, 6)
    m.pop()
    m.group(0.6, 1)
    m.ball((s * 1.9, -10.2, -5.15), 1.0, alpha('67E8F9', 170), 10, 6, (1, 1, 0.35))
    m.group(0.3, 1)
cog(m, (5.3, -13.8, 0), 1.8, 8, 0.5, 'D97706', 40, ry=90)
cog(m, (5.4, -11.6, 1.8), 1.1, 6, 0.4, 'B45309', -60, ry=90)
m.group(1, 0, 'pulse')
m.push((0, -14.0, -5.3))
m.plate([(1.3 * math.cos(TAU * k / 20), 1.3 * math.sin(TAU * k / 20)) for k in range(20)], -0.1, 0.25, 'FEF3C7')
m.pop()
m.group(0, 0, 'roll', (0, -14.0, -5.5), 60)
m.box(-0.08, -15.0, -5.55, 0.16, 1.0, 0.1, '1C1917')

m = pet('clockbot', (1.2, 1.6, 6))
m.group(0.15, 1)
m.ball((0, 0, 0), 1.9, lambda n: grad(BRASS, 0.4 + 0.5 * -n[1]), 16, 10)
m.group(0.2, 1)
m.torus((0, 0, 0), 1.95, 0.18, '78350F', 24, 5)
m.group(1, 0)
m.ball((0, -0.3, -1.75), 0.75, '67E8F9', 10, 6, (1, 1, 0.45))
m.group(0, 0)
m.ball((0, -0.3, -2.05), 0.3, '0C4A6E', 6, 4, (1, 1, 0.4))
cog(m, (1.95, 0.2, 0.2), 0.9, 6, 0.4, 'D97706', 80, ry=90)
cog(m, (-1.95, 0.2, 0.2), 0.9, 6, 0.4, 'D97706', -80, ry=90)
m.group(0.1, 1)
m.tube([(0, -1.9, 0), (0, -2.8, 0)], 0.15, '44403C', 5)
m.group(0.2, 0, 'spin', at((0, -2.9, 0)), 400)
for k in range(3):
    a = TAU * k / 3
    m.blade([(0, -2.9, 0), (1.2 * math.cos(a), -2.9, 1.2 * math.sin(a)), (2.4 * math.cos(a + 0.2), -2.9, 2.4 * math.sin(a + 0.2))], lambda t: 0.35 * math.sin(min(1, t + 0.2) * math.pi) + 0.08, 0.1, 'B45309', side=(0, 1, 0))
m.group(0.6, 1, 'flame', at((0, 1.9, 0)), 0.2)
m.ball((0, 2.4, 0.3), 0.45, alpha('E7E5E4', 150), 6, 4)
m.ball((0.3, 3.2, 0.6), 0.6, alpha('E7E5E4', 100), 6, 4)

m = aura('chrono')
mist(m, FEET - 0.05, 4, 11, lambda i, th: alpha(mix('B45309', 'FDE68A', 0.5 + 0.5 * math.sin(th * 12)), 190), 12, 0.8)
for y, R, sp in ((FEET - 1, 10.5, 30), (8, 11.0, -20)):
    ring(m, y, R, 0.25, lambda a, b: grad(BRASS, 0.5 + 0.4 * math.sin(a * 12)), 60, sp, 0.7, 0)
    for k in range(12):
        a = TAU * k / 12
        m.group(1, 0, 'spin', (0, y, 0), sp)
        L = 1.4 if k % 3 == 0 else 0.7
        m.box(R * math.cos(a) - 0.15, y - 0.15 - L, R * math.sin(a) - 0.15, 0.3, L, 0.3, 'FEF3C7')
for k in range(6):
    a = TAU * k / 6 + 0.4
    c = (12 * math.cos(a), -2 + 6 * (k % 3), 12 * math.sin(a))
    cog(m, c, 1.4 + 0.4 * (k % 2), 8, 0.4, ('D97706', 'B45309', 'C2410C')[k % 3], 60 * (1 if k % 2 else -1), ry=-math.degrees(a) - 90, anim='spin' if False else 'roll')

m = back('hourglass')
for s in (-1, 1): strap(m, s * 2.6, '44403C')
HC = (0, 5.0, Z + 3.0)
m.group(0.15, 1)
for y in (-4.6, 4.6):
    m.lathe([(0, -0.5), (3.0, -0.5), (3.0, 0.5), (0, 0.5)], lambda i, th: grad(BRASS, 0.4 + 0.4 * light(th)), 20, 2, center=(HC[0], HC[2]), mod=lambda r, yy, th, y=y: (r, yy + HC[1] + y))
for k in range(3):
    a = TAU * k / 3 + 0.5
    m.tube([(HC[0] + 2.6 * math.cos(a), HC[1] - 4.2, HC[2] + 2.6 * math.sin(a)), (HC[0] + 2.6 * math.cos(a), HC[1] + 4.2, HC[2] + 2.6 * math.sin(a))], 0.25, 'B45309', 5)
m.group(0.4, 1)
m.lathe([(0.3, -4.1), (2.1, -3.4), (2.2, -1.6), (0.4, -0.1), (0.4, 0.1), (2.2, 1.6), (2.1, 3.4), (0.3, 4.1)], alpha('E0F2FE', 90), 20, 2, center=(HC[0], HC[2]), mod=lambda r, y, th: (r, y + HC[1]), cap0=False, cap1=False)
m.group(0.5, 1, 'pulse')
m.lathe([(0, -1.6), (1.6, -1.6), (0.3, -0.2), (0, -0.1)], 'FCD34D', 16, 2, center=(HC[0], HC[2]), mod=lambda r, y, th: (r, y + HC[1] - 0.2))
m.lathe([(0, 3.9), (1.9, 3.9), (1.2, 2.6), (0, 2.2)], 'FCD34D', 16, 2, center=(HC[0], HC[2]), mod=lambda r, y, th: (r, y + HC[1]))
m.tube([(HC[0], HC[1] - 0.1, HC[2]), (HC[0], HC[1] + 2.4, HC[2])], 0.08, 'FDE68A', 4)

m = face('steamgoggles')
for s in (-1, 1):
    m.group(0.3, 1)
    m.push((s * 1.95, -4.4, F - 0.6), rx=90)
    m.lathe([(1.15, -0.9), (1.45, -0.9), (1.45, 0.4), (1.15, 0.4)], lambda i, th: grad(BRASS, 0.4 + 0.5 * light(th)), 18, 2)
    m.pop()
    m.group(0.8, 1)
    m.ball((s * 1.95, -4.4, F - 1.45), 1.15, alpha(('F97316', '22D3EE')[s > 0], 180), 12, 6, (1, 1, 0.3))
m.group(0.2, 1)
m.box(-0.6, -4.7, F - 0.6, 1.2, 0.5, 0.4, 'B45309', 0.1)
strap_round(m, -4.4, 1.1, '44403C', 4.75)
cog(m, (4.9, -4.4, -0.6), 0.8, 6, 0.3, 'D97706', 70, ry=90)

m = pet('bunny', (1.6, 2.0, 4))
W_ = lambda n: mix('FFFFFF', 'E5E7EB', 0.5 + 0.5 * n[1])
m.group(0.05, 1)
m.ball((0, 0.6, 0.6), 1.6, W_, 14, 9, (1, 0.95, 1.2))
m.ball((0, -1.2, -1.2), 1.15, W_, 12, 8)
eyes(m, -2.2, -1.4, 0.55, 0.25, '1F1F2E')
m.group(0.3, 0)
m.ball((0, -0.95, -2.35), 0.18, 'F9A8D4', 5, 3)
for s in (-1, 1):
    m.group(0.05, 1, 'sway', at((s * 0.5, -2.1, -1.0)), 14)
    m.ball((s * 0.6, -3.5, -0.8), 0.45, W_, 8, 6, (0.6, 2.4, 0.4))
    m.group(0.3, 1, 'sway', at((s * 0.5, -2.1, -1.0)), 14)
    m.ball((s * 0.6, -3.5, -1.0), 0.3, 'FBCFE8', 6, 4, (0.5, 2.0, 0.3))
m.group(0.05, 1)
m.ball((0, 0.9, 2.0), 0.55, 'FFFFFF', 8, 5)

m = hat('sombrero')
m.group(0, 1)
m.lathe([(4.7, -7.4), (10.5, -7.8), (11.0, -7.2), (10.6, -6.8), (5.2, -7.9)], lambda i, th: mix('CA8A04', 'FDE68A', light(th)), 48, 2, mod=lambda r, y, th: (r, y - (0.6 if r > 9 else 0)))
m.lathe([(5.0, -7.9), (4.6, -11.0), (3.6, -12.6), (0, -13.0)], lambda i, th: mix('CA8A04', 'FDE047', light(th)), 32, 2)
m.group(0.3, 1)
m.lathe([(5.05, -8.1), (4.85, -9.4), (4.65, -9.6)], lambda i, th: ('DC2626', '16A34A', 'F8FAFC')[int(th / TAU * 12) % 3], 36, 2)
for k in range(16):
    a = TAU * k / 16
    m.ball((10.8 * math.cos(a), -6.9, 10.8 * math.sin(a)), 0.3, ('DC2626', '16A34A')[k % 2], 5, 3)

m = face('clownnose')
m.group(0.2, 1)
m.ball((0, -2.9, F - 0.7), 0.95, lambda n: mix('DC2626', 'FCA5A5', max(0, -n[1] * 0.6 - n[2] * 0.4)), 12, 8)
m.group(0.9, 0)
m.ball((-0.35, -3.3, F - 1.5), 0.22, 'FFFFFF', 4, 3)

GLIDE = {'gearwing': [6, 1.2, 0.0, 0.0, 4]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
