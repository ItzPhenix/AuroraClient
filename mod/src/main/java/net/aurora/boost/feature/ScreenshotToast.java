package net.aurora.boost.feature;

import java.io.File;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;

public final class ScreenshotToast {
	private static File file;
	private static long since;

	private ScreenshotToast() {
	}

	public static void push(String name) {
		if (!AuroraConfig.get().screenshotToast || name == null || name.isBlank()) return;
		File f = new File(ShotThumbs.dir(), name.trim());
		file = f;
		since = System.currentTimeMillis();

	}

	public static void render(GuiGraphicsExtractor g, Minecraft mc) {
		if (file == null) return;
		long total = AuroraConfig.get().screenshotToastSeconds * 1000L;
		long t = System.currentTimeMillis() - since;
		if (t > total) {
			file = null;
			return;
		}
		float in = Math.min(1F, t / 380F);
		float out = Math.min(1F, (total - t) / 380F);
		float k = Math.min(ease(in), ease(out));
		int cw = 150, ch = 104;
		int sw = g.guiWidth();
		int x = Math.round(sw - 8 - cw + (1F - k) * (cw + 12));
		int y = 8;
		Font font = Fonts.ui();
		if (Theme.clean) {
			Glass.shadow(g, x, y, x + cw, y + ch, 10, 10, 0x70000814);
			Glass.tile(g, x, y, x + cw, y + ch, 10, Theme.frost ? 0xF0F6F8FC : Theme.mono ? 0xF0101010 : 0xE80B1424, 0.8F);
		} else {
			Draw.rounded(g, x, y, x + cw, y + ch, Theme.BG);
		}
		g.text(font, Tr.get("shot.saved"), x + 8, y + 7, Theme.TEXT, false);
		int ix = x + 8, iy = y + 20, iw = cw - 16, ih = 66;
		double gs = mc.getWindow().getGuiScale();
		ShotThumbs.Thumb th = ShotThumbs.get(file, (int) Math.round(iw * gs), (int) Math.round(ih * gs), true);
		if (th != null) {
			g.pose().pushMatrix();
			g.pose().scale((float) (1 / gs), (float) (1 / gs));
			g.blit(RenderPipelines.GUI_TEXTURED, th.id(), (int) Math.round(ix * gs), (int) Math.round(iy * gs), 0, 0, th.w(), th.h(), th.w(), th.h(), th.w(), th.h());
			g.pose().popMatrix();
		} else {
			g.fill(ix, iy, ix + iw, iy + ih, Theme.ink(0x18));
		}
		g.text(font, Tr.ellipsize(font, file.getName(), cw - 16), x + 8, y + ch - 13, Theme.TEXT_DIM, false);
		long left = Math.max(0, total - t);
		g.fill(x + 8, y + ch - 3, x + 8 + (int) ((cw - 16) * (left / (double) total)), y + ch - 2, Theme.VIOLET);
	}

	private static float ease(float v) {
		float u = 1F - v;
		return 1F - u * u * u;
	}
}
