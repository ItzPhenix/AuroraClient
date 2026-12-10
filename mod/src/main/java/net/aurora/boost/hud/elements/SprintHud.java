package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;

public final class SprintHud extends TextHudElement {
	public SprintHud() {
		super("sprint", false, HudAnchor.BOTTOM_LEFT, 4, 60);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		if (mc.player == null) {
			if (preview) out.add(new Line(Tr.get("hud.sprint.state"), Tr.get("hud.sprint.toggled"), Theme.TEXT));
			return;
		}
		boolean toggled = mc.options.toggleSprint().get() && mc.options.keySprint.isDown();
		boolean sneakToggled = mc.options.toggleCrouch().get() && mc.options.keyShift.isDown();
		String v = null;
		if (mc.player.getAbilities().flying) v = Tr.get("hud.sprint.flying");
		else if (mc.player.isShiftKeyDown()) v = Tr.get(sneakToggled ? "hud.sprint.sneak_toggled" : "hud.sprint.sneaking");
		else if (mc.player.isSprinting()) v = Tr.get(toggled ? "hud.sprint.toggled" : "hud.sprint.sprinting");
		else if (toggled) v = Tr.get("hud.sprint.toggled");
		if (v != null) out.add(new Line(Tr.get("hud.sprint.state"), v, Theme.TEXT));
	}
}
