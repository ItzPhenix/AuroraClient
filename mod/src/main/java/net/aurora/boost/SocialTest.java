package net.aurora.boost;

import java.nio.file.Files;
import net.aurora.boost.mixin.CreateWorldScreenInvoker;
import net.aurora.boost.social.Social;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;

final class SocialTest {
	private static int step;
	private static int wait;
	private static int waited;

	private SocialTest() {
	}

	static void install() {
		AuroraBoost.LOGGER.info("SOCIALTEST aktiv");
		ClientTickEvents.END_CLIENT_TICK.register(SocialTest::tick);
	}

	private static void log(String msg, Object... args) {
		AuroraBoost.LOGGER.info("SOCIALTEST " + msg, args);
	}

	private static void tick(Minecraft mc) {
		if (wait > 0) {
			wait--;
			return;
		}
		try {
			run(mc);
		} catch (Throwable t) {
			AuroraBoost.LOGGER.error("SOCIALTEST FAIL in Schritt " + step, t);
			step = 999;
			mc.stop();
		}
	}

	private static final boolean SHOTS = Boolean.getBoolean("aurora.boost.shots");
	private static int shotPhase = Boolean.getBoolean("aurora.boost.fbtest") ? -10 : System.getProperty("aurora.skin") != null ? -20 : -1;
	private static boolean joined;
	private static int joinStage;
	private static int modIdx;

	private static void shot(Minecraft mc, String name) {
		net.minecraft.client.Screenshot.grab(mc.gameDirectory, "aurora_social_" + name + ".png", net.aurora.boost.compat.Compat.mainTarget(mc), 1,
			c -> log("screenshot {} -> {}", name, c.getString()));
	}

	private static void shots(Minecraft mc) {
		switch (shotPhase) {
			case -10 -> {
				mc.player.connection.sendCommand("time set midnight");
				wait = 100;
				shotPhase = -11;
			}
			case -11 -> {
				shot(mc, "fb-off");
				net.aurora.boost.config.AuroraConfig.get().fullbright = true;
				wait = 60;
				shotPhase = -12;
			}
			case -12 -> {
				shot(mc, "fb-on");
				net.aurora.boost.config.AuroraConfig.get().fullbright = false;
				wait = 30;
				shotPhase = -1;
			}
			case -20 -> {
				mc.options.pauseOnLostFocus = false;
				net.aurora.boost.compat.Compat.setScreen(mc, null);
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
				wait = 60;
				shotPhase = -21;
			}
			case -21 -> {
				shot(mc, "skin");
				mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
				wait = 10;
				shotPhase = -1;
			}
			case -1 -> {
				var p = mc.player.blockPosition();
				net.aurora.boost.map.Waypoints.add(mc, "Basis", p.getX() + 22, p.getY(), p.getZ() - 14);
				net.aurora.boost.map.Waypoints.add(mc, "Mine", p.getX() - 70, p.getY() - 20, p.getZ() + 40);
				net.aurora.boost.map.Waypoints.add(mc, "Dorf", p.getX() + 140, p.getY(), p.getZ() + 5);
				net.aurora.boost.map.Waypoints.toggleBlock(mc, p.getX() + 3, p.getY() - 1, p.getZ() + 5);
				net.aurora.boost.map.Waypoints.add(mc, "Berg", p.getX() - 300, p.getY(), p.getZ() + 260);
				mc.player.setYRot(-30);
				wait = 100;
				shotPhase = -2;
			}
			case -2 -> {
				shot(mc, "minimap");
				wait = 15;
				shotPhase = 0;
			}
			case 0 -> {
				net.aurora.boost.compat.Compat.setScreen(mc, new BadgePreview());
				wait = 30;
				shotPhase++;
			}
			case 1 -> {
				shot(mc, "tabliste");
				wait = 20;
				shotPhase++;
			}
			case 2 -> {
				mc.options.keyPlayerList.setDown(false);
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.AuroraScreen(null));
				((net.aurora.boost.gui.AuroraScreen) net.aurora.boost.compat.Compat.screen(mc)).setTab(net.aurora.boost.gui.AuroraScreen.Tab.FRIENDS);
				wait = 30;
				shotPhase++;
			}
			case 3 -> {
				shot(mc, "freunde-tab");
				wait = 20;
				shotPhase++;
			}
			case 4 -> {
				net.aurora.boost.compat.Compat.setScreen(mc, new net.minecraft.client.gui.screens.options.VideoSettingsScreen(null, mc, mc.options));
				log("videosettings -> {}", net.aurora.boost.compat.Compat.screen(mc));
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.AuroraScreen(null));
				((net.aurora.boost.gui.AuroraScreen) net.aurora.boost.compat.Compat.screen(mc)).setTab(net.aurora.boost.gui.AuroraScreen.Tab.PERFORMANCE);
				wait = 30;
				shotPhase++;
			}
			case 5 -> {
				shot(mc, "video-ersetzt");
				((net.aurora.boost.gui.AuroraScreen) net.aurora.boost.compat.Compat.screen(mc)).setTab(net.aurora.boost.gui.AuroraScreen.Tab.MODS);
				wait = 30;
				shotPhase++;
			}
			case 6 -> {
				shot(mc, "mods-tab");
				wait = 20;
				shotPhase++;
				modIdx = 0;
				for (var e : net.aurora.boost.gui.ModConfigs.list()) log("modconfig {} ({})", e.name(), e.id());
			}
			case 7 -> {
				var list = net.aurora.boost.gui.ModConfigs.list();
				if (modIdx >= list.size()) {
					shotPhase = 80;
					net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.FriendsScreen(null));
					wait = 30;
					return;
				}
				var e = list.get(modIdx);
				net.aurora.boost.gui.ModConfigs.open(mc, e, net.aurora.boost.compat.Compat.screen(mc));
				log("opened {} -> {}", e.id(), net.aurora.boost.compat.Compat.screen(mc));
				wait = 60;
				shotPhase = 71;
			}
			case 80 -> {
				shot(mc, "freunde-menue");
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.ChatScreen(null, "Host_Fake"));
				wait = 50;
				shotPhase = 83;
			}
			case 83 -> {
				log("chat Host_Fake: {}", net.aurora.boost.social.Social.chat("Host_Fake"));
				shot(mc, "chat");
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.map.WaypointScreen(null));
				wait = 30;
				shotPhase = 81;
			}
			case 81 -> {
				shot(mc, "wegpunkte");
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.map.WorldMapScreen(null));
				wait = 80;
				shotPhase = 84;
			}
			case 84 -> {
				shot(mc, "weltkarte");
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.map.WaypointEditScreen(null, null, 10, 64, 10));
				wait = 20;
				shotPhase = 85;
			}
			case 85 -> {
				shot(mc, "wp-edit");
				net.aurora.boost.compat.Compat.setScreen(mc, new net.minecraft.client.gui.screens.PauseScreen(true));
				wait = 30;
				shotPhase = 86;
			}
			case 86 -> {
				shot(mc, "pause");
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.AuroraScreen(null));
				((net.aurora.boost.gui.AuroraScreen) net.aurora.boost.compat.Compat.screen(mc)).setTab(net.aurora.boost.gui.AuroraScreen.Tab.MAP);
				wait = 30;
				shotPhase = 82;
			}
			case 82 -> {
				shot(mc, "karten-tab");
				wait = 20;
				shotPhase = 8;
			}
			case 71 -> {
				shot(mc, "cfg-" + net.aurora.boost.gui.ModConfigs.list().get(modIdx).id());
				wait = 20;
				shotPhase = 72;
			}
			case 72 -> {
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.AuroraScreen(null));
				((net.aurora.boost.gui.AuroraScreen) net.aurora.boost.compat.Compat.screen(mc)).setTab(net.aurora.boost.gui.AuroraScreen.Tab.MODS);
				modIdx++;
				wait = 10;
				shotPhase = 7;
			}
			default -> {
				net.aurora.boost.compat.Compat.setScreen(mc, null);
				shotPhase = 9;
			}
		}
	}

	private static final class BadgePreview extends net.aurora.boost.compat.CompatScreen {
		BadgePreview() {
			super(Component.literal("Badge"));
		}

		@Override
		public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g, int mx, int my, float a) {
			int w = 200;
			int x = (width - w) / 2;
			int y = height / 2 - 50;
			g.fill(x - 8, y - 22, x + w + 8, y + 90, 0xCC000000);
			g.text(font, "Spielerliste", x, y - 14, 0xFFAAAAAA, false);
			String[] names = {"ItzPhenix", "Friend_Test", "Steve"};
			for (int i = 0; i < names.length; i++) {
				Component c = i < 2 ? Social.decorate(Component.literal(names[i]), names[i]) : Component.literal(names[i]);
				if (i < 2) c = Component.literal(" ").append(Component.literal("").withStyle(s -> s.withFont(new net.minecraft.network.chat.FontDescription.Resource(net.minecraft.resources.Identifier.fromNamespaceAndPath("aurora_boost", "aurora"))))).append(Component.literal(" " + names[i]));
				g.text(font, c, x, y + 4 + i * 14, 0xFFFFFFFF, true);
			}
			g.text(font, "Aurora-Spieler tragen das Logo vor dem Namen", x, y + 60, 0xFF8888AA, false);
		}
	}

	private static int picker;

	private static void run(Minecraft mc) throws Exception {
		switch (step) {
			case 0 -> {
				if (!(net.aurora.boost.compat.Compat.screen(mc) instanceof TitleScreen)) {
					if (++waited % 100 == 1) log("warte auf Titelmenue, screen={}", net.aurora.boost.compat.Compat.screen(mc));
					return;
				}
				log("titelmenue erreicht");
				net.aurora.boost.compat.Compat.setScreen(mc, new TitleScreen());
				CreateWorldScreen.testWorld(mc, () -> net.aurora.boost.compat.Compat.setScreen(mc, new TitleScreen()));
				wait = 40;
				step++;
			}
			case 1 -> {
				if (net.aurora.boost.compat.Compat.screen(mc) instanceof CreateWorldScreen cws) {
					log("erstelle testwelt");
					((CreateWorldScreenInvoker) cws).aurora$onCreate();
					waited = 0;
					step++;
				} else if (++waited % 100 == 1) {
					log("warte auf CreateWorldScreen, screen={}", net.aurora.boost.compat.Compat.screen(mc));
				}
			}
			case 2 -> {
				if (net.aurora.boost.compat.Compat.screen(mc) instanceof net.minecraft.client.gui.screens.ConfirmScreen cs) {
					for (var c : cs.children()) {
						if (c instanceof net.minecraft.client.gui.components.Button b && b.active) {
							log("bestaetige '{}'", b.getMessage().getString());
							b.onPress(net.aurora.boost.compat.Compat.enterKey());
							wait = 40;
							return;
						}
					}
				}
				if (mc.level == null || mc.player == null || picker == 0 && net.aurora.boost.compat.Compat.screen(mc) != null) {
					if (++waited % 100 == 1) log("warte auf Welt, screen={}", net.aurora.boost.compat.Compat.screen(mc));
					return;
				}
				waited = 0;
				if (++waited > 20 * 40) throw new IllegalStateException("Hub nicht erreicht: " + Social.status() + " " + Social.error());
				if (!Social.online()) return;
				log("hub online, verifiziert={}", Social.verified());
				Component c = Social.decorate(Component.literal("Tester"), "Tester");
				log("badge: text='{}' siblings={} font={}", c.getString(), c.getSiblings().size(), c.getSiblings().isEmpty() ? "-" : c.getSiblings().get(0).getStyle().getFont());
				for (String n : Social.incoming()) Social.friendOp("accept", n);
				if (Social.friends().isEmpty()) return;
				if (picker == 0) {
					net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.HostScreen(null));
					picker = 1;
					wait = 40;
					return;
				}
				var buttons = net.aurora.boost.compat.Compat.screen(mc).children().stream()
					.filter(w -> w instanceof net.minecraft.client.gui.components.Button).map(w -> (net.minecraft.client.gui.components.Button) w).toList();
				var confirm = buttons.stream().filter(b -> b.getMessage().getString().contains("(")
					&& !b.getMessage().getString().contains("(offline)")).findFirst().orElseThrow();
				if (picker == 1) {
					log("auswahl leer: '{}' aktiv={}", confirm.getMessage().getString(), confirm.active);
					shot(mc, "host-leer");
					buttons.get(0).onPress(net.aurora.boost.compat.Compat.enterKey());
					picker = 2;
					wait = 30;
					return;
				}
				if (picker == 2) {
					log("auswahl angehakt: '{}' aktiv={}", confirm.getMessage().getString(), confirm.active);
					shot(mc, "host-angehakt");
					picker = 3;
					wait = 20;
					return;
				}
				confirm.onPress(net.aurora.boost.compat.Compat.enterKey());
				log("startHosting -> null hosting={} published={} erlaubt={}", Social.hosting(), mc.getSingleplayerServer().isPublished(), Social.allowedCount());
				waited = 0;
				step++;
			}
			case 3 -> {
				for (String n : Social.incoming()) Social.friendOp("accept", n);
				if (++waited % 100 == 0) log("friends={} hosting={}", Social.friends().size(), Social.hosting());
				if (SHOTS && shotPhase != 9 && (shotPhase >= 7 || !Social.friends().isEmpty())) {
					shots(mc);
					return;
				}
				if (!joined && (!SHOTS || shotPhase == 9) && Files.exists(mc.gameDirectory.toPath().resolve("join-go"))) {
					joined = true;
					Social.stopHosting(mc);
					log("join Host_Fake: friends={}", Social.friends());
					Social.join(mc, "Host_Fake", new net.minecraft.client.gui.screens.TitleScreen());
					wait = 80;
					joinStage = 1;
					return;
				}
				if (joinStage == 1) {
					net.aurora.boost.compat.Compat.setScreen(mc, new net.minecraft.client.gui.screens.TitleScreen());
					wait = 60;
					joinStage = 2;
					return;
				}
				if (joinStage == 2) {
					shot(mc, "titel-freunde");
					wait = 30;
					joinStage = 3;
					return;
				}
				boolean done = Files.exists(mc.gameDirectory.toPath().resolve("social-done"));
				if (done || waited > 20 * 150) {
					log("hosting vor Ende={} ende={}", Social.hosting(), done ? "marker" : "timeout");
					Social.stopHosting(mc);
					log("hosting nach stop={}", Social.hosting());
					log("DONE");
					step++;
					mc.stop();
				}
			}
			default -> {
			}
		}
	}
}
