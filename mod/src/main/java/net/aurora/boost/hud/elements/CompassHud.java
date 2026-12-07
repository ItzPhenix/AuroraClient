package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;

public final class CompassHud extends TextHudElement {
	public CompassHud() {
		super("compass", false, HudAnchor.TOP_LEFT, 4, 95);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		if (mc.player == null) {
			if (preview) out.add(new Line("", "N  0°", Theme.TEXT));
			return;
		}
		float yaw = net.minecraft.util.Mth.wrapDegrees(mc.player.getYRot());
		float deg = (yaw + 180F) % 360F;
		String[] n = net.aurora.boost.util.Tr.get("compass").split(",");
		out.add(new Line("", n[Math.round(deg / 45F) % 8] + "  " + Math.round(deg) + "°", Theme.TEXT));
	}
}
