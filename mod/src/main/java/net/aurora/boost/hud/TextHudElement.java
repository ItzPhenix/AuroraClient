package net.aurora.boost.hud;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class TextHudElement extends HudElement {
	protected static final int PAD_X = 5;
	protected static final int PAD_Y = 3;
	protected static final int LINE = 10;

	public record Line(String label, String value, int color) {
	}

	private final List<Line> lines = new ArrayList<>();
	private int width;
	private int labelWidth;

	protected TextHudElement(String id, boolean enabled, HudAnchor anchor, int x, int y) {
		super(id, enabled, anchor, x, y);
	}

	protected abstract void lines(Minecraft mc, List<Line> out, boolean preview);

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		lines.clear();
		lines(mc, lines, preview);
		if (lines.isEmpty()) return false;
		Font font = net.aurora.boost.gui.Fonts.hud();
		labelWidth = 0;
		int valueWidth = 0;
		for (Line l : lines) {
			if (!l.label.isEmpty()) labelWidth = Math.max(labelWidth, font.width(l.label) + 4);
			valueWidth = Math.max(valueWidth, font.width(l.value));
		}
		width = PAD_X * 2 + 1 + labelWidth + valueWidth;
		return true;
	}

	@Override
	public int width() {
		return width;
	}

	@Override
	public int height() {
		return PAD_Y * 2 + lines.size() * LINE - 1;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		background(g, width(), height());
		boolean shadow = AuroraConfig.get().hudTextShadow;
		int y = PAD_Y + 1;
		for (Line l : lines) {
			int x = PAD_X + 1;
			if (!l.label.isEmpty()) g.text(net.aurora.boost.gui.Fonts.hud(), l.label, x, y, Theme.TEXT_DIM, shadow);
			g.text(net.aurora.boost.gui.Fonts.hud(), l.value, x + labelWidth, y, l.color, shadow);
			y += LINE;
		}
	}

	public static void background(GuiGraphicsExtractor g, int w, int h) {
		float alpha = AuroraConfig.get().hudBackgroundOpacity / 100F;
		if (Theme.clean) {
			float r = Math.min(6, h / 2.4F);
			if (alpha > 0.01F) {
				net.aurora.boost.util.Glass.fill(g, 0, 0, w, h, r, Theme.withAlpha(Theme.frost ? 0xFFF4F7FB : Theme.mono ? 0xFF070707 : 0xFF0B1424, Math.min(0.95F, alpha * 0.8F + (Theme.frost ? 0.45F : 0.22F))));
				net.aurora.boost.util.Glass.sheen(g, 0, 0, w, h, r, Math.min(0.8F, 0.35F + alpha * 0.5F));
			}
			net.aurora.boost.util.Glass.fill(g, 2.4F, 4, 4F, h - 4, 0.8F, Theme.VIOLET);
			return;
		}
		if (alpha > 0.01F) Draw.rounded(g, 0, 0, w, h, Theme.withAlpha(0xFF0E0E16, alpha));
		g.fillGradient(0, 1, 2, h - 1, Theme.VIOLET, Theme.CYAN);
	}
}
