package net.aurora.boost;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;

final class WorldTest {
	private static int step;
	private static int wait;
	private static int ticks;
	private static long frames0;

	private WorldTest() {
	}

	static void install() {
		ClientTickEvents.END_CLIENT_TICK.register(WorldTest::tick);
	}

	private static void log(String m, Object... a) {
		AuroraBoost.LOGGER.info("WORLDTEST " + m, a);
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, "aurora_world_" + name + ".png", net.aurora.boost.compat.Compat.mainTarget(mc), 1, c -> log("screenshot {}", name));
	}

	private static void tick(Minecraft mc) {
		if (wait > 0) {
			wait--;
			return;
		}
		switch (step) {
			case 100 -> {
				if (!(net.aurora.boost.compat.Compat.screen(mc) instanceof TitleScreen ts)) return;
				if (++ticks < 20 * 12) return;
				net.aurora.boost.feature.AutoRelog.remember(ts, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString("127.0.0.1:1"),
					new net.minecraft.client.multiplayer.ServerData("t", "127.0.0.1:1", net.minecraft.client.multiplayer.ServerData.Type.OTHER));
				net.aurora.boost.compat.Compat.setScreen(mc, new net.minecraft.client.gui.screens.DisconnectedScreen(ts, net.minecraft.network.chat.Component.literal("Verbindung getrennt"),
					net.minecraft.network.chat.Component.translatable("disconnect.loginFailedInfo.invalidSession")));
				wait = 12;
				step = 101;
			}
			case 101 -> {
				shot(mc, "relog");
				step = 102;
				wait = 5;
			}
			case 102 -> {
				if (net.aurora.boost.compat.Compat.screen(mc) instanceof net.minecraft.client.gui.screens.ConnectScreen) {
					log("relog: Verbindungsversuch gestartet, Token jetzt: {}", mc.getUser().getAccessToken());
					step = 103;
					wait = 30;
				}
			}
			case 103 -> {
				mc.stop();
				step = 99;
			}
			case 0 -> {
				if (!(net.aurora.boost.compat.Compat.screen(mc) instanceof TitleScreen)) return;
				if (System.getProperty("aurora.boost.relogtest") != null) {
					step = 100;
					return;
				}
				String w = System.getProperty("aurora.boost.openworld");
				log("oeffne {}", w);
				mc.createWorldOpenFlows().openWorld(w, () -> log("abgebrochen"));
				step++;
			}
			case 1 -> {
				if (net.aurora.boost.compat.Compat.screen(mc) instanceof ConfirmScreen cs) {
					for (var c : cs.children()) {
						if (c instanceof net.minecraft.client.gui.components.Button b && b.active) {
							log("bestaetige {}", b.getMessage().getString());
							b.onPress(new net.minecraft.client.input.KeyEvent(257, 0, 0));
							wait = 40;
							return;
						}
					}
				}
				if (mc.level == null || mc.player == null) return;
				if (net.aurora.boost.compat.Compat.screen(mc) != null) {
					net.aurora.boost.compat.Compat.setScreen(mc, null);
					return;
				}
				if (++ticks < 20 * 22) return;
				var p = mc.player.blockPosition();
				log("in Welt: pos={} dim={} chunks", p, mc.level.dimension().identifier());
				int px = p.getX();
				int pz = p.getZ();
				int known = 0;
				int total = 0;
				for (int dx = -48; dx <= 48; dx += 2) {
					for (int dz = -48; dz <= 48; dz += 2) {
						total++;
						if (net.aurora.boost.map.MapStore.colorAt(px + dx, pz + dz) != 0) known++;
					}
				}
				log("Karte: bekannt {}/{} colorAt(spieler)={} version={}", known, total, Integer.toHexString(net.aurora.boost.map.MapStore.colorAt(px, pz)), net.aurora.boost.map.MapStore.version());
				log("Textur: {}", net.aurora.boost.map.MapSampler.debug());
				shot(mc, "minimap");
				wait = 20;
				step++;
			}
			case 2 -> {
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.map.WorldMapScreen(null));
				wait = 60;
				step = 3;
			}
			case 3 -> {
				if (net.aurora.boost.compat.Compat.screen(mc) instanceof net.aurora.boost.map.WorldMapScreen wm) {
					double before = wm.centerX();
					var info = new net.minecraft.client.input.MouseButtonInfo(1, 0);
					wm.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(300, 120, info), false);
					wm.mouseDragged(new net.minecraft.client.input.MouseButtonEvent(340, 120, info), 40, 0);
					log("Ziehen: Mitte x {} -> {}", before, wm.centerX());
				}
				wait = 5;
				step = 31;
			}
			case 31 -> {
				shot(mc, "weltkarte");
				wait = 20;
				step = 5;
			}
			case 5 -> {
				net.aurora.boost.compat.Compat.setScreen(mc, null);
				try {
					var f = net.aurora.boost.social.Social.class.getDeclaredField("party");
					f.setAccessible(true);
					f.set(null, java.util.List.of(
						new net.aurora.boost.social.Social.VoiceMember("ItzPhenix", true, false, false, true),
						new net.aurora.boost.social.Social.VoiceMember("Steve", true, true, false, false),
						new net.aurora.boost.social.Social.VoiceMember("Alex", true, false, true, false)));
				} catch (ReflectiveOperationException e) {
					log("party-Fehler {}", e.toString());
				}
				var p = mc.player.blockPosition();
				mc.player.setYRot(-90F);
				mc.player.setXRot(32F);
				net.aurora.boost.map.Waypoints.toggleBlock(mc, p.getX() + 3, p.getY() - 2, p.getZ());
				net.aurora.boost.config.AuroraConfig.get().waypointOutlineOccluded = true;
				wait = 30;
				step = 6;
			}
			case 6 -> {
				shot(mc, "wp_verdeckt");
				wait = 20;
				step = 7;
			}
			case 7 -> {
				net.aurora.boost.config.AuroraConfig.get().waypointOutlineOccluded = false;
				wait = 10;
				step = 8;
			}
			case 8 -> {
				shot(mc, "wp_sichtbar");
				wait = 20;
				step = 9;
			}
			case 9 -> {
				var srv = mc.getSingleplayerServer();
				var uuid = mc.player.getUUID();
				srv.execute(() -> {
					var sp = srv.getPlayerList().getPlayer(uuid);
					var box = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHULKER_BOX);
					box.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(java.util.List.of(
						new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 12),
						new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE, 3),
						new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_INGOT, 2),
						new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_LOG, 64),
						new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENDER_PEARL, 16))));
					sp.getInventory().setItem(0, box);
				});
				wait = 20;
				step = 10;
			}
			case 10 -> {
				net.aurora.boost.compat.Compat.setScreen(mc, new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
				wait = 10;
				step = 11;
			}
			case 11 -> {
				try {
					var scr = net.aurora.boost.compat.Compat.screen(mc);
					var cls = net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class;
					var fl = cls.getDeclaredField("leftPos");
					var ft = cls.getDeclaredField("topPos");
					fl.setAccessible(true);
					ft.setAccessible(true);
					var slot = mc.player.inventoryMenu.slots.get(36);
					double gs = mc.getWindow().getGuiScale();
					double x = ((int) fl.get(scr) + slot.x + 8) * gs;
					double y = ((int) ft.get(scr) + slot.y + 8) * gs;
					var mh = mc.mouseHandler.getClass();
					var fx = mh.getDeclaredField("xpos");
					var fy = mh.getDeclaredField("ypos");
					fx.setAccessible(true);
					fy.setAccessible(true);
					fx.setDouble(mc.mouseHandler, x);
					fy.setDouble(mc.mouseHandler, y);
				} catch (ReflectiveOperationException e) {
					log("Cursor-Fehler {}", e.toString());
				}
				wait = 15;
				step = 12;
			}
			case 12 -> {
				shot(mc, "shulker");
				wait = 20;
				step = 20;
			}
			case 20 -> {
				var c = net.aurora.boost.config.AuroraConfig.get();
				c.crosshairCustom = true;
				c.crosshairStyle = 2;
				c.crosshairR = 34;
				c.crosshairG = 211;
				c.crosshairB = 238;
				c.crosshairSize = 6;
				c.crosshairThickness = 1;
				c.crosshairDot = true;
				net.aurora.boost.compat.Compat.setScreen(mc, null);
				mc.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES, net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.ALWAYS_ON);
				wait = 20;
				step = 21;
			}
			case 21 -> {
				shot(mc, "crosshair_hitbox");
				wait = 15;
				step = 22;
			}
			case 22 -> {
				mc.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES, net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.NEVER);
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.CrosshairScreen(null));
				wait = 15;
				step = 23;
			}
			case 23 -> {
				shot(mc, "crosshair_editor");
				wait = 20;
				step = 13;
			}
			case 13 -> {
				net.aurora.boost.compat.Compat.setScreen(mc, null);
				log("vor AFK: rd={} sim={} master={}", mc.options.renderDistance().get(), mc.options.simulationDistance().get(), mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).get());
				frames0 = net.aurora.boost.hud.HudManager.renderedFrames();
				net.aurora.boost.feature.AfkMode.enter(mc);
				wait = 100;
				step = 14;
			}
			case 14 -> {
				log("AFK-Frames in 5 s: {} limit={} vsync={}", net.aurora.boost.hud.HudManager.renderedFrames() - frames0, mc.getFramerateLimitTracker().getFramerateLimit(), mc.options.enableVsync().get());
				log("AFK: aktiv={} rd={} sim={} master={} fps={} screen={}", net.aurora.boost.feature.AfkMode.active(), mc.options.renderDistance().get(), mc.options.simulationDistance().get(), mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).get(), mc.getFps(), net.aurora.boost.compat.Compat.screen(mc) == null ? "null" : net.aurora.boost.compat.Compat.screen(mc).getClass().getSimpleName());
				shot(mc, "afk");
				wait = 40;
				step = 15;
			}
			case 15 -> {
				net.aurora.boost.feature.AfkMode.leave(mc);
				wait = 20;
				step = 16;
			}
			case 16 -> {
				log("nach AFK: aktiv={} rd={} sim={} master={} screen={}", net.aurora.boost.feature.AfkMode.active(), mc.options.renderDistance().get(), mc.options.simulationDistance().get(), mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).get(), net.aurora.boost.compat.Compat.screen(mc) == null ? "null" : net.aurora.boost.compat.Compat.screen(mc).getClass().getSimpleName());
				step = 70;
			}
			case 70 -> {
				net.aurora.boost.feature.Freecam.toggle(mc);
				net.aurora.boost.feature.Freecam.turn(900, 0);
				wait = 30;
				step = 71;
			}
			case 71 -> {
				log("freecam: aktiv={} pos={} spieler={}", net.aurora.boost.feature.Freecam.isActive(), net.aurora.boost.feature.Freecam.position(1F), mc.player.position());
				shot(mc, "freecam");
				wait = 20;
				step = 72;
			}
			case 72 -> {
				net.aurora.boost.feature.Freecam.toggle(mc);
				log("freecam aus: {}", net.aurora.boost.feature.Freecam.isActive());
				step = 80;
			}
			case 80 -> {
				try {
					log("settings save: {} Dateien", net.aurora.boost.feature.SettingsProfiles.save(mc, "Test Profil"));
				} catch (Exception e) {
					log("settings save FEHLER {}", e.toString());
				}
				log("settings library: {}", net.aurora.boost.feature.SettingsProfiles.library(mc).size());
				net.aurora.boost.compat.Compat.setScreen(mc, new net.aurora.boost.gui.SettingsProfileScreen(null));
				wait = 20;
				step = 81;
			}
			case 81 -> {
				shot(mc, "settings_profiles");
				wait = 20;
				step = 82;
			}
			case 82 -> {
				var as = new net.aurora.boost.gui.AuroraScreen(null);
				net.aurora.boost.compat.Compat.setScreen(mc, as);
				as.setTab(net.aurora.boost.gui.AuroraScreen.Tab.CROSSHAIR);
				wait = 20;
				step = 83;
			}
			case 83 -> {
				shot(mc, "tab_crosshair");
				wait = 20;
				step = 84;
			}
			case 84 -> {
				try {
					var ctor = net.minecraft.client.gui.screens.options.OptionsScreen.class.getConstructors()[0];
					net.aurora.boost.compat.Compat.setScreen(mc, (net.minecraft.client.gui.screens.Screen) (ctor.getParameterCount() == 3 ? ctor.newInstance(null, mc.options, false) : ctor.newInstance(null, mc.options)));
				} catch (Exception e) {
					log("options FEHLER {}", e.toString());
				}
				wait = 20;
				step = 85;
			}
			case 85 -> {
				shot(mc, "options_screen");
				wait = 20;
				step = 86;
			}
			case 86 -> {
				net.aurora.boost.compat.Compat.setScreen(mc, null);
				net.aurora.boost.config.AuroraConfig.get().crosshairCustom = true;
				mc.options.keyPlayerList.setDown(true);
				wait = 20;
				step = 87;
			}
			case 87 -> {
				shot(mc, "minimap_heads");
				wait = 20;
				step = 88;
			}
			case 88 -> {
				mc.options.keyPlayerList.setDown(false);
				var c = net.aurora.boost.config.AuroraConfig.get();
				c.cosCape = "flame";
				c.cosTitle = "pro";
				c.cosColor = "gold";
				c.cosWings = System.getProperty("aurora.test.wings", "");
				c.cosHalo = "";
				c.cosWing3 = "";
				c.cosHat = "";
				for (String t : net.aurora.boost.feature.Cosmetics.TITLES) {
					if (t.isEmpty()) continue;
					mc.player.sendSystemMessage(net.minecraft.network.chat.Component.empty().append(net.aurora.boost.social.Social.badge(t)).append(net.minecraft.network.chat.Component.literal(" Tester  " + t)));
				}
				mc.player.setXRot(15F);
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
				wait = 40;
				step = 89;
			}
			case 89 -> {
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
				mc.options.keyUp.setDown(true);
				wait = 30;
				step = 90;
			}
			case 90 -> {
				shot(mc, "cape_back");
				mc.options.keyUp.setDown(false);
				wait = 50;
				step = 93;
			}
			case 93 -> {
				shot(mc, "cape_stand");
				var c3 = net.aurora.boost.config.AuroraConfig.get();
				c3.cosWing3 = "demon";
				c3.cosHat = "viking";
				mc.player.setYRot(mc.player.getYRot() + 140F);
				wait = 25;
				step = 96;
			}
			case 96 -> {
				shot(mc, "hat_front");
				wait = 10;
				step = 91;
			}
			case 91 -> {
				mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
				var cs = new net.aurora.boost.gui.AuroraScreen(null);
				net.aurora.boost.compat.Compat.setScreen(mc, cs);
				cs.setTab(net.aurora.boost.gui.AuroraScreen.Tab.COSMETICS);
				wait = 20;
				step = 92;
			}
			case 92 -> {
				shot(mc, "tab_cosmetics");
				if (net.aurora.boost.compat.Compat.screen(mc) instanceof net.aurora.boost.gui.AuroraScreen as) as.setScroll(330);
				wait = 15;
				step = 97;
			}
			case 97 -> {
				shot(mc, "tab_cosmetics2");
				if (net.aurora.boost.compat.Compat.screen(mc) instanceof net.aurora.boost.gui.AuroraScreen as) as.setScroll(640);
				wait = 15;
				step = 98;
			}
			case 98 -> {
				shot(mc, "tab_cosmetics3");
				net.aurora.boost.compat.Compat.setScreen(mc, null);
				step = 94;
			}
			case 94 -> {
				net.aurora.boost.feature.StreamMode.forced = true;
				net.aurora.boost.feature.StreamMode.simulate("Viewer1", "!chickens 4");
				net.aurora.boost.feature.StreamMode.simulate("Viewer2", "!holo Hallo Chat!");
				net.aurora.boost.feature.StreamMode.simulate("Viewer3", "!speed");
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
				wait = 60;
				step = 95;
			}
			case 95 -> {
				int chickens = 0;
				for (var en : mc.level.entitiesForRendering()) if (en instanceof net.minecraft.world.entity.animal.chicken.Chicken) chickens++;
				log("Stream: Huehner={} speed={}", chickens, mc.player.hasEffect(net.minecraft.world.effect.MobEffects.SPEED));
				shot(mc, "stream");
				step = 4;
			}
			case 4 -> {
				mc.stop();
				step = 99;
			}
			default -> {
			}
		}
	}
}
