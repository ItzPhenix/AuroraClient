package net.aurora.boost.feature;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.compat.Compat;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HudTweaks {
	private HudTweaks() {
	}

	public static void init() {
		Compat.wrapHud(VanillaHudElements.SCOREBOARD, (g, vanilla) -> {
			AuroraConfig c = AuroraConfig.get();
			if (c.scoreboardHide) return;
			wrap(g, c.scoreboardScale, g.guiWidth(), g.guiHeight() / 2F, vanilla);
		});
		Compat.wrapHud(VanillaHudElements.BOSS_BAR, (g, vanilla) -> {
			AuroraConfig c = AuroraConfig.get();
			if (c.bossbarHide) return;
			wrap(g, c.bossbarScale, g.guiWidth() / 2F, 0F, vanilla);
		});
		Compat.wrapHud(VanillaHudElements.TITLE_AND_SUBTITLE, (g, vanilla) -> {
			AuroraConfig c = AuroraConfig.get();
			if (c.titleHide) return;
			wrap(g, c.titleScale, g.guiWidth() / 2F, g.guiHeight() / 2F, vanilla);
		});
	}

	private static void wrap(GuiGraphicsExtractor g, int percent, float ax, float ay, Runnable draw) {
		if (percent == 100) {
			draw.run();
			return;
		}
		float k = Math.max(0.3F, percent / 100F);
		g.pose().pushMatrix();
		g.pose().translate(ax, ay);
		g.pose().scale(k, k);
		g.pose().translate(-ax, -ay);
		try {
			draw.run();
		} finally {
			g.pose().popMatrix();
		}
	}
}
