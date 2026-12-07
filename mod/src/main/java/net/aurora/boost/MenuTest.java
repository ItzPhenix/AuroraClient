package net.aurora.boost;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;

final class MenuTest {
	private static int step;
	private static int wait;

	private MenuTest() {
	}

	static void install() {
		ClientTickEvents.END_CLIENT_TICK.register(MenuTest::tick);
	}

	private static void log(String m, Object... a) {
		AuroraBoost.LOGGER.info("MENUTEST " + m, a);
	}

	private static String name(Screen s) {
		return s == null ? "null" : s.getClass().getName() + "@" + Integer.toHexString(System.identityHashCode(s));
	}

	private static void tick(Minecraft mc) {
		if (wait > 0) {
			wait--;
			return;
		}
		wait = 20;
		Screen cur = net.aurora.boost.compat.Compat.screen(mc);
		switch (step) {
			case 0 -> {
				if (!(cur instanceof TitleScreen)) return;
				log("start: {}", name(cur));
				net.aurora.boost.compat.Compat.setScreen(mc, new VideoSettingsScreen(cur, mc, mc.options));
				step++;
			}
			case 1 -> {
				log("nach Video-Einstellungen: {}", name(cur));
				var list = net.aurora.boost.gui.ModConfigs.list();
				for (var e : list) log("modconfig {}", e.id());
				var sod = list.stream().filter(e -> e.id().equals("sodium")).findFirst().orElse(null);
				if (sod == null) {
					log("kein Sodium-Eintrag");
					step = 99;
					return;
				}
				net.aurora.boost.gui.ModConfigs.open(mc, sod, cur);
				step++;
			}
			case 2 -> {
				log("Sodium offen: {}", name(cur));
				try {
					Screen shader = (Screen) Class.forName("net.irisshaders.iris.gui.screen.ShaderPackScreen").getConstructor(Screen.class).newInstance(cur);
					net.aurora.boost.compat.Compat.setScreen(mc, shader);
					log("Shader-Menue gesetzt, aktuell: {}", name(net.aurora.boost.compat.Compat.screen(mc)));
				} catch (Throwable t) {
					log("Shader-Menue nicht moeglich: {}", t.toString());
				}
				step++;
			}
			case 3 -> {
				log("Shader-Menue offen: {}", name(cur));
				cur.onClose();
				step++;
			}
			case 4 -> {
				log("nach Fertig: {}", name(cur));
				if (cur != null && !(cur instanceof TitleScreen)) cur.onClose();
				step++;
			}
			case 5 -> {
				log("nach Esc: {}", name(cur));
				if (cur != null && !(cur instanceof TitleScreen)) cur.onClose();
				step++;
			}
			case 6 -> {
				log("nach Esc 2: {}", name(cur));
				mc.stop();
				step++;
			}
			default -> {
				if (step == 99) mc.stop();
			}
		}
	}
}
