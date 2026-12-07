"""Werkzeuge fuer die 3D-Cosmetics (siehe gen_models3d.py): kleine Netz-Bibliothek ohne Abhaengigkeiten.

Einheit 1/16 Block, Modellraum wie Minecraft (x rechts, y nach UNTEN, z nach hinten).
Ein Modell besteht aus Gruppen; jede Gruppe hat Vierecke (Ecken mit eigener Farbe) und Eigenschaften:
  g  Leuchtkraft 0..1 (1 = volle Helligkeit)      s  1 = glatte Schattierung (gemittelte Normalen)
  a  Animation: spin (um Y), roll (um Z, z. B. Zahnraeder am Ruecken), sway (Pendeln um Z), bob (auf und ab), pulse (Leuchten pulsiert), flame (Zuengeln)
  p  Drehpunkt                                     w  Staerke/Tempo der Animation
Umlaufsinn: kreuz(v1-v0, v2-v0) zeigt nach INNEN (wie bei den Quadern von Minecraft); darum kuemmert sich quad().
"""
import math

TAU = math.tau


def hx(c):
    c = c.lstrip('#')
    v = [int(c[i:i + 2], 16) for i in range(0, len(c), 2)]
    return tuple(v if len(v) == 4 else v + [255])


def mix(a, b, t):
    a = hx(a) if isinstance(a, str) else a
    b = hx(b) if isinstance(b, str) else b
    t = max(0.0, min(1.0, t))
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(4))


def grad(stops, t):
    """stops = [(0, 'FF0000'), (1, '00FF00')]"""
    t = max(stops[0][0], min(stops[-1][0], t))
    for (p0, c0), (p1, c1) in zip(stops, stops[1:]):
        if t <= p1:
            return mix(c0, c1, (t - p0) / max(1e-9, p1 - p0))
    return hx(stops[-1][1])


def shade(c, k):
    c = hx(c) if isinstance(c, str) else c
    return (min(255, c[0] * k), min(255, c[1] * k), min(255, c[2] * k), c[3])


def alpha(c, a):
    c = hx(c) if isinstance(c, str) else c
    return (c[0], c[1], c[2], a)


def tok(i, k=1.0):
    """Platzhalterfarbe i (0..2) mit Helligkeit k; beim Zeichnen eingesetzt (Elytren: Farben des Umhangs). Codiert ueber die Deckkraft."""
    k = max(0.0, min(1.6, k))
    return (k * 150.0, k * 150.0, k * 150.0, 252 + i)


def add(a, b): return (a[0] + b[0], a[1] + b[1], a[2] + b[2])
def sub(a, b): return (a[0] - b[0], a[1] - b[1], a[2] - b[2])
def mul(a, k): return (a[0] * k, a[1] * k, a[2] * k)
def dot(a, b): return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
def cross(a, b): return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
def length(a): return math.sqrt(dot(a, a))
def norm(a):
    n = length(a)
    return (a[0] / n, a[1] / n, a[2] / n) if n > 1e-9 else (0, 1, 0)
def lerp(a, b, t): return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def rot(v, rx=0, ry=0, rz=0):
    x, y, z = v
    if rz: c, s = math.cos(math.radians(rz)), math.sin(math.radians(rz)); x, y = x * c - y * s, x * s + y * c
    if ry: c, s = math.cos(math.radians(ry)), math.sin(math.radians(ry)); x, z = x * c + z * s, -x * s + z * c
    if rx: c, s = math.cos(math.radians(rx)), math.sin(math.radians(rx)); y, z = y * c - z * s, y * s + z * c
    return (x, y, z)


def bez(pts, t):
    pts = list(pts)
    while len(pts) > 1:
        pts = [lerp(a, b, t) for a, b in zip(pts, pts[1:])]
    return pts[0]


def curve(pts, n):
    return [bez(pts, i / n) for i in range(n + 1)]


def catmull(pts, n):
    """Glatte Kurve durch alle Punkte."""
    out = []
    ext = [sub(mul(pts[0], 2), pts[1])] + list(pts) + [sub(mul(pts[-1], 2), pts[-2])]
    for i in range(1, len(ext) - 2):
        p0, p1, p2, p3 = ext[i - 1:i + 3]
        for k in range(n):
            t = k / n
            out.append(tuple(0.5 * (2 * p1[j] + (p2[j] - p0[j]) * t + (2 * p0[j] - 5 * p1[j] + 4 * p2[j] - p3[j]) * t * t + (3 * p1[j] - p0[j] - 3 * p2[j] + p3[j]) * t ** 3) for j in range(3)))
    out.append(pts[-1])
    return out


class Model:
    def __init__(self, slot, mirror=False, fp=None, flap=None):
        self.slot, self.mirror, self.fp, self.flap = slot, mirror, fp, flap
        self.mb = None
        self.groups = []
        self.cur = None
        self.tf = []
        self.group()

    def group(self, g=0, s=0, a=None, p=None, w=None):
        self.cur = {'g': g, 's': s, 'a': a, 'p': p, 'w': w, 'q': []}
        self.groups.append(self.cur)
        return self

    def tex(self):
        """Aktuelle Gruppe mit Bild beziehen (Farben = Helligkeit)."""
        self.cur['tex'] = 1
        return self

    def push(self, pos=(0, 0, 0), rx=0, ry=0, rz=0, scale=1):
        sc = scale if isinstance(scale, tuple) else (scale,) * 3
        self.tf.append(lambda v: add(rot((v[0] * sc[0], v[1] * sc[1], v[2] * sc[2]), rx, ry, rz), pos))
        return self

    def pop(self, n=1):
        for _ in range(n): self.tf.pop()
        return self

    def pt(self, v):
        for f in reversed(self.tf): v = f(v)
        return v

    def quad(self, vs, cs, out):
        """Viereck (oder Dreieck), Aussenseite grob in Richtung out; Farben je Ecke oder eine fuer alle."""
        if isinstance(cs, (str, tuple)): cs = [cs] * len(vs)
        cs = [hx(c) if isinstance(c, str) else c for c in cs]
        vs, cs = list(vs), list(cs)
        if len(vs) == 3: vs.append(vs[2]); cs.append(cs[2])
        o = mul(add(vs[0], add(vs[1], vs[2])), 1 / 3)
        a = [self.pt(v) for v in vs]
        n = cross(sub(a[1], a[0]), sub(a[2], a[0]))
        if length(n) < 1e-7: n = cross(sub(a[2], a[0]), sub(a[3], a[0]))
        if length(n) < 1e-7: return
        d = sub(self.pt(add(o, out)), self.pt(o))
        if dot(n, d) > 0:
            a = [a[0], a[3], a[2], a[1]] if a[3] != a[2] else [a[0], a[2], a[1], a[1]]
            cs = [cs[0], cs[3], cs[2], cs[1]] if vs[3] != vs[2] else [cs[0], cs[2], cs[1], cs[1]]
        self.cur['q'].append((a, cs))

    def box(self, x, y, z, w, h, d, c, bev=0, top=None, bottom=None):
        """Quader mit Fase; top/bottom = Farben fuer einen senkrechten Verlauf."""
        ct, cb = top or c, bottom or c
        def col(v): return mix(ct, cb, (v[1] - y) / h if h else 0)
        b = min(bev, w / 2 - 1e-3, h / 2 - 1e-3, d / 2 - 1e-3) if bev else 0
        X, Y, Z = (x, x + w), (y, y + h), (z, z + d)
        def P(ix, iy, iz, ax):
            return (X[ix] + (0 if ax == 0 else (b if ix == 0 else -b)), Y[iy] + (0 if ax == 1 else (b if iy == 0 else -b)), Z[iz] + (0 if ax == 2 else (b if iz == 0 else -b)))
        def q(vs, out): self.quad(vs, [col(v) for v in vs], out)
        for s in (0, 1):
            o = -1 if s == 0 else 1
            q([P(s, 0, 0, 0), P(s, 1, 0, 0), P(s, 1, 1, 0), P(s, 0, 1, 0)], (o, 0, 0))
            q([P(0, s, 0, 1), P(1, s, 0, 1), P(1, s, 1, 1), P(0, s, 1, 1)], (0, o, 0))
            q([P(0, 0, s, 2), P(1, 0, s, 2), P(1, 1, s, 2), P(0, 1, s, 2)], (0, 0, o))
        if b:
            for i in (0, 1):
                for j in (0, 1):
                    oi, oj = (-1, 1)[i], (-1, 1)[j]
                    q([P(i, j, 0, 0), P(i, j, 1, 0), P(i, j, 1, 1), P(i, j, 0, 1)], (oi, oj, 0))
                    q([P(i, 0, j, 0), P(i, 1, j, 0), P(i, 1, j, 2), P(i, 0, j, 2)], (oi, 0, oj))
                    q([P(0, i, j, 1), P(1, i, j, 1), P(1, i, j, 2), P(0, i, j, 2)], (0, oi, oj))
                    for k in (0, 1):
                        q([P(i, j, k, 0), P(i, j, k, 1), P(i, j, k, 2)], (oi, oj, (-1, 1)[k]))
        return self

    def lathe(self, prof, c, n=24, sq=2.0, a0=0.0, a1=TAU, mod=None, center=(0, 0), cap0=True, cap1=True):
        """Drehkoerper um Y: prof = [(radius, y)], sq = 2 Kreis, 4+ abgerundetes Quadrat (passt um den Kopf).
        c = Farbe, Liste je Profilpunkt oder f(i, winkel); mod(r, y, winkel) -> (r, y) verformt."""
        def se(th):
            if sq == 2: return 1.0
            return 1.0 / (abs(math.cos(th)) ** sq + abs(math.sin(th)) ** sq) ** (1 / sq)
        def P(i, j):
            th = a0 + (a1 - a0) * j / n
            r, y = prof[i][:2]
            if mod: r, y = mod(r, y, th)
            k = se(th)
            return (center[0] + r * k * math.cos(th), y, center[1] + r * k * math.sin(th))
        def C(i, j):
            th = a0 + (a1 - a0) * j / n
            if callable(c): return c(i, th)
            return c[i] if isinstance(c, list) else c
        for i in range(len(prof) - 1):
            (r0, y0), (r1, y1) = prof[i][:2], prof[i + 1][:2]
            for j in range(n):
                th = a0 + (a1 - a0) * (j + 0.5) / n
                dr, dy = r1 - r0, y1 - y0
                ox, oy = -dy, dr
                self.quad([P(i, j), P(i, j + 1), P(i + 1, j + 1), P(i + 1, j)], [C(i, j), C(i, j + 1), C(i + 1, j + 1), C(i + 1, j)], (ox * math.cos(th), oy, ox * math.sin(th)))
        return self

    def tube(self, pts, rad, c, n=8, cap=True, flat=1.0, up=None):
        """Schlauch entlang einer Kurve; rad = Zahl oder f(t), c = Farbe oder f(t, winkel)."""
        R = rad if callable(rad) else (lambda t: rad)
        col = c if callable(c) else (lambda t, a: c)
        m = len(pts) - 1
        tang = [norm(sub(pts[min(m, i + 1)], pts[max(0, i - 1)])) for i in range(m + 1)]
        u = norm(cross(tang[0], up or ((0, 0, 1) if abs(tang[0][2]) < 0.9 else (1, 0, 0))))
        rings = []
        for i in range(m + 1):
            u = norm(sub(u, mul(tang[i], dot(u, tang[i]))))
            v = cross(tang[i], u)
            r = R(i / m)
            rings.append([add(pts[i], add(mul(u, r * math.cos(TAU * k / n)), mul(v, r * flat * math.sin(TAU * k / n)))) for k in range(n)])
        for i in range(m):
            for k in range(n):
                k2 = (k + 1) % n
                mid = mul(add(add(rings[i][k], rings[i][k2]), add(rings[i + 1][k], rings[i + 1][k2])), 0.25)
                out = sub(mid, mul(add(pts[i], pts[i + 1]), 0.5))
                self.quad([rings[i][k], rings[i][k2], rings[i + 1][k2], rings[i + 1][k]], [col(i / m, TAU * k / n), col(i / m, TAU * k2 / n), col((i + 1) / m, TAU * k2 / n), col((i + 1) / m, TAU * k / n)], out)
        if cap:
            for i, s in ((0, -1), (m, 1)):
                if R(i / m) < 0.02: continue
                for k in range(n):
                    self.quad([pts[i], rings[i][k], rings[i][(k + 1) % n]], [col(i / m, 0)] * 3, mul(tang[i], s))
        return self

    def ball(self, c, r, col, n=10, m=6, squash=(1, 1, 1)):
        f = col if callable(col) else (lambda v: col)
        def P(i, j):
            a, b = math.pi * i / m, TAU * j / n
            return (c[0] + r * squash[0] * math.sin(a) * math.cos(b), c[1] - r * squash[1] * math.cos(a), c[2] + r * squash[2] * math.sin(a) * math.sin(b))
        for i in range(m):
            for j in range(n):
                vs = [P(i, j), P(i, j + 1), P(i + 1, j + 1), P(i + 1, j)]
                if i == 0: vs = [vs[0], vs[2], vs[3]]
                elif i == m - 1: vs = [vs[0], vs[1], vs[2]]
                o = sub(mul(add(vs[0], add(vs[1], vs[2])), 1 / 3), c)
                self.quad(vs, [f(norm(sub(v, c))) for v in vs], o)
        return self

    def torus(self, c, R, r, col, n=24, m=8, sq=2.0, tilt=0):
        pts = []
        for i in range(n):
            th = TAU * i / n
            k = 1.0 if sq == 2 else 1.0 / (abs(math.cos(th)) ** sq + abs(math.sin(th)) ** sq) ** (1 / sq)
            pts.append((c[0] + R * k * math.cos(th), c[1], c[2] + R * k * math.sin(th)))
        f = col if callable(col) else (lambda th, ph: col)
        rr = r if callable(r) else (lambda th: r)
        def P(i, j):
            th, ph = TAU * i / n, TAU * j / m
            p = pts[i % n]
            d = norm((p[0] - c[0], 0, p[2] - c[2]))
            q = rr(th)
            return add(p, add(mul(d, q * math.cos(ph)), (0, q * math.sin(ph), 0)))
        for i in range(n):
            for j in range(m):
                p = mul(add(pts[i], pts[(i + 1) % n]), 0.5)
                vs = [P(i, j), P(i, j + 1), P(i + 1, j + 1), P(i + 1, j)]
                mid = mul(add(add(vs[0], vs[1]), add(vs[2], vs[3])), 0.25)
                self.quad(vs, [f(TAU * i / n, TAU * j / m), f(TAU * i / n, TAU * (j + 1) / m), f(TAU * (i + 1) / n, TAU * (j + 1) / m), f(TAU * (i + 1) / n, TAU * j / m)], sub(mid, p))
        return self

    def gem(self, c, r, h, col, n=6, top=0.5, dark=0.55, rx=0, rz=0, ry=0):
        """Geschliffener Stein (Doppelpyramide) in Richtung Y, Facetten abwechselnd hell/dunkel."""
        self.push(c, rx=rx, ry=ry, rz=rz)
        col = hx(col) if isinstance(col, str) else col
        hi = shade(col, 1.35) if 251.5 <= col[3] <= 254.5 else mix(col, (255, 255, 255, col[3]), 0.55)
        for i in range(n):
            a, b = TAU * i / n, TAU * (i + 1) / n
            A, B = (r * math.cos(a), 0, r * math.sin(a)), (r * math.cos(b), 0, r * math.sin(b))
            k = 1.0 if i % 2 else 0.8
            o = ((A[0] + B[0]) / 2, 0, (A[2] + B[2]) / 2)
            self.quad([A, B, (0, -h * top, 0)], [shade(col, k), shade(col, k), hi], add(o, (0, -r * 0.4, 0)))
            self.quad([A, B, (0, h * (1 - top), 0)], [shade(col, k), shade(col, k), shade(col, dark)], add(o, (0, r * 0.4, 0)))
        return self.pop()

    def shard(self, a, b, r, c0, c1, n=6, mid=0.62, up=None):
        """Kristallsplitter von a (Fuss) nach b (Spitze)."""
        d = norm(sub(b, a)); L = length(sub(b, a))
        u = norm(cross(d, up or ((0, 0, 1) if abs(d[2]) < 0.9 else (1, 0, 0)))); v = cross(d, u)
        def ring(t, k): return [add(add(a, mul(d, L * t)), add(mul(u, r * k * math.cos(TAU * i / n)), mul(v, r * k * math.sin(TAU * i / n)))) for i in range(n)]
        R0, R1 = ring(0, 0.62), ring(mid, 1.0)
        cm = mix(c0, c1, mid * 0.8)
        for i in range(n):
            j = (i + 1) % n
            k = (0.78, 1.0, 1.16)[i % 3]
            o = sub(mul(add(R1[i], R1[j]), 0.5), add(a, mul(d, L * mid)))
            self.quad([R0[i], R0[j], R1[j], R1[i]], [shade(c0, k), shade(c0, k), shade(cm, k), shade(cm, k)], o)
            self.quad([R1[i], R1[j], b], [shade(cm, k), shade(cm, k), shade(c1, k)], add(o, mul(d, r * 0.5)))
            self.quad([R0[i], R0[j], a], [shade(c0, 0.6)] * 3, mul(d, -1))
        return self

    def blade(self, spine, width, thick, c, side=(0, 0, 1), ridge=1.22, edge=0.82):
        """Feder/Klinge/Blatt: Mittellinie mit Breite f(t), Rhombus-Querschnitt; c = Farbe oder f(t)."""
        W = width if callable(width) else (lambda t: width)
        T = thick if callable(thick) else (lambda t: thick)
        col = c if callable(c) else (lambda t: c)
        m = len(spine) - 1
        rows = []
        for i in range(m + 1):
            d = norm(sub(spine[min(m, i + 1)], spine[max(0, i - 1)]))
            nrm = norm(sub(side, mul(d, dot(side, d))))
            lat = cross(d, nrm)
            t = i / m
            w, h = W(t), T(t)
            rows.append((add(spine[i], mul(lat, w / 2)), add(spine[i], mul(nrm, h / 2)), add(spine[i], mul(lat, -w / 2)), sub(spine[i], mul(nrm, h / 2)), nrm, lat, t))
        for a, b in zip(rows, rows[1:]):
            ca, cb = col(a[6]), col(b[6])
            ea, eb, ra, rb = shade(ca, edge), shade(cb, edge), shade(ca, ridge), shade(cb, ridge)
            for (p, q, o) in ((0, 1, add(a[4], mul(a[5], 0.3))), (2, 1, add(a[4], mul(a[5], -0.3))), (0, 3, add(mul(a[4], -1), mul(a[5], 0.3))), (2, 3, add(mul(a[4], -1), mul(a[5], -0.3)))):
                self.quad([a[p], a[q], b[q], b[p]], [ea, ra, rb, eb], o)
        for r, s in ((rows[0], -1), (rows[-1], 1)):
            if length(sub(r[0], r[2])) > 0.05:
                d = norm(cross(r[4], r[5]))
                dd = sub(spine[1], spine[0]) if s < 0 else sub(spine[-1], spine[-2])
                self.quad([r[0], r[1], r[2], r[3]], [shade(col(r[6]), edge)] * 4, mul(dd, s))
        return self

    def sheet(self, rows, cols, thick=0.3, nrm=(0, 0, 1), both=None):
        """Duenne Flaeche aus einem Punktraster (Membran, Segel, Stoff) mit Vorder- und Rueckseite und Rand."""
        h = mul(norm(nrm), thick / 2)
        both = both or (lambda c: c)
        nr, nc = len(rows), len(rows[0])
        for i in range(nr - 1):
            for j in range(nc - 1):
                v = [rows[i][j], rows[i][j + 1], rows[i + 1][j + 1], rows[i + 1][j]]
                c = [cols[i][j], cols[i][j + 1], cols[i + 1][j + 1], cols[i + 1][j]]
                self.quad([add(p, h) for p in v], c, nrm)
                self.quad([sub(p, h) for p in v], [both(x if not isinstance(x, str) else hx(x)) for x in c], mul(nrm, -1))
        def edge(a, b, ca, cb, out): self.quad([add(a, h), add(b, h), sub(b, h), sub(a, h)], [ca, cb, cb, ca], out)
        for j in range(nc - 1):
            edge(rows[0][j], rows[0][j + 1], cols[0][j], cols[0][j + 1], sub(rows[0][j], rows[1][j]))
            edge(rows[-1][j], rows[-1][j + 1], cols[-1][j], cols[-1][j + 1], sub(rows[-1][j], rows[-2][j]))
        for i in range(nr - 1):
            edge(rows[i][0], rows[i + 1][0], cols[i][0], cols[i + 1][0], sub(rows[i][0], rows[i][1]))
            edge(rows[i][-1], rows[i + 1][-1], cols[i][-1], cols[i + 1][-1], sub(rows[i][-1], rows[i][-2]))
        return self

    def plate(self, poly, z, d, c, center=None, bev=0.0, edge=None):
        """Extrudierte Form in der XY-Ebene (sternfoermig um center): Embleme, Sterne, Schaedel. Vorderseite bei z (kleiner), Dicke d."""
        cx = center or (sum(p[0] for p in poly) / len(poly), sum(p[1] for p in poly) / len(poly))
        edge = edge or shade(c, 0.6)
        inner = [(cx[0] + (p[0] - cx[0]) * (1 - bev), cx[1] + (p[1] - cx[1]) * (1 - bev)) for p in poly]
        n = len(poly)
        for i in range(n):
            j = (i + 1) % n
            A, B, a, b = poly[i], poly[j], inner[i], inner[j]
            o = ((A[0] + B[0]) / 2 - cx[0], (A[1] + B[1]) / 2 - cx[1], 0)
            self.quad([(cx[0], cx[1], z), (a[0], a[1], z), (b[0], b[1], z)], [c] * 3, (0, 0, -1))
            zb = z + (d * 0.35 if bev else 0)
            if bev: self.quad([(a[0], a[1], z), (b[0], b[1], z), (B[0], B[1], zb), (A[0], A[1], zb)], [shade(c, 0.85)] * 4, add(mul(norm(o), 0.7), (0, 0, -1)))
            self.quad([(A[0], A[1], zb), (B[0], B[1], zb), (B[0], B[1], z + d), (A[0], A[1], z + d)], [edge] * 4, o)
            self.quad([(cx[0], cx[1], z + d), (A[0], A[1], z + d), (B[0], B[1], z + d)], [edge] * 3, (0, 0, 1))
        return self

    def export(self):
        pal, pidx, verts, cidx, vidx, groups = [], {}, [], [], {}, []
        def color(c):
            if 251.5 <= c[3] <= 254.5:
                k = '@%d%02X' % (round(c[3]) - 252, max(0, min(255, round(c[0] / 150 * 200 / 4) * 4)))
                if k not in pidx: pidx[k] = len(pal); pal.append(k)
                return pidx[k]
            k = ''.join('%02X' % max(0, min(255, round(x / 6) * 6 if i < 3 and x < 250 else round(x))) for i, x in enumerate(c))
            if k.endswith('FF'): k = k[:6]
            if k not in pidx: pidx[k] = len(pal); pal.append(k)
            return pidx[k]
        for g in self.groups:
            if not g['q']: continue
            opaque, clear = [], []
            for a, cs in g['q']:
                cc = [color(c) for c in cs]
                idx = []
                for v, c in zip(a, cc):
                    k = (round(v[0] * 50), round(v[1] * 50), round(v[2] * 50), c)
                    if k not in vidx: vidx[k] = len(cidx); verts.extend(k[:3]); cidx.append(c)
                    idx.append(vidx[k])
                (clear if any(len(pal[c]) > 6 and pal[c][0] != '@' for c in cc) else opaque).extend(idx)
            for f, t in ((opaque, 0), (clear, 1)):
                if not f: continue
                o = {'f': f}
                if t: o['t'] = 1
                if g['g']: o['g'] = g['g']
                if g.get('tex'): o['x'] = 1
                if g['s']: o['s'] = 1
                if g['a']: o['a'] = g['a']
                if g['p']: o['p'] = [round(x, 2) for x in g['p']]
                if g['w'] is not None: o['w'] = g['w']
                if g.get('gr'): o['gr'] = 2 if g.get('mist') else 1
                groups.append(o)
        out = {'slot': self.slot, 'pal': pal, 'v': verts, 'c': cidx, 'groups': groups}
        if self.mirror: out['m'] = 1
        if self.fp: out['fp'] = self.fp
        if self.flap: out['flap'] = self.flap
        if self.mb: out['mb'] = self.mb
        return out
