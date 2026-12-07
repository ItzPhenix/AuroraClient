package net.aurora.boost.hud.elements;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public final class EffectsHud extends HudElement {
	private static final int ROW = 20;
	private static final String[] ROMAN = {"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};

	private record Entry(Holder<MobEffect> effect, String name, String time, int color) {
	}

	private final List<Entry> entries = new ArrayList<>();
	private int width;

	public EffectsHud() {
		super("effects", true, HudAnchor.TOP_RIGHT, 4, 54);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		entries.clear();
		if (mc.player == null) {
			if (preview) {
				entries.add(new Entry(MobEffects.SPEED, "Speed II", "1:30", Theme.TEXT));
				entries.add(new Entry(MobEffects.NIGHT_VISION, "Night Vision", "5:12", Theme.TEXT));
			}
		} else {
			for (MobEffectInstance inst : mc.player.getActiveEffects()) {
				int amp = inst.getAmplifier();
				String name = inst.getEffect().value().getDisplayName().getString() + (amp > 0 && amp < ROMAN.length ? ROMAN[amp] : amp > 0 ? " " + (amp + 1) : "");
				String time;
				int color = inst.getEffect().value().isBeneficial() ? Theme.TEXT : Theme.BAD;
				if (inst.isInfiniteDuration()) {
					time = "∞";
				} else {
					int secs = inst.getDuration() / 20;
					time = secs / 60 + ":" + String.format("%02d", secs % 60);
					if (inst.endsWithin(200)) color = Theme.WARN;
				}
				entries.add(new Entry(inst.getEffect(), name, time, color));
			}
		}
		if (entries.isEmpty()) return false;
		int tw = 0;
		for (Entry e : entries) tw = Math.max(tw, Math.max(net.aurora.boost.gui.Fonts.hud().width(e.name), net.aurora.boost.gui.Fonts.hud().width(e.time)));
		width = 5 + 18 + 4 + tw + 5;
		return true;
	}

	@Override
	public int width() {
		return width;
	}

	@Override
	public int height() {
		return entries.size() * ROW + 2;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, width(), height());
		boolean shadow = AuroraConfig.get().hudTextShadow;
		for (int i = 0; i < entries.size(); i++) {
			Entry e = entries.get(i);
			int y = 1 + i * ROW;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, net.aurora.boost.compat.Compat.mobEffectSprite(e.effect), 5, y + 1, 18, 18);
			g.text(net.aurora.boost.gui.Fonts.hud(), e.name, 5 + 18 + 4, y + 1, e.color, shadow);
			g.text(net.aurora.boost.gui.Fonts.hud(), e.time, 5 + 18 + 4, y + 10, Theme.TEXT_DIM, shadow);
		}
	}
}
