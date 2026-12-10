package net.aurora.boost.hud.elements;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.feature.DiscordVoice;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class DiscordHud extends HudElement {
	private static final int LINE = 15;
	private static final int AV = 12;
	private final List<DiscordVoice.Member> rows = new ArrayList<>();
	private String channel = "";
	private int width;

	public DiscordHud() {
		super("discord", true, HudAnchor.TOP_LEFT, 4, 96);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		rows.clear();
		channel = "";
		DiscordVoice.State s = DiscordVoice.active() ? DiscordVoice.state() : null;
		if (s != null && s.enabled() && s.connected() && s.channel() != null) {
			channel = s.channel();
			rows.addAll(s.members());
		}
		if (rows.isEmpty() && preview) {
			channel = "Allgemein";
			rows.add(new DiscordVoice.Member("1", "ItzPhenix", "", false, false, true));
			rows.add(new DiscordVoice.Member("2", "Freund", "", true, false, false));
		}
		if (rows.isEmpty()) return false;
		var f = Fonts.hud();
		int w = f.width(channel) + 14;
		for (DiscordVoice.Member m : rows) w = Math.max(w, AV + 8 + f.width(m.name()) + (m.mute() || m.deaf() ? 14 : 0));
		width = w + 14;
		return true;
	}

	@Override
	public int width() {
		return width;
	}

	@Override
	public int height() {
		return 16 + rows.size() * LINE;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		TextHudElement.background(g, width, height());
		var f = Fonts.hud();
		Glass.fill(g, 8, 5.5F, 12, 9.5F, 2, 0xFF5865F2);
		g.text(f, channel, 16, 4, Theme.TEXT_DIM, true);
		int y = 15;
		for (DiscordVoice.Member m : rows) {
			int x = 8;
			if (m.speaking() && !m.mute()) Glass.fill(g, x - 1.5F, y - 1.5F, x + AV + 1.5F, y + AV + 1.5F, AV / 2F + 1.5F, 0xFF23A55A);
			var tex = m.avatar().isEmpty() ? null : DiscordVoice.avatar(m.id());
			if (tex != null) g.blit(net.aurora.boost.compat.Compat.GUI_TEXTURED, tex, x, y, 0F, 0F, AV, AV, 64, 64, 64, 64, 0xFFFFFFFF);
			else {
				Glass.fill(g, x, y, x + AV, y + AV, AV / 2F, m.speaking() && !m.mute() ? 0xFF4752C4 : 0xFF5865F2);
				String c = m.name().isEmpty() ? "?" : m.name().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
				g.text(f, c, x + (AV - f.width(c) + 1) / 2, y + 2, 0xFFFFFFFF, false);
			}
			int col = m.speaking() && !m.mute() ? 0xFFFFFFFF : Theme.TEXT_DIM;
			g.text(f, m.name(), x + AV + 6, y + 2, col, true);
			if (m.mute() || m.deaf()) VoiceHud.mic(g, width - 11, y + 2, 0xFFED4245, true);
			y += LINE;
		}
	}
}
