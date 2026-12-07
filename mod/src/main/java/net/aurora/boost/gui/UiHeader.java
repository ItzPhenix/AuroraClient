package net.aurora.boost.gui;

import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class UiHeader extends UiWidget {
	private final String text;

	public UiHeader(String text) {
		this.text = text;
		this.h = 16;
		this.fullWidth = true;
	}

	@Override
	public String label() {
		return text;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		if (Theme.clean) {
			g.text(Fonts.bold(), text, x + 4, y + 5, Theme.TEXT, false);
			return;
		}
		g.text(font, text.toUpperCase(java.util.Locale.ROOT), x, y + 5, Theme.TEXT_DIM, false);
		int tx = x + font.width(text.toUpperCase(java.util.Locale.ROOT)) + 6;
		if (tx < x + w) Draw.accentBar(g, tx, y + 9, x + w, y + 10, 0.35F);
	}
}
