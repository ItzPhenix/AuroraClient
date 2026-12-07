package net.aurora.boost.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class UiWidget {
	public static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
	public static final int RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;

	public int x;
	public int y;
	public int w;
	public int h = 20;
	protected String tooltip;
	public boolean fullWidth;
	public String id;

	public String debugValue() {
		return null;
	}

	public UiWidget tooltip(String text) {
		this.tooltip = text;
		return this;
	}

	public UiWidget full() {
		this.fullWidth = true;
		return this;
	}

	public String tooltip() {
		return tooltip != null ? tooltip : truncatedLabel;
	}

	private String truncatedLabel;

	protected String fit(Font font, String text, int max) {
		if (font.width(text) <= max) {
			truncatedLabel = null;
			return text;
		}
		truncatedLabel = text;
		String ell = "…";
		int end = text.length();
		while (end > 0 && font.width(text.substring(0, end) + ell) > max) end--;
		return text.substring(0, end) + ell;
	}

	public String label() {
		return null;
	}

	protected void hoverGlow(GuiGraphicsExtractor g, boolean hover) {
		if (hover) net.aurora.boost.util.Glass.fill(g, x, y, x + w, y + h, 6, net.aurora.boost.util.Theme.ink(0x16));
	}

	public void layoutHint() {
	}

	public boolean hovered(double mx, double my) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	public abstract void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time);

	public boolean mouseClicked(double mx, double my, int button) {
		return false;
	}

	public void mouseDragged(double mx, double my) {
	}

	public void mouseReleased() {
	}
}
