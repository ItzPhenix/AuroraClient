package net.aurora.boost.hud.elements;

import java.util.Locale;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class HungerHud extends HudElement {
	private int food;
	private float sat;

	public HungerHud() {
		super("hunger", false, HudAnchor.TOP_RIGHT, 4, 124);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		if (mc.player == null) {
			if (!preview) return false;
			food = 17;
			sat = 4.6F;
			return true;
		}
		var fd = mc.player.getFoodData();
		food = fd.getFoodLevel();
		sat = fd.getSaturationLevel();
		return true;
	}

	@Override
	public int width() {
		return 104;
	}

	@Override
	public int height() {
		return 28;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, width(), height());
		boolean shadow = AuroraConfig.get().hudTextShadow;
		Font f = Fonts.hud();
		int col = food <= 6 ? Theme.BAD : food <= 14 ? 0xFFF59E0B : Theme.TEXT;
		g.text(f, Tr.get("hud.hunger.food", food), 6, 5, col, shadow);
		g.text(f, String.format(Locale.ROOT, "%.1f", sat), width() - 6 - f.width(String.format(Locale.ROOT, "%.1f", sat)), 5, 0xFFFDE68A, shadow);
		int bx = 6, by = 17, bw = width() - 12;
		g.fill(bx, by, bx + bw, by + 5, 0x60000000);
		g.fill(bx, by, bx + Math.round(bw * food / 20F), by + 5, 0xFFB45309);
		g.fill(bx, by, bx + Math.round(bw * Math.min(20F, sat) / 20F), by + 2, 0xFFFDE047);
	}
}
