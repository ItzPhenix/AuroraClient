package net.aurora.boost.feature;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.gui.AfkScreen;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class AfkMode {
	private static boolean active;
	private static long since;
	private static long lastActivity = System.currentTimeMillis();
	private static Vec3 lastPos = Vec3.ZERO;
	private static float lastYaw;
	private static float lastPitch;

	private AfkMode() {
	}

	public static boolean active() {
		return active;
	}

	public static long since() {
		return since;
	}

	private static Path restoreFile() {
		return FabricLoader.getInstance().getConfigDir().resolve("aurora_boost_afk_restore.json");
	}

	public static void toggle(Minecraft mc) {
		if (active) leave(mc);
		else enter(mc);
	}

	public static void enter(Minecraft mc) {
		if (active || mc.player == null) return;
		var o = mc.options;
		JsonObject save = new JsonObject();
		save.addProperty("renderDistance", o.renderDistance().get());
		save.addProperty("simulationDistance", o.simulationDistance().get());
		save.addProperty("particles", o.particles().get().name());
		save.addProperty("clouds", o.cloudStatus().get().name());
		save.addProperty("shadows", o.entityShadows().get());
		save.addProperty("ao", o.ambientOcclusion().get());
		save.addProperty("biomeBlend", o.biomeBlendRadius().get());
		save.addProperty("entityScale", o.entityDistanceScaling().get());
		save.addProperty("weather", o.weatherRadius().get());
		save.addProperty("master", o.getSoundSourceOptionInstance(SoundSource.MASTER).get());
		try {
			Files.writeString(restoreFile(), save.toString());
		} catch (Exception e) {
			AuroraBoost.LOGGER.warn("AFK: Sicherung nicht geschrieben: {}", e.toString());
		}
		o.renderDistance().set(2);
		o.simulationDistance().set(5);
		o.particles().set(ParticleStatus.MINIMAL);
		o.cloudStatus().set(CloudStatus.OFF);
		o.entityShadows().set(false);
		o.ambientOcclusion().set(false);
		o.biomeBlendRadius().set(0);
		o.entityDistanceScaling().set(0.5);
		o.weatherRadius().set(3);
		if (AuroraConfig.get().afkMute) o.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
		active = true;
		since = System.currentTimeMillis();
		net.aurora.boost.compat.Compat.setScreen(mc, new AfkScreen());
		AuroraBoost.LOGGER.info("AFK-Modus an");
	}

	public static void leave(Minecraft mc) {
		if (!active) return;
		active = false;
		apply(mc, restoreFile());
		lastActivity = System.currentTimeMillis();
		if (net.aurora.boost.compat.Compat.screen(mc) instanceof AfkScreen) net.aurora.boost.compat.Compat.setScreen(mc, null);
		AuroraBoost.LOGGER.info("AFK-Modus aus");
	}

	private static void apply(Minecraft mc, Path file) {
		try {
			if (!Files.exists(file)) return;
			JsonObject s = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			var o = mc.options;
			o.renderDistance().set(s.get("renderDistance").getAsInt());
			o.simulationDistance().set(s.get("simulationDistance").getAsInt());
			o.particles().set(ParticleStatus.valueOf(s.get("particles").getAsString()));
			o.cloudStatus().set(CloudStatus.valueOf(s.get("clouds").getAsString()));
			o.entityShadows().set(s.get("shadows").getAsBoolean());
			o.ambientOcclusion().set(s.get("ao").getAsBoolean());
			o.biomeBlendRadius().set(s.get("biomeBlend").getAsInt());
			o.entityDistanceScaling().set(s.get("entityScale").getAsDouble());
			o.weatherRadius().set(s.get("weather").getAsInt());
			o.getSoundSourceOptionInstance(SoundSource.MASTER).set(s.get("master").getAsDouble());
			Files.deleteIfExists(file);
		} catch (Exception e) {
			AuroraBoost.LOGGER.warn("AFK: Wiederherstellung fehlgeschlagen: {}", e.toString());
		}
	}

	public static void recover(Minecraft mc) {
		Path f = restoreFile();
		if (Files.exists(f)) {
			apply(mc, f);
			mc.options.save();
			AuroraBoost.LOGGER.info("AFK: Einstellungen nach unterbrochener Sitzung wiederhergestellt");
		}
	}

	public static void tick(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		if (active) {
			if (mc.player == null || mc.level == null) {
				active = false;
				apply(mc, restoreFile());
			}
			return;
		}
		if (mc.player == null || c.afkAutoMinutes <= 0) return;
		var p = mc.player;
		boolean moved = p.position().distanceToSqr(lastPos) > 0.0004 || Math.abs(p.getYRot() - lastYaw) > 0.05F || Math.abs(p.getXRot() - lastPitch) > 0.05F;
		boolean input = net.aurora.boost.compat.Compat.screen(mc) != null || mc.options.keyUp.isDown() || mc.options.keyDown.isDown() || mc.options.keyLeft.isDown()
			|| mc.options.keyRight.isDown() || mc.options.keyJump.isDown() || mc.options.keyAttack.isDown() || mc.options.keyUse.isDown();
		if (moved || input) lastActivity = System.currentTimeMillis();
		lastPos = p.position();
		lastYaw = p.getYRot();
		lastPitch = p.getXRot();
		if (System.currentTimeMillis() - lastActivity > c.afkAutoMinutes * 60_000L) enter(mc);
	}
}
