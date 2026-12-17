package net.aurora.boost.compat;

import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.gfx.KeyEvent;
import net.aurora.boost.gfx.MouseButtonEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

public abstract class CompatScreen extends Screen {
	private final Font fixedFont;

	protected CompatScreen(Minecraft mc, Font font, Component title) {
		super(title);
		this.fixedFont = font;
	}

	protected CompatScreen(Component title) {
		super(title);
		this.fixedFont = null;
	}

	@Override
	protected void rebuildWidgets() {
		if (fixedFont != null) this.font = fixedFont;
		super.rebuildWidgets();
	}

	private GuiGraphicsExtractor current;
	private long lastClick;
	private double lastClickX;
	private double lastClickY;

	@Override
	public final void render(GuiGraphics g, int mx, int my, float a) {
		GuiGraphicsExtractor w = new GuiGraphicsExtractor(g);
		GuiGraphicsExtractor prev = current;
		current = w;
		try {
			extractBackground(w, mx, my, a);
			extractRenderState(w, mx, my, a);
		} finally {
			current = prev;
		}
	}

	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		renderChildren(g, mx, my, a);
	}

	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
		super.renderBackground(g.g, mx, my, a);
	}

	private GuiGraphicsExtractor wrap(GuiGraphics g) {
		return current != null && current.g == g ? current : new GuiGraphicsExtractor(g);
	}

	@Override
	protected void renderBlurredBackground(float a) {
		if (current != null) extractBlurredBackground(current);
		else super.renderBlurredBackground(a);
	}

	protected void extractBlurredBackground(GuiGraphicsExtractor g) {
		super.renderBlurredBackground(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
	}

	@Override
	protected void renderMenuBackground(GuiGraphics g) {
		extractMenuBackground(wrap(g));
	}

	protected void extractMenuBackground(GuiGraphicsExtractor g) {
		super.renderMenuBackground(g.g);
	}

	@Override
	public void renderTransparentBackground(GuiGraphics g) {
		extractTransparentBackground(wrap(g));
	}

	public void extractTransparentBackground(GuiGraphicsExtractor g) {
		super.renderTransparentBackground(g.g);
	}

	public void renderChildren(GuiGraphicsExtractor g, int mx, int my, float a) {
		for (Renderable r : this.renderables) r.render(g.g, mx, my, a);
	}

	@Override
	public final boolean keyPressed(int key, int scan, int mods) {
		return keyPressed(new KeyEvent(key, scan, mods));
	}

	public boolean keyPressed(KeyEvent e) {
		return super.keyPressed(e.key(), e.scancode(), e.modifiers());
	}

	@Override
	public final boolean keyReleased(int key, int scan, int mods) {
		return keyReleased(new KeyEvent(key, scan, mods));
	}

	public boolean keyReleased(KeyEvent e) {
		return super.keyReleased(e.key(), e.scancode(), e.modifiers());
	}

	@Override
	public final boolean mouseClicked(double x, double y, int button) {
		long now = System.currentTimeMillis();
		boolean dbl = now - lastClick < 250 && Math.abs(x - lastClickX) < 4 && Math.abs(y - lastClickY) < 4;
		lastClick = dbl ? 0 : now;
		lastClickX = x;
		lastClickY = y;
		return mouseClicked(new MouseButtonEvent(x, y, button), dbl);
	}

	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		return super.mouseClicked(e.x(), e.y(), e.button());
	}

	@Override
	public final boolean mouseReleased(double x, double y, int button) {
		return mouseReleased(new MouseButtonEvent(x, y, button));
	}

	public boolean mouseReleased(MouseButtonEvent e) {
		return super.mouseReleased(e.x(), e.y(), e.button());
	}

	@Override
	public final boolean mouseDragged(double x, double y, int button, double dx, double dy) {
		return mouseDragged(new MouseButtonEvent(x, y, button), dx, dy);
	}

	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		return super.mouseDragged(e.x(), e.y(), e.button(), dx, dy);
	}
}
