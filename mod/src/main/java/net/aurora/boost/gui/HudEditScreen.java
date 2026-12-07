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

	public HudEditScreen(@Nullable Screen parent) {
		super(Component.literal("Aurora HUD"));
		this.parent = parent;
		done = new UiButton(Tr.get("done"), true, this::onClose);
		reset = new UiButton(Tr.get("hud.reset"), false, () -> {
			for (HudElement e : HudManager.ELEMENTS) e.resetPosition();
			AuroraConfig.markDirty();
		});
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

	@Override
	protected void init() {
		done.w = 90;
		reset.w = 90;
		done.x = width / 2 + 3;
		reset.x = width / 2 - 93;
		done.y = reset.y = height / 2 - 10;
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
			boolean hover = b.contains(mouseX, mouseY) || e == dragging;
			Draw.border(g, b.x() - 1, b.y() - 1, b.x() + b.w() + 1, b.y() + b.h() + 1, hover ? Theme.CYAN : Theme.withAlpha(Theme.VIOLET, 0.5F));
			if (hover) {
				g.text(font, Tr.get(e.nameKey()), b.x(), b.y() > 12 ? b.y() - 11 : b.y() + b.h() + 3, Theme.CYAN, true);
			}
		}

		String hint = Tr.get("hud.edit.hint");
		int hw = font.width(hint) + 16;
		if (Theme.clean) {
			int bw = Math.max(hw, 206);
			net.aurora.boost.util.Glass.shadow(g, width / 2F - bw / 2F, height / 2F - 46, width / 2F + bw / 2F, height / 2F + 18, 10, 10, 0x70000814);
			net.aurora.boost.util.Glass.tile(g, width / 2F - bw / 2F, height / 2F - 46, width / 2F + bw / 2F, height / 2F + 18, 10, 0xD80B1424, 0.8F);
		} else Draw.rounded(g, width / 2 - hw / 2, height / 2 - 40, width / 2 + hw / 2, height / 2 - 24, Theme.BG);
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
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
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
		return super.mouseClicked(event, doubleClick);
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
