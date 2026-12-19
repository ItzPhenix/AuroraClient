package net.aurora.boost.gui;

import java.util.List;
import net.aurora.boost.compat.Compat;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;

final class EssentialMenu {
	private static final List<String> COLUMN = List.of("<essential_invite_host>", "<essential_social>", "<essential_wardrobe>", "<essential_pictures>", "<essential_settings>", "<essential_account>");
	private static final List<String> HIDDEN = List.of("<essential_player>", "<essential_wardrobe_2>");
	private static final int WIDE = 80;

	private EssentialMenu() {
	}

	static int arrange(Screen s, MenuChrome.Layout l) {
		int x = l.x() + l.w() + 6;
		int right = 0;
		AbstractWidget[] column = new AbstractWidget[COLUMN.size()];
		for (GuiEventListener e : s.children()) {
			if (!(e instanceof AbstractWidget w) || !MenuChrome.essential(w)) continue;
			String id = w.getMessage().getString();
			if (HIDDEN.contains(id)) Compat.setVisible(w, false);
			else if (COLUMN.contains(id)) column[COLUMN.indexOf(id)] = w;
		}
		int y = l.contentTop();
		for (AbstractWidget w : column) {
			if (w == null) continue;
			boolean icon = w.getMessage().getString().equals("<essential_account>");
			int width = icon ? 20 : WIDE;
			int height = icon ? 20 : MenuChrome.BTN_H;
			w.setX(x);
			w.setY(y);
			w.setWidth(width);
			w.setHeight(height);
			y += height + MenuChrome.GAP;
			right = Math.max(right, x + width);
		}
		return right;
	}
}
