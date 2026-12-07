package net.aurora.boost.gui;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class UiGallery extends UiWidget {
	public interface Painter {
		void paint(GuiGraphicsExtractor g, Font font, String id, int x, int y, int size, float time);
	}

	private static final int TILE = 40;
	private static final int GAP = 4;
	private final String title;
	private final List<String> ids;
	private final Supplier<String> getter;
	private final Consumer<String> setter;
	private final Function<String, String> name;
	private final Function<String, Identifier> icon;
	private final Painter painter;
	private int cols = 1;
	private boolean tall;

	public UiGallery tall() {
		this.tall = true;
		return this;
	}

	public UiGallery(String title, List<String> ids, Supplier<String> getter, Consumer<String> setter, Function<String, String> name, Function<String, Identifier> icon, Painter painter) {
		this.title = title;
		this.ids = ids;
		this.getter = getter;
		this.setter = setter;
		this.name = name;
		this.icon = icon;
		this.painter = painter;
		this.fullWidth = true;
		this.h = 16 + TILE + 4;
	}

	@Override
	public void layoutHint() {
		cols = Math.max(1, (w + GAP) / (TILE + GAP));
		int rows = (ids.size() + cols - 1) / cols;
		h = 16 + rows * (TILE + GAP);
	}

	@Override
	public String label() {
		return title;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font font, int mx, int my, float time) {
		if (Theme.clean) g.text(Fonts.bold(), title, x + 2, y + 3, Theme.TEXT, false);
		else g.text(font, title.toUpperCase(java.util.Locale.ROOT), x, y + 3, Theme.TEXT_DIM, false);
		int tx = x + font.width(title.toUpperCase(java.util.Locale.ROOT)) + 6;
		if (!Theme.clean && tx < x + w) Draw.accentBar(g, tx, y + 7, x + w, y + 8, 0.35F);
		String cur = getter.get();
		String hoverName = null;
		for (int i = 0; i < ids.size(); i++) {
			String id = ids.get(i);
			int cx = x + (i % cols) * (TILE + GAP), cy = y + 16 + (i / cols) * (TILE + GAP);
			boolean on = id.equals(cur), hov = mx >= cx && my >= cy && mx < cx + TILE && my < cy + TILE;
			if (Theme.clean) net.aurora.boost.util.Glass.tile(g, cx, cy, cx + TILE, cy + TILE, 8, on ? net.aurora.boost.util.Theme.withAlpha(net.aurora.boost.util.Theme.VIOLET, 0.32F) : hov ? net.aurora.boost.util.Theme.ink(0x2C) : net.aurora.boost.util.Theme.ink(0x14), 0.55F);
			else Draw.rounded(g, cx, cy, cx + TILE, cy + TILE, hov ? Theme.PANEL_LIGHT : 0xC01A1A28);
			Identifier tex = icon != null ? icon.apply(id) : null;
			if (tex != null) {
				int size = net.aurora.boost.feature.CosmeticIcons.SIZE;
				int iw = tall ? 20 : 36, ih = tall ? 32 : 36;
				g.blit(RenderPipelines.GUI_TEXTURED, tex, cx + (TILE - iw) / 2, cy + (TILE - ih) / 2, 0, 0, iw, ih, tall ? 60 : size, tall ? 96 : size, tall ? 60 : size, tall ? 96 : size);
			} else if (painter != null) {
				painter.paint(g, font, id, cx, cy, TILE, time);
			} else if (id.isEmpty()) {
				g.text(font, "\u2014", cx + TILE / 2 - font.width("\u2014") / 2, cy + TILE / 2 - 4, Theme.TEXT_DIM, false);
			}
			if (on && Theme.clean) net.aurora.boost.util.Glass.ring(g, cx, cy, cx + TILE, cy + TILE, 8, 0xFF5A9BFF);
			else if (on) Draw.border(g, cx, cy, cx + TILE, cy + TILE, Theme.CYAN);
			if (hov) hoverName = name.apply(id);
		}
		if (hoverName != null) tooltip = hoverName;
		else tooltip = null;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button != LEFT) return false;
		for (int i = 0; i < ids.size(); i++) {
			int cx = x + (i % cols) * (TILE + GAP), cy = y + 16 + (i / cols) * (TILE + GAP);
			if (mx >= cx && my >= cy && mx < cx + TILE && my < cy + TILE) {
				setter.accept(ids.get(i));
				return true;
			}
		}
		return false;
	}
}
