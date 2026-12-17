package net.aurora.boost.gui.sky;

public final class SkyPainter {
	public static final class Frame {
		public int bw;
		public int bh;
		public int[] px;
		public int sw;
		public int sh;
		public int[] soft;
		public float[] cloud;
		public double qx0;
		public double qy0;
		public double qdx;
		public double qdy;
		public double t;
		public double theta;
		public final double[] w = new double[4];

		public void size(int bw, int bh) {
			if (this.bw == bw && this.bh == bh && px != null) return;
			this.bw = bw;
			this.bh = bh;
			px = new int[bw * bh];
			cloud = new float[bw * bh];
			sw = Math.max(1, bw / 2);
			sh = Math.max(1, bh / 2);
			soft = new int[sw * sh];
		}

		public double cloudAt(double qx, double qy) {
			if (cloud == null) return 0;
			int x = (int) ((qx - qx0) / qdx), y = (int) ((qy - qy0) / qdy);
			if (x < 0 || y < 0 || x >= bw || y >= bh) return 0;
			return cloud[y * bw + x];
		}
	}

	private final SkyModel m;
	private final SkyNoise n;
	private double cover;
	private double[] sw0 = new double[0];
	private float[] tmpR, tmpG, tmpB;

	public SkyPainter(SkyModel m, SkyNoise n) {
		this.m = m;
		this.n = n;
	}

	static double ss(double e0, double e1, double x) {
		double t = (x - e0) / (e1 - e0);
		t = t < 0 ? 0 : t > 1 ? 1 : t;
		return t * t * (3 - 2 * t);
	}

	private static double clamp(double v) {
		return v < 0 ? 0 : v > 1 ? 1 : v;
	}

	private double dens(double px, double pz, double t) {
		double wx = t * 0.018, wz = t * 0.006;
		double ax = px + wx, az = pz + wz;
		double ox = n.f3(ax * 0.45 + t * 0.003, az * 0.45);
		double oz = n.f3(ax * 0.45 + 5.2, az * 0.45 + 1.3);
		ax += 0.28 * ox;
		az += 0.28 * oz;
		double b = n.f5(ax, az);
		double d = n.f3(ax * 4.2 + wx * 2.2 + 4.2, az * 4.2 + wz * 2.2 + 1.7);
		double v = b * 0.88 + d * 0.12;
		return clamp((v - (1 - cover)) * 4.2);
	}

	public void paint(Frame f, double t, double th, double[] w, double cover) {
		this.cover = cover;
		f.t = t;
		f.theta = th;
		System.arraycopy(w, 0, f.w, 0, 4);
		int bw = f.bw, bh = f.bh;
		double fov = SkyModel.FOV, hor = m.horizon, asp = m.aspect;
		double day = w[3] + w[2] * 0.85 + w[1] * 0.35;
		double night = w[0] + w[1] * 0.45;
		double[] s = SkyModel.body(th), mo = SkyModel.body(th - Math.PI);
		double se = s[1], me = mo[1];
		double sunUp = ss(-0.12, 0.05, se);
		double moonUp = ss(-0.05, 0.1, me) * ss(0.02, -0.12, se);
		double k1 = ss(0, 0.35, se);
		double scr = 1, scg = 0.42 + (0.96 - 0.42) * k1, scb = 0.22 + (0.88 - 0.22) * k1;
		double k2 = ss(-0.12, 0.02, se);
		scr = 0.85 + (scr - 0.85) * k2;
		scg = 0.35 + (scg - 0.35) * k2;
		scb = 0.45 + (scb - 0.45) * k2;
		double glowF = sunUp * (1 - 0.5 * ss(0.2, 0.6, se));
		double sunInt = ss(-0.16, 0.04, se);
		double lk = sunInt * (1.25 + 0.35 * ss(0.12, -0.05, se));
		double lcr = scr * lk, lcg = scg * lk, lcb = scb * lk;
		double mcr = 0.5 * 0.38 * moonUp, mcg = 0.58 * 0.38 * moonUp, mcb = 0.78 * 0.38 * moonUp;
		double sl = Math.hypot(s[0], s[2]) + 1e-4, ml = Math.hypot(mo[0], mo[2]) + 1e-4;
		double sxo = s[0] / sl * 0.09, szo = s[2] / sl * 0.09, mxo = mo[0] / ml * 0.09, mzo = mo[2] / ml * 0.09;
		double sr = 0.017, pxa = f.qdy * fov;
		double sunCosLim = Math.cos(0.12);
		double rot = t * 0.0035;
		double axx = -0.35, axy = 0.75, axz = -0.55, al = Math.sqrt(axx * axx + axy * axy + axz * axz);
		axx /= al;
		axy /= al;
		axz /= al;
		double ca = Math.cos(rot), sa = Math.sin(rot);
		double gx = 0.75, gy = -0.3, gz = 0.6, gl = Math.sqrt(gx * gx + gy * gy + gz * gz);
		gx /= gl;
		gy /= gl;
		gz /= gl;
		if (sw0.length < bw * 5) sw0 = new double[bw * 5];
		double[] col3 = new double[3], amb = new double[3];
		for (int x = 0; x < bw; x++) {
			double qx = f.qx0 + (x + 0.5) * f.qdx;
			double az = (qx - 0.5) * asp * fov;
			sw0[x * 5] = Math.sin(az);
			sw0[x * 5 + 1] = Math.cos(az);
			m.skyColor(qx, hor * 0.35, w, amb);
			double g = (amb[0] + amb[1] + amb[2]) / 3;
			sw0[x * 5 + 2] = amb[0] + (g - amb[0]) * 0.35;
			sw0[x * 5 + 3] = amb[1] + (g - amb[1]) * 0.35;
			sw0[x * 5 + 4] = amb[2] + (g - amb[2]) * 0.35;
		}
		int[] out = f.px;
		float[] cl = f.cloud;
		for (int y = 0; y < bh; y++) {
			double qy = f.qy0 + (y + 0.5) * f.qdy;
			double el = (hor - qy) * fov;
			double sinEl = Math.sin(el), cosEl = Math.cos(el);
			double fog = ss(0.004, 0.16, sinEl), cirF = fog * ss(0.03, 0.25, sinEl) * (0.4 + 0.6 * cover) * 0.32;
			int row = y * bw;
			for (int x = 0; x < bw; x++) {
				double qx = f.qx0 + (x + 0.5) * f.qdx;
				double dx = sw0[x * 5] * cosEl, dy = sinEl, dz = sw0[x * 5 + 1] * cosEl;
				m.skyColor(qx, qy, w, col3);
				double r = col3[0], g = col3[1], b = col3[2];
				double cs = Math.max(dx * s[0] + dy * s[1] + dz * s[2], 0);
				double cm = Math.max(dx * mo[0] + dy * mo[1] + dz * mo[2], 0);
				if (glowF > 0) {
					double c2 = cs * cs, c4 = c2 * c2, c6 = c4 * c2, c8 = c4 * c4, c40 = c8 * c8 * c8 * c8 * c8;
					double gk = (c6 * 0.22 + c40 * 0.25) * glowF;
					r += scr * gk;
					g += scg * gk;
					b += scb * gk;
				}
				if (moonUp > 0) {
					double c3 = cm * cm * cm, c12 = c3 * c3 * c3 * c3, c60 = c12 * c12 * c12 * c12 * c12;
					double mk = (c60 * 0.22 + c12 * 0.08 + c3 * 0.04) * moonUp;
					r += 0.55 * mk;
					g += 0.65 * mk;
					b += 0.9 * mk;
				}
				if (night > 0.01 && dy > 0) {
					double cr = (axy * dz - axz * dy), cy = (axz * dx - axx * dz), cz = (axx * dy - axy * dx);
					double dot = axx * dx + axy * dy + axz * dz;
					double rx = dx * ca + cr * sa + axx * dot * (1 - ca);
					double ry = dy * ca + cy * sa + axy * dot * (1 - ca);
					double rz = dz * ca + cz * sa + axz * dot * (1 - ca);
					double band = (rx * gx + ry * gy + rz * gz) * 3.2;
					if (band * band < 9) {
						double mw = n.f5((rx * 0.6 + ry * 0.2 + rz * 0.77) * 6, (rx * -0.3 + ry * 0.9 + rz * 0.1) * 2) * Math.exp(-band * band);
						double mk = mw * 0.10 * night;
						r += 0.55 * mk;
						g += 0.6 * mk;
						b += 0.85 * mk;
					}
				}
				if (sunUp > 0 && cs > sunCosLim) {
					double sd = Math.acos(Math.min(1, cs));
					double disc = ss(sr, sr - pxa * 1.5, sd) * sunUp;
					double gk = 1.6 * disc + Math.exp(-sd * sd / (sr * sr * 4)) * 0.55 * sunUp;
					r += scr * gk;
					g += scg * gk;
					b += scb * gk;
				}
				float cloudA = 0;
				if (dy > 0.004) {
					double tt = 0.9 / (dy + 0.045);
					double px = dx * tt * 2.4, pz = dz * tt * 2.4;
					double de = dens(px, pz, t);
					double far = Math.exp(-tt * 0.06);
					double a2 = ss(0, 0.55, de) * fog * (0.35 + 0.65 * far);
					double ci = n.f5(px * 0.55 + t * 0.006, pz * 3.2) * n.f3(px * 1.7 + t * 0.004, pz * 1.7);
					double cir = ss(0.32, 0.62, ci) * cirF;
					if (a2 > 0.002 || cir > 0.002) {
						double ar = sw0[x * 5 + 2], ag = sw0[x * 5 + 3], ab = sw0[x * 5 + 4];
						if (a2 > 0.002) {
							double lit = sunInt > 0 ? Math.exp(-Math.max(dens(px + sxo, pz + szo, t) - de * 0.45, 0) * 2.2) : Math.exp(-de * 0.55 * 2.2);
							double litm = moonUp > 0 ? Math.exp(-dens(px + mxo, pz + mzo, t) * 2.2) : 0;
							double sh = 0.92 + (0.7 - 0.92) * de;
							double shr = ar * sh * 0.92 + lcr * 0.12, shg = ag * sh * 0.95 + lcg * 0.12, shb = ab * sh * 1.04 + lcb * 0.12;
							double lir = ar * 0.42 + lcr * 0.78, lig = ag * 0.42 + lcg * 0.78, lib = ab * 0.42 + lcb * 0.78;
							double ao = 0.86 + 0.2 * n.f3(px * 7 + t * 0.03, pz * 7);
							double ccr = (shr + (lir - shr) * lit) * ao + mcr * litm * 0.8;
							double ccg = (shg + (lig - shg) * lit) * ao + mcg * litm * 0.8;
							double ccb = (shb + (lib - shb) * lit) * ao + mcb * litm * 0.8;
							double c2 = cs * cs, c4 = c2 * c2, c6 = c4 * c2;
							double cm2 = cm * cm, cm4 = cm2 * cm2, cm10 = cm4 * cm4 * cm2;
							double edge = c6 * (1 - ss(0.2, 0.9, de)) * 2.4 * sunUp + cm10 * (1 - de) * 0.7 * moonUp;
							ccr += scr * edge;
							ccg += scg * edge;
							ccb += scb * edge;
							double nk = 0.3 * (1 - day);
							ccr *= 1 - nk * 0.2;
							ccg *= 1 - nk * 0.15;
							ccb *= 1 - nk * 0.04;
							double gc = Math.min(ccg, (ccr + ccb) * 0.5);
							ccg = ccg + (gc - ccg) * (1 - w[3]);
							double cir2 = cir * (1 - a2);
							if (cir2 > 0) {
								double cik = 0.55 * sunInt;
								double cir_ = ar * 1.1 + (scr * 1.15 - ar * 1.1) * cik + mcr, cig = ag * 1.1 + (scg * 1.15 - ag * 1.1) * cik + mcg, cib = ab * 1.1 + (scb * 1.15 - ab * 1.1) * cik + mcb;
								r += (cir_ - r) * cir2;
								g += (cig - g) * cir2;
								b += (cib - b) * cir2;
							}
							r += (ccr - r) * a2;
							g += (ccg - g) * a2;
							b += (ccb - b) * a2;
						} else {
							double cik = 0.55 * sunInt;
							double cir_ = ar * 1.1 + (scr * 1.15 - ar * 1.1) * cik + mcr, cig = ag * 1.1 + (scg * 1.15 - ag * 1.1) * cik + mcg, cib = ab * 1.1 + (scb * 1.15 - ab * 1.1) * cik + mcb;
							r += (cir_ - r) * cir;
							g += (cig - g) * cir;
							b += (cib - b) * cir;
						}
						cloudA = (float) Math.max(a2, cir * 0.6);
					}
				}
				cl[row + x] = cloudA;
				out[row + x] = abgr(r, g, b);
			}
		}
		soften(f);
	}

	static int abgr(double r, double g, double b) {
		int ri = (int) (clamp(r) * 255 + 0.5), gi = (int) (clamp(g) * 255 + 0.5), bi = (int) (clamp(b) * 255 + 0.5);
		return 0xFF000000 | (bi << 16) | (gi << 8) | ri;
	}

	private void soften(Frame f) {
		int sw = f.sw, sh = f.sh, bw = f.bw;
		int n2 = sw * sh;
		if (tmpR == null || tmpR.length < n2) {
			tmpR = new float[n2];
			tmpG = new float[n2];
			tmpB = new float[n2];
		}
		for (int y = 0; y < sh; y++) {
			for (int x = 0; x < sw; x++) {
				int a = f.px[(y * 2) * bw + x * 2], b = f.px[(y * 2) * bw + Math.min(bw - 1, x * 2 + 1)];
				int c = f.px[Math.min(f.bh - 1, y * 2 + 1) * bw + x * 2], d = f.px[Math.min(f.bh - 1, y * 2 + 1) * bw + Math.min(bw - 1, x * 2 + 1)];
				int i = y * sw + x;
				tmpR[i] = ((a & 0xFF) + (b & 0xFF) + (c & 0xFF) + (d & 0xFF)) * 0.25f;
				tmpG[i] = (((a >> 8) & 0xFF) + ((b >> 8) & 0xFF) + ((c >> 8) & 0xFF) + ((d >> 8) & 0xFF)) * 0.25f;
				tmpB[i] = (((a >> 16) & 0xFF) + ((b >> 16) & 0xFF) + ((c >> 16) & 0xFF) + ((d >> 16) & 0xFF)) * 0.25f;
			}
		}
		int rad = Math.max(2, sw / 90);
		for (int pass = 0; pass < 2; pass++) {
			box(tmpR, sw, sh, rad);
			box(tmpG, sw, sh, rad);
			box(tmpB, sw, sh, rad);
		}
		for (int i = 0; i < n2; i++) f.soft[i] = abgr(tmpR[i] / 255.0, tmpG[i] / 255.0, tmpB[i] / 255.0);
	}

	public static void box(float[] a, int w, int h, int r) {
		float[] line = new float[Math.max(w, h)];
		float inv = 1f / (2 * r + 1);
		for (int y = 0; y < h; y++) {
			int o = y * w;
			float acc = 0;
			for (int i = -r; i <= r; i++) acc += a[o + Math.max(0, Math.min(w - 1, i))];
			for (int x = 0; x < w; x++) {
				line[x] = acc * inv;
				acc += a[o + Math.min(w - 1, x + r + 1)] - a[o + Math.max(0, x - r)];
			}
			System.arraycopy(line, 0, a, o, w);
		}
		for (int x = 0; x < w; x++) {
			float acc = 0;
			for (int i = -r; i <= r; i++) acc += a[Math.max(0, Math.min(h - 1, i)) * w + x];
			for (int y = 0; y < h; y++) {
				line[y] = acc * inv;
				acc += a[Math.min(h - 1, y + r + 1) * w + x] - a[Math.max(0, y - r) * w + x];
			}
			for (int y = 0; y < h; y++) a[y * w + x] = line[y];
		}
	}
}
