package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;

public final class ComboHud extends TextHudElement {
	public ComboHud() {
		super("combo", false, HudAnchor.TOP_LEFT, 4, 109);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		int c = net.aurora.boost.feature.HitStats.combo();
		if (preview) c = 5;
		if (c <= 0) return;
		out.add(new Line("Combo", String.valueOf(c), Theme.TEXT));
	}
}
