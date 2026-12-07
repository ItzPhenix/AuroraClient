package net.aurora.boost.feature;

import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.mixin.DisconnectedScreenAccessor;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class AutoRelog {
	private static final int MAX_TRIES = 4;
	private static final int DELAY_TICKS = 50;

	private static Screen parent;
	private static ServerAddress address;
	private static ServerData data;
	private static int tries;
	private static int countdown = -1;
	private static DisconnectedScreen armedFor;
	private static volatile int phase;

	private AutoRelog() {
	}

	public static void remember(Screen p, ServerAddress a, ServerData d) {
		if (a == null || d == null) return;
		parent = p;
		address = a;
		data = d;
	}

	public static void joined() {
		tries = 0;
		countdown = -1;
		armedFor = null;
	}

	private static boolean sessionProblem(DisconnectedScreen s) {
		var details = ((DisconnectedScreenAccessor) s).aurora$details();
		if (details == null) return false;
		Component reason = details.reason();
		if (reason.getContents() instanceof TranslatableContents tc) {
			String k = tc.getKey();
			if (k.contains("invalidSession") || k.contains("authservers_down") || k.contains("loginFailedInfo") || k.contains("disconnect.loginFailed")) return true;
		}
		String t = reason.getString().toLowerCase(java.util.Locale.ROOT);
		return t.contains("restart") && t.contains("launcher") || t.contains("neu") && t.contains("launcher") || t.contains("invalid session") || t.contains("ungültige sitzung") || t.contains("failed to verify username");
	}

	public static void tick(Minecraft mc) {
		if (!AuroraConfig.get().autoRelog) {
			countdown = -1;
			return;
		}
		Screen cur = net.aurora.boost.compat.Compat.screen(mc);
		if (!(cur instanceof DisconnectedScreen ds)) {
			if (!(cur instanceof ConnectScreen)) {
				countdown = -1;
				armedFor = null;
				tries = 0;
			}
			return;
		}
		if (armedFor != ds) {
			armedFor = ds;
			countdown = -1;
			if (address != null && data != null && sessionProblem(ds) && tries < MAX_TRIES) {
				phase = 0;
				if (AuthRefresh.available()) {
					phase = 1;
					countdown = 20 * 40;
					tries++;
					AuthRefresh.refresh(mc).thenAccept(ok -> mc.execute(() -> {
						if (armedFor != ds) return;
						if (ok) {
							phase = 0;
							countdown = DELAY_TICKS / 2;
						} else {
							phase = 2;
							countdown = -1;
						}
					}));
				} else {
					countdown = DELAY_TICKS;
				}
			} else tries = 0;
		}
		if (countdown < 0 || phase == 1) {
			if (phase == 1 && --countdown <= 0) phase = 2;
			return;
		}
		if (--countdown <= 0) {
			countdown = -1;
			if (!AuthRefresh.available()) tries++;
			AuroraBoost.LOGGER.info("Auto-Relog: neuer Verbindungsversuch {}/{} zu {}", tries, MAX_TRIES, data.ip);
			ConnectScreen.startConnecting(parent, mc, address, data, false, null);
		}
	}

	public static void render(GuiGraphicsExtractor g, Minecraft mc, Screen s) {
		if (!(s instanceof DisconnectedScreen) || armedFor != s) return;
		String t;
		if (phase == 1) t = Tr.get("autorelog.auth");
		else if (phase == 2 && countdown < 0) t = Tr.get("autorelog.failed");
		else if (countdown >= 0) t = Tr.get("autorelog", String.format(java.util.Locale.ROOT, "%.1f", countdown / 20.0), Math.max(1, tries), MAX_TRIES);
		else return;
		int w = net.aurora.boost.gui.Fonts.ui().width(t) + 16;
		int x = s.width / 2 - w / 2;
		int y = s.height - 40;
		net.aurora.boost.util.Draw.rounded(g, x, y, x + w, y + 18, 0xE0090B16);
		net.aurora.boost.util.Draw.border(g, x, y, x + w, y + 18, Theme.withAlpha(Theme.CYAN, 0.6F));
		g.text(net.aurora.boost.gui.Fonts.ui(), t, x + 8, y + 5, 0xFFFFFFFF, true);
	}
}
