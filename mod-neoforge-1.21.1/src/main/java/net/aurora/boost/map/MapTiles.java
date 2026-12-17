package net.aurora.boost.map;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.compat.AuroraTexture;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceLocation;

final class MapTiles {
	static final int T = 128;
	private static final int MAX = 480;
	private static final long BUDGET = 3_000_000L;
	private static final long STALE = 800_000_000L;
	private static final int UNKNOWN_A = 0xFF0B0D1A;
	private static final int UNKNOWN_B = 0xFF0D1020;

	private record Key(int lod, int tx, int tz) {
	}

	private static final class Tile {
		AuroraTexture tex;
		ResourceLocation id;
		int version = -1;
		long builtAt;
		boolean ready;
	}

	private static final LinkedHashMap<Key, Tile> CACHE = new LinkedHashMap<>(256, 0.75F, true);
	private static int seq;

	private MapTiles() {
	}

	static int lodFor(double pxPerBlock) {
		int l = 0;
		while (l < 6 && (1 << l) * pxPerBlock < 1.0) l++;
		return l;
	}

	static void draw(GuiGraphicsExtractor g, double cx, double cz, double zoom, int width, int height, double gs) {
		int lod = lodFor(zoom * gs);
		int span = T << lod;
		double x0 = cx - width / 2.0 / zoom, z0 = cz - height / 2.0 / zoom;
		double x1 = cx + width / 2.0 / zoom, z1 = cz + height / 2.0 / zoom;
		int tx0 = Math.floorDiv((int) Math.floor(x0), span), tz0 = Math.floorDiv((int) Math.floor(z0), span);
		int tx1 = Math.floorDiv((int) Math.floor(x1), span), tz1 = Math.floorDiv((int) Math.floor(z1), span);
		List<int[]> order = new ArrayList<>();
		for (int tz = tz0; tz <= tz1; tz++) for (int tx = tx0; tx <= tx1; tx++) order.add(new int[] {tx, tz});
		double ctx = cx / span - 0.5, ctz = cz / span - 0.5;
		order.sort((a, b) -> Double.compare(Math.hypot(a[0] - ctx, a[1] - ctz), Math.hypot(b[0] - ctx, b[1] - ctz)));
		long deadline = System.nanoTime() + BUDGET;
		int ver = MapStore.version();
		boolean built = false;
		for (int[] p : order) {
			Key k = new Key(lod, p[0], p[1]);
			Tile t = CACHE.get(k);
			long now = System.nanoTime();
			boolean missing = t == null || !t.ready;
			boolean stale = !missing && t.version != ver && now - t.builtAt > STALE;
			if ((missing || stale) && (!built || now < deadline)) {
				t = build(k, t, ver);
				built = true;
			}
			double sx = width / 2.0 + ((double) p[0] * span - cx) * zoom;
			double sz = height / 2.0 + ((double) p[1] * span - cz) * zoom;
			double size = span * zoom;
			if (t != null && t.ready) {
				blit(g, t.id, sx, sz, size, gs, 0, 0, T);
				continue;
			}
			boolean drew = false;
			for (int up = 1; up <= 3 && !drew; up++) {
				Tile pt = CACHE.get(new Key(lod + up, p[0] >> up, p[1] >> up));
				if (pt == null || !pt.ready) continue;
				int sub = T >> up;
				int mask = (1 << up) - 1;
				blit(g, pt.id, sx, sz, size, gs, (p[0] & mask) * sub, (p[1] & mask) * sub, sub);
				drew = true;
			}
		}
		trim();
	}

	private static void blit(GuiGraphicsExtractor g, ResourceLocation id, double sx, double sz, double size, double gs, int u, int v, int region) {
		double ax = Math.round(sx * gs) / gs, az = Math.round(sz * gs) / gs;
		double bx = Math.round((sx + size) * gs) / gs, bz = Math.round((sz + size) * gs) / gs;
		if (bx <= ax || bz <= az) return;
		g.pose().pushMatrix();
		g.pose().translate((float) ax, (float) az);
		g.pose().scale((float) ((bx - ax) / T), (float) ((bz - az) / T));
		g.blit(Compat.GUI_TEXTURED, id, 0, 0, u, v, T, T, region, region, T, T, 0xFFFFFFFF);
		g.pose().popMatrix();
	}

	private static Tile build(Key k, Tile t, int ver) {
		if (t == null) {
			t = new Tile();
			CACHE.put(k, t);
		}
		if (t.tex == null || !t.tex.live(t.id)) {
			t.id = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "maptile/" + (seq++));
			t.tex = new AuroraTexture("aurora_maptile", T, T);
			t.tex.register(t.id);
		}
		int texel = 1 << k.lod;
		int span = T << k.lod;
		int bx0 = k.tx * span, bz0 = k.tz * span;
		int s = Math.min(texel, 3);
		int cw = span >> 4;
		int cx0 = bx0 >> 4, cz0 = bz0 >> 4;
		int[][] grid = new int[cw * cw][];
		for (int j = 0; j < cw; j++) for (int i = 0; i < cw; i++) grid[j * cw + i] = MapStore.chunk(cx0 + i, cz0 + j);
		var px = t.tex.getPixels();
		for (int j = 0; j < T; j++) {
			for (int i = 0; i < T; i++) {
				int r = 0, gr = 0, b = 0, n = 0;
				int wx = 0, wz = 0;
				for (int sb = 0; sb < s; sb++) {
					wz = bz0 + j * texel + (sb * texel + texel / 2) / s;
					int cj = (wz >> 4) - cz0;
					for (int sa = 0; sa < s; sa++) {
						wx = bx0 + i * texel + (sa * texel + texel / 2) / s;
						int[] chunk = grid[cj * cw + ((wx >> 4) - cx0)];
						int c = chunk == null ? 0 : chunk[((wz & 15) << 4) | (wx & 15)];
						if (c == 0) continue;
						r += (c >> 16) & 255;
						gr += (c >> 8) & 255;
						b += c & 255;
						n++;
					}
				}
				int c = n == 0 ? (((wx >> 4) + (wz >> 4)) & 1) == 0 ? UNKNOWN_A : UNKNOWN_B : 0xFF000000 | (r / n << 16) | (gr / n << 8) | b / n;
				net.aurora.boost.compat.Img.set(px, i, j, c);
			}
		}
		t.tex.upload();
		t.version = ver;
		t.builtAt = System.nanoTime();
		t.ready = true;
		return t;
	}

	private static void trim() {
		if (CACHE.size() <= MAX) return;
		Iterator<Map.Entry<Key, Tile>> it = CACHE.entrySet().iterator();
		while (CACHE.size() > MAX && it.hasNext()) {
			Tile t = it.next().getValue();
			if (t.id != null) AuroraTexture.release(t.id);
			it.remove();
		}
	}

	static void clear() {
		for (Tile t : CACHE.values()) if (t.id != null) AuroraTexture.release(t.id);
		CACHE.clear();
	}
}
