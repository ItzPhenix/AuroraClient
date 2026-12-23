package net.aurora.boost;

import net.aurora.boost.feature.CosmeticLayer;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.gui.AuroraScreen;
import net.aurora.boost.util.Theme;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;

final class StyleTest {
	private record Step(String shot, int ticks, Runnable action) {
	}

	private static final List<Step> STEPS = new ArrayList<>();
	private static int pos = -1;
	private static int wait;
	private static int phase;
	private static int worldTicks;
	private static boolean menusTitleDone;
	private static boolean menusGo;
	private static int loadTicks;
	private static int worldLoadTicks;
	private static int worldOutroTicks;

	private StyleTest() {
	}

	static void install() {
		ClientTickEvents.END_CLIENT_TICK.register(StyleTest::tick);
	}

	static void add(String shot, int ticks, Runnable action) {
		STEPS.add(new Step(shot, ticks, action));
	}

	private static AuroraScreen menu(Minecraft mc, AuroraScreen.Tab tab) {
		AuroraScreen s = new AuroraScreen(null);
		Compat.setScreen(mc, s);
		s.setTab(tab);
		return s;
	}

	private static void click(AuroraScreen s, int[] r, double fx) {
		var info = new net.minecraft.client.input.MouseButtonInfo(net.aurora.boost.gui.UiWidget.LEFT, 0);
		s.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(r[0] + r[2] * fx, r[1] + r[3] / 2.0, info), false);
	}

	private static void style(Minecraft mc, String style) {
		AuroraScreen s = menu(mc, AuroraScreen.Tab.COMFORT);
		click(s, s.styleRect(), Theme.CLEAN.equals(style) ? 0.75 : 0.25);
		AuroraBoost.LOGGER.info("STYLETEST Design nach Klick: {} (gewuenscht {})", AuroraConfig.get().guiStyle, style);
	}

	private static void plan(Minecraft mc) {
		for (var p : net.aurora.boost.feature.Presets.values()) AuroraBoost.LOGGER.info("STYLETEST beim Start: {} aktiv={}", p, p.active(mc));
		AuroraConfig c = AuroraConfig.get();
		AuroraBoost.LOGGER.info("STYLETEST Design beim Start: {}", c.guiStyle);
		style(mc, Theme.AURORA);
		c.hudShowBiome = true;
		mc.options.menuBackgroundBlurriness().set(0);
		mc.options.guiScale().set(3);
		var srv = mc.getSingleplayerServer();
		boolean world = mc.player != null;
		if (world) srv.execute(() -> {
			for (String cmd : new String[] {"time set noon", "weather clear", "gamemode creative @a", "tp @a ~ ~25 ~ 130 20", "effect give @a speed 300 1"}) {
				srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(srv.getPlayerList().getPlayers().get(0)).withPosition(srv.getPlayerList().getPlayers().get(0).position()).withSuppressedOutput(), cmd);
			}
		});
		if (world) {
			mc.player.getAbilities().mayfly = true;
			mc.player.getAbilities().flying = true;
		}
		add("a_hud", 20, () -> Compat.setScreen(mc, null));
		add("a_menu", 10, () -> menu(mc, AuroraScreen.Tab.PERFORMANCE));
		add("c_switch", 14, () -> style(mc, Theme.CLEAN));
		add("c_performance", 14, () -> menu(mc, AuroraScreen.Tab.PERFORMANCE));
		add("c_performance2", 10, () -> menu(mc, AuroraScreen.Tab.PERFORMANCE).setScroll(250));
		for (AuroraScreen.Tab t : AuroraScreen.Tab.values()) {
			if (t != AuroraScreen.Tab.PERFORMANCE) add("c_" + t.name().toLowerCase(java.util.Locale.ROOT), 10, () -> menu(mc, t));
		}
		for (var p : net.aurora.boost.feature.Presets.values()) for (String st : new String[] {Theme.AURORA, Theme.CLEAN}) {
			add("p_" + st + "_" + p.name().toLowerCase(java.util.Locale.ROOT), 8, () -> {
				AuroraScreen s = menu(mc, AuroraScreen.Tab.PERFORMANCE);
				s.setStyle(st);
				s = menu(mc, AuroraScreen.Tab.PERFORMANCE);
				StringBuilder state = new StringBuilder();
				for (var w : s.debugWidgets()) if (w instanceof net.aurora.boost.gui.UiRow r) for (var b : r.children()) {
					if (("preset." + p.name()).equals(b.id)) s.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(b.x + 5, b.y + 5, new net.minecraft.client.input.MouseButtonInfo(net.aurora.boost.gui.UiWidget.LEFT, 0)), false);
				}
				for (var w : s.debugWidgets()) if (w instanceof net.aurora.boost.gui.UiRow r) for (var b : r.children()) state.append(b.id).append('=').append(b.debugValue()).append(' ');
				AuroraBoost.LOGGER.info("STYLETEST Preset {} in {}: {}", p, st, state);
			});
		}
		add("c_input", 6, () -> {
			AuroraScreen s = menu(mc, AuroraScreen.Tab.PERFORMANCE);
			c.autoBoostTargetFps = 240;
			boolean sim = c.autoBoostSimulation;
			for (var w : s.debugWidgets()) {
				if ("autoboost.target".equals(w.id)) {
					var info = new net.minecraft.client.input.MouseButtonInfo(net.aurora.boost.gui.UiWidget.LEFT, 0);
					double y = w.y + w.h / 2.0 - s.scroll();
					s.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(w.x + 12 + (w.w - 24) * 0.5, y, info), false);
					int mid = c.autoBoostTargetFps;
					s.mouseDragged(new net.minecraft.client.input.MouseButtonEvent(w.x - 200, y, info), -300, 0);
					s.mouseReleased(new net.minecraft.client.input.MouseButtonEvent(w.x - 200, y, info));
					AuroraBoost.LOGGER.info("STYLETEST Regler: Mitte={} (erwartet 135), links={} (erwartet 30)", mid, c.autoBoostTargetFps);
				}
				if ("autoboost.simulation".equals(w.id)) click(s, new int[] {w.x, w.y, w.w, w.h}, 0.5);
			}
			AuroraBoost.LOGGER.info("STYLETEST Schalter umgelegt: {}", sim != c.autoBoostSimulation);
			c.autoBoostSimulation = sim;
			s.mouseScrolled(s.width / 2.0, s.height / 2.0, 0, -5);
			AuroraBoost.LOGGER.info("STYLETEST Mausrad rollt: {}", s.scroll() > 0);
			click(s, s.tabRect(AuroraScreen.Tab.MAP), 0.5);
			AuroraBoost.LOGGER.info("STYLETEST Reiter per Klick: {}", s.tab());
			s.search("minimap");
			AuroraBoost.LOGGER.info("STYLETEST Suche 'minimap': {} Treffer", s.debugWidgets().stream().filter(w -> !(w instanceof net.aurora.boost.gui.UiHeader)).count());
			click(s, s.tabRect(AuroraScreen.Tab.HUD), 0.5);
			AuroraBoost.LOGGER.info("STYLETEST Reiter nach Suche: {}", s.tab());
		});
		add("c_wpdist", 10, () -> {
			AuroraBoost.LOGGER.info("STYLETEST max. Entfernung beim Start: {}", c.waypointMaxDist);
			AuroraScreen s = menu(mc, AuroraScreen.Tab.PERFORMANCE);
			s.search("Max. Wegpunkt-Distanz");
			StringBuilder got = new StringBuilder();
			for (var w : s.debugWidgets()) {
				if (!"waypointdist".equals(w.id)) continue;
				var info = new net.minecraft.client.input.MouseButtonInfo(net.aurora.boost.gui.UiWidget.LEFT, 0);
				double y = w.y + w.h / 2.0 - s.scroll();
				for (double f : new double[] {0, 0.5, 1}) {
					var e = new net.minecraft.client.input.MouseButtonEvent(w.x + 12 + (w.w - 24) * f, y, info);
					s.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(w.x + 14, y, info), false);
					s.mouseDragged(new net.minecraft.client.input.MouseButtonEvent(f == 0 ? w.x - 50 : f == 1 ? w.x + w.w + 50 : e.x(), y, info), 1, 0);
					s.mouseReleased(e);
					got.append(c.waypointMaxDist).append(' ');
				}
			}
			AuroraBoost.LOGGER.info("STYLETEST Entfernungsregler links/Mitte/rechts: {}", got);
		});
		add("c_search", 10, () -> menu(mc, AuroraScreen.Tab.PERFORMANCE).search("fps"));
		if (world) {
			String[][] looks = {{"angel", "crown"}, {"demon", "devil"}, {"dragon", "viking"}, {"phoenix", "wizard"}, {"crystal", "auroracrown"}, {"aurora", "headphones"}, {"fairy", "santa"}};
			for (String[] l : looks) {
				add("w_" + l[0], 12, () -> {
					Compat.setScreen(mc, null);
					c.cosCape = "";
					c.cosWing3 = l[0];
					c.cosHat = l[1];
					c.hudEnabled = false;
					mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
				});
				add("h_" + l[1], 8, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
			}
			add("c_cos3d_a", 1, () -> {
				c.hudEnabled = true;
				mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
				menu(mc, AuroraScreen.Tab.COSMETICS);
			});
			add("c_cos3d", 60, () -> {
				if (Compat.screen(mc) instanceof AuroraScreen s) s.setScroll(470);
			});
		}
		if (world) {
			add("e_prep", 30, () -> {
				Compat.setScreen(mc, null);
				c.cosWing3 = "";
				c.cosHat = "";
				c.cosCape = "aurora";
				mc.player.setYRot(130F);
				c.hudEnabled = false;
				mc.player.setXRot(10F);
				srv.execute(() -> {
					var sp = srv.getPlayerList().getPlayers().get(0);
					sp.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA));
				});
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
			});
			for (String cape : new String[] {"aurora", "void", "neon", "lava", "sakura", "frost", "advent2026"}) add("ely_" + cape, 6, () -> c.cosCape = cape);
			add("ely_glint", 12, () -> {
				c.cosCape = "aurora";
				srv.execute(() -> srv.getPlayerList().getPlayers().get(0).getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));
			});
			for (String wing : new String[] {"angel", "demon", "phoenix", "aurora"}) add("elyw_" + wing, 8, () -> c.cosWing3 = wing);
			String[][] fly = {{"void", ""}, {"lava", ""}, {"sakura", ""}, {"void", "angel"}, {"void", "demon"}, {"void", "phoenix"}};
			for (String[] f : fly) {
				add("fly_" + (f[1].isEmpty() ? f[0] : f[1]), 14, () -> {
					c.cosCape = f[0];
					c.cosWing3 = f[1];
					mc.player.getAbilities().flying = false;
					srv.execute(() -> {
						var sp = srv.getPlayerList().getPlayers().get(0);
						sp.getAbilities().flying = false;
						sp.onUpdateAbilities();
						sp.startFallFlying();
					});
					mc.player.startFallFlying();
				});
			}
			add("wp_prep", 25, () -> {
				c.hudEnabled = true;
				c.cosWing3 = "";
				mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
				srv.execute(() -> {
					var sp = srv.getPlayerList().getPlayers().get(0);
					sp.stopFallFlying();
					sp.getAbilities().mayfly = true;
					sp.getAbilities().flying = true;
					sp.onUpdateAbilities();
					srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(sp).withPosition(sp.position()).withSuppressedOutput(), "tp @a -1 98 -8 130 14");
				});
				mc.player.stopFallFlying();
				mc.player.getAbilities().flying = true;
				String[] names = {"Zuhause", "Mine", "Dorf", "Burg", "Farm"};
				int[][] pos = {{-32, 70, -38}, {-70, 64, -50}, {-160, 66, -130}, {-20, 80, -90}, {-420, 70, -300}};
				for (int i = 0; i < names.length; i++) {
					var w = net.aurora.boost.map.Waypoints.add(mc, names[i], pos[i][0], pos[i][1], pos[i][2]);
					w.icon = new int[] {1, 5, 8, 4, 9}[i];
				}
				net.aurora.boost.map.Waypoints.addDeath(mc, "Tod", -12, 72, -30);
				net.aurora.boost.map.Waypoints.add(mc, "Weit weg", -3_000_000, 70, -2_500_000).icon = 11;
				AuroraBoost.LOGGER.info("STYLETEST max. Entfernung: {}", c.waypointMaxDist);
			});
			add("wp_world", 6, () -> {
			});
			add("wp_aim", 25, () -> {
				var w = net.aurora.boost.map.Waypoints.list(mc).get(0);
				double dx = w.x + 0.5 - mc.player.getX(), dz = w.z + 0.5 - mc.player.getZ(), dy = w.y + 1.4 - mc.player.getEyeY();
				mc.player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
				mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
			});
			add("wp_track_off", 25, () -> {
				net.aurora.boost.map.Waypoints.toggleTracked(mc, net.aurora.boost.map.Waypoints.list(mc).get(1));
				mc.player.setYRot(mc.player.getYRot() + 150);
			});
		}
		add("c_hud_ingame", 14, () -> Compat.setScreen(mc, null));
		add("c_hudedit", 10, () -> Compat.setScreen(mc, new net.aurora.boost.gui.HudEditScreen(null)));
		add("c_friendscreen", 10, () -> Compat.setScreen(mc, new net.aurora.boost.gui.FriendsScreen(null)));
		add("c_chat", 10, () -> Compat.setScreen(mc, new net.aurora.boost.gui.ChatScreen(null, "Steve")));
		add("c_profiles", 10, () -> Compat.setScreen(mc, new net.aurora.boost.gui.SettingsProfileScreen(null)));
		add("c_crosshairedit", 10, () -> Compat.setScreen(mc, new net.aurora.boost.gui.CrosshairScreen(null)));
		add("c_waypoints", 10, () -> {
			if (world) net.aurora.boost.map.Waypoints.addHere(mc, "Zuhause");
			if (world) net.aurora.boost.map.Waypoints.add(mc, "Mine", mc.player.getBlockX() + 500, 60, mc.player.getBlockZ());
			Compat.setScreen(mc, new net.aurora.boost.map.WaypointScreen(null));
		});
		add("c_wpedit", 10, () -> Compat.setScreen(mc, new net.aurora.boost.map.WaypointEditScreen(null, null, 10, 64, -20)));
		if (world) add("c_worldmap", 20, () -> Compat.setScreen(mc, new net.aurora.boost.map.WorldMapScreen(null)));
		for (int gs : new int[] {1, 2, 4}) add("c_scale" + gs, 20, () -> {
			mc.options.guiScale().set(gs);
			menu(mc, AuroraScreen.Tab.PERFORMANCE);
		});
		add("c_hudscale", 20, () -> {
			mc.options.guiScale().set(3);
			c.hudScale = 1.5F;
			Compat.setScreen(mc, null);
		});
		add("a_back", 14, () -> {
			c.hudScale = 1F;
			style(mc, Theme.AURORA);
		});
		add("a_back_hud", 14, () -> Compat.setScreen(mc, null));
	}

	private static void site(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		AuroraBoost.LOGGER.info("STYLETEST Design beim Start: {}", c.guiStyle);
		boolean de = "de".equals(System.getProperty("aurora.boost.styletest.site"));
		var srv = mc.getSingleplayerServer();
		srv.execute(() -> {
			for (String cmd : new String[] {"time set " + System.getProperty("aurora.boost.styletest.site.time", "4000"), "gamerule advance_time false", "weather clear", "gamemode creative @a", System.getProperty("aurora.boost.styletest.site.cmd", "say -"), "tp @a " + System.getProperty("aurora.boost.styletest.site.pos", "~ ~25 ~") + " 130 20", "kill @e[type=item]"}) {
				var p = srv.getPlayerList().getPlayers().get(0);
				srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), cmd);
			}
		});
		mc.player.getAbilities().mayfly = true;
		mc.player.getAbilities().flying = true;
		mc.options.guiScale().set(4);
		c.backgroundFpsLimit = false;
		c.cosCape = "aurora";
		c.cosWing3 = "aurora";
		c.cosHat = "crown";
		c.cosTitle = "";
		mc.player.getInventory().setSelectedSlot(8);
		c.waypointScale = 170;
		String sitePos = System.getProperty("aurora.boost.styletest.site.pos");
		add("site_prep", 60, () -> {
			if (sitePos != null) srv.execute(() -> {
				var p = srv.getPlayerList().getPlayers().get(0);
				for (String k : new String[] {System.getProperty("aurora.boost.styletest.site.cmd", "say -"), "tp @a " + sitePos + " 128 16"}) srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), k);
			});
			mc.player.getAbilities().flying = true;
			mc.player.onUpdateAbilities();
			mc.player.setYRot(128F);
			mc.player.setXRot(16F);
			String[] names = de ? new String[] {"Zuhause", "Mine", "Dorf", "Burg", "Farm"} : new String[] {"Home", "Mine", "Village", "Castle", "Farm"};
			int[][] pos = {{-32, 70, -38}, {-70, 64, -50}, {-160, 66, -130}, {-20, 80, -90}, {-420, 70, -300}};
			net.aurora.boost.map.Waypoints.list(mc).clear();
			for (int i = 0; i < names.length; i++) net.aurora.boost.map.Waypoints.add(mc, names[i], pos[i][0], pos[i][1], pos[i][2]).icon = new int[] {1, 5, 8, 4, 9}[i];
		});
		add("site_hud", 60, () -> {
			if (sitePos != null) srv.execute(() -> {
				var p = srv.getPlayerList().getPlayers().get(0);
				srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), "tp @a " + sitePos);
			});
			mc.player.getAbilities().flying = true;
			var w = net.aurora.boost.map.Waypoints.list(mc).get(2);
			double dx = w.x + 0.5 - mc.player.getX(), dz = w.z + 0.5 - mc.player.getZ(), dy = w.y + 1.4 - mc.player.getEyeY();
			mc.player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
			mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
		});
		add("site_menue", 30, () -> menu(mc, AuroraScreen.Tab.PERFORMANCE));
		add("site_cosmetics", 60, () -> menu(mc, AuroraScreen.Tab.COSMETICS));
		add("site_cosmeticsb", 60, () -> menu(mc, AuroraScreen.Tab.COSMETICS).setScroll(545));
		add("site_fluegel", 60, () -> {
			Compat.setScreen(mc, null);
			c.hudEnabled = false;
			mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
			mc.player.setXRot(8F);
		});
		add("site_wegpunkte", 30, () -> {
			c.hudEnabled = true;
			mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
			net.aurora.boost.map.Waypoints.toggleTracked(mc, net.aurora.boost.map.Waypoints.list(mc).get(0));
			Compat.setScreen(mc, new net.aurora.boost.map.WaypointScreen(null));
		});
		add("site_karte", 30, () -> Compat.setScreen(mc, new net.aurora.boost.map.WorldMapScreen(null)));
		add("site_fadenkreuz", 30, () -> {
			c.crosshairCustom = true;
			c.crosshairDot = true;
			c.crosshairR = 47;
			c.crosshairG = 200;
			c.crosshairB = 255;
			Compat.setScreen(mc, new net.aurora.boost.gui.CrosshairScreen(null));
		});
		add("site_hudeditor", 30, () -> Compat.setScreen(mc, new net.aurora.boost.gui.HudEditScreen(null)));
		add("site_wegpunkt", 30, () -> Compat.setScreen(mc, new net.aurora.boost.map.WaypointEditScreen(null, null, -32, 70, -38)));
	}

	private static void parkMouse(Minecraft mc) {
		try {
			for (String f : new String[] {"xpos", "ypos"}) {
				var m = net.minecraft.client.MouseHandler.class.getDeclaredField(f);
				m.setAccessible(true);
				m.setDouble(mc.mouseHandler, 2);
			}
		} catch (ReflectiveOperationException e) {
			AuroraBoost.LOGGER.warn("STYLETEST Maus: {}", e.toString());
		}
	}

	private static int nextWorld;
	private static String nextName = "";

	private static void mapState(Minecraft mc) {
		int loaded = 0, missing = 0, px = mc.player.getBlockX() >> 4, pz = mc.player.getBlockZ() >> 4;
		for (int dx = -7; dx <= 7; dx++) for (int dz = -7; dz <= 7; dz++) {
			if (mc.level.getChunk(px + dx, pz + dz, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false) == null) continue;
			loaded++;
			if (net.aurora.boost.map.MapStore.chunk(px + dx, pz + dz) == null) missing++;
		}
		AuroraBoost.LOGGER.info("STYLETEST Karte Tick {}: geladen {} davon fehlen {}", worldTicks, loaded, missing);
	}

	private static void markers(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		c.guiStyle = Theme.CLEAN;
		Theme.apply(Theme.CLEAN);
		int i = 0;
		for (int scale : new int[] {50, 100, 150, 200}) for (int gs : new int[] {2, 3, 4}) {
			int icon = i++ % net.aurora.boost.map.Waypoints.ICONS.length;
			add("mk_" + scale + "_" + gs, 25, () -> {
				mc.options.guiScale().set(gs);
				c.waypointScale = scale;
				net.aurora.boost.map.Waypoints.list(mc).clear();
				var w = net.aurora.boost.map.Waypoints.add(mc, "Ziel", mc.player.getBlockX() + 40, mc.player.getBlockY() + 12, mc.player.getBlockZ() + 30);
				w.icon = icon;
				double dx = w.x + 0.5 - mc.player.getX(), dz = w.z + 0.5 - mc.player.getZ(), dy = w.y + 1.4 - mc.player.getEyeY();
				mc.player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
				mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
			});
		}
	}

	private static double lastPhase = Double.NaN;
	private static double maxRate;

	private static void measure(Minecraft mc) {
		if (mc.player == null) return;
		double ph = net.aurora.boost.feature.WingMotion.of(mc.player.getId()).phase;
		if (!Double.isNaN(lastPhase)) maxRate = Math.max(maxRate, Math.abs(ph - lastPhase) * 20 / (Math.PI * 2));
		lastPhase = ph;
	}

	private static void hotload(Minecraft mc) {
		java.nio.file.Path dir = java.nio.file.Path.of(System.getProperty("aurora.boost.styletest.hotload"));
		java.util.Map<String, net.aurora.boost.feature.HotLoad.Report> reps = new java.util.LinkedHashMap<>();
		net.aurora.boost.gui.HotLoadScreen[] screen = new net.aurora.boost.gui.HotLoadScreen[1];
		java.util.function.Function<String, net.aurora.boost.feature.HotLoadFlow.Plan> plan = id -> new net.aurora.boost.feature.HotLoadFlow.Plan(java.util.List.of(reps.get(id)), net.aurora.boost.util.Tr.get("hot.src.unknown"), false, java.util.List.of());
		java.util.function.Consumer<net.aurora.boost.feature.HotLoadFlow.Plan> review = p -> {
			screen[0] = new net.aurora.boost.gui.HotLoadScreen(null);
			Compat.setScreen(mc, screen[0]);
			screen[0].testPlan(p);
		};
		add("h_menu", 20, () -> menu(mc, AuroraScreen.Tab.MODS));
		add("h_screen", 20, () -> {
			screen[0] = new net.aurora.boost.gui.HotLoadScreen(null);
			Compat.setScreen(mc, screen[0]);
		});
		add("h_analyze", 5, () -> {
			for (String id : new String[] {"hotloadtest", "hotloadmix", "hotloadreg", "hotloaddep"}) {
				var r = net.aurora.boost.feature.HotLoad.analyzeAll(java.util.List.of(dir.resolve(id + "-1.0.0.jar"))).get(0);
				reps.put(id, r);
				AuroraBoost.LOGGER.info("STYLETEST hotload pruefung {}: {} {} notes={}", id, r.total(), r.allReasons(), r.notes);
			}
		});
		add("h_review_ok", 15, () -> review.accept(plan.apply("hotloadtest")));
		add("h_review_mix", 15, () -> review.accept(plan.apply("hotloadmix")));
		add("h_review_reg", 15, () -> review.accept(plan.apply("hotloadreg")));
		add("h_review_dep", 15, () -> review.accept(plan.apply("hotloaddep")));
		int[] fps = new int[1];
		add("h_fps_before", 40, () -> {
			Compat.setScreen(mc, null);
			fps[0] = mc.getFps();
		});
		add("h_load", 20, () -> {
			AuroraBoost.LOGGER.info("STYLETEST hotload fps vorher {}", mc.getFps());
			long t0 = System.nanoTime();
			var res = net.aurora.boost.feature.HotLoad.install(java.util.List.of(reps.get("hotloadtest")), true);
			AuroraBoost.LOGGER.info("STYLETEST hotload install {} ms: {} spaeter={} assets={}", (System.nanoTime() - t0) / 1_000_000, res.loaded(), res.later(), res.assets());
			AuroraBoost.LOGGER.info("STYLETEST hotload init={} container={} getAllMods={} taste={}", System.getProperty("hotloadtest.init"), System.getProperty("hotloadtest.container"),
				net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods().stream().anyMatch(c -> c.getMetadata().getId().equals("hotloadtest")),
				java.util.Arrays.stream(mc.options.keyMappings).anyMatch(k -> k.getName().equals("key.hotloadtest.ping")));
			screen[0] = new net.aurora.boost.gui.HotLoadScreen(null);
			Compat.setScreen(mc, screen[0]);
			screen[0].testResult(res);
		});
		add("h_ticks", 60, () -> {
			Compat.setScreen(mc, null);
			AuroraBoost.LOGGER.info("STYLETEST hotload ticks nach dem Laden: {}", System.getProperty("hotloadtest.ticks"));
		});
		add("h_ticks2", 5, () -> AuroraBoost.LOGGER.info("STYLETEST hotload ticks spaeter: {} fps vorher {} jetzt {} text vor dem Neuladen: {}", System.getProperty("hotloadtest.ticks"), fps[0], mc.getFps(), net.minecraft.client.resources.language.I18n.get("hotloadtest.hello")));
		add("h_assets", 160, () -> net.aurora.boost.feature.HotLoad.reloadAssets(mc));
		add("h_assets_check", 10, () -> AuroraBoost.LOGGER.info("STYLETEST hotload text nach dem Neuladen: {} / Taste: {}", net.minecraft.client.resources.language.I18n.get("hotloadtest.hello"), net.minecraft.client.resources.language.I18n.get("key.hotloadtest.ping")));
		add("h_controls", 20, () -> Compat.setScreen(mc, new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(null, mc.options)));
		add("h_modrinth_search", 120, () -> {
			screen[0] = new net.aurora.boost.gui.HotLoadScreen(null);
			Compat.setScreen(mc, screen[0]);
			screen[0].testSearch("appleskin");
		});
		add("h_modrinth_review", 300, () -> {
			AuroraBoost.LOGGER.info("STYLETEST hotload suche: {}", screen[0].testState());
			screen[0].testPick(0);
		});
		add("h_drop", 200, () -> {
			AuroraBoost.LOGGER.info("STYLETEST hotload modrinth: {}", screen[0].testState());
			screen[0] = new net.aurora.boost.gui.HotLoadScreen(null);
			Compat.setScreen(mc, screen[0]);
			screen[0].onFilesDrop(java.util.List.of(dir.resolve("hotloaddep-1.0.0.jar")));
		});
		add("h_end", 2, () -> AuroraBoost.LOGGER.info("STYLETEST hotload drop: {}", screen[0].testState()));
	}

	private static void storeIcons(Minecraft mc) {
		add("icons", 40, () -> {
			java.nio.file.Path dir = mc.gameDirectory.toPath().resolve("storeicons");
			try {
				java.nio.file.Files.createDirectories(dir);
			} catch (java.io.IOException e) {
				throw new RuntimeException(e);
			}
			java.util.Map<String, java.util.List<String>> all = new java.util.LinkedHashMap<>();
			all.put("wing3", net.aurora.boost.feature.Cosmetics.WING3);
			all.put("hat", net.aurora.boost.feature.Cosmetics.HATS);
			for (String k : new String[] {"pet", "aura", "back", "face"}) all.put(k, net.aurora.boost.feature.CosmeticModels.ids(k));
			int n = 0;
			for (var e : all.entrySet()) {
				for (String id : e.getValue()) {
					if (id.isEmpty()) continue;
					try {
						var img = net.aurora.boost.feature.CosmeticIcons.export(e.getKey(), id, 220);
						if (img != null) {
							javax.imageio.ImageIO.write(img, "png", dir.resolve(e.getKey() + "-" + id + ".png").toFile());
							n++;
						}
					} catch (java.io.IOException | RuntimeException ex) {
						AuroraBoost.LOGGER.warn("STYLETEST Icon {}:{} fehlgeschlagen: {}", e.getKey(), id, ex.toString());
					}
				}
			}
			AuroraBoost.LOGGER.info("STYLETEST Store-Icons: {}", n);
		});
	}

	private static void v134(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		var srv = mc.getSingleplayerServer();
		java.io.File[] shots = new java.io.File[6];
		add("g_prep", 30, () -> {
			for (String id : new String[] {"fps", "ping", "coords", "cps", "keystrokes", "armor", "minimap", "status", "chat"}) c.hud(id, false, net.aurora.boost.config.HudAnchor.TOP_LEFT, 0, 0).enabled = true;
			c.hudEnabled = true;
			c.chatStyle = "glass";
			java.io.File dir = new java.io.File(mc.gameDirectory, "screenshots");
			dir.mkdirs();
			for (int i = 0; i < shots.length; i++) {
				var img = new java.awt.image.BufferedImage(640, 360, java.awt.image.BufferedImage.TYPE_INT_ARGB);
				for (int y = 0; y < 360; y++) for (int x = 0; x < 640; x++) img.setRGB(x, y, 0xFF000000 | ((x * 255 / 640) << 16) | ((y * 255 / 360) << 8) | (i * 40 + 30));
				shots[i] = new java.io.File(dir, "2026-12-0" + (i + 1) + "_12.00.00.png");
				try {
					javax.imageio.ImageIO.write(img, "png", shots[i]);
				} catch (java.io.IOException e) {
					throw new RuntimeException(e);
				}
			}
			srv.execute(() -> {
				var p = srv.getPlayerList().getPlayers().get(0);
				for (String cmd : new String[] {"time set 1000", "gamemode creative @a"}) srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), cmd);
			});
			for (String m : new String[] {"<Steve> Hallo zusammen!", "<Alex> Wer kommt mit in den Nether?", "Aurora Boost: Chat-Test"}) Compat.chat(mc).addClientSystemMessage(net.minecraft.network.chat.Component.literal(m));
		});
		add("g_hud_airy", 30, () -> {
			c.hudDesign = "airy";
			Compat.setScreen(mc, null);
		});
		add("g_hud_classic", 20, () -> c.hudDesign = "classic");
		add("g_toast", 40, () -> {
			c.hudDesign = "airy";
			net.aurora.boost.feature.ScreenshotToast.push(shots[2].getName());
		});
		add("g_edit", 20, () -> {
			c.hud("chat", false, net.aurora.boost.config.HudAnchor.BOTTOM_LEFT, 0, 40).scale = 1.2F;
			Compat.setScreen(mc, new net.aurora.boost.gui.HudEditScreen(null));
		});
		add("g_chat_moved", 20, () -> {
			var cc = c.hud("chat", false, net.aurora.boost.config.HudAnchor.BOTTOM_LEFT, 0, 40);
			cc.anchor = net.aurora.boost.config.HudAnchor.TOP_RIGHT;
			cc.x = 10;
			cc.y = 60;
			Compat.setScreen(mc, null);
		});
		add("g_chat_reset", 10, () -> {
			c.hud("chat", false, net.aurora.boost.config.HudAnchor.BOTTOM_LEFT, 0, 40).enabled = false;
			c.chatStyle = "solid";
		});
		add("g_video", 12, () -> Compat.setScreen(mc, new net.aurora.boost.gui.VideoScreen(null)));
		add("g_mods", 12, () -> menu(mc, AuroraScreen.Tab.MODS));
		add("g_comfort", 10, () -> {
			c.accentRgb = 0xEC4899;
			Theme.apply(c.guiStyle);
			menu(mc, AuroraScreen.Tab.COMFORT);
		});
		add("g_accent_hud", 12, () -> Compat.setScreen(mc, null));
		add("g_gallery", 25, () -> Compat.setScreen(mc, new net.aurora.boost.gui.ShotGalleryScreen(null)));
		add("g_galopen", 15, () -> Compat.setScreen(mc, new net.aurora.boost.gui.ShotGalleryScreen(null)));
		add("g_galclick", 8, () -> {
			var gal = Compat.screen(mc);
			var info = new net.minecraft.client.input.MouseButtonInfo(net.aurora.boost.gui.UiWidget.LEFT, 0);
			double w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
			gal.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(w / 2 - 114 + 50, h - 28 + 10, info), false);
			AuroraBoost.LOGGER.info("STYLETEST Galerie Ordner-Klick: Screen={} {}x{} gui {}x{}", Compat.screen(mc), gal.width, gal.height, w, h);
			gal.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(w / 2 + 4 + 40, h - 28 + 10, info), false);
			AuroraBoost.LOGGER.info("STYLETEST Galerie Fertig-Klick: Screen={}", Compat.screen(mc));
			gal.onClose();
			AuroraBoost.LOGGER.info("STYLETEST Galerie onClose: Screen={}", Compat.screen(mc));
		});
		add("g_cfg", 12, () -> {
			try {
				var dir = mc.gameDirectory.toPath().resolve("config");
				java.nio.file.Files.createDirectories(dir);
				java.nio.file.Files.writeString(dir.resolve("testmod.json"), "{\"enabled\": true, \"range\": 12, \"scale\": 1.5, \"name\": \"Hallo\", \"visual\": {\"glow\": false, \"quality\": 3}}");
				java.nio.file.Files.writeString(dir.resolve("testmod2.toml"), String.join("\n", "# Schaltet das Feature ein", "feature = true", "[render]", "# Reichweite in Bloecken", "distance = 64 # inline", "mode = \"fast\"", ""));
			} catch (java.io.IOException e) {
				throw new RuntimeException(e);
			}
			Compat.setScreen(mc, new net.aurora.boost.gui.ConfigEditScreen(null, "Testmod", mc.gameDirectory.toPath().resolve("config/testmod.json")));
		});
		add("g_cfg2", 12, () -> Compat.setScreen(mc, new net.aurora.boost.gui.ConfigEditScreen(null, "Testmod 2", mc.gameDirectory.toPath().resolve("config/testmod2.toml"))));
		add("g_map_out", 60, () -> {
			net.aurora.boost.map.WorldMapScreen.debugZoom(0.125);
			Compat.setScreen(mc, new net.aurora.boost.map.WorldMapScreen(null));
		});
		add("g_map_reset", 10, () -> {
			net.aurora.boost.map.WorldMapScreen.debugZoom(1.0);
			Compat.setScreen(mc, null);
		});
		add("g_edit_left", 12, () -> {
			var ed = new net.aurora.boost.gui.HudEditScreen(null);
			Compat.setScreen(mc, ed);
			for (var e : net.aurora.boost.hud.HudManager.ELEMENTS) if (e.id.equals("keystrokes")) ed.select(e);
		});
		add("g_edit_add", 12, () -> {
			var ed = new net.aurora.boost.gui.HudEditScreen(null);
			Compat.setScreen(mc, ed);
			ed.showAdd();
		});
		add("g_cos", 90, () -> menu(mc, AuroraScreen.Tab.COSMETICS));
		add("g_cos2", 90, () -> menu(mc, AuroraScreen.Tab.COSMETICS).setScroll(260));
		add("g_setup0", 10, () -> Compat.setScreen(mc, new net.aurora.boost.gui.SetupGuideScreen(null)));
		for (int st = 1; st < 5; st++) {
			int step = st;
			add("g_setup" + st, 8, () -> ((net.aurora.boost.gui.SetupGuideScreen) Compat.screen(mc)).step(step));
		}
		add("g_edit_sel", 10, () -> {
			var ed = new net.aurora.boost.gui.HudEditScreen(null);
			Compat.setScreen(mc, ed);
			for (var e : net.aurora.boost.hud.HudManager.ELEMENTS) if (e.id.equals("coords")) ed.select(e);
		});
		add("g_aurora_style", 12, () -> {
			c.accentRgb = -1;
			Theme.apply("aurora");
			c.guiStyle = "aurora";
			menu(mc, AuroraScreen.Tab.HUD);
		});
		add("g_end", 10, () -> {
			c.guiStyle = "clean";
			Theme.apply("clean");
			Compat.setScreen(mc, null);
		});
	}

	private static void features(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		var srv = mc.getSingleplayerServer();
		add("f_prep", 30, () -> {
			for (String id : new String[] {"netgraph", "session", "compassbar", "itemcount", "target"}) c.hud(id, false, net.aurora.boost.config.HudAnchor.TOP_LEFT, 0, 0).enabled = true;
			c.hudEnabled = true;
			srv.execute(() -> {
				var p = srv.getPlayerList().getPlayers().get(0);
				for (String cmd : new String[] {"time set 1000", "gamemode creative @a", "give @a totem_of_undying 2", "give @a ender_pearl 16", "give @a arrow 48", "give @a golden_apple 5", "summon zombie ~ ~ ~4 {NoAI:1b}"})
					srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), cmd);
			});
			mc.player.setYRot(0F);
			mc.player.setXRot(20F);
		});
		add("f_hud", 60, () -> {});
		add("f_wheel", 15, () -> Compat.setScreen(mc, new net.aurora.boost.gui.EmoteWheelScreen()));
		for (String e : new String[] {"wave", "dab", "heart", "cheer", "floss"}) {
			add("f_emote_" + e, 14, () -> {
				Compat.setScreen(mc, null);
				c.hudEnabled = false;
				mc.player.setYRot(180F);
				mc.player.setXRot(0F);
				net.aurora.boost.feature.Emotes.play(mc, e);
			});
		}
		add("f_end", 30, () -> c.hudEnabled = true);
	}

	private static void drop15(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		var srv = mc.getSingleplayerServer();
		java.util.function.Consumer<String[]> run = cmds -> srv.execute(() -> {
			var p = srv.getPlayerList().getPlayers().get(0);
			for (String cmd : cmds) srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), cmd);
		});
		c.hudEnabled = false;
		run.accept(new String[] {"time set 13000", "weather clear", "gamemode creative @a", "tp @a ~ 190 ~ 130 8", "fill ~-6 189 ~-6 ~6 189 ~6 smooth_stone"});
		String[][] sets = {{"soulking", "soulwing", "lichcrown", "reaper", "souls", "scythe", "lichmask"}, {"moonlight", "moonwing", "mooncrown", "moonrabbit", "moonphase", "moonblade", "moonveil"},
			{"bladestorm", "swordwing", "bladecrown", "livingsword", "swordring", "runeblade", "knighthelm"}, {"greatwave", "", "shark", "capybara", "", "turtleshell", ""},
			{"eventhorizon", "stainedglass", "", "shiba", "butterflies", "", "cyclops"}, {"arcade", "", "", "", "", "", ""}};
		add("z_setup", 60, () -> {
			run.accept(new String[] {"tp @a ~ 190 ~ 130 8"});
			mc.player.getAbilities().flying = false;
		});
		for (String[] x : sets) {
			add("z_back_" + x[0], 16, () -> {
				mc.options.fov().set(55);
				mc.player.setYRot(130F);
				mc.player.setXRot(8F);
				c.cosCape = x[0];
				c.cosWing3 = x[1];
				c.cosHat = x[2];
				c.cosPet = x[3];
				c.cosAura = x[4];
				c.cosBack = x[5];
				c.cosFace = x[6];
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
			});
			add("z_front_" + x[0], 12, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		}
		add("z_look", 4, () -> {
			c.cosCape = "soulking";
			c.cosWing3 = "";
			c.cosHat = "lichcrown";
			c.cosPet = "reaper";
			c.cosAura = "souls";
			c.cosBack = c.cosFace = "";
		});
		String[] ids = {"backflip", "backflip", "levitate", "headspin", "griddy", "pushups", "sit", "laugh", "sixseven", "sleep"};
		int[] ticks = {14, 19, 30, 24, 16, 14, 24, 16, 12, 30};
		for (int i = 0; i < ids.length; i++) {
			String id = ids[i];
			add("z_emote_" + i + "_" + id, ticks[i], () -> net.aurora.boost.feature.Emotes.play(mc, id));
			add("z_gap_" + i, 14, () -> net.aurora.boost.feature.Emotes.stop(mc.getUser().getName()));
		}
		add("z_wheel", 12, () -> {
			net.aurora.boost.feature.Outfits.saveCurrent();
			net.aurora.boost.feature.Outfits.random();
			net.aurora.boost.feature.Outfits.saveCurrent();
			Compat.setScreen(mc, new net.aurora.boost.gui.EmoteWheelScreen());
		});
		add("z_outfits", 12, () -> {
			if (Compat.screen(mc) instanceof net.aurora.boost.gui.EmoteWheelScreen w) w.show(true);
			var l = net.aurora.boost.feature.Outfits.load();
			net.aurora.boost.feature.Outfits.wear(l.get(0).look());
			AuroraBoost.LOGGER.info("STYLETEST outfits {} getragen {} {}", l.size(), c.cosCape, c.cosHat);
		});
		add("z_hud", 30, () -> {
			Compat.setScreen(mc, null);
			c.hudEnabled = true;
			c.hud("blockinfo", false, net.aurora.boost.config.HudAnchor.TOP_LEFT, 4, 170).enabled = true;
			c.hud("cooldowns", false, net.aurora.boost.config.HudAnchor.BOTTOM_LEFT, 4, 66).enabled = true;
			c.hud("xp", false, net.aurora.boost.config.HudAnchor.BOTTOM_LEFT, 4, 96).enabled = true;
			mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
			mc.player.setYRot(0F);
			mc.player.setXRot(35F);
			run.accept(new String[] {"time set 6000", "gamemode survival @a", "xp set @a 12 levels", "xp set @a 20 points", "setblock ~ ~-1 ~2 farmland", "setblock ~ ~ ~2 wheat[age=4]", "setblock ~ ~ ~1 air",
				"item replace entity @a weapon.mainhand with diamond_pickaxe", "item replace entity @a hotbar.1 with ender_pearl 16", "item replace entity @a hotbar.2 with wind_charge 16"});
		});
		add("z_hud_ore", 20, () -> run.accept(new String[] {"setblock ~ ~ ~2 diamond_ore"}));
		add("z_hud_cd", 5, () -> {
			mc.player.getCooldowns().addCooldown(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENDER_PEARL), 40);
			mc.player.getCooldowns().addCooldown(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WIND_CHARGE), 20);
		});
		add("z_hand", 12, () -> {
			c.handView = true;
			c.handScale = 55;
			c.handX = 15;
			c.handY = 10;
		});
		add("z_menu", 12, () -> {
			c.handView = false;
			Compat.setScreen(mc, new net.aurora.boost.gui.HudEditScreen(null));
		});
		add("z_end", 2, () -> Compat.setScreen(mc, null));
	}

	private static void drop2(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		var srv = mc.getSingleplayerServer();
		java.util.function.Consumer<String[]> run = cmds -> srv.execute(() -> {
			var p = srv.getPlayerList().getPlayers().get(0);
			for (String cmd : cmds) srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), cmd);
		});
		c.hudEnabled = false;
		run.accept(new String[] {"time set 13000", "weather clear", "gamemode creative @a", "tp @a ~ 190 ~ 130 8"});
		mc.player.getAbilities().mayfly = true;
		mc.player.getAbilities().flying = true;
		String[][] sets = {{"tempest", "storm", "", "thunderbird", "tempest", "stormhammer", "tempest"}, {"shogun", "sakura", "kabuto", "kitsune", "sakura", "shogun", "kitsune"},
			{"hyperspace", "void", "", "blackhole", "shadow", "", "skull"}, {"inferno", "cyber", "neonhorns", "koi", "matrix", "", ""}, {"prism", "bone", "witch", "owl", "bubbles", "", "hearts"},
			{"koipond", "", "jester", "axolotl", "", "rocket", "bandana"}, {"", "", "mushroom", "", "", "teddy", ""}, {"", "", "", "", "", "cybercore", ""}};
		if ("water".equals(System.getProperty("aurora.boost.styletest.drop2"))) {
			add("w_setup", 80, () -> {
				c.hudEnabled = false;
				mc.player.getAbilities().flying = true;
				srv.execute(() -> {
					var p = srv.getPlayerList().getPlayers().get(0);
					int x = p.getBlockX(), z = p.getBlockZ();
					waterBase = new net.minecraft.core.BlockPos(x, 199, z);
					String[] cmds = {"time set 6000", "gamemode creative @a", "forceload add " + (x - 12) + " " + (z - 12) + " " + (x + 12) + " " + (z + 12),
						"fill " + (x - 9) + " 194 " + (z - 9) + " " + (x + 9) + " 199 " + (z + 9) + " stone hollow",
						"fill " + (x - 8) + " 195 " + (z - 8) + " " + (x + 8) + " 198 " + (z + 8) + " water",
						"setblock " + x + " 198 " + z + " glass", "fill " + (x + 2) + " 198 " + (z - 1) + " " + (x + 3) + " 198 " + (z + 1) + " light_blue_stained_glass",
						"fill " + (x - 3) + " 198 " + (z - 1) + " " + (x - 2) + " 198 " + (z + 1) + " glass", "fill " + (x - 9) + " 199 " + (z - 9) + " " + (x + 9) + " 199 " + (z + 9) + " air",
						"tp @a " + (x + 0.5) + " 199 " + (z + 0.5) + " 0 55"};
					for (String cmd : cmds) srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), cmd);
				});
			});
			add("w_land", 30, () -> mc.player.getAbilities().flying = false);
			for (String au : new String[] {"runes", "frost", "celestial", "abyss", "sakura", "galaxy"}) {
				for (boolean old : new boolean[] {true, false}) {
					add("w_" + au + (old ? "_alt" : "_neu"), 20, () -> {
						CosmeticLayer.legacyDepth = old;
						c.cosAura = au;
						run.accept(new String[] {"tp @a " + (waterBase.getX() + 0.5) + " " + waterBase.getY() + " " + (waterBase.getZ() + 0.5) + " 0 55"});
						mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
						mc.player.setYRot(0F);
						mc.player.setXRot(55F);
					});
				}
			}
			add("w_end", 2, () -> CosmeticLayer.legacyDepth = false);
			return;
		}
		boolean onlyVis = "vis".equals(System.getProperty("aurora.boost.styletest.drop2"));
		if (onlyVis) sets = new String[0][];
		for (String[] x : sets) {
			String name = x[0].isEmpty() ? x[5] : x[0];
			add("y_back_" + name, 16, () -> {
				mc.options.fov().set(55);
				mc.player.setYRot(130F);
				mc.player.setXRot(8F);
				c.cosCape = x[0];
				c.cosWing3 = x[1];
				c.cosHat = x[2];
				c.cosPet = x[3];
				c.cosAura = x[4];
				c.cosBack = x[5];
				c.cosFace = x[6];
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
			});
			add("y_front_" + name, 12, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		}
		add("y_dance", 30, () -> {
			c.cosCape = c.cosWing3 = c.cosHat = c.cosPet = c.cosAura = c.cosBack = c.cosFace = "";
			net.aurora.boost.feature.Emotes.play(mc, "dance");
		});
		add("y_airguitar", 30, () -> net.aurora.boost.feature.Emotes.play(mc, "airguitar"));
		add("y_alerts", 50, () -> {
			mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
			c.hudEnabled = true;
			c.hud("hunger", false, net.aurora.boost.config.HudAnchor.TOP_RIGHT, 4, 124).enabled = true;
			mc.player.getAbilities().flying = false;
			run.accept(new String[] {"gamemode survival @a", "item replace entity @a weapon.mainhand with diamond_pickaxe[damage=1500]", "effect give @a hunger 3 200"});
			srv.execute(() -> srv.getPlayerList().getPlayers().get(0).setHealth(4F));
		});
		add("y_spawn", 40, () -> {
			run.accept(new String[] {"gamemode creative @a", "effect clear @a", "time set 18000", "tp @a ~ ~-60 ~", "spreadplayers ~ ~ 0 1 false @a"});
			mc.player.getAbilities().flying = false;
			c.spawnOverlay = true;
			mc.player.setXRot(55F);
		});
		add("y_spawn2", 30, () -> run.accept(new String[] {"setblock ~2 ~ ~2 torch", "setblock ~-3 ~ ~4 torch"}));
		add("y_visuals", 50, () -> {
			c.spawnOverlay = false;
			c.hudEnabled = true;
			c.outlineCustom = true;
			c.outlineColor = "rainbow";
			c.outlineWidth = 300;
			c.healthTags = true;
			c.chatStack = true;
			c.tabPingNumbers = true;
			run.accept(new String[] {"time set 1000", "gamemode creative @a", "setblock ~ ~ ~3 stone", "summon husk ~2 ~ ~9 {NoAI:1b}", "summon cow ~-3 ~ ~9 {NoAI:1b,CustomName:'Berta',CustomNameVisible:1b}",
				"damage @e[type=husk,limit=1] 7", "scoreboard objectives add tabtest dummy", "scoreboard objectives setdisplay list tabtest"});
			mc.player.setYRot(0F);
			mc.player.setXRot(12F);
			for (int i = 0; i < 4; i++) Compat.chat(mc).addClientSystemMessage(net.minecraft.network.chat.Component.literal("Willkommen auf dem Server!"));
			Compat.chat(mc).addClientSystemMessage(net.minecraft.network.chat.Component.literal("Andere Nachricht"));
		});
		add("y_tab", 10, () -> mc.options.keyPlayerList.setDown(true));
		add("y_tab_end", 2, () -> mc.options.keyPlayerList.setDown(false));
		if (onlyVis) return;
		add("y_fps_setup", 100, () -> {
			c.spawnOverlay = false;
			c.hudEnabled = false;
			net.aurora.boost.feature.Presets.MAX_FPS.apply(mc);
			c.backgroundFpsLimit = false;
			mc.options.enableVsync().set(false);
			mc.options.framerateLimit().set(260);
			mc.options.renderDistance().set(8);
			mc.player.setYRot(-90F);
			mc.player.setXRot(10F);
			java.util.List<String> cmds = new java.util.ArrayList<>(java.util.List.of("gamemode creative @a", "time set 1000", "fill ~16 ~ ~-24 ~70 ~ ~24 chest", "fill ~16 ~1 ~-24 ~70 ~1 ~24 oak_sign"));
			for (int i = 0; i < 220; i++) cmds.add("summon armor_stand ~" + (18 + (i % 22) * 2.4) + " ~2 ~" + (-20 + (i / 22) * 4) + " {ShowArms:1b,NoGravity:1b}");
			run.accept(cmds.toArray(String[]::new));
		});
		add("y_fps_off", 140, () -> {
			c.particleLimiter = c.entityLimiter = c.blockEntityLimiter = false;
			fpsSum = 0;
			fpsN = 0;
		});
		add("y_fps_off_done", 1, () -> AuroraBoost.LOGGER.info("STYLETEST FPS volle Szene, Aurora-Limits AUS: {} (Renderdistanz {})", fpsN == 0 ? 0 : fpsSum / fpsN, mc.options.renderDistance().get()));
		add("y_fps_on", 140, () -> {
			c.particleLimiter = c.entityLimiter = c.blockEntityLimiter = true;
			fpsSum = 0;
			fpsN = 0;
		});
		add("y_fps_on_done", 1, () -> AuroraBoost.LOGGER.info("STYLETEST FPS volle Szene, Aurora-Limits AN: {} (Entities {} m / Deko {} m / Block-Entities {} m)", fpsN == 0 ? 0 : fpsSum / fpsN,
			c.entityDistance, c.decorationDistance, c.blockEntityDistance));
	}

	private static net.minecraft.core.BlockPos waterBase = net.minecraft.core.BlockPos.ZERO;
	private static long fpsSum;
	private static long fpsLastTick;
	private static long fpsMaxGap;
	private static int fpsN;

	private static void sampleFps(Minecraft mc, int left) {
		if (left < 120 && left % 10 == 0) {
			fpsSum += mc.getFps();
			fpsN++;
		}
	}

	private static void fpsBench(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		java.util.function.Consumer<String[]> run = cmds -> {
			var srv = mc.getSingleplayerServer();
			if (srv == null) return;
			String name = mc.player.getName().getString();
			srv.execute(() -> {
				var src = srv.createCommandSourceStack().withSuppressedOutput();
				for (String cmd : cmds) srv.getCommands().performPrefixedCommand(src, "execute as " + name + " at @s run " + cmd);
			});
		};
		add("y_fps_setup", Integer.getInteger("aurora.boost.styletest.fps.warm", 600), () -> {
			c.backgroundFpsLimit = false;
			mc.options.enableVsync().set(false);
			mc.options.framerateLimit().set(260);
			mc.options.renderDistance().set(Integer.getInteger("aurora.boost.styletest.fps.rd", 12));
			mc.player.setYRot(-60F);
			mc.player.setXRot(8F);
			run.accept(new String[] {"gamemode creative @s", "time set 6000", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "weather clear", "tp @s ~ ~25 ~"});
			mc.player.getAbilities().flying = true;
		});
		String[] modes = System.getProperty("aurora.boost.styletest.fps").split(",");
		for (String m : modes) {
			add("y_fps_" + m, 160, () -> {
				fpsMode(mc, c, m);
				fpsSum = 0;
				fpsN = 0;
				fpsMaxGap = 0;
			});
			add("y_fps_" + m + "_done", 1, () -> AuroraBoost.LOGGER.info("STYLETEST FPS {}: {} (groesste Luecke {} ms)", m, fpsN == 0 ? 0 : fpsSum / fpsN, fpsMaxGap / 1_000_000));
		}
	}

	private static boolean hudHidden;
	private static java.util.Map<String, Boolean> hudOrig;

	private static void fpsMode(Minecraft mc, AuroraConfig c, String m) {
		m = m.replace("+turn", "").replace("+drag", "");
		if (m.equals("mapfar")) {
			net.aurora.boost.map.WorldMapScreen.debugZoom(0.125);
			m = "map";
		} else if (m.equals("map")) net.aurora.boost.map.WorldMapScreen.debugZoom(1.0);
		if (m.equals("map")) {
			if (!(Compat.screen(mc) instanceof net.aurora.boost.map.WorldMapScreen)) Compat.setScreen(mc, new net.aurora.boost.map.WorldMapScreen(null));
		} else if (Compat.screen(mc) instanceof net.aurora.boost.map.WorldMapScreen) Compat.setScreen(mc, null);
		if (hudHidden) {
			Compat.hideHud(mc);
			hudHidden = false;
		}
		c.hudEnabled = true;
		if (hudOrig == null) {
			hudOrig = new java.util.HashMap<>();
			for (var e : net.aurora.boost.hud.HudManager.ELEMENTS) hudOrig.put(e.id, e.config().enabled);
		}
		for (var e : net.aurora.boost.hud.HudManager.ELEMENTS) e.config().enabled = hudOrig.get(e.id);
		if (m.equals("none") || m.startsWith("solo:")) for (var e : net.aurora.boost.hud.HudManager.ELEMENTS) e.config().enabled = m.equals("solo:" + e.id);
		if (m.startsWith("no:")) for (var e : net.aurora.boost.hud.HudManager.ELEMENTS) if (m.equals("no:" + e.id)) e.config().enabled = false;
		if (m.equals("list")) AuroraBoost.LOGGER.info("STYLETEST FPS an: {}", net.aurora.boost.hud.HudManager.ELEMENTS.stream().filter(e -> e.config().enabled).map(e -> e.id).toList());
		mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
		switch (m) {
			case "hudoff" -> c.hudEnabled = false;
			case "nogui" -> {
				c.hudEnabled = false;
				Compat.hideHud(mc);
				hudHidden = true;
			}
			default -> {
			}
		}
	}

	private static void minimap(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		var srv = mc.getSingleplayerServer();
		java.util.function.Consumer<String[]> run = cmds -> srv.execute(() -> {
			var p = srv.getPlayerList().getPlayers().get(0);
			for (String cmd : cmds) srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), cmd);
		});
		for (var e : net.aurora.boost.hud.HudManager.ELEMENTS) e.config().enabled = e.id.equals("minimap");
		c.minimapSize = 192;
		c.minimapTrail = true;
		c.minimapAutoZoom = false;
		if ("players".equals(System.getProperty("aurora.boost.styletest.minimap"))) {
			add("mm_players", 60, () -> {
				c.minimapNames = true;
				c.minimapTrail = false;
				String[] names = {"Oben", "Unten", "Gleich"};
				for (int i = 0; i < names.length; i++) {
					var profile = new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), names[i]);
					var rp = new net.minecraft.client.player.RemotePlayer(mc.level, profile);
					rp.setId(99990 + i);
					rp.setPos(mc.player.getX() - 14 + i * 14, mc.player.getY() + (i == 0 ? 10 : i == 1 ? -10 : 0), mc.player.getZ() + 10);
					mc.level.addEntity(rp);
					try {
						var f = net.minecraft.client.multiplayer.ClientPacketListener.class.getDeclaredField("playerInfoMap");
						f.setAccessible(true);
						@SuppressWarnings("unchecked")
						var map = (java.util.Map<java.util.UUID, net.minecraft.client.multiplayer.PlayerInfo>) f.get(mc.getConnection());
						map.put(profile.id(), new net.minecraft.client.multiplayer.PlayerInfo(profile, false));
					} catch (ReflectiveOperationException e) {
						AuroraBoost.LOGGER.error("STYLETEST Fehler bei Spielerliste", e);
					}
				}
			});
			add("mm_players_state", 1, () -> AuroraBoost.LOGGER.info("STYLETEST Spieler {} Minimap an {}", mc.level.players().size(), c.hudElements.get("minimap").enabled));
			return;
		}
		mc.player.getAbilities().mayfly = true;
		mc.player.getAbilities().flying = true;
		add("mm_default", 200, () -> run.accept(new String[] {"time set 6000", "weather clear", "gamemode creative @a", "tp @a ~ ~20 ~ 150 25", "summon zombie ~4 ~-10 ~9 {NoAI:1b}", "summon cow ~-7 ~-10 ~6 {NoAI:1b}", "summon skeleton ~9 ~-30 ~3 {NoAI:1b}", "summon wolf ~-9 ~-11 ~-6 {NoAI:1b}", "summon item ~6 ~-10 ~-7 {Item:{id:\"minecraft:diamond\",count:1}}"}));
		add("mm_waypoints", 20, () -> {
			var p = mc.player.blockPosition();
			var home = net.aurora.boost.map.Waypoints.add(mc, "Haus", p.getX() + 18, 64, p.getZ() + 14);
			home.icon = 1;
			net.aurora.boost.map.Waypoints.add(mc, "Mine", p.getX() - 25, 64, p.getZ() + 10).icon = 5;
			net.aurora.boost.map.Waypoints.toggleTracked(mc, net.aurora.boost.map.Waypoints.add(mc, "Fern", p.getX() - 1400, 64, p.getZ() - 300));
			c.minimapBiome = c.minimapTime = c.minimapLight = c.minimapPortal = true;
			c.minimapIcons = 2;
		});
		for (int i = 0; i < 8; i++) add("mm_walk" + i, 3, () -> mc.player.setPos(mc.player.getX() + 6, mc.player.getY(), mc.player.getZ() + 4));
		add("mm_layers", 20, () -> c.minimapGrid = c.minimapSlime = c.minimapContours = true);
		add("mm_square", 20, () -> {
			c.minimapGrid = c.minimapSlime = c.minimapContours = false;
			c.minimapRound = false;
			c.minimapRotate = false;
		});
		add("mm_old_colors", 20, () -> c.minimapTextures = false);
		add("mm_far", 60, () -> {
			c.minimapTextures = true;
			c.minimapRound = true;
			c.minimapRange = 192;
		});
		add("mm_near", 40, () -> c.minimapRange = 16);
		add("mm_small", 40, () -> {
			c.minimapRange = 48;
			c.minimapSize = 96;
			c.minimapIcons = 1;
		});
		add("mm_big", 40, () -> AuroraBoost.mapBigKey.setDown(true));
		add("mm_night", 40, () -> {
			AuroraBoost.mapBigKey.setDown(false);
			c.minimapSize = 192;
			run.accept(new String[] {"time set 18000"});
		});
		add("mm_cave", 160, () -> run.accept(new String[] {"tp @a ~ -20 ~ 150 10", "execute positioned ~ -20 ~ run fill ~-6 ~ ~-6 ~6 ~4 ~6 air", "execute positioned ~ -20 ~ run fill ~-2 ~ ~6 ~2 ~3 ~34 air", "execute positioned ~ -20 ~ run fill ~-30 ~-4 ~-2 ~-6 ~3 ~2 air", "execute positioned ~ -20 ~ run fill ~8 ~ ~-20 ~24 ~5 ~-8 air", "execute positioned ~ -20 ~ run setblock ~3 ~ ~3 torch", "execute positioned ~ -20 ~ run setblock ~ ~ ~20 torch"}));
		add("mm_cave_state", 1, () -> AuroraBoost.LOGGER.info("STYLETEST Hoehlenkarte aktiv: {}", net.aurora.boost.map.CaveMap.active()));
		add("mm_surface", 120, () -> run.accept(new String[] {"time set 6000", "tp @a ~ 120 ~"}));
		add("mm_surface_state", 1, () -> AuroraBoost.LOGGER.info("STYLETEST Hoehlenkarte oben aktiv: {}", net.aurora.boost.map.CaveMap.active()));
		add("mm_nether", 200, () -> run.accept(new String[] {"execute in minecraft:the_nether run tp @a 0 70 0", "execute in minecraft:the_nether run fill -3 69 -3 3 74 3 air"}));
		for (int i = 0; i < 4; i++) {
			int at = i;
			add("mm_menu" + i, 15, () -> menu(mc, AuroraScreen.Tab.MAP).setScroll(at * 230));
		}
	}

	private static void designs(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		for (String st : net.aurora.boost.util.Theme.ALL) {
			for (AuroraScreen.Tab tab : new AuroraScreen.Tab[] {AuroraScreen.Tab.PERFORMANCE, AuroraScreen.Tab.HUD, AuroraScreen.Tab.COSMETICS}) {
				add("d_" + st + "_" + tab.name().toLowerCase(java.util.Locale.ROOT), 20, () -> {
					c.guiStyle = st;
					net.aurora.boost.util.Theme.apply(st);
					menu(mc, tab);
				});
			}
			add("d_" + st + "_hud", 15, () -> Compat.setScreen(mc, null));
			add("d_" + st + "_wp", 15, () -> Compat.setScreen(mc, new net.aurora.boost.map.WaypointScreen(null)));
		}
		add("d_end", 5, () -> {
			c.guiStyle = net.aurora.boost.util.Theme.CLEAN;
			net.aurora.boost.util.Theme.apply(c.guiStyle);
			Compat.setScreen(mc, null);
		});
	}

	private static void cosmetics2(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		var srv = mc.getSingleplayerServer();
		c.hudEnabled = false;
		srv.execute(() -> {
			for (String cmd : new String[] {"time set 13000", "weather clear", "gamemode creative @a", "tp @a ~ 190 ~ 130 8"}) {
				var p = srv.getPlayerList().getPlayers().get(0);
				srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), cmd);
			}
		});
		mc.player.getAbilities().mayfly = true;
		mc.player.getAbilities().flying = true;
		String[][] sets = {{"celestial", "seraph", "celestial", "celestial", "celestial"}, {"abyss", "voidling", "abyss", "abyss", "abyss"}, {"solar", "phoenixling", "solar", "solar", "solar"},
			{"borealis", "dragon", "galaxy", "crystalblade", "visor"}, {"", "drone", "storm", "jetpack", "goggles"}, {"glitch", "ghost", "runes", "katanas", "oni"}, {"", "bee", "hearts", "guitar", "mustache"}};
		for (String[] s : sets) {
			add("x_back_" + s[1], 16, () -> {
				mc.options.fov().set(55);
				mc.player.setYRot(130F);
				mc.player.setXRot(8F);
				c.cosWing3 = "";
				c.cosHat = "";
				c.cosCape = s[0];
				c.cosPet = s[1];
				c.cosAura = s[2];
				c.cosBack = s[3];
				c.cosFace = s[4];
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
			});
			add("x_front_" + s[1], 12, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		}
		add("x_menu_a", 1, () -> {
			c.hudEnabled = true;
			mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
			menu(mc, AuroraScreen.Tab.COSMETICS);
		});
		add("x_menu", 60, () -> {
			if (Compat.screen(mc) instanceof AuroraScreen s) s.setScroll(900);
		});
		add("x_menu2", 30, () -> {
			if (Compat.screen(mc) instanceof AuroraScreen s) s.setScroll(1300);
		});
	}

	private static void auraGround(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		var srv = mc.getSingleplayerServer();
		c.hudEnabled = false;
		java.util.function.Consumer<String> cmd = (String k) -> srv.execute(() -> {
			var p = srv.getPlayerList().getPlayers().get(0);
			srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), k);
		});
		for (String k : new String[] {"time set 13000", "weather clear", "gamemode creative @a", "tp @a ~ 181 ~ 130 30", "fill ~-7 179 ~-7 ~7 179 ~7 minecraft:smooth_stone", "fill ~-7 180 ~-7 ~7 186 ~7 minecraft:air"}) cmd.accept(k);
		mc.player.getAbilities().mayfly = true;
		String[] auras = {"celestial", "storm", "abyss", "hearts"};
		float[] hs = {0F, 0.6F, 1.25F, 2F, 3F};
		for (String a : auras) for (float h : hs) {
			add("aura_" + a + "_" + Math.round(h * 100), h == 0F ? 16 : 10, () -> {
				c.cosWing3 = ""; c.cosHat = ""; c.cosCape = ""; c.cosPet = ""; c.cosBack = ""; c.cosFace = "";
				c.cosAura = a;
				mc.options.fov().set(60);
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
				mc.player.getAbilities().flying = h > 0F;
				cmd.accept("tp @a ~ " + (180 + h) + " ~ 130 30");
				mc.player.setYRot(130F);
				mc.player.setXRot(30F);
			});
		}
	}

	private static void cosmetics(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		var srv = mc.getSingleplayerServer();
		c.hudEnabled = false;
		mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
		srv.execute(() -> {
			for (String cmd : new String[] {"time set 5000", "weather clear", "gamemode creative @a", "tp @a ~ 190 ~ 130 8"}) {
				var p = srv.getPlayerList().getPlayers().get(0);
				srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), cmd);
			}
		});
		mc.player.getAbilities().mayfly = true;
		mc.player.getAbilities().flying = true;
		for (String cape : new String[] {"crafti08", "storm", "honey", "alpen", "koi", "synthwave", "scales", "eclipse", "holo"}) add("cos_cape_" + cape, 14, () -> {
			c.cosWing3 = "";
			c.cosHat = "";
			c.cosCape = cape;
			mc.options.fov().set(30);
		});
		for (int[] a : new int[][] {{55, 0}, {85, 0}, {40, 60}, {30, -50}}) add("cos_side_" + a[0] + "_" + a[1], 14, () -> {
			c.cosCape = "crafti08";
			mc.player.setYRot(130F + a[0]);
			mc.player.setXRot(a[1]);
			mc.player.yBodyRot = 130F;
			mc.player.yBodyRotO = 130F;
		});
		String[][] looks = {{"raven", "graduate"}, {"monarch", "flowers"}, {"frost", "beanie"}, {"mecha", "chef"}, {"phoenix", "antlers"}, {"angel", "unicorn"}};
		for (String[] l : looks) {
			add("cos_w_" + l[0], 14, () -> {
				mc.options.fov().set(50);
				mc.player.setYRot(130F);
				mc.player.setXRot(8F);
				c.cosCape = "";
				c.cosWing3 = l[0];
				c.cosHat = l[1];
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
			});
			add("cos_h_" + l[1], 10, () -> {
				mc.options.fov().set(35);
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
			});
		}
		add("cos_prep", 30, () -> {
			mc.options.fov().set(60);
			mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
			c.cosHat = "";
			srv.execute(() -> srv.getPlayerList().getPlayers().get(0).setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA)));
		});
		String[][] fly = {{"", "phoenix", "100"}, {"", "phoenix", "150"}, {"", "phoenix", "0"}, {"", "angel", "100"}, {"", "dragon", "100"}, {"", "fairy", "100"}, {"", "raven", "100"}, {"", "monarch", "100"}, {"", "frost", "100"}, {"", "mecha", "100"}, {"crafti08", "", "100"}, {"scales", "", "100"}, {"koi", "", "100"}};
		for (String[] f : fly) {
			String n = (f[1].isEmpty() ? f[0] : f[1]) + (f[2].equals("100") ? "" : f[2]);
			add("cos_stand_" + n, 24, () -> {
				c.cosCape = f[0];
				c.cosWing3 = f[1];
				c.cosFlap = Integer.parseInt(f[2]);
				srv.execute(() -> {
					var sp = srv.getPlayerList().getPlayers().get(0);
					sp.stopFallFlying();
					sp.getAbilities().flying = true;
					sp.onUpdateAbilities();
					srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(sp).withPosition(sp.position()).withSuppressedOutput(), "tp @a ~ 190 ~ 130 -4");
				});
				mc.player.stopFallFlying();
				mc.player.getAbilities().flying = true;
			});
			add("cos_fly_" + n + "_1", 14, () -> {
				maxRate = 0;
				lastPhase = Double.NaN;
				mc.player.getAbilities().flying = false;
				srv.execute(() -> {
					var sp = srv.getPlayerList().getPlayers().get(0);
					sp.getAbilities().flying = false;
					sp.onUpdateAbilities();
					sp.startFallFlying();
				});
				mc.player.startFallFlying();
			});
			for (int i = 2; i <= 4; i++) {
				boolean end = i == 4;
				add("cos_fly_" + n + "_" + i, 6, () -> {
					if (end) AuroraBoost.LOGGER.info("STYLETEST Schlagtempo {}: hoechstens {} Schlaege/s", n, String.format("%.2f", maxRate));
				});
			}
		}
		add("cos_menu", 30, () -> {
			mc.player.stopFallFlying();
			c.cosFlap = 100;
			menu(mc, AuroraScreen.Tab.COSMETICS).search("Phönix");
		});
		add("cos_gallery", 1, () -> menu(mc, AuroraScreen.Tab.COSMETICS));
		add("cos_gallery2", 60, () -> {
			if (Compat.screen(mc) instanceof AuroraScreen s) s.setScroll(600);
		});
	}

	private static net.minecraft.world.entity.LivingEntity victim() {
		var mc = Minecraft.getInstance();
		for (var e : mc.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.animal.cow.Cow cow && cow.isAlive()) return cow;
		return null;
	}

	private static void strike(Minecraft mc) {
		var cow = victim();
		if (cow == null) {
			AuroraBoost.LOGGER.info("STYLETEST keine Kuh gefunden");
			return;
		}
		net.aurora.boost.feature.CombatWatch.hit(cow);
		mc.gameMode.attack(mc.player, cow);
	}

	private static void v132(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		var srv = mc.getSingleplayerServer();
		java.util.function.Consumer<String[]> run = cmds -> srv.execute(() -> {
			var p = srv.getPlayerList().getPlayers().get(0);
			for (String cmd : cmds) srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(p).withPosition(p.position()).withSuppressedOutput(), cmd);
		});
		add("n_setup", 60, () -> {
			c.guiStyle = Theme.CLEAN;
			Theme.apply(Theme.CLEAN);
			c.hudEnabled = true;
			run.accept(new String[] {"time set 12000", "weather clear", "gamemode survival @a", "difficulty peaceful", "clear @a",
				"tp @a ~ ~ ~ 0 20", "fill ~-6 ~-1 ~-2 ~6 ~-1 ~8 stone", "fill ~-6 ~ ~-2 ~6 ~4 ~8 air", "kill @e[type=!player]"});
		});
		add("n_plus_screen", 60, () -> {
			AuroraBoost.LOGGER.info("STYLETEST Plus aktiv: {}", net.aurora.boost.feature.Cosmetics.plus());
			c.cosTitle = "pro";
			c.cosFont = "script";
			c.cosColor = "custom";
			c.cosColor1 = "FF5E8A";
			c.cosColor2 = "5EE0FF";
			c.cosStatus = "Baue eine Burg";
			c.cosKillFx = "confetti";
			Compat.setScreen(mc, new net.aurora.boost.gui.PlusStyleScreen(null));
		});
		add("n_plus_screen2", 20, () -> Compat.setScreen(mc, new net.aurora.boost.gui.PlusStyleScreen(null)));
		int i = 0;
		for (String font : net.aurora.boost.feature.Cosmetics.FONTS.subList(1, net.aurora.boost.feature.Cosmetics.FONTS.size())) {
			add("n_font_" + font, i++ == 0 ? 10 : 6, () -> {
				c.cosFont = font;
				Compat.setScreen(mc, new net.aurora.boost.gui.PlusStyleScreen(null));
			});
		}
		add("n_chat", 40, () -> {
			c.cosFont = "comic";
			Compat.setScreen(mc, null);
			c.chatBlockWords = "blockmich";
			c.mentionKeywords = "diamant";
			mc.player.connection.sendChat("Hallo zusammen");
			run.accept(new String[] {"tellraw @a \"<Fremder> hey Tester, komm her\"", "tellraw @a \"<Fremder> blockmich bitte\"", "tellraw @a \"<Fremder> ich habe einen Diamant\"", "tellraw @a \"<Fremder> ganz normale Zeile\""});
		});
		add("n_hud", 50, () -> {
			for (var e : net.aurora.boost.hud.HudManager.ELEMENTS) e.config().enabled = java.util.Set.of("pickup", "worldtime", "todo", "timer").contains(e.id);
			net.aurora.boost.feature.Notes.add(mc, "Eisen abbauen");
			net.aurora.boost.feature.Notes.add(mc, "Nether-Portal bauen");
			net.aurora.boost.feature.Timers.toggleWatch();
			net.aurora.boost.feature.Timers.startCountdown(5);
			run.accept(new String[] {"give @a iron_ingot 12", "give @a diamond_sword[damage=1200,enchantments={sharpness:3,unbreaking:3}] 1", "give @a bread 5", "give @a coal 20"});
		});
		add("n_tooltips", 20, () -> {
			var inv = mc.player.getInventory();
			for (int s = 0; s < inv.getContainerSize(); s++) {
				var st = inv.getItem(s);
				if (st.isEmpty()) continue;
				var lines = st.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player, net.minecraft.world.item.TooltipFlag.NORMAL);
				AuroraBoost.LOGGER.info("STYLETEST Tooltip {}", lines.stream().map(net.minecraft.network.chat.Component::getString).toList());
			}
		});
		add("n_cmdkey", 30, () -> {
			c.commandSlots.set(0, "/time set 1000");
			net.aurora.boost.feature.CommandKeys.run(mc, 0);
		});
		add("n_cow", 60, () -> {
			AuroraBoost.LOGGER.info("STYLETEST Weltzeit nach Befehlstaste: {}", mc.level.getOverworldClockTime() % 24000);
			run.accept(new String[] {"summon cow ~ ~ ~2.2 {NoAI:1b}"});
			c.damageNumbers = true;
		});
		add("n_damage", 6, () -> strike(mc));
		add("n_damage_wait", 20, () -> AuroraBoost.LOGGER.info("STYLETEST Schadenszahlen: {}", net.aurora.boost.feature.CombatWatch.numbers().stream().map(n -> n.amount()).toList()));
		add("n_kill", 7, () -> {
			run.accept(new String[] {"data merge entity @e[type=cow,limit=1] {Health:1.0f}"});
			strike(mc);
		});
		add("n_kill_wait", 30, () -> AuroraBoost.LOGGER.info("STYLETEST Zahlen nach Sieg: {}", net.aurora.boost.feature.CombatWatch.numbers().stream().map(n -> n.amount() + (n.kill() ? "!" : "")).toList()));
		add("n_notes", 20, () -> Compat.setScreen(mc, new net.aurora.boost.gui.NotesScreen(null)));
		add("n_tools", 20, () -> Compat.setScreen(mc, new net.aurora.boost.gui.ToolsScreen(null)));
		add("n_cmdkeys", 20, () -> Compat.setScreen(mc, new net.aurora.boost.gui.CommandKeysScreen(null)));
		add("n_filter", 20, () -> Compat.setScreen(mc, new net.aurora.boost.gui.ChatFilterScreen(null)));
		add("n_menu_comfort", 20, () -> menu(mc, AuroraScreen.Tab.COMFORT).setScroll(430));
		add("n_menu_comfort2", 20, () -> menu(mc, AuroraScreen.Tab.COMFORT).setScroll(560));
		add("n_menu_cos", 20, () -> menu(mc, AuroraScreen.Tab.COSMETICS));
		add("n_elytra_start", 15, () -> {
			Compat.setScreen(mc, null);
			for (var e : net.aurora.boost.hud.HudManager.ELEMENTS) e.config().enabled = java.util.Set.of("elytra", "worldtime").contains(e.id);
			run.accept(new String[] {"item replace entity @a armor.chest with elytra", "give @a firework_rocket 23", "tp @a ~ 220 ~ 0 5"});
		});
		add("n_elytra", 30, () -> {
			if (mc.player.tryToStartFallFlying()) mc.player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
		});
		add("n_end", 2, () -> AuroraBoost.LOGGER.info("STYLETEST gleitet: {}", mc.player.isFallFlying()));
	}

	private static void semTest(Minecraft mc) {
		Compat.chat(mc).clearMessages(false);
		add("sem_help", 30, () -> mc.player.connection.sendCommand("sem"));
		add("sem_status", 30, () -> mc.player.connection.sendCommand("sem status"));
		add("sem_send", 40, () -> mc.player.connection.sendCommand("sendencryptmessage BetaMC Hallo"));
		add("sem_link", 120, () -> mc.player.connection.sendCommand("sem link"));
		add("sem_chat", 10, () -> Compat.setScreen(mc, new net.minecraft.client.gui.screens.ChatScreen("/sem ", false)));
		add("sem_end", 2, () -> mc.stop());
	}

	private static void dumpWidgets(Minecraft mc) {
		var sc = Compat.screen(mc);
		if (sc == null) return;
		AuroraBoost.LOGGER.info("STYLETEST Schirm {} {}x{}", sc.getClass().getName(), sc.width, sc.height);
		for (var e : sc.children()) if (e instanceof net.minecraft.client.gui.components.AbstractWidget w) AuroraBoost.LOGGER.info("STYLETEST   {} [{},{} {}x{}] sichtbar={} {}", w.getClass().getName(), w.getX(), w.getY(), w.getWidth(), w.getHeight(), Compat.visible(w), w.getMessage().getString());
	}

	private static void menusTitle(Minecraft mc) {
		if (System.getProperty("aurora.boost.styletest.ess") != null) {
			add("ess_title", 200, () -> {});
			add("ess_title2", 5, () -> dumpWidgets(mc));
			add("m_go", 2, () -> menusGo = true);
			return;
		}
		if (System.getProperty("aurora.boost.styletest.sky") != null) {
			var cfg = net.aurora.boost.config.AuroraConfig.get();
			int[][] plan = {{1, 2}, {2, 2}, {3, 2}, {4, 2}, {5, 2}, {2, 0}, {2, 3}, {5, 3}};
			for (int[] p : plan) add("sky_" + p[0] + "_" + p[1], 50, () -> {
				cfg.titleSkyTime = p[0];
				cfg.titleClouds = p[1];
			});
			add("sky_6_2", 20, () -> {
				cfg.titleSkyTime = 6;
				cfg.titleClouds = 2;
			});
			add("sky_6_2b", 300, () -> {});
			add("sky_end", 2, () -> {
				cfg.titleSkyTime = 0;
				cfg.titleClouds = 2;
			});
		}
		if (System.getProperty("aurora.boost.styletest.liquid") != null) {
			var cfg = net.aurora.boost.config.AuroraConfig.get();
			add("lq_title_off", 40, () -> cfg.liquidGlass = false);
			add("lq_title_on", 20, () -> cfg.liquidGlass = true);
			add("lq_aurora_on", 25, () -> Compat.setScreen(mc, new net.aurora.boost.gui.AuroraScreen(new TitleScreen())));
			add("lq_title_back", 15, () -> Compat.setScreen(mc, new TitleScreen()));
			add("m_go", 2, () -> menusGo = true);
			return;
		}
		add("m_title", 40, () -> AuroraBoost.LOGGER.info("STYLETEST Titel {}", Compat.screen(mc) == null ? "-" : Compat.screen(mc).getClass().getSimpleName()));
		add("m_options", 15, () -> Compat.setScreen(mc, Compat.optionsScreen(mc, new TitleScreen())));
		add("m_worlds", 20, () -> Compat.setScreen(mc, new net.minecraft.client.gui.screens.worldselection.SelectWorldScreen(new TitleScreen())));
		add("m_servers", 20, () -> Compat.setScreen(mc, new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(new TitleScreen())));
		add("m_title2", 25, () -> Compat.setScreen(mc, new TitleScreen()));
		add("m_reload", 5, () -> mc.reloadResourcePacks());
		add("m_after_reload", 60, () -> {});
		add("m_go", 2, () -> menusGo = true);
	}

	private static void scenery(Minecraft mc) {
		var srv = mc.getSingleplayerServer();
		java.util.function.Consumer<String> cmd = c -> srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(srv.getPlayerList().getPlayers().get(0)).withSuppressedOutput(), c));
		Compat.hideHud(mc);
		mc.options.renderDistance().set(24);
		cmd.accept("gamerule advance_time false");
		cmd.accept("weather clear 100000");
		String[] biomes = System.getProperty("aurora.boost.styletest.biomes", "cherry_grove,jagged_peaks,meadow,frozen_peaks,flower_forest").split(",");
		int[] times = {Integer.getInteger("aurora.boost.styletest.t1", 1000), Integer.getInteger("aurora.boost.styletest.t2", 12700)};
		for (String b : biomes) {
			add("x_find_" + b, 2, () -> {
				var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, net.minecraft.resources.Identifier.withDefaultNamespace(b));
				srv.execute(() -> {
					var level = srv.overworld();
					var found = level.findClosestBiome3d(h -> h.is(key), mc.player.blockPosition(), 6400, 32, 64);
					if (found == null) {
						AuroraBoost.LOGGER.info("STYLETEST Biom {} nicht gefunden", b);
						return;
					}
					var pos = found.getFirst();
					level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
					int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
					AuroraBoost.LOGGER.info("STYLETEST Biom {} bei {} {} {}", b, pos.getX(), y, pos.getZ());
					var pl = srv.getPlayerList().getPlayers().get(0);
					pl.getAbilities().flying = true;
					pl.onUpdateAbilities();
					srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), "tp " + pl.getScoreboardName() + " " + pos.getX() + " " + (y + 14) + " " + pos.getZ() + " 0 12");
					AuroraBoost.LOGGER.info("STYLETEST nach tp: {}", pl.position());
				});
				mc.player.getAbilities().flying = true;
			});
			add("x_wait_" + b, 420, () -> {});
			for (int t : times) for (int yaw : new int[] {0, 120, 240}) {
				add("scenery_" + b + "_" + t + "_" + yaw, 80, () -> {
					cmd.accept("time set " + t);
					srv.execute(() -> {
						var pl = srv.getPlayerList().getPlayers().get(0);
						srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), "tp " + pl.getScoreboardName() + " " + pl.getX() + " " + pl.getY() + " " + pl.getZ() + " " + yaw + " 12");
					});
				});
			}
		}
	}

	private static void menusWorld(Minecraft mc) {
		if (System.getProperty("aurora.boost.styletest.ess") != null) {
			add("ess_pause", 100, () -> mc.pauseGame(false));
			add("ess_pause2", 5, () -> dumpWidgets(mc));
			add("ess_leave", 10, () -> mc.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE));
			add("ess_back", 80, () -> Compat.setScreen(mc, new TitleScreen()));
			add("ess_back2", 5, () -> dumpWidgets(mc));
			add("ess_end", 5, () -> mc.stop());
			return;
		}
		if (System.getProperty("aurora.boost.styletest.liquid") != null) {
			var cfg = net.aurora.boost.config.AuroraConfig.get();
			add("lq_pause_off", 40, () -> {
				cfg.liquidGlass = false;
				mc.pauseGame(false);
			});
			add("lq_pause_on", 20, () -> cfg.liquidGlass = true);
			add("lq_aurora_world", 25, () -> Compat.setScreen(mc, new net.aurora.boost.gui.AuroraScreen(null)));
			add("lq_end", 5, () -> mc.stop());
			return;
		}
		add("m_hud", 20, () -> {
			Compat.setScreen(mc, null);
			var before = mc.getProfileKeyPairManager();
			Compat.rebindSession(mc);
			AuroraBoost.LOGGER.info("STYLETEST Sitzung neu gebunden: {} -> {}", before.getClass().getSimpleName(), mc.getProfileKeyPairManager() != before);
		});
		add("m_pause", 25, () -> mc.pauseGame(false));
		add("m_pause_options", 15, () -> Compat.setScreen(mc, Compat.optionsScreen(mc, Compat.screen(mc))));
		add("m_pause2", 15, () -> mc.pauseGame(false));
		java.util.function.Consumer<String> cmd = c -> {
			var srv = mc.getSingleplayerServer();
			srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withEntity(srv.getPlayerList().getPlayers().get(0)).withSuppressedOutput(), c));
		};
		add("m_chat", 20, () -> {
			mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Willkommen auf dem Server!"));
			mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("<Tester> hallo zusammen"));
			mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Party > Steve: kommt ihr?"));
			mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Steve flüstert dir zu: geheim"));
			mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("<Tester> noch eine Nachricht"));
			Compat.setScreen(mc, new net.minecraft.client.gui.screens.ChatScreen("", false));
		});
		add("m_chat_players", 10, () -> {
			net.aurora.boost.feature.ChatTabs.tab = net.aurora.boost.feature.ChatTabs.Tab.PLAYERS;
			net.aurora.boost.gui.ChatTabBar.refresh(mc);
		});
		add("m_chat_private", 10, () -> {
			net.aurora.boost.feature.ChatTabs.tab = net.aurora.boost.feature.ChatTabs.Tab.PRIVATE;
			net.aurora.boost.gui.ChatTabBar.refresh(mc);
		});
		add("m_nick", 20, () -> {
			net.aurora.boost.feature.ChatTabs.tab = net.aurora.boost.feature.ChatTabs.Tab.ALL;
			AuroraConfig.get().nickHider = true;
			AuroraConfig.get().nickName = "Geheim";
			net.aurora.boost.gui.ChatTabBar.refresh(mc);
		});
		add("m_scoreboard", 30, () -> {
			Compat.setScreen(mc, null);
			AuroraConfig.get().nickHider = false;
			cmd.accept("scoreboard objectives add aurora dummy \"Aurora Test\"");
			cmd.accept("scoreboard objectives setdisplay sidebar aurora");
			cmd.accept("scoreboard players set Tester aurora 42");
			cmd.accept("scoreboard players set Kills aurora 7");
			for (var e : net.aurora.boost.hud.HudManager.ELEMENTS) if (e.id.equals("sprint") || e.id.equals("packs")) e.config().enabled = true;
		});
		add("m_scoreboard_small", 20, () -> {
			AuroraConfig.get().scoreboardScale = 70;
			AuroraConfig.get().scoreboardHideNumbers = true;
		});
		add("m_localtime", 40, () -> {
			AuroraConfig.get().localTime = 18000;
			AuroraConfig.get().localWeather = "rain";
		});
		add("m_localtime_off", 30, () -> {
			AuroraConfig.get().localTime = -1;
			AuroraConfig.get().localWeather = "off";
		});
		add("m_menus_off", 40, () -> {
			net.aurora.boost.gui.AuroraMenus.setEnabled(false);
			Compat.setScreen(mc, null);
		});
		add("m_pause_vanilla", 20, () -> mc.pauseGame(false));
		add("m_menus_on", 40, () -> {
			net.aurora.boost.gui.AuroraMenus.setEnabled(true);
			Compat.setScreen(mc, null);
		});
		add("m_end", 20, () -> mc.pauseGame(false));
	}

	private static long hitchLast;
	private static long hitchMax;
	private static int hitchTicks;

	private static void hitch(Minecraft mc) {
		if (hitchTicks > 100 || !(Compat.screen(mc) instanceof TitleScreen)) return;
		long now = System.nanoTime();
		if (hitchLast != 0) hitchMax = Math.max(hitchMax, now - hitchLast);
		hitchLast = now;
		if (++hitchTicks == 100) AuroraBoost.LOGGER.info("STYLETEST HITCH groesste Tick-Luecke im Hauptmenue: {} ms", hitchMax / 1_000_000);
	}

	private static void tick(Minecraft mc) {
		hitch(mc);
		if (System.getProperty("aurora.boost.styletest.boot") != null) {
			if (Compat.screen(mc) instanceof TitleScreen && Compat.overlay(mc) == null && phase == 0) {
				phase = 9;
				AuroraBoost.LOGGER.info("STYLETEST BOOT {}", java.lang.management.ManagementFactory.getRuntimeMXBean().getUptime());
				mc.stop();
			}
			return;
		}
		measure(mc);
		if (System.getProperty("aurora.boost.styletest.menus") != null) {
			if (Compat.overlay(mc) instanceof net.minecraft.client.gui.screens.LoadingOverlay) {
				if (++loadTicks == 12) Screenshot.grab(mc.gameDirectory, "style_m_loading.png", Compat.mainTarget(mc), 1, x -> AuroraBoost.LOGGER.info("STYLETEST screenshot loading"));
			}
			if (Compat.screen(mc) instanceof net.minecraft.client.gui.screens.LevelLoadingScreen) {
				worldLoadTicks++;
				if (worldLoadTicks == 4 || worldLoadTicks == 20 || worldLoadTicks == 40) Screenshot.grab(mc.gameDirectory, "style_m_worldload" + worldLoadTicks + ".png", Compat.mainTarget(mc), 1, x -> AuroraBoost.LOGGER.info("STYLETEST screenshot worldload"));
				if (worldLoadTicks % 5 == 0) {
					int n = Math.max(1, net.aurora.boost.gui.WorldLoadingFx.statFrames);
					AuroraBoost.LOGGER.info("STYLETEST worldload fps {} frames {} avgGap {} ms avgCost {} ms", mc.getFps(), n, net.aurora.boost.gui.WorldLoadingFx.statGap / n / 1e6, net.aurora.boost.gui.WorldLoadingFx.statCost / n / 1e6);
					net.aurora.boost.gui.WorldLoadingFx.statFrames = 0;
					net.aurora.boost.gui.WorldLoadingFx.statGap = 0;
					net.aurora.boost.gui.WorldLoadingFx.statCost = 0;
				}
			} else if (worldLoadTicks > 0 && worldLoadTicks < 1000) {
				worldOutroTicks++;
				if (worldOutroTicks == 2 || worldOutroTicks == 8 || worldOutroTicks == 14 || worldOutroTicks == 20) Screenshot.grab(mc.gameDirectory, "style_m_worldout" + worldOutroTicks + ".png", Compat.mainTarget(mc), 1, x -> AuroraBoost.LOGGER.info("STYLETEST screenshot worldout"));
				if (worldOutroTicks % 5 == 0) AuroraBoost.LOGGER.info("STYLETEST worldout fps {}", mc.getFps());
				if (worldOutroTicks > 30) worldLoadTicks = 1000;
			}
			if (menusGo) {
				menusGo = false;
				STEPS.clear();
				pos = -1;
				wait = 0;
				net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.testWorld(mc, () -> Compat.setScreen(mc, new TitleScreen()));
				phase = 1;
				return;
			}
			if (phase == 0 && !menusTitleDone && Compat.screen(mc) instanceof TitleScreen && ++worldTicks >= 60) {
				menusTitleDone = true;
				worldTicks = 0;
				menusTitle(mc);
				phase = 2;
				return;
			}
			if (phase == 0 && !menusTitleDone) return;
		}
		if (phase == 0) {
			if (!(Compat.screen(mc) instanceof TitleScreen)) return;
			if (++worldTicks < 60) return;
			worldTicks = 0;
			if ("-".equals(System.getProperty("aurora.boost.styletest"))) {
				plan(mc);
				phase = 2;
				return;
			}
			if (System.getProperty("aurora.boost.styletest.scenery") != null) {
				net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc, () -> Compat.setScreen(mc, new TitleScreen()));
				phase = 1;
				return;
			}
			if ("+".equals(System.getProperty("aurora.boost.styletest"))) {
				net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.testWorld(mc, () -> Compat.setScreen(mc, new TitleScreen()));
				phase = 1;
				return;
			}
			mc.createWorldOpenFlows().openWorld(System.getProperty("aurora.boost.styletest"), () -> AuroraBoost.LOGGER.info("STYLETEST abgebrochen"));
			phase = 1;
			return;
		}
		if (phase == 1) {
			if (Compat.screen(mc) instanceof net.minecraft.client.gui.screens.worldselection.CreateWorldScreen cws) {
				String seed = System.getProperty("aurora.boost.styletest.scenery");
				if (seed != null) {
					cws.getUiState().setSeed(seed);
					cws.getUiState().setName("Aurora Scenery " + seed);
					cws.getUiState().setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.CREATIVE);
				}
				((net.aurora.boost.mixin.CreateWorldScreenInvoker) cws).aurora$onCreate();
				return;
			}
			if (Compat.screen(mc) instanceof ConfirmScreen cs) {
				for (var ch : cs.children()) {
					if (ch instanceof net.minecraft.client.gui.components.Button b && b.active) {
						b.onPress(net.aurora.boost.compat.Compat.enterKey());
						return;
					}
				}
			}
			if (mc.level == null || mc.player == null) return;
			if (mc.player.isDeadOrDying()) {
				mc.player.respawn();
				return;
			}
			if (Compat.screen(mc) != null) Compat.setScreen(mc, null);
			if (worldTicks < 160 && worldTicks % 10 == 0) mapState(mc);
			if (++worldTicks < 160) return;
			AuroraBoost.LOGGER.info("STYLETEST Welt {} Wegpunkte {}", net.aurora.boost.map.Waypoints.worldKey(mc), net.aurora.boost.map.Waypoints.list(mc).stream().map(w -> w.name).toList());
			String[] more = System.getProperty("aurora.boost.styletest.worlds", "").split("[|]");
			if (!more[0].isEmpty()) {
				net.aurora.boost.map.Waypoints.addHere(mc, "aus Welt " + nextWorld);
				if (nextWorld >= more.length) {
					markers(mc);
					phase = 2;
					return;
				}
				String next = more[nextWorld++];
				worldTicks = 0;
				phase = 3;
				mc.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
				nextName = next;
				return;
			}
			if (System.getProperty("aurora.boost.styletest.fps") != null) fpsBench(mc);
			else if (System.getProperty("aurora.boost.styletest.minimap") != null) minimap(mc);
			else if (System.getProperty("aurora.boost.styletest.scenes") != null) SceneShots.plan(mc, System.getProperty("aurora.boost.styletest.scenes"));
			else if (System.getProperty("aurora.boost.styletest.scenery") != null) scenery(mc);
			else if (System.getProperty("aurora.boost.styletest.sem") != null) semTest(mc);
			else if (System.getProperty("aurora.boost.styletest.menus") != null) menusWorld(mc);
			else if (System.getProperty("aurora.boost.styletest.hotload") != null) hotload(mc);
			else if (System.getProperty("aurora.boost.styletest.v132") != null) v132(mc);
			else if (System.getProperty("aurora.boost.styletest.drop15") != null) drop15(mc);
			else if (System.getProperty("aurora.boost.styletest.drop2") != null) drop2(mc);
			else if (System.getProperty("aurora.boost.styletest.storeicons") != null) storeIcons(mc);
			else if (System.getProperty("aurora.boost.styletest.v134") != null) v134(mc);
			else if (System.getProperty("aurora.boost.styletest.feat") != null) features(mc);
			else if (System.getProperty("aurora.boost.styletest.designs") != null) designs(mc);
			else if (System.getProperty("aurora.boost.styletest.aura") != null) auraGround(mc);
			else if (System.getProperty("aurora.boost.styletest.cos2") != null) cosmetics2(mc);
			else if (System.getProperty("aurora.boost.styletest.cos") != null) cosmetics(mc);
			else if (System.getProperty("aurora.boost.styletest.site") != null) site(mc);
			else plan(mc);
			phase = 2;
		}
		if (phase == 3) {
			if (mc.level != null || ++worldTicks < 40) return;
			worldTicks = 0;
			mc.createWorldOpenFlows().openWorld(nextName, () -> AuroraBoost.LOGGER.info("STYLETEST abgebrochen"));
			phase = 1;
			return;
		}
		if (System.getProperty("aurora.boost.styletest.site") != null) parkMouse(mc);
		if (pos < 0 || pos >= STEPS.size() || !STEPS.get(pos).shot.startsWith("y_fps_")) fpsLastTick = 0;
		if (pos >= 0 && pos < STEPS.size() && STEPS.get(pos).shot.startsWith("y_fps_")) {
			sampleFps(mc, wait);
			if (STEPS.get(pos).shot.endsWith("+turn") && mc.player != null) mc.player.setYRot(mc.player.getYRot() + 4F);
			if (STEPS.get(pos).shot.endsWith("+drag") && Compat.screen(mc) instanceof net.aurora.boost.map.WorldMapScreen w) w.debugPan(90);
			long tn = System.nanoTime();
			if (wait < 120 && fpsLastTick != 0) fpsMaxGap = Math.max(fpsMaxGap, tn - fpsLastTick);
			fpsLastTick = tn;
		}
		if (--wait > 0) return;
		if (pos >= 0 && pos < STEPS.size()) {
			String n = STEPS.get(pos).shot;
			Screenshot.grab(mc.gameDirectory, "style_" + n.replace(':', '_') + ".png", Compat.mainTarget(mc), 1, x -> AuroraBoost.LOGGER.info("STYLETEST screenshot {}", n));
		}
		pos++;
		if (pos >= STEPS.size()) {
			if (pos > STEPS.size()) {
				AuroraBoost.LOGGER.info("STYLETEST DONE");
				mc.stop();
			}
			wait = 10;
			return;
		}
		try {
			STEPS.get(pos).action.run();
		} catch (RuntimeException e) {
			AuroraBoost.LOGGER.error("STYLETEST Fehler bei {}", STEPS.get(pos).shot, e);
		}
		wait = STEPS.get(pos).ticks;
	}
}
