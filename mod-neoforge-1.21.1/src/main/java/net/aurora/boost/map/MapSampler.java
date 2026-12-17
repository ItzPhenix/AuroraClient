package net.aurora.boost.map;

import net.aurora.boost.AuroraBoost;
import net.minecraft.client.Minecraft;
import net.aurora.boost.compat.AuroraTexture;
import net.minecraft.resources.ResourceLocation;

public final class MapSampler {
	public static int N = 192;
	public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "minimap");
	private static final int UNKNOWN = 0xFF0E1020;

	private static AuroraTexture texture;
	private static boolean ready;
	private static double lastX = Double.NaN;
	private static double lastZ;
	private static double lastPhi;
	private static double lastBpp;
	private static int lastView;
	private static boolean lastRound;
	private static int lastVersion = -1;
	private static long lastNanos;
	private static final long MIN_GAP = 1_000_000_000L / 90;

	private MapSampler() {
	}

	public static boolean ready() {
		return ready;
	}

	public static String debug() {
		if (texture == null) return "keine Textur";
		var px = texture.getPixels();
		return "mitte=" + Integer.toHexString(net.aurora.boost.compat.Img.get(px, N / 2, N / 2)) + " registriert=" + (texture != null && texture.live(TEXTURE));
	}

	public static void compose(Minecraft mc, double px, double pz, double phi, int viewPx, double blocksPerPx, boolean round, int res) {
		res = Math.max(96, Math.min(384, res));
		boolean fresh = false;
		if (res != N) {
			N = res;
			texture = null;
		}
		if (texture == null || !texture.live(TEXTURE)) {
			texture = new AuroraTexture("aurora_minimap", N, N);
			texture.register(TEXTURE);
			fresh = true;
		}
		long now = System.nanoTime();
		int ver = MapStore.version();
		if (!fresh && ready && viewPx == lastView && round == lastRound && blocksPerPx == lastBpp) {
			double texel = blocksPerPx * viewPx / (double) N;
			double moved = Math.max(Math.abs(px - lastX), Math.abs(pz - lastZ)) / texel;
			double turned = Math.abs(Math.atan2(Math.sin(phi - lastPhi), Math.cos(phi - lastPhi))) * N / 2.0;
			boolean changed = ver != lastVersion || moved > 0.3 || turned > 0.3;
			if (!changed || now - lastNanos < MIN_GAP) return;
		}
		lastX = px;
		lastZ = pz;
		lastPhi = phi;
		lastBpp = blocksPerPx;
		lastView = viewPx;
		lastRound = round;
		lastVersion = ver;
		lastNanos = now;
		double cos = Math.cos(phi);
		double sin = Math.sin(phi);
		double half = N / 2.0;
		double scale = viewPx / (double) N;
		long lastKey = Long.MIN_VALUE;
		int[] chunk = null;
		var pix = texture.getPixels();
		for (int j = 0; j < N; j++) {
			double vz = (j + 0.5 - half) * scale;
			for (int i = 0; i < N; i++) {
				double vx = (i + 0.5 - half) * scale;
				if (round) {
					double dx = i + 0.5 - half;
					double dy = j + 0.5 - half;
					if (dx * dx + dy * dy > half * half) {
						net.aurora.boost.compat.Img.set(pix, i, j, 0);
						continue;
					}
				}
				double rx = (cos * vx + sin * vz) * blocksPerPx;
				double rz = (-sin * vx + cos * vz) * blocksPerPx;
				int wx = (int) Math.floor(px + rx);
				int wz = (int) Math.floor(pz + rz);
				long key = MapStore.key(wx >> 4, wz >> 4);
				if (key != lastKey) {
					chunk = MapStore.chunk(wx >> 4, wz >> 4);
					lastKey = key;
				}
				int c = chunk == null ? 0 : chunk[((wz & 15) << 4) | (wx & 15)];
				net.aurora.boost.compat.Img.set(pix, i, j, c == 0 ? UNKNOWN : c);
			}
		}
		texture.upload();
		ready = true;
	}
}
