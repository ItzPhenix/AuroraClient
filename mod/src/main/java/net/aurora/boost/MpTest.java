package net.aurora.boost;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

final class MpTest {
	private static int step;
	private static int wait;
	private static int ticks;

	private MpTest() {
	}

	static void install() {
		ClientTickEvents.END_CLIENT_TICK.register(MpTest::tick);
	}

	private static void log(String m, Object... a) {
		AuroraBoost.LOGGER.info("MPTEST " + m, a);
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, "aurora_mp_" + name + ".png", net.aurora.boost.compat.Compat.mainTarget(mc), 1, c -> log("screenshot {}", name));
	}

	private static void tick(Minecraft mc) {
		if (wait > 0) {
			wait--;
			return;
		}
		String addr = System.getProperty("aurora.boost.mptest");
		switch (step) {
			case 0 -> {
				if (!(net.aurora.boost.compat.Compat.screen(mc) instanceof TitleScreen)) return;
				log("verbinde {}", addr);
				ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(addr), new ServerData("test", addr, ServerData.Type.OTHER), false, null);
				step++;
			}
			case 1 -> {
				if (mc.level == null || mc.player == null) return;
				if (++ticks < 20 * 25) return;
				log("in der Welt: chunks scannen fertig, player={}", mc.level.players().size());
				try {
					var rp = new net.minecraft.client.player.RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "Anderer"));
					rp.setId(99999);
					rp.setPos(mc.player.getX() + 12, mc.player.getY(), mc.player.getZ() + 6);
					mc.level.addEntity(rp);
					log("fremder Spieler hinzugefuegt, players={}", mc.level.players().size());
				} catch (Throwable t) {
					log("fremder Spieler nicht moeglich: {}", t.toString());
				}
				mc.player.setYRot(90);
				wait = 40;
				step++;
			}
			case 2 -> {
				shot(mc, "minimap-west");
				wait = 20;
				step++;
			}
			case 3 -> {
				mc.player.setYRot(0);
				wait = 40;
				step++;
			}
			case 4 -> {
				shot(mc, "minimap-sued");
				wait = 20;
				step++;
			}
			case 5 -> {
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.map.WorldMapScreen(null));
				wait = 60;
				step++;
			}
			case 6 -> {
				shot(mc, "weltkarte");
				wait = 20;
				step++;
			}
			case 7 -> {
				log("fertig");
				mc.stop();
				step++;
			}
			default -> {
			}
		}
	}
}
