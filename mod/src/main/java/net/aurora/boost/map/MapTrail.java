package net.aurora.boost.map;

import java.util.LinkedHashSet;
import java.util.Set;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;

public final class MapTrail {
	private static final int MAX = 4000;
	private static final int MAX_STEP = 12;
	private static final Set<Long> CELLS = new LinkedHashSet<>();
	private static Object level;
	private static int lastX;
	private static int lastZ;
	private static boolean started;
	private static int version;

	private MapTrail() {
	}

	static Set<Long> cells() {
		return CELLS;
	}

	static int version() {
		return version;
	}

	static void tick(Minecraft mc) {
		if (mc.level != level || !AuroraConfig.get().minimapTrail) {
			level = mc.level;
			if (!CELLS.isEmpty()) version++;
			CELLS.clear();
			started = false;
		}
		if (mc.level == null || mc.player == null || !AuroraConfig.get().minimapTrail) return;
		int x = mc.player.getBlockX(), z = mc.player.getBlockZ();
		if (started && x == lastX && z == lastZ) return;
		int steps = Math.max(Math.abs(x - lastX), Math.abs(z - lastZ));
		if (!started || steps > MAX_STEP) mark(x, z);
		else for (int i = 1; i <= steps; i++) mark(lastX + Math.round((x - lastX) * i / (float) steps), lastZ + Math.round((z - lastZ) * i / (float) steps));
		started = true;
		lastX = x;
		lastZ = z;
		version++;
	}

	private static void mark(int x, int z) {
		long k = MapStore.key(x, z);
		CELLS.remove(k);
		CELLS.add(k);
		if (CELLS.size() <= MAX) return;
		var it = CELLS.iterator();
		it.next();
		it.remove();
	}
}
