package net.aurora.boost.hud.elements;

import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.feature.ChatStyle;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;

public final class ChatHud extends HudElement {
	private static final String[] SAMPLE = {"<Steve> Hallo zusammen!", "<Alex> Wer kommt mit in den Nether?", "✦ Aurora Boost: Chat-Vorschau", "<Steve> Bin gleich da"};
	private int w = 200;
	private int h = 70;

	public ChatHud() {
		super("chat", false, HudAnchor.BOTTOM_LEFT, 0, 40);
	}

	@Override
	public boolean globalScale() {
		return false;
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		double scale = mc.options.chatScale().get();
		w = (int) Math.round(ChatComponent.getWidth(mc.options.chatWidth().get()) * scale) + 8;
		h = (int) Math.round(ChatComponent.getHeight(mc.options.chatHeightUnfocused().get()) * scale);
		return preview;
	}

	@Override
	public int width() {
		return w;
	}

	@Override
	public int height() {
		return h;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		int lineH = 9;
		int n = Math.min(SAMPLE.length, Math.max(1, h / lineH));
		float vo = 1F;
		for (int i = 0; i < n; i++) {
			int y = h - (n - i) * lineH;
			int bg = ChatStyle.custom() ? ChatStyle.background(0xFF000000, vo) : 0x80000000;
			g.fill(0, y, w, y + lineH, bg);
			int bar = ChatStyle.bar(0xFF000000, vo);
			if ((bar >>> 24) > 0) g.fill(0, y, 2, y + lineH, bar);
			g.text(mc.font, SAMPLE[i], 4, y + 1, Theme.frost && ChatStyle.custom() ? 0xFF0B1220 : 0xFFFFFFFF, true);
		}
	}
}
