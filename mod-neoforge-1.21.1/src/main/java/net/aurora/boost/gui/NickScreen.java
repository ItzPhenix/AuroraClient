package net.aurora.boost.gui;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

public final class NickScreen extends PanelScreen {
	public NickScreen(@Nullable Screen parent) {
		super(parent, "nick.title");
	}

	@Override
	protected int panelHeight() {
		return 96;
	}

	@Override
	protected void content() {
		AuroraConfig c = AuroraConfig.get();
		label(Tr.get("nick.name"), px, py + 2, Theme.TEXT);
		box(px, py + 13, pw, 16, c.nickName, v -> {
			c.nickName = v.replaceAll("[^A-Za-z0-9_]", "");
			AuroraConfig.markDirty();
		});
		label(Tr.get("nick.hint"), px, py + 40, Theme.TEXT_DIM);
	}
}
