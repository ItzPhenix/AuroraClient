package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.feature.Notes;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;

public final class TodoHud extends TextHudElement {
	private static final int MAX = 6;

	public TodoHud() {
		super("todo", false, HudAnchor.TOP_RIGHT, 4, 200);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		if (mc.level != null) {
			for (Notes.Note n : Notes.here(mc)) {
				if (n.done) continue;
				if (out.size() >= MAX) break;
				out.add(new Line("•", n.text.length() > 40 ? n.text.substring(0, 39) + "…" : n.text, Theme.TEXT));
			}
		}
		if (out.isEmpty() && preview) out.add(new Line("•", Tr.get("hud.todo.sample"), Theme.TEXT));
	}
}
