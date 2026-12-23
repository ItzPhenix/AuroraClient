package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.feature.StreamMode;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;

public final class StreamHud extends TextHudElement {
	public StreamHud() {
		super("stream", true, HudAnchor.TOP_RIGHT, 4, 200);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		if (preview) {
			out.add(new Line("Twitch", net.aurora.boost.util.Tr.get("stream.channel"), Theme.TEXT));
			out.add(new Line("1", net.aurora.boost.util.Tr.get("stream.fx.chickens") + "  3", Theme.TEXT));
			return;
		}
		if (!StreamMode.active()) return;
		out.add(new Line("Twitch", StreamMode.status, Theme.CYAN));
		if (StreamMode.voting) {
			long left = Math.max(0, (StreamMode.voteEnds - System.currentTimeMillis()) / 1000);
			for (int i = 0; i < StreamMode.options.size(); i++) out.add(new Line(String.valueOf(i + 1), StreamMode.options.get(i).text() + "  \u00a77" + StreamMode.votes[i], Theme.TEXT));
			out.add(new Line("", "\u00a77" + net.aurora.boost.util.Tr.get("stream.hint", left), Theme.TEXT_DIM));
		} else if (!StreamMode.lastEffect.isEmpty() && System.currentTimeMillis() - StreamMode.lastEffectAt < 12_000) {
			out.add(new Line("", StreamMode.lastEffect, Theme.TEXT));
		}
		synchronized (StreamMode.holo) {
			for (String h : StreamMode.holo) out.add(new Line("", "\u00a7d" + h, Theme.TEXT));
		}
	}
}
