package net.aurora.boost.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.social.Social;
import net.aurora.boost.util.Tr;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class FriendsPanel {
	public static final int W = 96;
	private static final int ROW = 14;
	private static final int Y = 92;

	private FriendsPanel() {
	}

	public interface Slot {
		int[] friendsSlot();
	}

	private static int[] slot(Screen s) {
		return s instanceof Slot sl ? sl.friendsSlot() : new int[] {s.width - W - 6, Y, s.height - 44};
	}

	private static List<Social.Friend> sorted() {
		List<Social.Friend> l = new ArrayList<>(Social.friends());
		l.sort(Comparator.comparing((Social.Friend f) -> !f.hosting()).thenComparing(f -> !f.online()).thenComparing(Social.Friend::name, String.CASE_INSENSITIVE_ORDER));
		return l;
	}

	private static int rows(Screen s, List<Social.Friend> l) {
		int[] sl = slot(s);
		return Math.min(l.size(), Math.max(1, (sl[2] - sl[1] - 20) / ROW));
	}

	public static void install(Minecraft mc, Screen screen) {
		net.aurora.boost.compat.Compat.afterExtract(screen, (s, g, mx, my, delta) -> render(mc, s, g, mx, my));
		ScreenMouseEvents.allowMouseClick(screen).register((s, ev) -> !click(mc, s, ev.x(), ev.y()));
	}

	private static final long SINCE = System.currentTimeMillis();

	private static boolean waiting() {
		if (Social.online()) return false;
		String st = Social.status();
		return "connecting".equals(st) || "offline".equals(st) && System.currentTimeMillis() - SINCE < 15000;
	}

	private static boolean enabled() {
		return AuroraConfig.get().socialEnabled && AuroraConfig.get().titleFriendsPanel && (Social.online() || waiting());
	}

	private static void render(Minecraft mc, Screen s, GuiGraphicsExtractor g, int mx, int my) {
		if (!enabled()) return;
		int[] sl = slot(s);
		if (sl == null) return;
		List<Social.Friend> l = sorted();
		int n = rows(s, l);
		int x = sl[0];
		int y = sl[1];
		int h = 16 + Math.max(1, n) * ROW + 4;
		if (net.aurora.boost.util.LiquidGlass.active()) net.aurora.boost.util.LiquidGlass.card(g, x, y, x + W, y + h, 8, 0x880B1424);
		else if (net.aurora.boost.util.Theme.clean) net.aurora.boost.util.Glass.tile(g, x, y, x + W, y + h, 8, 0xA00B1424, 0.8F);
		else g.fill(x, y, x + W, y + h, 0x99101222);
		if (!net.aurora.boost.util.Theme.clean) g.fill(x, y, x + W, y + 1, 0xFF8B5CF6);
		g.text(Fonts.ui(), Tr.get("panel.title", l.stream().filter(Social.Friend::online).count()), x + 6, y + 5, 0xFFFFFFFF, true);
		if (waiting()) {
			g.text(Fonts.ui(), "§7" + Tr.get("social.status.connecting"), x + 6, y + 20, 0xFFFFFFFF, false);
			return;
		}
		if (l.isEmpty()) {
			g.text(Fonts.ui(), "§7" + Tr.get("friends.none_short"), x + 6, y + 20, 0xFFFFFFFF, false);
			return;
		}
		for (int i = 0; i < n; i++) {
			Social.Friend f = l.get(i);
			int ry = y + 16 + i * ROW;
			boolean hover = mx >= x && mx < x + W && my >= ry && my < ry + ROW;
			if (hover) net.aurora.boost.util.Draw.rounded(g, x + 2, ry, x + W - 2, ry + ROW, 0x33FFFFFF);
			int color = f.hosting() ? 0xFF22D3EE : f.online() ? 0xFF7EE787 : 0xFF6B7090;
			net.aurora.boost.util.Draw.dot(g, x + 6, ry + 4, x + 10, ry + 8, color);
			String name = Tr.ellipsize(Fonts.ui(), f.name(), W - (f.hosting() ? 34 : 22));
			g.text(Fonts.ui(), name, x + 14, ry + 3, f.online() ? 0xFFFFFFFF : 0xFF8A8FB0, false);
			if (f.hosting()) g.text(Fonts.ui(), "▶", x + W - 12, ry + 3, 0xFF22D3EE, false);
		}
	}

	private static boolean click(Minecraft mc, Screen s, double mx, double my) {
		if (!enabled()) return false;
		int[] sl = slot(s);
		if (sl == null) return false;
		List<Social.Friend> l = sorted();
		int n = rows(s, l);
		int x = sl[0];
		int y = sl[1];
		if (mx < x || mx >= x + W || my < y || my >= y + 16 + Math.max(1, n) * ROW + 4) return false;
		if (my < y + 16) {
			net.aurora.boost.compat.Compat.setScreen(mc, new FriendsScreen(s));
			return true;
		}
		int i = (int) ((my - y - 16) / ROW);
		if (i >= 0 && i < n) {
			Social.Friend f = l.get(i);
			if (f.hosting()) Social.join(mc, f.name(), s);
			else if (f.ingame() && f.server() != null) Social.joinServer(mc, f.server(), s);
		}
		return true;
	}
}
