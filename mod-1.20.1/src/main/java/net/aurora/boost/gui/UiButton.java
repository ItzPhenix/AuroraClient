package net.aurora.boost.gui;

import java.util.function.Supplier;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.aurora.boost.gfx.GuiGraphicsExtractor;

public final class UiButton extends UiWidget {
	private final Supplier<String> label;
	private final Runnable action;
	private final boolean accent;

	public UiButton(Supplier<String> label, boolean accent, Runnable action) {
		this.label = label;
		this.action = action;
		this.accent = accent;
	}

	public UiButton(String label, boolean accent, Runnable action) {
		this(() -> label, accent, action);
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		boolean hover = hovered(mx, my);
		if (accent) {
			Draw.rounded(g, x, y, x + w, y + h, Theme.VIOLET);
			Draw.accentBar(g, x + 1, y + 1, x + w - 1, y + h - 1, hover ? 1F : 0.8F);
		} else {
			Draw.rounded(g, x, y, x + w, y + h, hover ? 0xFF2E2E44 : 0xFF222234);
			if (hover) Draw.border(g, x, y, x + w, y + h, Theme.withAlpha(Theme.CYAN, 0.6F));
		}
		g.centeredText(font, label.get(), x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button != LEFT || !hovered(mx, my)) return false;
		action.run();
		return true;
	}
}
