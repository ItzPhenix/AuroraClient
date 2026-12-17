package net.aurora.boost.gui;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.compat.AuroraTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

public final class AuroraLoading {
	private AuroraLoading() {
	}

	public static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "loading_atlas");
	public static final long FADE_OUT = 280L;
	public static final long FADE_IN = 220L;
	public static final long MIN_SHOW = 300L;
	private static boolean ready;
	private static final long START = System.nanoTime();
	private static final float[] SHOWN = new float[2];
	private static final long[] LAST = new long[2];
	public static final int OVERLAY = 0;
	public static final int LEVEL = 1;

	public static float smooth(int slot, float target) {
		long now = System.nanoTime();
		target = Math.max(0F, Math.min(1F, target));
		float cur = SHOWN[slot];
		long last = LAST[slot];
		LAST[slot] = now;
		if (last == 0L || now - last > 2_000_000_000L || target < cur - 0.25F) {
			SHOWN[slot] = target;
			return target;
		}
		double dt = Math.min(0.25, (now - last) / 1e9);
		double k = 1 - Math.exp(-dt / 0.16);
		float next = (float) (cur + (target - cur) * k);
		next = Math.max(cur, Math.min(target > cur ? target : cur, next));
		SHOWN[slot] = next;
		return next;
	}

	public static void reset(int slot) {
		LAST[slot] = 0L;
		SHOWN[slot] = 0F;
	}

	public static boolean enabled() {
		try {
			return AuroraConfig.get().auroraLoading;
		} catch (RuntimeException e) {
			return true;
		}
	}

	public static void register(TextureManager tm) {
		try (InputStream in = AuroraLoading.class.getResourceAsStream("/assets/aurora_boost/textures/gui/loading.png")) {
			if (in == null) return;
			NativeImage img = NativeImage.read(in);
			AuroraTexture.smooth("aurora_loading", img).register(tm, TEX);
			ready = true;
		} catch (Exception e) {
			AuroraBoost.LOGGER.warn("Ladebildschirm-Textur fehlt: {}", e.toString());
		}
	}

	private static int a(int color, float alpha) {
		int base = (color >>> 24) & 0xFF;
		return (Math.round(base * Math.max(0F, Math.min(1F, alpha))) << 24) | (color & 0xFFFFFF);
	}

	private static int mix(int c0, int c1, float t) {
		int r = Math.round(((c0 >> 16) & 0xFF) + (((c1 >> 16) & 0xFF) - ((c0 >> 16) & 0xFF)) * t);
		int g = Math.round(((c0 >> 8) & 0xFF) + (((c1 >> 8) & 0xFF) - ((c0 >> 8) & 0xFF)) * t);
		int b = Math.round((c0 & 0xFF) + ((c1 & 0xFF) - (c0 & 0xFF)) * t);
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	public static void draw(GuiGraphicsExtractor g, float bgAlpha, float contentAlpha, float progress) {
		try {
			TitleBackdrop.tick();
		} catch (RuntimeException e) {
			AuroraBoost.LOGGER.warn("Hauptmenue-Bild: {}", e.toString());
		}
		int w = g.guiWidth();
		int h = g.guiHeight();
		g.fillGradient(0, 0, w, h, a(0xFF0C0E1F, bgAlpha), a(0xFF05060C, bgAlpha));
		if (!ready) return;
		int gw = Math.round(w * 0.9F), gh = Math.round(h * 0.95F);
		g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, TEX, w / 2 - gw / 2, h / 2 - gh / 2 - h / 14, 384F, 96F, gw, gh, 128, 128, 512, 256, a(0x307C5CFF, bgAlpha));
		int gw2 = Math.round(w * 0.45F), gh2 = Math.round(h * 0.5F);
		g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, TEX, w / 2 - gw2 / 2 + w / 10, h / 2 - gh2 / 2, 384F, 96F, gw2, gh2, 128, 128, 512, 256, a(0x1A22D3EE, bgAlpha));
		if (contentAlpha <= 0.01F) return;
		int white = a(0xFFFFFFFF, contentAlpha);
		int logo = Math.max(28, Math.min(Math.round(h * 0.2F), Math.round(w * 0.13F)));
		int wordW = Math.round(logo * 1.55F);
		int wordH = Math.round(wordW * 64F / 320F);
		int subH = Math.round(wordW * 32F / 320F);
		int total = logo + 10 + wordH + 2 + subH;
		int top = h / 2 - total / 2 - h / 16;
		int cx = w / 2;
		double t = (System.nanoTime() - START) / 1e6;
		float bob = (float) Math.sin(t / 650.0) * 1.5F;
		g.pose().pushMatrix();
		g.pose().translate(0F, bob);
		g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, TEX, cx - logo / 2, top, 0F, 0F, logo, logo, 192, 192, 512, 256, white);
		g.pose().popMatrix();
		int wy = top + logo + 10;
		g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, TEX, cx - wordW / 2, wy, 192F, 0F, wordW, wordH, 320, 64, 512, 256, white);
		g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, TEX, cx - wordW / 2, wy + wordH + 2, 192F, 64F, wordW, subH, 320, 32, 512, 256, a(0xFFA9B0D6, contentAlpha));
		int barW = Math.min(Math.round(w * 0.34F), 240);
		int barY = Math.min(h - 26, wy + wordH + subH + Math.max(18, h / 10));
		int x0 = cx - barW / 2;
		bar(g, x0, barY, barW, Math.max(0F, Math.min(1F, progress)), contentAlpha);
		String pct = Math.round(progress * 100F) + "%";
		int dh = Math.max(7, Math.round(h * 0.022F));
		int dw = Math.round(dh * 28F / 40F);
		int px = cx - pct.length() * dw / 2;
		int py = barY + 9;
		for (int i = 0; i < pct.length(); i++) {
			char c = pct.charAt(i);
			int idx = c == '%' ? 10 : c - '0';
			if (idx < 0 || idx > 10) continue;
			g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, TEX, px + i * dw, py, idx * 28F, 200F, dw, dh, 28, 40, 512, 256, a(0xFF8E94B8, contentAlpha));
		}
	}

	private static void bar(GuiGraphicsExtractor g, int x0, int y0, int barW, float progress, float alpha) {
		double gs = net.aurora.boost.util.Glass.scale(g);
		int px0 = (int) Math.round(x0 * gs), py0 = (int) Math.round(y0 * gs);
		int pw = (int) Math.round(barW * gs), ph = Math.max(2, (int) Math.round(2 * gs));
		g.pose().pushMatrix();
		g.pose().scale((float) (1 / gs), (float) (1 / gs));
		g.fill(px0, py0, px0 + pw, py0 + ph, a(0x24FFFFFF, alpha));
		double end = pw * progress;
		int full = (int) Math.floor(end);
		int step = Math.max(2, pw / 96);
		for (int x = 0; x < full; x += step) {
			int x1 = Math.min(full, x + step);
			g.fill(px0 + x, py0, px0 + x1, py0 + ph, a(mix(0xFF8B5CF6, 0xFF22D3EE, x / (float) Math.max(1, pw)), alpha));
		}
		float frac = (float) (end - full);
		if (full < pw && frac > 0.01F) g.fill(px0 + full, py0, px0 + full + 1, py0 + ph, a(mix(0xFF8B5CF6, 0xFF22D3EE, full / (float) Math.max(1, pw)), alpha * frac));
		if (end > 1) {
			int hx = px0 + (int) Math.round(end);
			int glow = Math.max(1, (int) Math.round(gs * 0.75));
			g.fill(hx - glow, py0 - glow, hx, py0 + ph + glow, a(0xCCFFFFFF, alpha));
		}
		g.pose().popMatrix();
	}
}
