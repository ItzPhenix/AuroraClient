package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;

public final class SpeedHud extends TextHudElement {
	public SpeedHud() {
		super("speed", false, HudAnchor.TOP_LEFT, 4, 137);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		if (mc.player == null) {
			if (preview) out.add(new Line("", "4.3 m/s", Theme.TEXT));
			return;
		}
		var d = mc.player.getDeltaMovement();
		out.add(new Line("", String.format(java.util.Locale.ROOT, "%.1f m/s", Math.hypot(d.x, d.z) * 20), Theme.TEXT));
	}
}
