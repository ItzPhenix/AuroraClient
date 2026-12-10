package net.aurora.boost.gui;

import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public final class Ui {
	private Ui() {
	}

	public static Builder button(Component label, Button.OnPress action) {
		return new Builder(label, action);
	}

	public static final class Builder {
		private final Component label;
		private final Button.OnPress action;
		private Fonts.Icon icon;
		private int iconColor;
		private int x;
		private int y;
		private int w = 150;
		private int h = 20;

		private Builder(Component label, Button.OnPress action) {
			this.label = label;
			this.action = action;
		}

		public Builder bounds(int x, int y, int w, int h) {
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
			return this;
		}

		public Builder icon(Fonts.Icon icon, int color) {
			this.icon = icon;
			this.iconColor = color;
			return this;
		}

		public Button build() {
			if (icon != null) return new IconButton(x, y, w, h, label, action, icon, iconColor);
			if (Theme.clean) return new GlassButton(x, y, w, h, label, action);
			return Button.builder(label, action).bounds(x, y, w, h).build();
		}
	}

	public static EditBox editBox(Font font, int x, int y, int w, int h) {
		return Theme.clean ? new GlassEditBox(font, x, y, w, h, 0) : new EditBox(font, x, y, w, h, Component.literal(""));
	}

	public static void drawButton(GuiGraphicsExtractor g, Font font, String label, int x, int y, int w, int h, boolean hover, boolean accent, boolean enabled) {
		float r = Math.min(7, h / 2F);
		int tint = accent ? Theme.lerp(Theme.VIOLET, 0xFFFFFFFF, hover ? 0.14F : 0F) : hover ? net.aurora.boost.util.Theme.ink(0x38) : net.aurora.boost.util.Theme.ink(0x1C);
		Glass.tile(g, x, y, x + w, y + h, r, enabled ? tint : net.aurora.boost.util.Theme.ink(0x10), accent ? 0.9F : 0.7F);
		String t = fit(font, label, w - 6);
		g.text(font, t, x + (w - font.width(t)) / 2, y + (h - 8) / 2, enabled ? (accent ? Theme.onAccent() : Theme.TEXT) : 0x80B3BFD2, false);
	}

	private static String fit(Font font, String s, int max) {
		if (font.width(s) <= max) return s;
		int end = s.length();
		while (end > 0 && font.width(s.substring(0, end) + "…") > max) end--;
		return s.substring(0, end) + "…";
	}

	private static final class GlassButton extends net.aurora.boost.compat.CompatButton {
		GlassButton(int x, int y, int w, int h, Component label, OnPress action) {
			super(x, y, w, h, label, action);
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
			drawButton(g, Fonts.ui(), getMessage().getString(), getX(), getY(), getWidth(), getHeight(), isHoveredOrFocused(), false, active);
		}
	}

	private static final class IconButton extends net.aurora.boost.compat.CompatButton {
		private final Fonts.Icon icon;
		private final int color;

		IconButton(int x, int y, int w, int h, Component label, OnPress action, Fonts.Icon icon, int color) {
			super(x, y, w, h, label, action);
			this.icon = icon;
			this.color = color;
			if (!label.getString().isEmpty()) setTooltip(net.minecraft.client.gui.components.Tooltip.create(label));
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
			if (Theme.clean) drawButton(g, Fonts.ui(), "", getX(), getY(), getWidth(), getHeight(), isHoveredOrFocused(), false, active);
			else extractDefaultSprite(g);
			Fonts.icon(g, icon.text, getX() + getWidth() / 2F, getY() + getHeight() / 2F, color);
		}
	}

	public static final class GlassEditBox extends net.aurora.boost.compat.CompatEditBox {
		private int x0;
		private int w0;
		private Component placeholder;

		public GlassEditBox(Font font, int x, int y, int w, int h, int inset) {
			super(font, x + 2 + inset, y, w - 4 - inset, h, Component.literal(""));
			this.x0 = x;
			this.w0 = w;
			setTextShadow(false);
			setTextColor(Theme.TEXT);
		}

		public void place(int x, int y, int w) {
			x0 = x;
			w0 = w;
			setX(x + 2);
			setY(y);
			setWidth(w - 4);
		}

		@Override
		public boolean isBordered() {
			return false;
		}

		@Override
		public int getInnerWidth() {
			return width - 8;
		}

		@Override
		public void setHint(Component hint) {
			placeholder = hint;
		}

		@Override
		public void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
			int y = getY(), h = getHeight();
			float r = Math.min(7, h / 2F);
			Glass.tile(g, x0, y, x0 + w0, y + h, r, Theme.frost ? (isFocused() ? 0xF0FFFFFF : 0xB0FFFFFF) : isFocused() ? 0x58000A1E : 0x48000A1E, 0.7F);
			if (isFocused()) Glass.ring(g, x0, y, x0 + w0, y + h, r, Theme.VIOLET);
			super.extractWidgetRenderState(g, mouseX, mouseY, a);
			if (placeholder != null && getValue().isEmpty() && !isFocused()) {
				Font f = Fonts.ui();
				g.text(f, fit(f, placeholder.getString(), width - 8), getX() + 4, y + (h - 8) / 2, Theme.withAlpha(Theme.TEXT_DIM, 0.75F), false);
			}
		}
	}
}
