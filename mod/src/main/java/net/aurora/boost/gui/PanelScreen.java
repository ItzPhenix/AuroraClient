package net.aurora.boost.gui;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public abstract class PanelScreen extends AuroraBaseScreen {
	private record Text(java.util.function.Supplier<Component> text, int x, int y, int color) {
	}

	protected final @Nullable Screen parent;
	private final List<Text> texts = new ArrayList<>();
	protected int px, py, pw, ph;

	protected PanelScreen(@Nullable Screen parent, String titleKey) {
		super(Component.literal(Tr.get(titleKey)));
		this.parent = parent;
	}

	protected abstract int panelHeight();

	protected abstract void content();

	@Override
	protected void init() {
		clearWidgets();
		texts.clear();
		pw = Math.min(340, width - 32);
		ph = Math.min(panelHeight(), height - 36);
		px = (width - pw) / 2;
		py = (height - ph) / 2 + 8;
		content();
		addRenderableWidget(Ui.button(Component.literal(closeLabel()), b -> onClose()).bounds(px + pw - 90, py + ph - 20, 90, 20).build());
	}

	protected String closeLabel() {
		return Tr.get("panel.done");
	}

	protected void rebuild() {
		init();
	}

	protected void label(String text, int x, int y, int color) {
		Component c = Component.literal(text);
		texts.add(new Text(() -> c, x, y, color));
	}

	protected void label(java.util.function.Supplier<Component> text, int x, int y, int color) {
		texts.add(new Text(text, x, y, color));
	}

	protected EditBox box(int x, int y, int w, int max, String value, java.util.function.Consumer<String> changed) {
		EditBox b = Ui.editBox(font, x, y, w, 18);
		b.setMaxLength(max);
		b.setValue(value);
		b.setResponder(changed);
		addRenderableWidget(b);
		return b;
	}

	protected void button(int x, int y, int w, String text, Runnable action) {
		addRenderableWidget(Ui.button(Component.literal(text), b -> action.run()).bounds(x, y, w, 18).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		Draw.backdrop(g, width, height, 0xB0070914);
		Draw.panel(g, px - 12, py - 24, px + pw + 12, py + ph + 10, 0xF0101326, Theme.VIOLET | 0xFF000000);
		g.text(Fonts.bold(), getTitle().getString(), px, py - 15, Theme.TEXT, !Theme.clean);
		for (Text t : texts) g.text(font, t.text().get(), t.x(), t.y(), t.color(), false);
		super.extractRenderState(g, mx, my, a);
	}

	@Override
	public void onClose() {
		net.aurora.boost.compat.Compat.setScreen(minecraft, parent);
	}
}
