package net.aurora.boost.gui;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.Crosshair;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public final class CrosshairScreen extends AuroraBaseScreen {
	private final @Nullable Screen parent;
	private final List<UiWidget> widgets = new ArrayList<>();
	private UiWidget dragging;
	private int panelX;
	private int panelY;
	private int panelW;

	public CrosshairScreen(@Nullable Screen parent) {
		super(Component.literal(net.aurora.boost.util.Tr.get("title.crosshair")));
		this.parent = parent;
	}

	private void changed() {
		AuroraConfig.markDirty();
	}

	private void toggle(String key, java.util.function.BooleanSupplier get, java.util.function.Consumer<Boolean> set) {
		widgets.add(new UiToggle(Tr.get("opt." + key), get, v -> {
			set.accept(v);
			changed();
		}));
	}

	private void slider(String key, int min, int max, java.util.function.IntSupplier get, java.util.function.IntConsumer set, java.util.function.IntFunction<String> fmt) {
		widgets.add(new UiSlider(Tr.get("opt." + key), min, max, 1, get, v -> {
			set.accept(v);
			changed();
		}, fmt));
	}

	private void preset(String name, Runnable apply) {
		widgets.add(new UiButton(Tr.get("crosshair.preset." + name), false, () -> {
			apply.run();
			AuroraConfig.get().crosshairCustom = true;
			changed();
		}));
	}

	@Override
	protected void init() {
		widgets.clear();
		AuroraConfig c = AuroraConfig.get();
		toggle("crosshair", () -> c.crosshairCustom, v -> c.crosshairCustom = v);
		widgets.add(new UiCycle<>(Tr.get("opt.crosshairstyle"), List.of(0, 1, 2, 3), () -> c.crosshairStyle, v -> {
			c.crosshairStyle = v;
			changed();
		}, v -> Tr.get("crosshair.style." + v)));
		slider("crosshairscale", 20, 200, () -> c.crosshairScale, v -> c.crosshairScale = v, v -> v + " %");
		slider("crosshairsize", 1, 30, () -> c.crosshairSize, v -> c.crosshairSize = v, v -> v + " px");
		slider("crosshairthick", 1, 8, () -> c.crosshairThickness, v -> c.crosshairThickness = v, v -> v + " px");
		slider("crosshairgap", 0, 15, () -> c.crosshairGap, v -> c.crosshairGap = v, v -> v + " px");
		slider("crosshairr", 0, 255, () -> c.crosshairR, v -> c.crosshairR = v, String::valueOf);
		slider("crosshairg", 0, 255, () -> c.crosshairG, v -> c.crosshairG = v, String::valueOf);
		slider("crosshairb", 0, 255, () -> c.crosshairB, v -> c.crosshairB = v, String::valueOf);
		slider("crosshairalpha", 10, 100, () -> c.crosshairAlpha, v -> c.crosshairAlpha = v, v -> v + " %");
		toggle("crosshairoutline", () -> c.crosshairOutline, v -> c.crosshairOutline = v);
		toggle("crosshairdot", () -> c.crosshairDot, v -> c.crosshairDot = v);
		toggle("crosshairdynamic", () -> c.crosshairDynamic, v -> c.crosshairDynamic = v);
		preset("classic", () -> set(0, 5, 2, 1, 255, 255, 255, true, false));
		preset("dot", () -> set(1, 2, 2, 0, 0, 255, 120, true, false));
		preset("small", () -> set(0, 3, 1, 3, 255, 255, 255, true, true));
		preset("red", () -> set(0, 7, 2, 3, 255, 60, 60, true, false));
		preset("ring", () -> set(2, 5, 1, 0, 34, 211, 238, true, true));
		widgets.add(new UiButton(Tr.get("friends.close"), true, this::onClose));
		panelW = Math.min(width * 62 / 100, 440);
		panelX = width - panelW - 12;
		layout();
	}

	private static void set(int style, int size, int thick, int gap, int r, int g, int b, boolean outline, boolean dot) {
		AuroraConfig c = AuroraConfig.get();
		c.crosshairStyle = style;
		c.crosshairSize = size;
		c.crosshairThickness = thick;
		c.crosshairGap = gap;
		c.crosshairR = r;
		c.crosshairG = g;
		c.crosshairB = b;
		c.crosshairAlpha = 100;
		c.crosshairOutline = outline;
		c.crosshairDot = dot;
	}

	private void layout() {
		int cols = 2;
		int rows = (widgets.size() + cols - 1) / cols;
		int rowH = 24;
		int colW = (panelW - 8) / cols;
		panelY = Math.max(8, (height - rows * rowH) / 2);
		for (int i = 0; i < widgets.size(); i++) {
			UiWidget w = widgets.get(i);
			int col = i / rows;
			int row = i % rows;
			w.x = panelX + col * (colW + 8);
			w.y = panelY + row * rowH;
			w.w = colW;
			w.h = Theme.clean && !(w instanceof UiButton) ? 23 : 20;
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		if (Theme.clean) {
			net.aurora.boost.util.Glass.panel(g, panelX - 8, panelY - 8, panelX + panelW + 8, Math.min(height - 4, panelY + (widgets.size() + 1) / 2 * 24 + 4), 12);
		} else {
			g.fillGradient(0, 0, width, height, 0xFF0B0B14, 0xFF14102A);
		}
		int pw = panelX - 36;
		int ph = Math.min(height - 60, pw);
		int px = 18;
		int py = (height - ph) / 2;
		Draw.rounded(g, px, py, px + pw, py + ph, 0xFF1D2433);
		g.fillGradient(px + 2, py + 2, px + pw - 2, py + ph / 2, 0xFF3C6E9E, 0xFF8FB9D6);
		g.fill(px + 2, py + ph / 2, px + pw - 2, py + ph - 2, 0xFF3F6B3A);
		Draw.border(g, px, py, px + pw, py + ph, Theme.withAlpha(Theme.CYAN, 0.5F));
		g.pose().pushMatrix();
		g.pose().translate(px + pw / 2.0F, py + ph / 2.0F);
		float scale = Math.max(2F, Math.min(8F, ph / 60F));
		g.pose().scale(scale, scale);
		boolean prev = AuroraConfig.get().crosshairCustom;
		AuroraConfig.get().crosshairCustom = true;
		Crosshair.draw(g, 0, 0, 0);
		AuroraConfig.get().crosshairCustom = prev;
		g.pose().popMatrix();
		g.centeredText(font, Tr.get("crosshair.title"), px + pw / 2, py - 14, net.aurora.boost.util.Theme.TEXT);
		for (UiWidget w : widgets) w.render(g, font, mx, my, a);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (UiWidget w : widgets) {
			if (w.hovered(event.x(), event.y()) && w.mouseClicked(event.x(), event.y(), event.button())) {
				dragging = w;
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging != null) {
			dragging.mouseDragged(event.x(), event.y());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) {
			dragging.mouseReleased();
			dragging = null;
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		Compat.setScreen(minecraft, parent);
	}
}
