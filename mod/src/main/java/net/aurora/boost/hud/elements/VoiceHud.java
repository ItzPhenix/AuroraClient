package net.aurora.boost.hud.elements;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.social.Social;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class VoiceHud extends HudElement {
	private static final int LINE = 12;
	private final List<Social.VoiceMember> rows = new ArrayList<>();
	private int width;

	public VoiceHud() {
		super("voice", true, HudAnchor.TOP_RIGHT, 4, 60);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		rows.clear();
		for (Social.VoiceMember m : Social.party()) if (m.voice()) rows.add(m);
		if (rows.isEmpty() && preview) {
			rows.add(new Social.VoiceMember("Aurora", true, false, false, true));
			rows.add(new Social.VoiceMember("Friend", true, true, false, false));
		}
		if (rows.isEmpty()) return false;
		int w = 0;
		for (Social.VoiceMember m : rows) w = Math.max(w, net.aurora.boost.gui.Fonts.hud().width(m.name()));
		width = 5 + 9 + 5 + w + 12;
		return true;
	}

	@Override
	public int width() {
		return width;
	}

	@Override
	public int height() {
		return 6 + rows.size() * LINE - 2;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, width, height());
		int y = 4;
		for (Social.VoiceMember m : rows) {
			int col = m.muted() ? 0xFFEF4444 : m.speaking() ? 0xFF4ADE80 : 0xFF9CA3AF;
			mic(g, 7, y, col, m.muted());
			if (m.speaking() && !m.muted()) g.fill(3, y + 1, 4, y + 8, 0xFF4ADE80);
			g.text(net.aurora.boost.gui.Fonts.hud(), m.name(), 20, y, m.speaking() && !m.muted() ? Theme.GOOD : Theme.TEXT_DIM, true);
			if (m.deaf()) g.text(net.aurora.boost.gui.Fonts.hud(), "x", width - 9, y, 0xFFEF4444, true);
			y += LINE;
		}
	}

	private static void mic(GuiGraphicsExtractor g, int x, int y, int c, boolean slashed) {
		g.fill(x + 2, y, x + 5, y + 5, c);
		g.fill(x + 1, y + 4, x + 2, y + 5, c);
		g.fill(x + 5, y + 4, x + 6, y + 5, c);
		g.fill(x + 2, y + 5, x + 5, y + 6, c);
		g.fill(x + 3, y + 6, x + 4, y + 8, c);
		g.fill(x + 1, y + 8, x + 6, y + 9, c);
		if (slashed) {
			for (int i = 0; i < 9; i++) g.fill(x - 1 + i, y + 8 - i, x + i, y + 9 - i, 0xFFEF4444);
		}
	}
}
