"""3D-Cosmetics "Drop 13" (Launcher 0.6.61 / Boost 1.31.1): Gothic-Set Blutmond (goettlich) und drei Einzelteile."""
import random
from mesh3d import *
from models3d_wings import bat, polar, spark
from models3d_hats import around, light
from models3d_pets import PET, eyes, sparks
from models3d_auras import FEET, ring, mist
from models3d_backs import Z, strap, diag
from models3d_faces import F, temples

random.seed(2037)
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


BLOOD = [(0, '1C0306'), (0.4, '4C0519'), (0.75, '9F1239'), (1, 'F43F5E')]


def rose(m, c, r, col='BE123C', nrm=(0, 0, 1)):
    """Rose aus gestaffelten Bluetenblaettern."""
    n = norm(nrm)
    u = norm(cross(n, (0, 1, 0) if abs(n[1]) < 0.9 else (1, 0, 0)))
    v = cross(n, u)
    for ring_i, (k, rr) in enumerate(((6, 1.0), (5, 0.7), (4, 0.42))):
        for j in range(k):
            a = TAU * j / k + ring_i * 0.5
            d = add(mul(u, math.cos(a)), mul(v, math.sin(a)))
            m.ball(add(c, add(mul(d, r * rr * 0.6), mul(n, ring_i * r * 0.18))), r * rr * 0.55, lambda q, col=col, i=ring_i: shade(hx(col), 0.75 + 0.15 * i), 6, 4, (1, 1, 0.5))


m = wing('vampwing', (6, 16))
armp, cv = bat(m, ('0B0B0F', '27272A'), [(0, '1C0306'), (0.45, '4C0519'), (0.8, '881337'), (1, 'BE123C')], '0B0B0F', [(0, 'FFE4E6'), (0.5, 'F43F5E'), (1, '881337')], 1.1, 'E5E7EB')
m.group(0.4, 1)
for c in cv:
    for k in range(3, 11, 2):
        m.ball(c[k], 0.28, 'F5F5F4', 5, 3)
m.group(1, 0, 'pulse')
for p in (armp[6], armp[12]):
    m.gem(add(p, (0, 0, -1.0)), 0.8, 2.0, 'E11D48', 6)
for c in ((24, -24, 6), (31, -9, 6.5), (27, 6, 6)):
    m.group(0.4, 1, 'sway', c, 25)
    rose(m, c, 1.0, 'BE123C', (0.2, 0.2, 1))

m = hat('vampcrown')
m.group(0.1, 1)
m.lathe([(4.85, -7.0), (5.2, -7.2), (5.2, -8.4), (4.95, -8.6)], lambda i, th: mix('0B0B0F', '3F3F46', light(th)), 40, 4)
for k, (p, th) in enumerate(around(8, 5.05, -8.4, 4)):
    m.group(0.1, 0)
    h = 4.6 if k % 2 == 0 else 3.0
    m.shard(p, add(p, (0, -h, 0)), 0.7, '18181B', '52525B', 4, 0.75)
    m.group(1, 0, 'pulse')
    m.gem(add(p, (math.cos(th) * 0.4, -h - 0.4, math.sin(th) * 0.4)), 0.35, 0.8, 'E11D48', 6)
for k, (p, th) in enumerate(around(8, 5.3, -7.8, 4, 0.5)):
    m.group(1, 0, 'pulse')
    m.gem(p, 0.4, 0.8, 'BE123C', 6, rx=90, ry=-math.degrees(th) - 90)

m = pet('skull', (1.1, 1.3, 6))
BN = lambda n: mix('A8A29E', 'F5F5F4', 0.5 + 0.5 * -n[1])
m.group(0.05, 1)
m.ball((0, -0.4, 0), 1.9, BN, 14, 9, (1, 0.95, 1.05))
m.ball((0, 1.1, -0.6), 1.1, BN, 10, 6, (1, 0.6, 0.9))
m.group(0, 0)
for s in (-1, 1):
    m.ball((s * 0.75, -0.4, -1.65), 0.55, '0C0A09', 8, 5, (1, 1.1, 0.4))
    m.group(1, 0, 'pulse')
    m.ball((s * 0.75, -0.35, -1.85), 0.2, 'F43F5E', 6, 4)
    m.group(0, 0)
m.shard((0, 0.5, -1.7), (0, 0.1, -1.95), 0.25, '0C0A09', '0C0A09', 3)
m.group(0.05, 1)
for k in range(5):
    m.box(-1.1 + k * 0.5, 1.4, -1.5, 0.38, 0.55, 0.3, 'FAFAF9', 0.06)
m.group(1, 1, 'flame', at((0, -2.2, 0)), 0.2)
for k in range(5):
    a = TAU * k / 5
    m.blade([(0.6 * math.cos(a), -2.0, 0.6 * math.sin(a)), (0.4 * math.cos(a), -3.4, 0.4 * math.sin(a)), (0.1 * math.cos(a), -4.8 - (k % 2), 0.1 * math.sin(a))],
            lambda t: 0.6 * (1 - t) + 0.03, 0.4, lambda t: alpha(mix('E11D48', 'FDA4AF', t), int(230 - 100 * t)), side=(math.cos(a), 0, math.sin(a)))

m = aura('bloodmoon')
mist(m, FEET - 0.05, 0, 12, lambda i, th: alpha(grad(BLOOD, 0.2 + 0.5 * (0.5 + 0.5 * math.sin(th * 3))), 210), 14, 0.6)
ring(m, -2, 11.5, 0.5, lambda a, b: mix('9F1239', 'FDA4AF', 0.5 + 0.5 * math.sin(a * 3)), 60, 10, 1, 0, (70, 0))
for k in range(24):
    t = k / 24
    a = TAU * t * 2.2
    m.group(0.5, 1, 'spin', (0, 0, 0), 25)
    m.ball((9.5 * math.cos(a), FEET - 2 - 26 * t, 9.5 * math.sin(a)), 0.45, ('BE123C', '9F1239', 'E11D48')[k % 3], 6, 4, (1.3, 0.4, 0.9))
for k in range(5):
    a = TAU * k / 5
    c = (12 * math.cos(a), 0 + 5 * (k % 2), 12 * math.sin(a))
    m.group(0, 0, 'spin', (0, 0, 0), 60)
    for s in (-1, 1):
        m.blade([c, add(c, (s * 1.0 * math.sin(a), -0.6, -s * 1.0 * math.cos(a))), add(c, (s * 2.0 * math.sin(a), 0.2, -s * 2.0 * math.cos(a)))], lambda t: 0.6 * math.sin(min(1, t + 0.2) * math.pi) + 0.05, 0.1, '0B0B0F', side=(0, 1, 0))
    m.ball(c, 0.45, '18181B', 6, 4)

m = back('coffin')
for s in (-1, 1): strap(m, s * 2.6, '18181B')
m.group(0, 1)
poly = [(-2.2, -5.5), (2.2, -5.5), (3.4, -2.0), (2.2, 6.5), (-2.2, 6.5), (-3.4, -2.0)]
m.push((0, 5.0, Z + 0.2))
m.plate(poly, 0, 3.0, '18181B', center=(0, 0), bev=0.05, edge=hx('3F2A14'))
m.pop()
m.group(0.5, 0)
m.box(-0.35, 0.8, Z + 3.2, 0.7, 6.0, 0.25, 'D4D4D8', 0.05)
m.box(-1.6, 2.4, Z + 3.2, 3.2, 0.7, 0.25, 'D4D4D8', 0.05)
m.group(1, 0, 'pulse')
m.gem((0, 2.75, Z + 3.5), 0.35, 0.7, 'E11D48', 6, rx=90)

m = face('vampfangs')
m.group(0.1, 0)
for s in (-1, 1):
    m.shard((s * 1.0, -1.9, F - 0.1), (s * 0.95, -0.7, F - 0.15), 0.32, 'FFFFFF', 'FFFFFF', 4)
m.group(0.3, 1)
m.tube(catmull([(-1.8, -2.0, F - 0.05), (0, -1.8, F - 0.15), (1.8, -2.0, F - 0.05)], 3), 0.12, '9F1239', 4)
m.group(1, 0, 'pulse')
for s in (-1, 1):
    m.ball((s * 1.7, -4.5, F - 0.1), 0.42, 'E11D48', 6, 4, (1.3, 0.7, 0.3))
m.group(0.4, 1)
m.ball((-1.5, -1.0, F - 0.05), 0.18, 'BE123C', 4, 3, (0.6, 1.6, 0.4))

m = pet('spider', (1.0, 1.4, 4))
m.group(0, 1)
m.ball((0, 0, 0.8), 1.5, lambda n: mix('0B0B0F', '27272A', 0.5 + 0.5 * -n[1]), 12, 8, (1, 0.85, 1.2))
m.ball((0, 0.1, -1.0), 0.95, '18181B', 10, 6)
m.group(1, 0)
for s in (-1, 1):
    for k in range(2):
        m.ball((s * (0.3 + 0.35 * k), -0.2 - 0.25 * k, -1.85), 0.16, 'EF4444', 5, 3)
for s in (-1, 1):
    for k in range(4):
        b = (s * 0.7, 0.2, -1.2 + k * 0.6)
        m.group(0, 1, 'sway', at(b), 8)
        m.tube([b, add(b, (s * 1.4, -1.0, (k - 1.5) * 0.4)), add(b, (s * 2.4, 1.0, (k - 1.5) * 0.7))], 0.12, '27272A', 4)
m.group(0.3, 0)
m.tube([(0, -1.2, 0.8), (0, -5.0, 0.8)], 0.03, 'E5E7EB', 3, False)

m = hat('mohawk')
m.group(0.3, 1)
for k in range(13):
    z = -4.2 + k * 0.7
    h = 3.6 + 1.4 * math.sin(k / 12 * math.pi)
    m.shard((0, -7.9, z), (0, -7.9 - h, z + 0.6), 0.7, grad([(0, 'C026D3'), (0.5, 'F43F5E'), (1, 'FACC15')], k / 12), 'FFFFFF', 4, 0.7)

m = back('rose')
for s in (-1, 1): strap(m, s * 2.6, '3F6212')
m.group(0, 1)
m.tube(catmull([(2.0, 11, Z + 1.0), (1.0, 5, Z + 1.4), (0, -1, Z + 1.6), (-1.5, -7, Z + 2.0)], 4), 0.3, '166534', 6)
m.group(0.1, 0)
for p, s in (((1.2, 5.5, Z + 1.4), 1), ((0.3, 1.0, Z + 1.5), -1)):
    m.blade([p, add(p, (s * 1.4, -0.6, 0.3)), add(p, (s * 2.4, -0.2, 0.5))], lambda t: 0.8 * math.sin(min(1, t + 0.15) * math.pi) + 0.05, 0.12, '15803D', side=(0, 0, 1))
m.group(0.25, 1)
rose(m, (-1.6, -8.2, Z + 2.2), 2.4, 'E11D48', (0.2, -0.5, 1))

GLIDE = {'vampwing': [30, 0.95, 0.3, 0.07, 6]}
ORDER_W, ORDER_H, ORDER_PET, ORDER_AURA, ORDER_BACK, ORDER_FACE = list(WINGS), list(HATS), list(PETS), list(AURAS), list(BACKS), list(FACES)
