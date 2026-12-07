package net.aurora.boost.feature;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

public final class HitStats {
	private static int combo;
	private static double reach = -1;
	private static long lastHit;
	private static int lastHurt;

	private HitStats() {
	}

	public static void attack() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity victim)) return;
		CombatWatch.hit(victim);
		reach = hit.getLocation().distanceTo(mc.player.getEyePosition());
		combo++;
		lastHit = System.currentTimeMillis();
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null) {
			combo = 0;
			return;
		}
		int hurt = mc.player.hurtTime;
		if (hurt > 0 && lastHurt == 0) combo = 0;
		lastHurt = hurt;
		if (combo > 0 && System.currentTimeMillis() - lastHit > 3000) combo = 0;
	}

	public static int combo() {
		return combo;
	}

	public static double reach() {
		return reach;
	}
}
