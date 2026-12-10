package net.aurora.boost.gui.sky;

public final class SkyNoise {
	public static final int N = 1024;
	private static final int MASK = N - 1;
	private static final double SCALE = N / 32.0;
	private final float[] f5;
	private final float[] f3;

	public SkyNoise() {
		f5 = make(5, 11);
		f3 = make(3, 37);
	}

	private static float hash(int x, int y, int seed) {
		int h = x * 374761393 + y * 668265263 + seed * 1442695041;
		h = (h ^ (h >>> 13)) * 1274126177;
		h ^= h >>> 16;
		return (h & 0xFFFFFF) / 16777216f;
	}

	private static float[] make(int oct, int seed) {
		float[] out = new float[N * N];
		double amp = 0.5;
		double[] tx = new double[N];
		int[] x0 = new int[N], x1 = new int[N];
		for (int k = 0; k < oct; k++) {
			int cells = 32 << k;
			float[] lat = new float[cells * cells];
			for (int i = 0; i < lat.length; i++) lat[i] = hash(i % cells, i / cells, seed + k * 101);
			double per = cells / (double) N;
			for (int x = 0; x < N; x++) {
				double f = x * per;
				int i = (int) f;
				double t = f - i;
				tx[x] = t * t * (3 - 2 * t);
				x0[x] = i % cells;
				x1[x] = (i + 1) % cells;
			}
			for (int y = 0; y < N; y++) {
				double f = y * per;
				int i = (int) f;
				double ty = f - i;
				ty = ty * ty * (3 - 2 * ty);
				int r0 = (i % cells) * cells, r1 = ((i + 1) % cells) * cells;
				int o = y * N;
				for (int x = 0; x < N; x++) {
					double a = lat[r0 + x0[x]], b = lat[r0 + x1[x]], c = lat[r1 + x0[x]], d = lat[r1 + x1[x]];
					double t = tx[x];
					double top = a + (b - a) * t, bot = c + (d - c) * t;
					out[o + x] += (float) (amp * (top + (bot - top) * ty));
				}
			}
			amp *= 0.5;
		}
		return out;
	}

	private static double sample(float[] m, double x, double y) {
		double fx = x * SCALE, fy = y * SCALE;
		double flx = Math.floor(fx), fly = Math.floor(fy);
		double tx = fx - flx, ty = fy - fly;
		int ix = (int) (long) flx & MASK, iy = (int) (long) fly & MASK;
		int jx = (ix + 1) & MASK, jy = (iy + 1) & MASK;
		int r0 = iy * N, r1 = jy * N;
		double a = m[r0 + ix], b = m[r0 + jx], c = m[r1 + ix], d = m[r1 + jx];
		double top = a + (b - a) * tx, bot = c + (d - c) * tx;
		return top + (bot - top) * ty;
	}

	public double f5(double x, double y) {
		return sample(f5, x, y);
	}

	public double f3(double x, double y) {
		return sample(f3, x, y);
	}
}
