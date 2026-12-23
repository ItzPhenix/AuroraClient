package net.aurora.boost;

import net.aurora.boost.compat.Compat;
import net.aurora.boost.gui.AuroraScreen;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class NeoTest {
	private NeoTest() {
	}

	private static int tick;
	private static int world = -1;
	private static boolean creating;

	private static String pick(java.util.List<String> l) {
		return l.size() > 1 ? l.get(1) : "";
	}

	public static void prepare() {
		var c = net.aurora.boost.config.AuroraConfig.get();
		c.setupDone = true;
		c.cosCape = "galaxy";
		c.cosWing3 = "phoenix";
		c.cosHat = "crown";
		c.cosPet = pick(net.aurora.boost.feature.Cosmetics.pets());
		c.cosAura = pick(net.aurora.boost.feature.Cosmetics.auras());
	}

	public static boolean enabled() {
		return System.getProperty("aurora.neotest") != null;
	}

	private static void shot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {
		});
		AuroraBoost.LOGGER.info("NEOTEST shot {}", name);
	}

	public static void tick(Minecraft mc) {
		tick++;
		if (tick == 1) mc.options.pauseOnLostFocus = false;
		if (mc.level == null) {
			if (tick == 300 && !creating) shot(mc, "01_title");
			if (tick == 320 && !creating) {
				creating = true;
				String name = "NeoTest" + (System.currentTimeMillis() % 100000);
				mc.createWorldOpenFlows().createFreshLevel(name, new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT), WorldOptions.defaultWithRandomSeed(), WorldPresets::createNormalWorldDimensions, new net.minecraft.client.gui.screens.TitleScreen());
			}
			return;
		}
		if (mc.player == null) return;
		if (world < 0) world = 0;
		world++;
		int w = world;
		if (w == 5) {
			mc.options.pauseOnLostFocus = false;
		}
		if (w == 200) shot(mc, "02_hud");
		if (w == 220) mc.player.connection.sendCommand("time set 6000");
		if (w == 240) mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		if (w == 380) shot(mc, "03b_third");
		if (w == 390) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		if (w == 450) shot(mc, "03c_back");
		if (w == 300) shot(mc, "03_third");
		if (w == 470) mc.options.setCameraType(CameraType.FIRST_PERSON);
		if (w == 480) mc.pauseGame(false);
		if (w == 550) shot(mc, "04_pause");
		if (w == 560) Compat.setScreen(mc, new AuroraScreen(null));
		if (w == 640) shot(mc, "05_menu");
		if (w == 650) Compat.setScreen(mc, null);
		if (w == 655) mc.player.connection.sendChat("hallo welt");
		if (w == 670) mc.player.connection.sendCommand("weather rain");
		if (w == 700) shot(mc, "06_rain");
		if (w == 705) mc.player.connection.sendCommand("tp @s ~ -20 ~");
		if (w == 715) mc.player.connection.sendCommand("fill ~-6 ~ ~-6 ~6 ~4 ~6 air");
		if (w == 720) mc.player.connection.sendCommand("fill ~-2 ~ ~6 ~2 ~3 ~30 air");
		if (w == 860) shot(mc, "07_cave");
		if (w > 880) drop15(mc, w - 880);
	}

	private static void drop15(Minecraft mc, int w) {
		var c = net.aurora.boost.config.AuroraConfig.get();
		if (w == 1) {
			mc.player.connection.sendCommand("weather clear");
			mc.player.connection.sendCommand("tp @s ~ 190 ~ 0 8");
			mc.player.connection.sendCommand("fill ~-6 189 ~-6 ~6 189 ~6 smooth_stone");
			mc.player.getAbilities().flying = true;
		}
		if (w == 30) {
			mc.player.connection.sendCommand("tp @s ~ 190 ~ 0 8");
			mc.player.getAbilities().flying = false;
			c.cosCape = "soulking";
			c.cosWing3 = "soulwing";
			c.cosHat = "lichcrown";
			c.cosPet = "reaper";
			c.cosAura = "souls";
			c.cosBack = "scythe";
			c.cosFace = "lichmask";
			mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		}
		if (w == 70) shot(mc, "08_soulking");
		if (w == 75) c.cosWing3 = c.cosBack = c.cosFace = "";
		String[] ids = {"backflip", "headspin", "sit", "sleep"};
		for (int i = 0; i < ids.length; i++) {
			if (w == 80 + i * 50) net.aurora.boost.feature.Emotes.play(mc, ids[i]);
			if (w == 80 + i * 50 + (i == 0 ? 14 : 28)) shot(mc, "09_" + ids[i]);
			if (w == 80 + i * 50 + 36) net.aurora.boost.feature.Emotes.stop(mc.getUser().getName());
		}
		if (w == 290) {
			if (net.aurora.boost.feature.Outfits.load().size() < 4) net.aurora.boost.feature.Outfits.saveCurrent();
			var wheel = new net.aurora.boost.gui.EmoteWheelScreen();
			Compat.setScreen(mc, wheel);
			wheel.show(true);
		}
		if (w == 305) shot(mc, "10_outfits");
		if (w == 310) {
			Compat.setScreen(mc, null);
			mc.options.setCameraType(CameraType.FIRST_PERSON);
			for (String id : new String[] {"blockinfo", "cooldowns", "xp"}) for (var e : net.aurora.boost.hud.HudManager.ELEMENTS) if (e.id.equals(id)) e.config().enabled = true;
			c.handView = true;
			c.handScale = 55;
			mc.player.setXRot(35F);
			mc.player.connection.sendCommand("setblock ~ ~ ~2 diamond_ore");
			mc.player.connection.sendCommand("gamemode survival");
			mc.player.connection.sendCommand("item replace entity @s weapon.mainhand with diamond_pickaxe");
			mc.player.connection.sendCommand("item replace entity @s hotbar.1 with ender_pearl 16");
		}
		if (w == 340) mc.player.getCooldowns().addCooldown(net.minecraft.world.item.Items.ENDER_PEARL, 60);
		if (w == 350) shot(mc, "11_hud");
		if (w == 360) {
			c.handView = false;
			mc.stop();
		}
	}
}
