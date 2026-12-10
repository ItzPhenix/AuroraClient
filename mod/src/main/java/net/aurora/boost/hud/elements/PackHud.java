package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;

public final class PackHud extends TextHudElement {
	public PackHud() {
		super("packs", false, HudAnchor.TOP_LEFT, 4, 120);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		int n = 0;
		for (var p : mc.getResourcePackRepository().getSelectedPacks()) {
			if (!p.getId().startsWith("file/")) continue;
			String name = p.getTitle().getString().replaceAll("§.", "");
			if (name.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) name = name.substring(0, name.length() - 4);
			out.add(new Line(n++ == 0 ? Tr.get("hud.packs.label") : "", name, Theme.TEXT));
		}
		if (n == 0 && preview) out.add(new Line(Tr.get("hud.packs.label"), "Faithful 32x", Theme.TEXT));
	}
}
