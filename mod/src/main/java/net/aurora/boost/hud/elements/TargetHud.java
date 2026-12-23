package net.aurora.boost.hud.elements;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class TargetHud extends HudElement {
	private static final int W = 150, H = 34;
	private LivingEntity target;
	private long seen;
	private float shown = -1;
	private long lastFrame;

	public TargetHud() {
		super("target", false, HudAnchor.BOTTOM_RIGHT, 4, 200);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		Entity e = mc.crosshairPickEntity;
		if (e instanceof LivingEntity le && le.isAlive() && !(mc.player != null && le.isInvisibleTo(mc.player))) {
			if (le != target) shown = -1;
			target = le;
			seen = System.currentTimeMillis();
		}
		if (target != null && (!target.isAlive() || target.isRemoved() || System.currentTimeMillis() - seen > 1500)) target = null;
		return target != null || preview;
	}

	@Override
	public int width() {
		return W;
	}

	@Override
	public int height() {
		return H;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, W, H);
		boolean shadow = AuroraConfig.get().hudTextShadow;
		String name = target == null ? "Zombie" : target.getDisplayName().getString();
		float hp = target == null ? 14 : target.getHealth(), max = target == null ? 20 : Math.max(1, target.getMaxHealth());
		long now = System.nanoTime();
		float step = Math.min(0.25F, (now - lastFrame) / 1e9F);
		lastFrame = now;
		shown = shown < 0 ? hp : shown + (hp - shown) * (1F - (float) Math.exp(-step * 12F));
		double dist = target == null || mc.player == null ? 3.2 : Math.sqrt(target.distanceToSqr(mc.player));
		g.text(Fonts.bold(), Fonts.bold().plainSubstrByWidth(name, W - 50), 7, 5, Theme.TEXT, shadow);
		String d = String.format(java.util.Locale.ROOT, "%.1f m", dist);
		g.text(Fonts.hud(), d, W - 6 - Fonts.hud().width(d), 5, Theme.TEXT_DIM, shadow);
		float pct = Math.max(0, Math.min(1, hp / max)), ghost = Math.max(pct, Math.min(1, shown / max));
		int bx = 7, by = 19, bw = W - 14, bh = 5;
		Glass.fill(g, bx, by, bx + bw, by + bh, 2.5F, Theme.ink(0x30));
		int col = pct > 0.5F ? Theme.GOOD : pct > 0.25F ? Theme.WARN : Theme.BAD;
		if (ghost > pct) Glass.fill(g, bx, by, bx + bw * ghost, by + bh, 2.5F, Theme.withAlpha(Theme.TEXT, 0.35F));
		if (pct > 0) Glass.fill(g, bx, by, bx + Math.max(5, bw * pct), by + bh, 2.5F, col);
		String hpTxt = String.format(java.util.Locale.ROOT, "%.1f / %.0f \u2764", hp / 2F, max / 2F);
		g.text(Fonts.hud(), hpTxt, 7, 26, Theme.TEXT_DIM, false);
	}
}
