package net.aurora.boost.hud.elements;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class XpHud extends HudElement {
	private static final int W = 132, GREEN = 0xFF8BE04E;
	private int level, have, need, toThirty;

	public XpHud() {
		super("xp", false, HudAnchor.BOTTOM_LEFT, 4, 96);
	}

	private static int cost(int level) {
		return level >= 30 ? 112 + (level - 30) * 9 : level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		if (mc.player == null && !preview) return false;
		level = mc.player == null ? 27 : mc.player.experienceLevel;
		float p = mc.player == null ? 0.4F : mc.player.experienceProgress;
		need = cost(level);
		have = Math.min(need, Math.round(p * need));
		toThirty = -have;
		for (int l = level; l < 30; l++) toThirty += cost(l);
		return true;
	}

	@Override
	public int width() {
		return W;
	}

	@Override
	public int height() {
		return level < 30 ? 36 : 26;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, W, height());
		boolean shadow = AuroraConfig.get().hudTextShadow;
		g.text(Fonts.bold(), Tr.get("xp.level", level), 7, 5, GREEN, shadow);
		String r = have + " / " + need;
		g.text(Fonts.hud(), r, W - 7 - Fonts.hud().width(r), 5, Theme.TEXT_DIM, shadow);
		Glass.fill(g, 7, 17, W - 7, 21, 2, Theme.ink(0x30));
		if (have > 0) Glass.fill(g, 7, 17, 7 + Math.max(4F, (W - 14) * (float) have / need), 21, 2, GREEN);
		if (level < 30) g.text(Fonts.hud(), Tr.get("xp.thirty", toThirty), 7, 25, Theme.TEXT_DIM, shadow);
	}
}
