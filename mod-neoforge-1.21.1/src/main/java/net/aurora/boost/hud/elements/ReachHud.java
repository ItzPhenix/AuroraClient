package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;

public final class ReachHud extends TextHudElement {
	public ReachHud() {
		super("reach", false, HudAnchor.TOP_LEFT, 4, 123);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		double r = net.aurora.boost.feature.HitStats.reach();
		if (preview) r = 2.87;
		if (r < 0) return;
		out.add(new Line("Reach", String.format(java.util.Locale.ROOT, "%.2f", r), Theme.TEXT));
	}
}
