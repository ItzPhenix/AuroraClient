package net.aurora.boost.feature;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

public final class CombatWatch {
	private static final long DAMAGE_MS = 2500;
	private static final long KILL_MS = 5000;
	public static final long NUMBER_MS = 1100;

	public record Number(double x, double y, double z, float amount, boolean kill, long born, double drift) {
	}

	private static final class Target {
		final LivingEntity e;
		float health;
		long hit;

		Target(LivingEntity e) {
			this.e = e;
			this.health = e.getHealth() + e.getAbsorptionAmount();
		}
	}

	private static final Map<Integer, Target> targets = new HashMap<>();
	private static final List<Number> numbers = new ArrayList<>();
	private static Object level;

	private CombatWatch() {
	}

	public static void hit(LivingEntity e) {
		Target t = targets.get(e.getId());
		if (t == null || t.e != e) targets.put(e.getId(), t = new Target(e));
		t.hit = System.currentTimeMillis();
	}

	public static List<Number> numbers() {
		return numbers;
	}

	public static void tick(Minecraft mc) {
		long now = System.currentTimeMillis();
		if (mc.level == null || mc.level != level) {
			level = mc.level;
			targets.clear();
			numbers.clear();
			return;
		}
		numbers.removeIf(n -> now - n.born() > NUMBER_MS);
		for (Iterator<Target> it = targets.values().iterator(); it.hasNext(); ) {
			Target t = it.next();
			LivingEntity e = t.e;
			boolean dead = e.isDeadOrDying();
			float health = dead ? 0 : e.getHealth() + e.getAbsorptionAmount();
			float lost = t.health - health;
			t.health = health;
			if (lost > 0.05F && now - t.hit <= DAMAGE_MS && AuroraConfig.get().damageNumbers && ServerRules.allowed("damagenumbers")) {
				numbers.add(new Number(e.getX(), e.getY() + e.getBbHeight() * 0.9, e.getZ(), lost, dead, now, Math.random() * 2 - 1));
				if (numbers.size() > 40) numbers.removeFirst();
			}
			if (dead && now - t.hit <= KILL_MS) KillFx.own(mc, e);
			if (dead || e.isRemoved() || now - t.hit > KILL_MS) it.remove();
		}
	}
}
