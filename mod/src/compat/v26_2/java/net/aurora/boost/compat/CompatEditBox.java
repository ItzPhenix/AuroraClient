package net.aurora.boost.compat;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class CompatEditBox extends EditBox {
	public CompatEditBox(Font font, int x, int y, int w, int h, Component label) {
		super(font, x, y, w, h, label);
	}
}
