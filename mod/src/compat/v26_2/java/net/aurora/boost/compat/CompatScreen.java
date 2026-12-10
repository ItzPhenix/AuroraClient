package net.aurora.boost.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class CompatScreen extends Screen {
	protected CompatScreen(Minecraft mc, Font font, Component title) {
		super(mc, font, title);
	}

	protected CompatScreen(Component title) {
		super(title);
	}
}
