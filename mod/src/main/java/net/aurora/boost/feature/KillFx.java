package net.aurora.boost.feature;

import com.google.gson.JsonObject;
import net.aurora.boost.social.Social;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

public final class KillFx {
	private static final int[] CONFETTI = {0xF43F5E, 0xFACC15, 0x22D3EE, 0x4ADE80, 0xA78BFA, 0xFB923C};

	private KillFx() {
	}

	static void own(Minecraft mc, LivingEntity victim) {
		String id = Cosmetics.self().extra().killfx();
		if (id.isEmpty() || mc.level == null) return;
		double x = victim.getX(), y = victim.getY() + victim.getBbHeight() * 0.5, z = victim.getZ();
		play(mc.level, id, x, y, z);
		Social.sendKillFx(x, y, z, mc.level.dimension().identifier().toString());
	}

	public static void receive(JsonObject m) {
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> {
			if (mc.level == null || mc.player == null) return;
			try {
				String who = m.get("name").getAsString();
				String id = m.get("id").getAsString();
				double x = m.get("x").getAsDouble(), y = m.get("y").getAsDouble(), z = m.get("z").getAsDouble();
				if (!Cosmetics.KILLFX.contains(id) || !m.get("dim").getAsString().equals(mc.level.dimension().identifier().toString())) return;
				if (mc.player.distanceToSqr(x, y, z) > 64 * 64) return;
				if (mc.level.players().stream().noneMatch(p -> p.getGameProfile().name().equalsIgnoreCase(who))) return;
				play(mc.level, id, x, y, z);
			} catch (RuntimeException ignored) {
			}
		});
	}

	public static void play(ClientLevel level, String id, double x, double y, double z) {
		var r = level.getRandom();
		switch (id) {
			case "firework" -> {
				burst(level, ParticleTypes.FIREWORK, x, y + 0.6, z, 70, 0.28);
				sound(level, SoundEvents.FIREWORK_ROCKET_BLAST, x, y, z, 0.8F);
			}
			case "lightning" -> {
				for (int i = 0; i < 90; i++) {
					double h = i / 90.0 * 5;
					level.addParticle(ParticleTypes.ELECTRIC_SPARK, true, true, x + (r.nextDouble() - 0.5) * 0.5, y + h, z + (r.nextDouble() - 0.5) * 0.5, 0, 0, 0);
					if (i % 3 == 0) level.addParticle(ParticleTypes.END_ROD, true, true, x, y + h, z, 0, 0.01, 0);
				}
				sound(level, SoundEvents.FIREWORK_ROCKET_TWINKLE, x, y, z, 0.9F);
			}
			case "souls" -> {
				for (int i = 0; i < 40; i++) level.addParticle(ParticleTypes.SOUL, true, true, x + (r.nextDouble() - 0.5), y + r.nextDouble() * 0.6, z + (r.nextDouble() - 0.5), 0, 0.06 + r.nextDouble() * 0.06, 0);
				burst(level, ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 30, 0.08);
			}
			case "hearts" -> {
				for (int i = 0; i < 18; i++) level.addParticle(ParticleTypes.HEART, true, true, x + (r.nextDouble() - 0.5) * 1.6, y + r.nextDouble() * 1.4, z + (r.nextDouble() - 0.5) * 1.6, 0, 0.1, 0);
			}
			case "confetti" -> {
				for (int i = 0; i < 90; i++) {
					level.addParticle(new DustParticleOptions(CONFETTI[i % CONFETTI.length], 1.1F), true, true, x + (r.nextDouble() - 0.5) * 2.2, y + r.nextDouble() * 1.8, z + (r.nextDouble() - 0.5) * 2.2, 0, 0, 0);
				}
				sound(level, SoundEvents.EXPERIENCE_ORB_PICKUP, x, y, z, 0.7F);
			}
			case "frost" -> {
				burst(level, ParticleTypes.SNOWFLAKE, x, y, z, 80, 0.2);
			}
			default -> {
			}
		}
	}

	private static void burst(ClientLevel level, ParticleOptions p, double x, double y, double z, int n, double speed) {
		var r = level.getRandom();
		for (int i = 0; i < n; i++) {
			double a = r.nextDouble() * Math.PI * 2, u = r.nextDouble() * 2 - 1, s = Math.sqrt(1 - u * u) * speed * (0.5 + r.nextDouble() * 0.5);
			level.addParticle(p, true, true, x, y, z, Math.cos(a) * s, u * speed, Math.sin(a) * s);
		}
	}

	private static void sound(ClientLevel level, SoundEvent s, double x, double y, double z, float volume) {
		level.playLocalSound(x, y, z, s, SoundSource.PLAYERS, volume, 1F, false);
	}
}
