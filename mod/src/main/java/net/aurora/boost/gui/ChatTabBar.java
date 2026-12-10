package net.aurora.boost.gui;

import net.aurora.boost.compat.Compat;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.ChatTabs;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;

public final class ChatTabBar {
	private ChatTabBar() {
	}

	private static final int H = 13;

	private static String label(ChatTabs.Tab t) {
		return Tr.get("chattab." + t.name().toLowerCase(java.util.Locale.ROOT));
	}

	public static void install(Minecraft mc, Screen screen) {
		if (!(screen instanceof ChatScreen)) return;
		ChatTabs.searching = false;
		ChatTabs.query = "";
		net.aurora.boost.compat.Compat.afterExtract(screen, (s, g, mx, my, d) -> render(s, g, mx, my));
		ScreenMouseEvents.allowMouseClick(screen).register((s, ev) -> !click(mc, s, ev.x(), ev.y()));
		ScreenKeyboardEvents.allowKeyPress(screen).register((s, ev) -> key(mc, s, ev.key(), ev.hasControlDown()));
		ScreenEvents.remove(screen).register(s -> {
			if (ChatTabs.searching || ChatTabs.tab != ChatTabs.Tab.ALL) {
				ChatTabs.searching = false;
				ChatTabs.query = "";
				refresh(mc);
			}
		});
	}

	private static EditBox input(Screen s) {
		for (var w : Screens.getWidgets(s)) if (w instanceof EditBox e) return e;
		return null;
	}

	public static void refresh(Minecraft mc) {
		((net.aurora.boost.mixin.ChatComponentInvoker) Compat.chat(mc)).aurora$refresh();
	}

	private static int[] rect(Screen s, int i) {
		var f = Fonts.small();
		int x = 2;
		ChatTabs.Tab[] all = ChatTabs.Tab.values();
		for (int k = 0; k < i; k++) x += f.width(label(all[k])) + 14;
		int w = i < all.length ? f.width(label(all[i])) + 10 : f.width(searchLabel()) + 10;
		return new int[] {x, s.height - 14 - H - 3, w, H};
	}

	private static String searchLabel() {
		return ChatTabs.searching ? Tr.get("chattab.search_on") : Tr.get("chattab.search");
	}

	private static void render(Screen s, GuiGraphicsExtractor g, int mx, int my) {
		if (!AuroraConfig.get().chatTabs) return;
		var f = Fonts.small();
		ChatTabs.Tab[] all = ChatTabs.Tab.values();
		for (int i = 0; i <= all.length; i++) {
			int[] r = rect(s, i);
			boolean on = i < all.length ? ChatTabs.tab == all[i] : ChatTabs.searching;
			boolean hover = mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
			Glass.fill(g, r[0], r[1], r[0] + r[2], r[1] + r[3], 6, on ? Theme.withAlpha(Theme.VIOLET, 0.85F) : hover ? 0x90202436 : 0x70000000);
			String t = i < all.length ? label(all[i]) : searchLabel();
			g.text(f, t, r[0] + 5, r[1] + 3, on ? 0xFFFFFFFF : 0xFFD0D4E4, false);
		}
		if (ChatTabs.searching) {
			EditBox in = input(s);
			String q = in == null ? "" : in.getValue();
			if (!q.equals(ChatTabs.query)) {
				ChatTabs.query = q;
				refresh(Minecraft.getInstance());
			}
		}
	}

	private static boolean click(Minecraft mc, Screen s, double mx, double my) {
		if (!AuroraConfig.get().chatTabs) return false;
		ChatTabs.Tab[] all = ChatTabs.Tab.values();
		for (int i = 0; i <= all.length; i++) {
			int[] r = rect(s, i);
			if (mx < r[0] || mx >= r[0] + r[2] || my < r[1] || my >= r[1] + r[3]) continue;
			if (i < all.length) ChatTabs.tab = all[i];
			else toggleSearch(mc, s);
			refresh(mc);
			return true;
		}
		return false;
	}

	private static void toggleSearch(Minecraft mc, Screen s) {
		EditBox in = input(s);
		ChatTabs.searching = !ChatTabs.searching;
		if (in != null) {
			in.setValue("");
			in.setFocused(true);
		}
		ChatTabs.query = "";
	}

	private static boolean key(Minecraft mc, Screen s, int key, boolean ctrl) {
		if (!AuroraConfig.get().chatTabs) return true;
		if (key == InputConstants.KEY_F && ctrl) {
			toggleSearch(mc, s);
			refresh(mc);
			return false;
		}
		if (ChatTabs.searching && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER)) return false;
		if (ChatTabs.searching && key == InputConstants.KEY_ESCAPE) {
			toggleSearch(mc, s);
			refresh(mc);
			return false;
		}
		return true;
	}
}
