package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;

public final class SessionHud extends TextHudElement {
	private Object connection;
	private long since;

	public SessionHud() {
		super("session", false, HudAnchor.TOP_RIGHT, 4, 95);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		if (mc.level == null) {
			if (preview) {
				out.add(new Line(Tr.get("hud.session"), "1:24:07", Theme.TEXT));
				out.add(new Line(Tr.get("hud.day"), "12  ·  18:30", Theme.TEXT));
			}
			return;
		}
		if (connection != mc.getConnection()) {
			connection = mc.getConnection();
			since = System.currentTimeMillis();
		}
		long s = (System.currentTimeMillis() - since) / 1000;
		out.add(new Line(Tr.get("hud.session"), String.format(java.util.Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60), Theme.TEXT));
		long t = mc.level.getOverworldClockTime();
		long day = t / 24000L + 1, tod = (t % 24000L + 6000L) % 24000L;
		boolean night = tod >= 19000 || tod < 5500;
		out.add(new Line(Tr.get("hud.day"), day + "  ·  " + String.format(java.util.Locale.ROOT, "%02d:%02d", tod / 1000, tod % 1000 * 60 / 1000), night ? Theme.CYAN : Theme.TEXT));
	}
}
