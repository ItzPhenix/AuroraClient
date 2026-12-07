package net.aurora.boost.gui;

import java.util.function.Supplier;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class UiLabel extends UiWidget {
	private final Supplier<String> text;
	private final int color;
	private final boolean centered;

	public UiLabel(Supplier<String> text, int color, boolean centered) {
		this.text = text;
		this.color = color;
		this.centered = centered;
		this.h = 11;
		this.fullWidth = true;
	}

	public UiLabel(String text) {
		this(() -> text, Theme.TEXT, false);
	}

	@Override
	public void layoutHint() {
		if (!Theme.clean || centered || text.get().isEmpty()) return;
		h = Math.max(1, lines(Fonts.ui()).size()) * 11 + 8;
	}

	private java.util.List<net.minecraft.util.FormattedCharSequence> lines(Font font) {
		return font.split(net.minecraft.network.chat.Component.literal(text.get()), Math.max(40, w - 16));
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		String s = text.get();
		if (Theme.clean && !centered && !s.isEmpty()) {
			if (h < 24 && font.width(s) > w - 16 || h >= 24) {
				int ty = y + 5;
				for (var line : lines(font)) {
					if (ty + 9 > y + h) break;
					g.text(font, line, x + 8, ty, color, false);
					ty += 11;
				}
			} else {
				g.text(font, s, x + 8, y + (h - 8) / 2, color, false);
			}
			return;
		}
		if (centered) g.centeredText(font, s, x + w / 2, y + 1, color);
		else g.text(font, s, x, y + 1, color, false);
	}
}
