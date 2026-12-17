package net.aurora.boost.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.CommandKeys;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.aurora.boost.gfx.KeyEvent;
import org.jetbrains.annotations.Nullable;

public final class CommandKeysScreen extends PanelScreen {
	private int waiting = -1;

	public CommandKeysScreen(@Nullable Screen parent) {
		super(parent, "cmdkeys.title");
	}

	@Override
	protected int panelHeight() {
		return CommandKeys.SLOTS * 20 + 40;
	}

	@Override
	protected void content() {
		AuroraConfig c = AuroraConfig.get();
		int step = Math.min(20, (ph - 24) / CommandKeys.SLOTS);
		for (int i = 0; i < CommandKeys.SLOTS; i++) {
			int slot = i;
			int y = py + i * step;
			box(px, y, pw - 94, 200, c.commandSlots.get(i), v -> {
				c.commandSlots.set(slot, v);
				AuroraConfig.markDirty();
			});
			KeyMapping k = CommandKeys.KEYS[i];
			String name = waiting == i ? "> … <" : k.isUnbound() ? Tr.get("cmdkeys.unbound") : k.getTranslatedKeyMessage().getString();
			button(px + pw - 90, y, 90, name, () -> {
				waiting = slot;
				rebuild();
				setFocused(null);
			});
		}
		label(Tr.get("cmdkeys.hint"), px, py + CommandKeys.SLOTS * step + 2, Theme.TEXT_DIM);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (waiting < 0) return super.keyPressed(event);
		boolean escape = event.key() == InputConstants.KEY_ESCAPE;
		CommandKeys.KEYS[waiting].setKey(escape ? InputConstants.UNKNOWN : InputConstants.getKey(event.key(), event.scancode()));
		KeyMapping.resetMapping();
		minecraft.options.save();
		waiting = -1;
		rebuild();
		return true;
	}
}
