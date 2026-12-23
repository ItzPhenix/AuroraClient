package net.aurora.boost.util;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.aurora.boost.AuroraBoost;
import net.minecraft.client.Minecraft;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.compat.AuroraTexture;
import net.minecraft.resources.ResourceLocation;

public final class Glass {
	public static final ResourceLocation BLUR = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "glass");
	private static final int FILL = 0, SHEEN = 1, RING = 2, SHADOW = 3, ARROW = 4, LOGO = 5, MARK = 6;
	private static final int MAX_TEXTURES = 240;

	private record Key(int kind, int a, int b, int c, int d) {
	}

	private static final class Tex {
		final ResourceLocation id;
		final AuroraTexture texture;
		final int w;
		final int h;
		long used;

		Tex(ResourceLocation id, AuroraTexture texture, int w, int h) {
			this.id = id;
			this.texture = texture;
			this.w = w;
			this.h = h;
		}
	}

	private interface Painter {
		int at(double x, double y);
	}

	private static final Map<Key, Tex> CACHE = new HashMap<>();
	private static int nextId;
	private static boolean blurWanted;

	private Glass() {
	}


	public static void blur(GuiGraphicsExtractor g) {
		if (LiquidGlass.active()) return;
		blurWanted = true;
		g.blurBeforeThisStratum();
	}

	public static boolean takeBlur() {
		boolean b = blurWanted;
		blurWanted = false;
		return b;
	}


	public static double scale(GuiGraphicsExtractor g) {
		return Math.max(0.25, Minecraft.getInstance().getWindow().getGuiScale() * Math.hypot(g.pose().m00(), g.pose().m01()));
	}

	public static void fill(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float radius, int color) {
		if (color >>> 24 == 0) return;
		double s = scale(g);
		int px = px(x0, s), py = px(y0, s), w = px(x1, s) - px, h = px(y1, s) - py;
		if (w <= 0 || h <= 0) return;
		int r = Math.min((int) Math.round(radius * s), Math.min(w, h) / 2);
		push(g, s);
		if (r < 1) {
			g.fill(px, py, px + w, py + h, color);
		} else if (w == h && w <= 64) {
			Tex t = texture(new Key(FILL, r, w, 0, 0), w, w, (x, y) -> (int) (cover(sdf(x, y, w, w, r)) * 255) << 24 | 0xFFFFFF);
			blit(g, t, px, py, w, w, 0, 0, w, w, color);
		} else {
			int d = 2 * r + 1;
			Tex t = texture(new Key(FILL, r, 0, 0, 0), d, d, (x, y) -> (int) (cover(sdf(x, y, d, d, r)) * 255) << 24 | 0xFFFFFF);
			nine(g, t, px, py, w, h, r, r, color);
		}
		g.pose().popMatrix();
	}

	public static void marker(GuiGraphicsExtractor g, float half, float inner, int rim, int color) {
		double s = scale(g);
		int d = Math.max(2, 2 * px(half, s)), c = Math.max(1, 2 * px(inner, s));
		Tex t = texture(new Key(MARK, d, c, rim, color), d, d, (x, y) -> {
			double dist = Math.hypot(x - d / 2.0, y - d / 2.0);
			double in = cover(dist - c / 2.0) * (color >>> 24) / 255.0;
			double back = cover(dist - d / 2.0) * (rim >>> 24) / 255.0 * (1 - in);
			double a = in + back;
			if (a <= 0) return 0;
			int out = (int) (a * 255) << 24;
			for (int shift = 0; shift <= 16; shift += 8) out |= (int) (((color >> shift & 255) * in + (rim >> shift & 255) * back) / a) << shift;
			return out;
		});
		push(g, s);
		blit(g, t, -d / 2, -d / 2, d, d, 0, 0, d, d, 0xFFFFFFFF);
		g.pose().popMatrix();
	}

	public static void sheen(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float radius, float strength) {
		if (Theme.mono) return;
		if (Theme.frost) strength *= 0.55F;
		double s = scale(g);
		int px = px(x0, s), py = px(y0, s), w = px(x1, s) - px, h = px(y1, s) - py;
		if (w < 3 || h < 3) return;
		int r = Math.min((int) Math.round(radius * s), Math.min(w, h) / 2);
		int rim = Math.max(1, (int) Math.round(s * 0.4));
		int d = 2 * r + 1;
		Tex t = texture(new Key(SHEEN, r, h, rim, 0), d, h, (x, y) -> {
			double depth = -sdf(x, y, d, h, r);
			double c = clamp(depth + 0.5);
			if (c <= 0) return 0;
			double v = y / h;
			double body = 0.10 * Math.pow(1 - v, 1.6) + 0.015;
			double edge = 0.40 * Math.pow(1 - v, 2.2) + 0.13 + 0.06 * Math.pow(v, 3);
			double m = clamp(rim - depth + 0.5);
			return (int) (c * (body + (edge - body) * m) * 255) << 24 | 0xFFFFFF;
		});
		push(g, s);
		three(g, t, px, py, w, h, r, Theme.withAlpha(0xFFDDE9FF, strength));
		g.pose().popMatrix();
	}

	public static void ring(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float radius, int color) {
		double s = scale(g);
		int px = px(x0, s), py = px(y0, s), w = px(x1, s) - px, h = px(y1, s) - py;
		if (w < 3 || h < 3) return;
		int rim = Math.max(1, (int) Math.round(s * 0.6));
		int r = Math.max(rim, Math.min((int) Math.round(radius * s), Math.min(w, h) / 2));
		int d = 2 * r + 1;
		Tex t = texture(new Key(RING, r, rim, 0, 0), d, d, (x, y) -> {
			double depth = -sdf(x, y, d, d, r);
			return (int) (clamp(depth + 0.5) * clamp(rim - depth + 0.5) * 255) << 24 | 0xFFFFFF;
		});
		push(g, s);
		nine(g, t, px, py, w, h, r, r, color);
		g.pose().popMatrix();
	}

	public static void shadow(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float radius, float size, int color) {
		double s = scale(g);
		int px = px(x0, s), py = px(y0, s), w = px(x1, s) - px, h = px(y1, s) - py;
		int r = Math.min((int) Math.round(radius * s), Math.min(w, h) / 2);
		int b = (int) Math.round(size * s);
		if (w < 3 || h < 3 || b < 1) return;
		int k = r + b;
		int d = 2 * k + 1;
		Tex t = texture(new Key(SHADOW, r, b, 0, 0), d, d, (x, y) -> {
			double q = sdf(x - b, y - b, 2 * r + 1, 2 * r + 1, r);
			double f = clamp(1 - Math.max(0, q) / b);
			return (int) (clamp(q + 0.5) * f * f * f * 255) << 24 | 0xFFFFFF;
		});
		push(g, s);
		nine(g, t, px - b, py - b, w + 2 * b, h + 2 * b, k, k, color);
		g.pose().popMatrix();
	}

	public static void panel(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float radius) {
		if (Theme.mono) {
			shadow(g, x0, y0, x1, y1, radius, 10, 0x90000000);
			fill(g, x0, y0, x1, y1, radius, 0xF4090909);
			ring(g, x0, y0, x1, y1, radius, 0x2EFFFFFF);
			return;
		}
		if (Theme.frost) {
			shadow(g, x0, y0, x1, y1, radius, 16, 0x40101828);
			fill(g, x0, y0, x1, y1, radius, 0xD6F5F7FB);
			sheen(g, x0, y0, x1, y1, radius, 0.9F);
			ring(g, x0, y0, x1, y1, radius, 0x80FFFFFF);
			return;
		}
		if (LiquidGlass.active()) {
			LiquidGlass.card(g, x0, y0, x1, y1, radius, 0xB40A1322);
			return;
		}
		shadow(g, x0, y0, x1, y1, radius, 14, 0x70000814);
		fill(g, x0, y0, x1, y1, radius, 0xA80A1322);
		sheen(g, x0, y0, x1, y1, radius, 0.8F);
	}

	public static void tile(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float radius, int tint, float strength) {
		fill(g, x0, y0, x1, y1, radius, tint);
		if (Theme.mono) {
			ring(g, x0, y0, x1, y1, radius, 0x1FFFFFFF);
			return;
		}
		sheen(g, x0, y0, x1, y1, radius, strength);
		if (Theme.frost) ring(g, x0, y0, x1, y1, radius, 0x12000814);
	}

	public static void arrow(GuiGraphicsExtractor g, double x, double y, double ang, double tip, double back, double halfWidth, int fill, int outline) {
		double s = scale(g);
		int steps = 128;
		int dir = Math.floorMod((int) Math.round(ang / (Math.PI * 2) * steps), steps);
		double qa = dir * Math.PI * 2 / steps;
		double cos = Math.cos(qa), sin = Math.sin(qa);
		int half = (int) Math.ceil((Math.max(tip, Math.abs(back)) + halfWidth + 3) * s);
		int shape = (int) Math.round(tip * 10) * 1_000_000 + (int) Math.round(-back * 10) * 1000 + (int) Math.round(halfWidth * 10);
		push(g, s);
		for (int pass = 0; pass < 2; pass++) {
			double grow = pass == 0 ? 1.2 : 0;
			Tex t = texture(new Key(ARROW, dir, (int) Math.round(s * 100), shape, pass), 2 * half, 2 * half, (px, py) -> {
				int hit = 0;
				for (int i = 0; i < 16; i++) {
					double ax = (px - half + (i % 4) / 4.0 - 0.375) / s, ay = (py - half + (i / 4) / 4.0 - 0.375) / s;
					double lx = ax * cos + ay * sin, ly = -ax * sin + ay * cos;
					double t1 = tip + grow * 1.6, b1 = back - grow;
					if (lx <= t1 && lx >= b1 && Math.abs(ly) <= (t1 - lx) / (t1 - b1) * (halfWidth + grow * 1.3)) hit++;
				}
				return (hit * 255 / 16) << 24 | 0xFFFFFF;
			});
			blit(g, t, (int) Math.round(x * s) - half, (int) Math.round(y * s) - half, t.w, t.h, 0, 0, t.w, t.h, pass == 0 ? outline : fill);
		}
		g.pose().popMatrix();
	}

	private static NativeImage logo;

	public static void logo(GuiGraphicsExtractor g, float x, float y, float size) {
		double s = scale(g);
		int d = (int) Math.round(size * s);
		if (logo == null) {
			try (InputStream in = Glass.class.getResourceAsStream("/assets/aurora_boost/textures/gui/logo_hd.png")) {
				logo = NativeImage.read(in);
			} catch (IOException | RuntimeException e) {
				AuroraBoost.LOGGER.warn("Logo nicht lesbar: {}", e.toString());
				logo = new NativeImage(1, 1, true);
			}
		}
		Tex t = texture(new Key(LOGO, d, 0, 0, 0), d, d, (px, py) -> sample(logo, (px - 0.5) / d, (py - 0.5) / d, 1.0 / d));
		push(g, s);
		blit(g, t, px(x, s), px(y, s), d, d, 0, 0, d, d, 0xFFFFFFFF);
		g.pose().popMatrix();
	}

	private static int sample(NativeImage img, double u, double v, double step) {
		int n = 6;
		double a = 0, r = 0, gr = 0, b = 0;
		for (int j = 0; j < n; j++) {
			for (int i = 0; i < n; i++) {
				int ix = Math.min(img.getWidth() - 1, (int) ((u + step * (i + 0.5) / n) * img.getWidth()));
				int iy = Math.min(img.getHeight() - 1, (int) ((v + step * (j + 0.5) / n) * img.getHeight()));
				int c = net.aurora.boost.compat.Img.get(img, ix, iy);
				double al = c >>> 24;
				a += al;
				r += (c >> 16 & 255) * al;
				gr += (c >> 8 & 255) * al;
				b += (c & 255) * al;
			}
		}
		if (a < 1) return 0;
		return (int) (a / (n * n)) << 24 | (int) (r / a) << 16 | (int) (gr / a) << 8 | (int) (b / a);
	}


	private static int px(float v, double s) {
		return (int) Math.round(v * s);
	}

	private static void push(GuiGraphicsExtractor g, double s) {
		g.pose().pushMatrix();
		g.pose().scale((float) (1 / s), (float) (1 / s));
	}

	private static double clamp(double v) {
		return v < 0 ? 0 : v > 1 ? 1 : v;
	}

	private static double cover(double sdf) {
		return clamp(0.5 - sdf);
	}

	private static double sdf(double x, double y, double w, double h, double r) {
		double qx = Math.abs(x - w / 2) - (w / 2 - r);
		double qy = Math.abs(y - h / 2) - (h / 2 - r);
		return Math.sqrt(Math.max(qx, 0) * Math.max(qx, 0) + Math.max(qy, 0) * Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - r;
	}

	private static void nine(GuiGraphicsExtractor g, Tex t, int x, int y, int w, int h, int cx, int cy, int color) {
		int mw = w - 2 * cx, mh = h - 2 * cy;
		int[] xs = {x, x + cx, x + w - cx}, ws = {cx, mw, cx}, us = {0, cx, t.w - cx}, uw = {cx, t.w - 2 * cx, cx};
		int[] ys = {y, y + cy, y + h - cy}, hs = {cy, mh, cy}, vs = {0, cy, t.h - cy}, vh = {cy, t.h - 2 * cy, cy};
		for (int j = 0; j < 3; j++) {
			for (int i = 0; i < 3; i++) {
				if (ws[i] > 0 && hs[j] > 0) blit(g, t, xs[i], ys[j], ws[i], hs[j], us[i], vs[j], uw[i], vh[j], color);
			}
		}
	}

	private static void three(GuiGraphicsExtractor g, Tex t, int x, int y, int w, int h, int cx, int color) {
		if (cx > 0) {
			blit(g, t, x, y, cx, h, 0, 0, cx, h, color);
			blit(g, t, x + w - cx, y, cx, h, t.w - cx, 0, cx, h, color);
		}
		if (w > 2 * cx) blit(g, t, x + cx, y, w - 2 * cx, h, cx, 0, t.w - 2 * cx, h, color);
	}

	private static void blit(GuiGraphicsExtractor g, Tex t, int x, int y, int w, int h, int u, int v, int uw, int vh, int color) {
		g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, t.id, x, y, u, v, w, h, uw, vh, t.w, t.h, color);
	}

	private static Tex texture(Key key, int w, int h, Painter p) {
		Minecraft mc = Minecraft.getInstance();
		Tex t = CACHE.get(key);
		long now = System.currentTimeMillis();
		if (t == null || !t.texture.live(t.id)) {
			if (CACHE.size() >= MAX_TEXTURES) evict(mc, now);
			AuroraTexture tex = new AuroraTexture("aurora_glass", w, h);
			NativeImage img = tex.getPixels();
			for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) net.aurora.boost.compat.Img.set(img, x, y, p.at(x + 0.5, y + 0.5));
			tex.upload();
			t = new Tex(ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "glass/" + nextId++), tex, w, h);
			tex.register(t.id);
			CACHE.put(key, t);
		}
		t.used = now;
		return t;
	}

	private static void evict(Minecraft mc, long now) {
		for (Iterator<Tex> it = CACHE.values().iterator(); it.hasNext();) {
			Tex t = it.next();
			if (now - t.used < 5000) continue;
			AuroraTexture.release(t.id);
			it.remove();
		}
	}
}
