package net.aurora.boost.hud.elements;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;

public final class ClockHud extends TextHudElement {
	private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("HH:mm");

	public ClockHud() {
		super("clock", false, HudAnchor.TOP_RIGHT, 4, 79);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		out.add(new Line(Tr.get("hud.time"), LocalTime.now().format(FORMAT), Theme.TEXT));
	}
}
