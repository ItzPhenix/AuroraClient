package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.feature.Timers;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;

public final class TimerHud extends TextHudElement {
	public TimerHud() {
		super("timer", true, HudAnchor.TOP_LEFT, 4, 130);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		long watch = Timers.watchMillis();
		if (watch > 0) out.add(new Line(Tr.get("timer.watch"), Timers.format(watch, true), Timers.watchRunning() ? Theme.TEXT : Theme.TEXT_DIM));
		long left = Timers.countdownLeft();
		if (left >= 0) out.add(new Line(Tr.get("timer.countdown"), Timers.format(left + 999, false), left < 10_000 ? Theme.BAD : Theme.TEXT));
		if (out.isEmpty() && preview) out.add(new Line(Tr.get("timer.watch"), "01:23.4", Theme.TEXT));
	}
}
