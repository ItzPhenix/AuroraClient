package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;

public final class SpeedHud extends TextHudElement {
	private int tick = -1;
	private double speed;

	public SpeedHud() {
		super("speed", false, HudAnchor.TOP_LEFT, 4, 137);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		if (mc.player == null) {
			if (preview) out.add(new Line("", "4.3 m/s", Theme.TEXT));
			return;
		}
		if (tick != mc.player.tickCount) {
			tick = mc.player.tickCount;
			var moving = mc.player.getRootVehicle();
			double now = Math.hypot(moving.getX() - moving.xo, moving.getZ() - moving.zo) * 20;
			speed = now > 400 ? 0 : speed + (now - speed) * 0.5;
			if (speed < 0.05) speed = 0;
		}
		out.add(new Line("", String.format(java.util.Locale.ROOT, "%.1f m/s", speed), Theme.TEXT));
	}
}
