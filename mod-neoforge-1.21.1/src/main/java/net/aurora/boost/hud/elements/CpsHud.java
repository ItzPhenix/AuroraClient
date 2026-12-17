package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.feature.CpsCounter;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;

public final class CpsHud extends TextHudElement {
	public CpsHud() {
		super("cps", false, HudAnchor.TOP_LEFT, 4, 81);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		out.add(new Line("CPS", CpsCounter.left() + " §7|§r " + CpsCounter.right(), Theme.TEXT));
	}
}
