package net.aurora.boost;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.FrameStats;
import net.aurora.boost.feature.Presets;
import net.aurora.boost.feature.Zoom;
import net.aurora.boost.gui.AuroraScreen;
import net.aurora.boost.gui.HudEditScreen;
import net.aurora.boost.hud.HudManager;
import net.aurora.boost.mixin.CreateWorldScreenInvoker;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;

public final class SelfTest {
	public static volatile String lastTitle = "";
	public static volatile long menuFrames;
	private static int step;
	private static int wait;
	private static boolean savedFullbright;
	private static boolean savedTimestamps;

	private SelfTest() {
	}

	static void install() {
		AuroraBoost.LOGGER.info("SELFTEST aktiv");
		ClientTickEvents.END_CLIENT_TICK.register(SelfTest::tick);
	}

	private static void log(String msg, Object... args) {
		AuroraBoost.LOGGER.info("SELFTEST " + msg, args);
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, "aurora_selftest_" + name + ".png", net.aurora.boost.compat.Compat.mainTarget(mc), 1,
			c -> log("screenshot {} -> {}", name, c.getString()));
	}

	private static void tick(Minecraft mc) {
		if (wait > 0) {
			wait--;
			return;
		}
		try {
			run(mc);
		} catch (Throwable t) {
			AuroraBoost.LOGGER.error("SELFTEST FAIL in Schritt " + step, t);
			step = 999;
			mc.stop();
		}
	}

	private static void run(Minecraft mc) {
		switch (step) {
			case 0 -> {
				if (!(net.aurora.boost.compat.Compat.screen(mc) instanceof TitleScreen)) return;
				log("title-screen erreicht, Fenstertitel='{}', launcher={}", lastTitle, AuroraBoost.launchedByAurora());
				wait = 40;
				step++;
			}
			case 1 -> {
				net.aurora.boost.compat.Compat.setScreen(mc, new AuroraScreen(net.aurora.boost.compat.Compat.screen(mc)));
				wait = 20;
				step++;
			}
			case 2, 3, 4, 5 -> {
				if (!(net.aurora.boost.compat.Compat.screen(mc) instanceof AuroraScreen s)) throw new IllegalStateException("Aurora-Menü nicht offen: " + net.aurora.boost.compat.Compat.screen(mc));
				AuroraScreen.Tab tab = new AuroraScreen.Tab[] {AuroraScreen.Tab.PERFORMANCE, AuroraScreen.Tab.HUD, AuroraScreen.Tab.COMFORT, AuroraScreen.Tab.ABOUT}[step - 2];
				if (s.tab() != tab) {
					s.setTab(tab);
					wait = 15;
					return;
				}
				log("menu offen, tab={} frames={}", tab, menuFrames);
				shot(mc, "menu_" + tab.name().toLowerCase(java.util.Locale.ROOT));
				wait = 10;
				step++;
			}
			case 6 -> {
				net.aurora.boost.compat.Compat.setScreen(mc, new HudEditScreen(net.aurora.boost.compat.Compat.screen(mc)));
				wait = 20;
				step++;
			}
			case 7 -> {
				log("hud-editor offen: {}", net.aurora.boost.compat.Compat.screen(mc) instanceof HudEditScreen);
				shot(mc, "hud_editor");
				wait = 10;
				step++;
			}
			case 8 -> {
				net.aurora.boost.compat.Compat.setScreen(mc, new TitleScreen());
				CreateWorldScreen.testWorld(mc, () -> net.aurora.boost.compat.Compat.setScreen(mc, new TitleScreen()));
				wait = 40;
				step++;
			}
			case 9 -> {
				if (net.aurora.boost.compat.Compat.screen(mc) instanceof CreateWorldScreen cws) {
					log("erstelle Testwelt");
					((CreateWorldScreenInvoker) cws).aurora$onCreate();
					step++;
				}
			}
			case 10 -> {
				if (mc.level == null || mc.player == null || net.aurora.boost.compat.Compat.screen(mc) != null) return;
				log("welt betreten, Fenstertitel='{}'", lastTitle);
				for (var e : HudManager.ELEMENTS) e.config().enabled = true;
				mc.player.connection.sendCommand("effect give @s minecraft:speed 120 1");
				mc.player.connection.sendCommand("item replace entity @s armor.head with minecraft:diamond_helmet");
				mc.player.connection.sendCommand("item replace entity @s weapon.mainhand with minecraft:netherite_sword");
				wait = 100;
				step++;
			}
			case 11 -> {
				log("hud frames={} fps={} 1%low={}", HudManager.renderedFrames(), mc.getFps(), FrameStats.onePercentLow());
				for (var e : HudManager.ELEMENTS) {
					boolean shown = e.prepare(mc, false);
					log("hud-element {} sichtbar={} groesse={}x{}", e.id, shown, shown ? e.width() : 0, shown ? e.height() : 0);
				}
				shot(mc, "hud_ingame");
				AuroraConfig cfg = AuroraConfig.get();
				savedFullbright = cfg.fullbright;
				savedTimestamps = cfg.chatTimestamps;
				cfg.fullbright = true;
				Zoom.setForced(true);
				wait = 30;
				step++;
			}
			case 12 -> {
				log("zoom aktiv, faktor={}", Zoom.currentFactor());
				for (var e : HudManager.ELEMENTS) {
					if (e.id.equals("status")) log("status-hud bei zoom/fullbright sichtbar={}", e.prepare(mc, false));
				}
				shot(mc, "zoom_fullbright");
				Zoom.setForced(false);
				AuroraConfig.get().fullbright = savedFullbright;
				int before = mc.options.renderDistance().get();
				Presets.BALANCED.apply(mc);
				log("preset BALANCED: renderDistance {} -> {}, particles={}", before, mc.options.renderDistance().get(), mc.options.particles().get());
				net.aurora.boost.compat.Compat.setScreen(mc, new AuroraScreen(null));
				wait = 20;
				step++;
			}
			case 13 -> {
				log("menu ingame offen: {} frames={}", net.aurora.boost.compat.Compat.screen(mc) instanceof AuroraScreen, menuFrames);
				shot(mc, "menu_ingame");
				net.aurora.boost.compat.Compat.setScreen(mc, null);
				AuroraConfig.get().chatTimestamps = true;
				mc.player.connection.sendCommand("kill");
				wait = 40;
				step++;
			}
			case 14 -> {
				log("spieler tot: {}", mc.player != null && mc.player.isDeadOrDying());
				AuroraConfig.get().chatTimestamps = savedTimestamps;
				shot(mc, "death");
				wait = 20;
				step++;
			}
			case 15 -> {
				log("DONE");
				step++;
				mc.stop();
			}
			default -> {
			}
		}
	}
}
