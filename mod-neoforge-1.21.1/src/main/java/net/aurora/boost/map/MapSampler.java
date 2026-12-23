package net.aurora.boost.map;

import java.util.Random;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.compat.AuroraTexture;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.ServerRules;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class MapSampler {
	public static int N = 192;
	public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "minimap");
	private static final int UNKNOWN = 0xFF0E1020;
	private static final int UNKNOWN_CAVE = 0xFF090A10;
	private static final int MAX_N = 512;
	private static final long MIN_GAP = 1_000_000_000L / 90;
	private static final long MIN_GAP_LARGE = 1_000_000_000L / 45;

	private static AuroraTexture texture;
	private static boolean ready;
	private static double lastX = Double.NaN;
	private static double lastZ;
	private static double lastPhi;
	private static double lastBpp;
	private static int lastView;
	private static boolean lastRound;
	private static long lastNanos;

	private static int[] grid = new int[0];
	private static int side;
	private static int gridX;
	private static int gridZ;
	private static long gridKey = Long.MIN_VALUE;
	private static int revision;
	private static int lastRevision = -1;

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

	private static long mix(long h, long v) {
		return (h ^ v) * 0x9E3779B97F4A7C15L + (h >>> 29);
	}

	private static boolean slimeSeed(Minecraft mc) {
		return AuroraConfig.get().minimapSlime && mc.getSingleplayerServer() != null && mc.level.dimension().equals(Level.OVERWORLD) && ServerRules.allowed("minimap_slime");
	}

	public static boolean slimeChunk(long seed, int cx, int cz) {
		return new Random(seed + (long) (cx * cx * 4987142) + (long) (cx * 5947611) + (long) (cz * cz) * 4392871L + (long) (cz * 389711) ^ 987234911L).nextInt(10) == 0;
	}

	private static void prepareGrid(Minecraft mc, double px, double pz, double radius, boolean lines) {
		AuroraConfig c = AuroraConfig.get();
		boolean cave = CaveMap.active();
		boolean slime = slimeSeed(mc) && !cave;
		boolean contours = c.minimapContours && !cave;
		long k = mix(MapStore.version(), MapDetail.version());
		k = mix(k, CaveMap.version());
		k = mix(k, MapTrail.version());
		k = mix(k, (cave ? 1 : 0) | (slime ? 2 : 0) | (contours ? 4 : 0) | (lines ? 8 : 0) | (c.minimapTextures ? 16 : 0));
		k = mix(k, Theme.VIOLET);
		int r = (int) Math.ceil(radius) + 2;
		int x0 = (int) Math.floor(px) - r, z0 = (int) Math.floor(pz) - r;
		int need = 2 * r + 1;
		if (k == gridKey && x0 >= gridX && z0 >= gridZ && x0 + need <= gridX + side && z0 + need <= gridZ + side && side <= need + 80) return;
		gridKey = k;
		revision++;
		int cx0 = (x0 >> 4) - 1, cz0 = (z0 >> 4) - 1;
		int count = Math.max(((x0 + need) >> 4) - cx0, ((z0 + need) >> 4) - cz0) + 2;
		gridX = cx0 << 4;
		gridZ = cz0 << 4;
		side = count << 4;
		if (grid.length < side * side) grid = new int[side * side];
		int unknown = cave ? UNKNOWN_CAVE : UNKNOWN;
		long seed = slime ? mc.getSingleplayerServer().overworld().getSeed() : 0;
		for (int j = 0; j < count; j++) {
			for (int i = 0; i < count; i++) {
				int cx = cx0 + i, cz = cz0 + j;
				long key = MapStore.key(cx, cz);
				MapDetail.Cell cell = cave ? null : MapDetail.get(key);
				int[] src = cave ? CaveMap.chunk(key) : cell != null && c.minimapTextures ? cell.color() : MapStore.chunk(cx, cz);
				boolean green = slime && slimeChunk(seed, cx, cz);
				for (int z = 0; z < 16; z++) {
					int at = ((j << 4) + z) * side + (i << 4);
					for (int x = 0; x < 16; x++) {
						int b = (z << 4) | x;
						int v = src == null || src[b] == 0 ? unknown : src[b];
						if (contours && cell != null && contour(cell.height(), x, z)) v = blend(v, 0x1A1208, 90);
						if (green) v = blend(v, 0x3CFF6A, x == 0 || z == 0 || x == 15 || z == 15 ? 150 : 56);
						if (lines && (x == 0 || z == 0)) v = blend(v, cave ? 0xFFFFFF : 0x000000, cave ? 22 : 58);
						grid[at + x] = v;
					}
				}
			}
		}
		if (c.minimapTrail) {
			int accent = Theme.VIOLET & 0xFFFFFF;
			for (long t : MapTrail.cells()) {
				int x = (int) (t >> 32) - gridX, z = (int) t - gridZ;
				if (x >= 0 && z >= 0 && x < side && z < side) grid[z * side + x] = blend(grid[z * side + x], accent, 190);
			}
		}
	}

	private static boolean contour(short[] h, int x, int z) {
		int here = Math.floorDiv(h[(z << 4) | x], 8);
		return x > 0 && Math.floorDiv(h[(z << 4) | (x - 1)], 8) != here || z > 0 && Math.floorDiv(h[((z - 1) << 4) | x], 8) != here;
	}

	private static int blend(int a, int b, int t) {
		int rb = ((a & 0xFF00FF) * (256 - t) + (b & 0xFF00FF) * t >>> 8) & 0xFF00FF;
		int g = ((a & 0x00FF00) * (256 - t) + (b & 0x00FF00) * t >>> 8) & 0x00FF00;
		return 0xFF000000 | rb | g;
	}

	private static int average(int a, int b) {
		return (a & b) + (((a ^ b) & 0xFEFEFEFE) >>> 1);
	}

	private static int sharp(double u, double v, double k) {
		double fx = u - 0.5, fz = v - 0.5;
		int ix = (int) fx, iz = (int) fz;
		double tx = (fx - ix - 0.5) * k + 0.5, tz = (fz - iz - 0.5) * k + 0.5;
		int at = iz * side + ix;
		int wx = tx <= 0 ? 0 : tx >= 1 ? 256 : (int) (tx * 256);
		int wz = tz <= 0 ? 0 : tz >= 1 ? 256 : (int) (tz * 256);
		if (wz == 256) {
			at += side;
			wz = 0;
		}
		if (wx == 256) {
			at++;
			wx = 0;
		}
		int top = wx == 0 ? grid[at] : blend(grid[at], grid[at + 1], wx);
		if (wz == 0) return top;
		return blend(top, wx == 0 ? grid[at + side] : blend(grid[at + side], grid[at + side + 1], wx), wz);
	}

	public static void compose(Minecraft mc, double px, double pz, double phi, int viewPx, double blocksPerPx, boolean round, int res) {
		res = Math.max(96, Math.min(MAX_N, res));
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
		if (!fresh && ready && now - lastNanos < (N > 384 ? MIN_GAP_LARGE : MIN_GAP)) return;
		double half = N / 2.0;
		double texel = blocksPerPx * viewPx / N;
		double reach = blocksPerPx * viewPx / 2.0 * (round ? 1.0 : 1.4143);
		prepareGrid(mc, px, pz, reach, AuroraConfig.get().minimapGrid && texel < 1.1);
		if (!fresh && ready && viewPx == lastView && round == lastRound && blocksPerPx == lastBpp && revision == lastRevision) {
			double moved = Math.max(Math.abs(px - lastX), Math.abs(pz - lastZ)) / texel;
			double turned = Math.abs(Math.atan2(Math.sin(phi - lastPhi), Math.cos(phi - lastPhi))) * half;
			if (moved <= 0.1 && turned <= 0.2) return;
		}
		lastX = px;
		lastZ = pz;
		lastPhi = phi;
		lastBpp = blocksPerPx;
		lastView = viewPx;
		lastRound = round;
		lastRevision = revision;
		lastNanos = now;
		double ux = Math.cos(phi) * texel, uz = -Math.sin(phi) * texel;
		double vx = Math.sin(phi) * texel, vz = Math.cos(phi) * texel;
		double k = 1 / texel;
		boolean wide = texel > 1.3;
		double q = 0.25;
		double ax = (ux + vx) * q, az = (uz + vz) * q, bx = (ux - vx) * q, bz = (uz - vz) * q;
		var pix = texture.getPixels();
		for (int j = 0; j < N; j++) {
			double dy = j + 0.5 - half;
			int from = 0, to = N;
			if (round) {
				double w = Math.sqrt(Math.max(0, half * half - dy * dy));
				from = Math.max(0, (int) Math.ceil(half - w - 0.5));
				to = Math.min(N, (int) Math.floor(half + w - 0.5) + 1);
				for (int i = 0; i < from; i++) net.aurora.boost.compat.Img.set(pix, i, j, 0);
				for (int i = to; i < N; i++) net.aurora.boost.compat.Img.set(pix, i, j, 0);
			}
			double x = px - gridX + (from + 0.5 - half) * ux + dy * vx;
			double z = pz - gridZ + (from + 0.5 - half) * uz + dy * vz;
			for (int i = from; i < to; i++) {
				int c;
				if (wide) c = average(average(sharp(x + ax, z + az, 1), sharp(x - ax, z - az, 1)), average(sharp(x + bx, z + bz, 1), sharp(x - bx, z - bz, 1)));
				else c = sharp(x, z, k < 1 ? 1 : k);
				net.aurora.boost.compat.Img.set(pix, i, j, c);
				x += ux;
				z += uz;
			}
		}
		texture.upload();
		ready = true;
	}
}
