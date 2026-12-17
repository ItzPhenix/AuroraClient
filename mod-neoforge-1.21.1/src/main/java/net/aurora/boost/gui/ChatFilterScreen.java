package net.aurora.boost.gui;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

public final class ChatFilterScreen extends PanelScreen {
	public ChatFilterScreen(@Nullable Screen parent) {
		super(parent, "chatfilter.title");
	}

	@Override
	protected int panelHeight() {
		return 130;
	}

	@Override
	protected void content() {
		AuroraConfig c = AuroraConfig.get();
		label(Tr.get("chatfilter.keywords"), px, py + 2, Theme.TEXT);
		box(px, py + 13, pw, 200, c.mentionKeywords, v -> {
			c.mentionKeywords = v;
			AuroraConfig.markDirty();
		});
		label(Tr.get("chatfilter.block"), px, py + 42, Theme.TEXT);
		box(px, py + 53, pw, 200, c.chatBlockWords, v -> {
			c.chatBlockWords = v;
			AuroraConfig.markDirty();
		});
		label(Tr.get("chatfilter.hint"), px, py + 80, Theme.TEXT_DIM);
	}
}
