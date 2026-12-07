package net.aurora.boost.map;

import net.aurora.boost.AuroraBoost;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class MapFrame {
	private static final Identifier ID = Identifier.fromNamespaceAndPath(AuroraBoost.MOD_ID, "minimap_frame");
	private static DynamicTexture texture;
	private static long builtKey = -1;

	public static final float RIM = 5.5F;

	private MapFrame() {
	}

	public static void draw(GuiGraphicsExtractor g, Minecraft mc, int x, int y, int total, boolean round, double pxPerGui) {
		int d = (int) Math.max(32, Math.round(total * pxPerGui));
		long key = ((long) d << 2) | (round ? 1 : 0) | ((long) total << 40) | (Theme.clean ? 1L << 62 : 0);
		if (texture == null || key != builtKey || mc.getTextureManager().getTexture(ID) != texture) {
			build(mc, d, total, round);
			builtKey = key;
		}
		g.blit(RenderPipelines.GUI_TEXTURED, ID, x, y, 0, 0, total, total, d, d, d, d);
	}

	private static void build(Minecraft mc, int d, int totalGui, boolean round) {
		if (texture == null || texture.getPixels().getWidth() != d) {
			texture = new DynamicTexture("aurora_minimap_frame", d, d, true);
			mc.getTextureManager().register(ID, texture);
		}
		var pix = texture.getPixels();
		double s = d / (double) totalGui;
		double half = d / 2.0;
		double corner = 9.0 * s;
		double rim = RIM * s;
		double vig = 11.0 * s;
		for (int j = 0; j < d; j++) {
			for (int i = 0; i < d; i++) {
				double px = i + 0.5 - half;
				double py = j + 0.5 - half;
				double sdf;
				if (round) {
					sdf = Math.sqrt(px * px + py * py) - half;
				} else {
					double qx = Math.abs(px) - (half - corner);
					double qy = Math.abs(py) - (half - corner);
					sdf = Math.sqrt(Math.max(qx, 0) * Math.max(qx, 0) + Math.max(qy, 0) * Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - corner;
				}
				double depth = -sdf;
				double cover = clamp(depth + 0.5);
				if (cover <= 0) {
					pix.setPixel(i, j, 0);
					continue;
				}
				double dg = depth / s;
				double len = Math.max(1e-6, Math.sqrt(px * px + py * py));
				double light = 0.5 + 0.5 * (-(px + py) / (len * 1.4142));
				double ang = Math.atan2(py, px);
				float a;
				int rgb;
				if (Theme.clean) {
					double in = clamp((dg - RIM) * s + 0.5);
					double t = clamp(1.0 - (depth - rim) / vig);
					double edge = band(dg, -1, 0.7, s);
					double line = band(dg, RIM - 1.1, RIM, s);
					double ga = 0.62 + 0.3 * Math.max(edge, line);
					rgb = mix(0x16243C, 0x3C5478, light * 0.7);
					rgb = mix(rgb, 0xFFFFFF, edge * (0.25 + 0.5 * light));
					rgb = mix(rgb, Theme.VIOLET & 0xFFFFFF, line);
					rgb = mix(rgb, 0x04050A, in);
					a = (float) (ga * (1 - in) + 0.45 * t * t * in);
				} else if (dg >= RIM) {
					double t = clamp(1.0 - (depth - rim) / vig);
					a = (float) (0.55 * t * t);
					rgb = 0x04050A;
				} else {
					double grain = hash(i, j) - 0.5;
					double streak = hash((int) Math.floor(ang * 220), (int) Math.floor(dg * 1.3)) - 0.5;
					double base = 0.5 + grain * 0.22 + streak * 0.16;
					int metal = mix(0x141726, 0x2B3050, base);
					metal = mix(metal, 0x5A6296, light * 0.28 * clamp((RIM - dg) / RIM + 0.35));
					rgb = metal;
					rgb = mix(rgb, 0xFFFFFF, band(dg, 0.55, 1.35, s) * (0.10 + 0.45 * light));
					rgb = mix(rgb, 0x03040A, band(dg, -1, 0.55, s) * 0.9);
					double tt = 0.5 + 0.5 * Math.sin(ang * 1.0 + 0.9);
					int accent = Theme.lerp(Theme.VIOLET, Theme.CYAN, (float) tt) & 0xFFFFFF;
					rgb = mix(rgb, accent, band(dg, RIM - 1.75, RIM - 0.85, s) * 0.92);
					rgb = mix(rgb, 0x03040A, band(dg, RIM - 0.85, RIM + 0.1, s) * 0.95);
					a = 1F;
				}
				int alpha = Math.round(a * (float) cover * 255F);
				pix.setPixel(i, j, (alpha << 24) | (rgb & 0xFFFFFF));
			}
		}
		texture.upload();
	}

	private static double band(double v, double a, double b, double s) {
		double e = 1.0 / s;
		return clamp((v - a) / e + 0.5) * clamp((b - v) / e + 0.5);
	}

	private static double clamp(double v) {
		return v < 0 ? 0 : v > 1 ? 1 : v;
	}

	private static double hash(int x, int y) {
		int h = x * 374761393 + y * 668265263;
		h = (h ^ (h >>> 13)) * 1274126177;
		h ^= h >>> 16;
		return (h & 0xFFFF) / 65535.0;
	}

	private static int mix(int a, int b, double t) {
		t = clamp(t);
		int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int gg = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bb = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
		return (r << 16) | (gg << 8) | bb;
	}
}
