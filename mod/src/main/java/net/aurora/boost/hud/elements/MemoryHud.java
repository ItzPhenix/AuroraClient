package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;

public final class MemoryHud extends TextHudElement {
	public MemoryHud() {
		super("memory", false, HudAnchor.TOP_RIGHT, 4, 60);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		Runtime rt = Runtime.getRuntime();
		long max = rt.maxMemory() / 1048576L;
		long used = (rt.totalMemory() - rt.freeMemory()) / 1048576L;
		int pct = (int) (used * 100 / Math.max(1, max));
		int color = pct < 70 ? Theme.GOOD : pct < 88 ? Theme.WARN : Theme.BAD;
		out.add(new Line("RAM", pct + "%  §7" + used + "/" + max + " MB", color));
	}
}
