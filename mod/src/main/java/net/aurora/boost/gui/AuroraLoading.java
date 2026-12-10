package net.aurora.boost.gui;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.aurora.boost.compat.AuroraTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

public final class AuroraLoading {
	private AuroraLoading() {
	}

	public static final Identifier TEX = Identifier.fromNamespaceAndPath(AuroraBoost.MOD_ID, "loading_atlas");
	public static final long FADE_OUT = 280L;
	public static final long FADE_IN = 220L;
	public static final long MIN_SHOW = 300L;
	private static boolean ready;
	private static final long START = System.currentTimeMillis();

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
			new AuroraTexture("aurora_loading", img).register(tm, TEX);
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
		long t = System.currentTimeMillis() - START;
		float bob = (float) Math.sin(t / 650.0) * 1.5F;
		g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, TEX, cx - logo / 2, top + Math.round(bob), 0F, 0F, logo, logo, 192, 192, 512, 256, white);
		int wy = top + logo + 10;
		g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, TEX, cx - wordW / 2, wy, 192F, 0F, wordW, wordH, 320, 64, 512, 256, white);
		g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, TEX, cx - wordW / 2, wy + wordH + 2, 192F, 64F, wordW, subH, 320, 32, 512, 256, a(0xFFA9B0D6, contentAlpha));
		int barW = Math.min(Math.round(w * 0.34F), 240);
		int barY = Math.min(h - 26, wy + wordH + subH + Math.max(18, h / 10));
		int x0 = cx - barW / 2;
		g.fill(x0, barY, x0 + barW, barY + 2, a(0x24FFFFFF, contentAlpha));
		int filled = Math.round(barW * Math.max(0F, Math.min(1F, progress)));
		int seg = Math.max(1, filled / 24);
		for (int x = 0; x < filled; x += seg) {
			int x1 = Math.min(filled, x + seg);
			g.fill(x0 + x, barY, x0 + x1, barY + 2, a(mix(0xFF8B5CF6, 0xFF22D3EE, x / (float) Math.max(1, barW)), contentAlpha));
		}
		if (filled > 0) g.fill(x0 + filled - 1, barY - 1, x0 + filled, barY + 3, a(0xCCFFFFFF, contentAlpha));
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
}
