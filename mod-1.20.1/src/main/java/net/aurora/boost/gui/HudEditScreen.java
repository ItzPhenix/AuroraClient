package net.aurora.boost.gui;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.HudManager;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.gfx.KeyEvent;
import net.aurora.boost.gfx.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class HudEditScreen extends Screen {
	private final Screen parent;
	private HudElement dragging;
	private double grabX;
	private double grabY;
	private final UiButton done;
	private final UiButton reset;

	public HudEditScreen(Screen parent) {
		super(Component.literal("Aurora HUD"));
		this.parent = parent;
		done = new UiButton(Tr.get("done"), true, this::onClose);
		reset = new UiButton(Tr.get("hud.reset"), false, () -> {
			for (HudElement e : HudManager.ELEMENTS) e.resetPosition();
			AuroraConfig.markDirty();
		});
	}

	public UiButton doneButton() {
		return done;
	}

	public UiButton resetButton() {
		return reset;
	}

	@Override
	protected void init() {
		done.w = 90;
		reset.w = 90;
		done.x = width / 2 + 3;
		reset.x = width / 2 - 93;
		done.y = reset.y = height / 2 - 10;
	}

	@Override
	public void render(net.minecraft.client.gui.GuiGraphics gg, int mouseX, int mouseY, float a) {
		GuiGraphicsExtractor g = new GuiGraphicsExtractor(gg);
		for (int x = 0; x < width; x += 20) g.fill(x, 0, x + 1, height, 0x14FFFFFF);
		for (int y = 0; y < height; y += 20) g.fill(0, y, width, y + 1, 0x14FFFFFF);
		g.fill(width / 2, 0, width / 2 + 1, height, 0x308B5CF6);
		g.fill(0, height / 2, width, height / 2 + 1, 0x308B5CF6);

		for (HudElement e : HudManager.ELEMENTS) {
			if (!e.config().enabled || !prepare(e)) continue;
			HudManager.Box b = HudManager.box(e, width, height);
			try {
				HudManager.drawElement(g, minecraft, e, b);
			} catch (RuntimeException ex) {
				net.aurora.boost.AuroraBoost.LOGGER.warn("HUD-Vorschau {} fehlgeschlagen: {}", e.id, ex.toString());
			}
			boolean hover = b.contains(mouseX, mouseY) || e == dragging;
			Draw.border(g, b.x() - 1, b.y() - 1, b.x() + b.w() + 1, b.y() + b.h() + 1, hover ? Theme.CYAN : 0x808B5CF6);
			if (hover) {
				g.text(font, Tr.get(e.nameKey()), b.x(), b.y() > 12 ? b.y() - 11 : b.y() + b.h() + 3, Theme.CYAN, true);
			}
		}

		String hint = Tr.get("hud.edit.hint");
		int hw = font.width(hint) + 16;
		Draw.rounded(g, width / 2 - hw / 2, height / 2 - 40, width / 2 + hw / 2, height / 2 - 24, Theme.BG);
		g.centeredText(font, hint, width / 2, height / 2 - 36, Theme.TEXT);
		done.render(g, font, mouseX, mouseY, a);
		reset.render(g, font, mouseX, mouseY, a);
	}

	private boolean prepare(HudElement e) {
		try {
			return e.prepare(minecraft, true);
		} catch (RuntimeException ex) {
			return false;
		}
	}

	@Override
	public boolean mouseClicked(double ex, double ey, int eb) {
		return aurora$clicked(new MouseButtonEvent(ex, ey, eb));
	}

	private boolean aurora$clicked(MouseButtonEvent event) {
		double mx = event.x(), my = event.y();
		if (done.mouseClicked(mx, my, event.button()) || reset.mouseClicked(mx, my, event.button())) return true;
		for (int i = HudManager.ELEMENTS.size() - 1; i >= 0; i--) {
			HudElement e = HudManager.ELEMENTS.get(i);
			if (!e.config().enabled || !prepare(e)) continue;
			HudManager.Box b = HudManager.box(e, width, height);
			if (!b.contains(mx, my)) continue;
			if (event.button() == UiWidget.RIGHT) {
				e.config().enabled = false;
				AuroraConfig.markDirty();
			} else if (event.button() == UiWidget.LEFT) {
				dragging = e;
				grabX = mx - b.x();
				grabY = my - b.y();
			}
			return true;
		}
		return super.mouseClicked(event.x(), event.y(), event.button());
	}

	@Override
	public boolean mouseDragged(double ex, double ey, int eb, double dx, double dy) {
		return aurora$dragged(new MouseButtonEvent(ex, ey, eb), dx, dy);
	}

	private boolean aurora$dragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging == null) return super.mouseDragged(event.x(), event.y(), event.button(), dx, dy);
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
	public boolean mouseReleased(double ex, double ey, int eb) {
		return aurora$released(new MouseButtonEvent(ex, ey, eb));
	}

	private boolean aurora$released(MouseButtonEvent event) {
		if (dragging != null) {
			dragging = null;
			AuroraConfig.markDirty();
			return true;
		}
		return super.mouseReleased(event.x(), event.y(), event.button());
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
