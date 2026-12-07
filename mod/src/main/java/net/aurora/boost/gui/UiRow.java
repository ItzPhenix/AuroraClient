package net.aurora.boost.gui;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class UiRow extends UiWidget {
	private final List<UiWidget> children;
	private int[] weights;

	public UiRow(UiWidget... children) {
		this.children = List.of(children);
		this.fullWidth = true;
		for (UiWidget c : children) h = Math.max(h, c.h);
	}

	public UiRow weights(int... w) {
		this.weights = w;
		return this;
	}

	public List<UiWidget> children() {
		layout();
		return children;
	}

	private void layout() {
		int gap = 4;
		int n = children.size();
		int total = 0;
		for (int i = 0; i < n; i++) total += weights != null ? weights[i] : 1;
		int free = w - gap * (n - 1);
		int cx = x;
		for (int i = 0; i < n; i++) {
			UiWidget c = children.get(i);
			int cw = free * (weights != null ? weights[i] : 1) / total;
			c.x = cx;
			c.y = y;
			c.w = i == n - 1 ? x + w - cx : cw;
			c.h = h;
			cx += cw + gap;
		}
	}

	@Override
	public String tooltip() {
		return null;
	}

	public String tooltipAt(double mx, double my) {
		for (UiWidget c : children) if (c.hovered(mx, my)) return c.tooltip();
		return null;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		layout();
		for (UiWidget c : children) c.render(g, font, mx, my, time);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		layout();
		for (UiWidget c : children) if (c.mouseClicked(mx, my, button)) return true;
		return false;
	}

	@Override
	public void mouseDragged(double mx, double my) {
		for (UiWidget c : children) c.mouseDragged(mx, my);
	}

	@Override
	public void mouseReleased() {
		for (UiWidget c : children) c.mouseReleased();
	}
}
