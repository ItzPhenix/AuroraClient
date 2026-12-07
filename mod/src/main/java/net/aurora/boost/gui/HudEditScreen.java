package net.aurora.boost.gui;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.HudManager;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public final class HudEditScreen extends AuroraBaseScreen {
	private final @Nullable Screen parent;
	private @Nullable HudElement dragging;
	private double grabX;
	private double grabY;
	private final UiButton done;
	private final UiButton reset;
	private final UiButton smaller;
	private final UiButton bigger;
	private final UiButton hide;
	private final UiButton resetOne;
	private final UiButton fit;
	private final UiButton addBtn;
	private boolean addOpen;
	private double chipScroll;
	private int chipViewTop, chipViewBottom, chipContentH, barX, barY, barW;
	private @Nullable HudElement selected;
	private final java.util.List<Object[]> chips = new java.util.ArrayList<>();
	private int panelX, panelY, panelW, panelH;

	public HudEditScreen(@Nullable Screen parent) {
		super(Component.literal("Aurora HUD"));
		this.parent = parent;
		done = new UiButton(Tr.get("done"), true, this::onClose);
		reset = new UiButton(Tr.get("hud.reset"), false, () -> {
			for (HudElement e : HudManager.ELEMENTS) e.resetPosition();
			AuroraConfig.markDirty();
		});
		smaller = new UiButton("-", false, () -> scaleSelected(-0.05F));
		bigger = new UiButton("+", false, () -> scaleSelected(0.05F));
		hide = new UiButton(Tr.get("hud.edit.hide"), false, () -> {
			if (selected != null) {
				selected.config().enabled = false;
				selected = null;
				AuroraConfig.markDirty();
			}
		});
		resetOne = new UiButton(Tr.get("hud.edit.reset_one"), false, () -> {
			if (selected != null) {
				selected.resetPosition();
				selected.config().scale = 1F;
				AuroraConfig.markDirty();
			}
		});
		addBtn = new UiButton(() -> "+ " + Tr.get("hud.edit.add"), () -> addOpen, () -> {
			addOpen = !addOpen;
			chipScroll = 0;
		});
		fit = new UiButton(() -> Tr.get("hud.edit.autofit") + ": " + Tr.get(AuroraConfig.get().hudAutoFit ? "on" : "off"), false, () -> {
			AuroraConfig c = AuroraConfig.get();
			c.hudAutoFit = !c.hudAutoFit;
			AuroraConfig.markDirty();
		});
	}

	public void showAdd() {
		addOpen = true;
	}

	public void select(HudElement e) {
		selected = e;
	}

	private void scaleSelected(float d) {
		if (selected == null) return;
		AuroraConfig.HudElementConfig c = selected.config();
		c.scale = Math.max(0.4F, Math.min(3F, Math.round((c.scale + d) * 20F) / 20F));
		AuroraConfig.markDirty();
	}

	@Override
	protected boolean glassBackground() {
		return false;
	}

	public UiButton doneButton() {
		return done;
	}

	public UiButton resetButton() {
		return reset;
	}

	private java.util.List<net.minecraft.util.FormattedCharSequence> hintLines = java.util.List.of();
	private int nameY, pctY, chipsTop;

	private boolean panelVisible() {
		return addOpen || (selected != null && selected.config().enabled);
	}

	@Override
	protected void init() {
		layoutPanel();
	}

	private void layoutPanel() {
		UiButton[] bar = {done, reset, fit, addBtn};
		int total = 0;
		for (UiButton bt : bar) {
			bt.w = font.width(bt.label()) + 24;
			bt.h = 20;
			total += bt.w + 4;
		}
		total -= 4;
		barW = total + 20;
		barX = (width - barW) / 2;
		barY = 6;
		int x = barX + 10;
		for (UiButton bt : bar) {
			bt.x = x;
			bt.y = barY + 6;
			x += bt.w + 4;
		}
		panelW = Math.max(140, Math.min(190, width / 4));
		boolean right = true;
		if (selected != null && selected.config().enabled && prepare(selected)) {
			HudManager.Box b = HudManager.box(selected, width, height);
			right = b.x() + b.w() / 2 < width / 2;
		}
		panelX = right ? width - panelW - 8 : 8;
		panelY = barY + 38;
		panelH = height - panelY - 8;
		int px = panelX + 10, w = panelW - 20, y = panelY + 10;
		if (selected != null && selected.config().enabled) {
			nameY = y;
			y += 14;
			pctY = y;
			smaller.x = px;
			bigger.x = px + w - 24;
			smaller.w = bigger.w = 24;
			smaller.h = bigger.h = 20;
			smaller.y = bigger.y = y;
			y += 24;
			resetOne.x = hide.x = px;
			resetOne.w = hide.w = w;
			resetOne.h = hide.h = 20;
			resetOne.y = y;
			y += 24;
			hide.y = y;
			y += 28;
		}
		chipsTop = y;
		chipViewTop = y + 14;
		chipViewBottom = panelY + panelH - 8;
		int n = 0;
		for (HudElement e : HudManager.ELEMENTS) if (!e.config().enabled) n++;
		chipContentH = n * 19;
		chipScroll = Math.max(0, Math.min(Math.max(0, chipContentH - (chipViewBottom - chipViewTop)), chipScroll));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		for (int x = 0; x < width; x += 20) g.fill(x, 0, x + 1, height, 0x14FFFFFF);
		for (int y = 0; y < height; y += 20) g.fill(0, y, width, y + 1, 0x14FFFFFF);
		g.fill(width / 2, 0, width / 2 + 1, height, net.aurora.boost.util.Theme.withAlpha(Theme.VIOLET, 0.19F));
		g.fill(0, height / 2, width, height / 2 + 1, net.aurora.boost.util.Theme.withAlpha(Theme.VIOLET, 0.19F));

		for (HudElement e : HudManager.ELEMENTS) {
			if (!e.config().enabled || !prepare(e)) continue;
			HudManager.Box b = HudManager.box(e, width, height);
			try {
				HudManager.drawElement(g, minecraft, e, b);
			} catch (RuntimeException ex) {
				net.aurora.boost.AuroraBoost.LOGGER.warn("HUD-Vorschau {} fehlgeschlagen: {}", e.id, ex.toString());
			}
			boolean hover = b.contains(mouseX, mouseY) || e == dragging || e == selected;
			Draw.border(g, b.x() - 1, b.y() - 1, b.x() + b.w() + 1, b.y() + b.h() + 1, hover ? Theme.CYAN : Theme.withAlpha(Theme.VIOLET, 0.5F));
			if (hover) {
				g.text(font, Tr.get(e.nameKey()), b.x(), b.y() > 12 ? b.y() - 11 : b.y() + b.h() + 3, Theme.CYAN, true);
			}
		}

		layoutPanel();
		if (Theme.clean) {
			net.aurora.boost.util.Glass.shadow(g, barX, barY, barX + barW, barY + 32, 12, 10, 0x70000814);
			net.aurora.boost.util.Glass.tile(g, barX, barY, barX + barW, barY + 32, 12, Theme.frost ? 0xF0F6F8FC : Theme.mono ? 0xF0101010 : 0xE00B1424, 0.8F);
		} else Draw.rounded(g, barX, barY, barX + barW, barY + 32, Theme.BG);
		for (UiButton bt : new UiButton[] {done, reset, fit, addBtn}) bt.render(g, font, mouseX, mouseY, a);
		if (!panelVisible()) {
			String hint = Tr.get("hud.edit.hint");
			g.centeredText(font, Tr.ellipsize(font, hint, width - 20), width / 2, barY + 38, Theme.TEXT_DIM);
		} else {
			if (Theme.clean) {
				net.aurora.boost.util.Glass.shadow(g, panelX, panelY, panelX + panelW, panelY + panelH, 12, 10, 0x70000814);
				net.aurora.boost.util.Glass.tile(g, panelX, panelY, panelX + panelW, panelY + panelH, 12, Theme.frost ? 0xF0F6F8FC : Theme.mono ? 0xF0101010 : 0xE00B1424, 0.8F);
			} else Draw.rounded(g, panelX, panelY, panelX + panelW, panelY + panelH, Theme.BG);
			if (selected != null && selected.config().enabled) {
				AuroraConfig.HudElementConfig c = selected.config();
				g.text(font, Tr.ellipsize(font, Tr.get(selected.nameKey()), panelW - 20), panelX + 10, nameY, Theme.CYAN, false);
				smaller.render(g, font, mouseX, mouseY, a);
				bigger.render(g, font, mouseX, mouseY, a);
				g.centeredText(font, Math.round(c.scale * 100) + "%", panelX + panelW / 2, pctY + 6, Theme.TEXT);
				resetOne.render(g, font, mouseX, mouseY, a);
				hide.render(g, font, mouseX, mouseY, a);
			}
			drawChips(g, mouseX, mouseY);
		}
	}

	private void drawChips(GuiGraphicsExtractor g, int mx, int my) {
		chips.clear();
		boolean any = false;
		for (HudElement e : HudManager.ELEMENTS) if (!e.config().enabled) any = true;
		g.text(font, Tr.get(any ? "hud.edit.hidden" : "hud.edit.none_hidden"), panelX + 10, chipsTop, Theme.TEXT_DIM, false);
		if (!any) return;
		g.enableScissor(panelX + 4, chipViewTop, panelX + panelW - 4, chipViewBottom);
		int w = panelW - 20;
		int y = chipViewTop - (int) chipScroll;
		for (HudElement e : HudManager.ELEMENTS) {
			if (e.config().enabled) continue;
			if (y + 15 >= chipViewTop && y <= chipViewBottom) {
				String n = "+ " + Tr.get(e.nameKey());
				boolean hover = mx >= panelX + 10 && mx < panelX + 10 + w && my >= Math.max(y, chipViewTop) && my < Math.min(y + 15, chipViewBottom);
				if (Theme.clean) net.aurora.boost.util.Glass.tile(g, panelX + 10, y, panelX + 10 + w, y + 15, 7, hover ? Theme.VIOLET : Theme.ink(0x18), 0.6F);
				else Draw.rounded(g, panelX + 10, y, panelX + 10 + w, y + 15, hover ? Theme.VIOLET : 0xFF222234);
				g.text(font, Tr.ellipsize(font, n, w - 12), panelX + 16, y + 4, hover ? Theme.onAccent() : Theme.TEXT_DIM, false);
				chips.add(new Object[] {e, panelX + 10, y, w});
			}
			y += 19;
		}
		g.disableScissor();
		if (chipContentH > chipViewBottom - chipViewTop) {
			int viewH = chipViewBottom - chipViewTop;
			int barH = Math.max(14, viewH * viewH / chipContentH);
			int by = chipViewTop + (int) ((viewH - barH) * (chipScroll / (chipContentH - viewH)));
			g.fill(panelX + panelW - 7, by, panelX + panelW - 5, by + barH, Theme.ink(0x60));
		}
	}

	private boolean prepare(HudElement e) {
		try {
			return e.prepare(minecraft, true);
		} catch (RuntimeException ex) {
			return false;
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		layoutPanel();
		double mx = event.x(), my = event.y();
		if (done.mouseClicked(mx, my, event.button()) || reset.mouseClicked(mx, my, event.button()) || fit.mouseClicked(mx, my, event.button()) || addBtn.mouseClicked(mx, my, event.button())) return true;
		if (mx >= barX && mx < barX + barW && my >= barY && my < barY + 32) return true;
		if (panelVisible()) {
			if (selected != null && selected.config().enabled && (smaller.mouseClicked(mx, my, event.button()) || bigger.mouseClicked(mx, my, event.button()) || resetOne.mouseClicked(mx, my, event.button()) || hide.mouseClicked(mx, my, event.button()))) return true;
			for (Object[] ch : chips) {
				int cx = (Integer) ch[1], cy = (Integer) ch[2], cw = (Integer) ch[3];
				if (mx >= cx && mx < cx + cw && my >= cy && my < cy + 15 && my >= chipViewTop && my < chipViewBottom) {
					HudElement e = (HudElement) ch[0];
					e.config().enabled = true;
					selected = e;
					AuroraConfig.markDirty();
					return true;
				}
			}
			if (mx >= panelX && mx < panelX + panelW && my >= panelY && my < panelY + panelH) return true;
		}
		for (int i = HudManager.ELEMENTS.size() - 1; i >= 0; i--) {
			HudElement e = HudManager.ELEMENTS.get(i);
			if (!e.config().enabled || !prepare(e)) continue;
			HudManager.Box b = HudManager.box(e, width, height);
			if (!b.contains(mx, my)) continue;
			if (event.button() == UiWidget.RIGHT) {
				e.config().enabled = false;
				AuroraConfig.markDirty();
			} else if (event.button() == UiWidget.LEFT) {
				selected = e;
				dragging = e;
				grabX = mx - b.x();
				grabY = my - b.y();
			}
			return true;
		}
		selected = null;
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		layoutPanel();
		if (panelVisible() && mx >= panelX && mx < panelX + panelW && my >= panelY && my < panelY + panelH) {
			chipScroll -= sy * 24;
			chipScroll = Math.max(0, Math.min(Math.max(0, chipContentH - (chipViewBottom - chipViewTop)), chipScroll));
			return true;
		}
		HudElement target = selected;
		for (int i = HudManager.ELEMENTS.size() - 1; i >= 0; i--) {
			HudElement e = HudManager.ELEMENTS.get(i);
			if (!e.config().enabled || !prepare(e)) continue;
			if (HudManager.box(e, width, height).contains(mx, my)) {
				target = e;
				break;
			}
		}
		if (target == null) return super.mouseScrolled(mx, my, sx, sy);
		selected = target;
		scaleSelected(sy > 0 ? 0.05F : -0.05F);
		return true;
	}

	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		if (selected != null && selected.config().enabled) {
			int dx = event.key() == 263 ? -1 : event.key() == 262 ? 1 : 0;
			int dy = event.key() == 265 ? -1 : event.key() == 264 ? 1 : 0;
			if (dx != 0 || dy != 0) {
				AuroraConfig.HudElementConfig c = selected.config();
				c.x = Math.max(0, c.x + (c.anchor.right ? -dx : dx));
				c.y = Math.max(0, c.y + (c.anchor.bottom ? -dy : dy));
				AuroraConfig.markDirty();
				return true;
			}
			if (event.key() == 61 || event.key() == 334) {
				scaleSelected(0.05F);
				return true;
			}
			if (event.key() == 45 || event.key() == 333) {
				scaleSelected(-0.05F);
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging == null) return super.mouseDragged(event, dx, dy);
		HudManager.Box b = HudManager.box(dragging, width, height);
		int x = (int) Math.round(event.x() - grabX);
		int y = (int) Math.round(event.y() - grabY);
		x = Math.max(0, Math.min(width - b.w(), x));
		y = Math.max(0, Math.min(height - b.h(), y));
		boolean right = x + b.w() / 2 > width / 2;
		boolean bottom = y + b.h() / 2 > height / 2;
		AuroraConfig.HudElementConfig c = dragging.config();
		c.anchor = HudAnchor.of(right, bottom);
		c.x = right ? width - x - b.w() : x;
		c.y = bottom ? height - y - b.h() : y;
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) {
			dragging = null;
			AuroraConfig.markDirty();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		AuroraConfig.saveNow();
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}
}
