package net.aurora.boost.map;

import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.ServerRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public final class CaveMap {
	private static final int R = 56;
	private static final int DOWN = 20;
	private static final int UP = 14;
	private static final int W = R * 2 + 1;
	private static final int H = DOWN + UP + 1;
	private static final int ROOF = 6;
	private static final int SWITCH_TICKS = 12;
	private static final int PAUSE_TICKS = 15;
	private static final int LAYER = 24;
	private static final long BUDGET = 1_500_000L;
	private static final int WALL = 0xFF343846;
	private static final int NO_FLOOR = Integer.MIN_VALUE;

	private static final Map<Long, int[]> chunks = new HashMap<>();
	private static final BitSet seen = new BitSet(W * W * H);
	private static final int[] queue = new int[W * W * H];
	private static final int[] floor = new int[W * W];
	private static final int[] color = new int[W * W];
	private static final boolean[] wall = new boolean[W * W];
	private static final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	private static Object level;
	private static boolean active;
	private static int pending;
	private static int version;
	private static int layerY;
	private static boolean running;
	private static boolean wet;
	private static int head;
	private static int tail;
	private static int ox;
	private static int oy;
	private static int oz;
	private static int rest;

	private CaveMap() {
	}

	public static boolean active() {
		return active;
	}

	static int version() {
		return version;
	}

	static int[] chunk(long key) {
		return chunks.get(key);
	}

	static void tick(Minecraft mc) {
		if (mc.level != level) {
			level = mc.level;
			reset();
			active = false;
			pending = 0;
		}
		if (mc.level == null || mc.player == null) return;
		boolean want = AuroraConfig.get().minimapCaves && ServerRules.allowed("minimap_caves") && underground(mc);
		pending = want == active ? 0 : pending + 1;
		if (pending >= SWITCH_TICKS) {
			active = want;
			pending = 0;
			reset();
		}
		if (!active) return;
		int py = mc.player.getBlockY();
		if (Math.abs(py - layerY) > LAYER) {
			reset();
			layerY = py;
		}
		if (!running && --rest <= 0) start(mc);
		if (running) scan(mc.level);
	}

	private static void reset() {
		chunks.clear();
		running = false;
		rest = 0;
		version++;
	}

	private static boolean underground(Minecraft mc) {
		ClientLevel l = mc.level;
		if (l.dimensionType().hasCeiling()) return false;
		BlockPos p = mc.player.blockPosition();
		if (l.getBrightness(LightLayer.SKY, p.above()) > (active ? 3 : 0)) return false;
		return l.getHeight(Heightmap.Types.WORLD_SURFACE, p.getX(), p.getZ()) > p.getY() + ROOF;
	}

	private static void start(Minecraft mc) {
		BlockPos p = mc.player.blockPosition();
		ox = p.getX() - R;
		oy = p.getY() - DOWN;
		oz = p.getZ() - R;
		seen.clear();
		Arrays.fill(floor, NO_FLOOR);
		Arrays.fill(wall, false);
		head = 0;
		tail = 0;
		wet = !mc.level.getBlockState(p).getFluidState().isEmpty();
		push(R, DOWN, R);
		push(R, DOWN + 1, R);
		running = true;
	}

	private static void push(int x, int y, int z) {
		int i = (y * W + z) * W + x;
		if (seen.get(i)) return;
		seen.set(i);
		queue[tail++] = i;
	}

	private static boolean open(ClientLevel l, BlockState s) {
		return s.isAir() || (wet || s.getFluidState().isEmpty()) && s.getCollisionShape(l, pos).isEmpty();
	}

	private static void scan(ClientLevel l) {
		long until = System.nanoTime() + BUDGET;
		int n = 0;
		while (head < tail) {
			if ((++n & 63) == 0 && System.nanoTime() > until) return;
			int i = queue[head++];
			int x = i % W, z = i / W % W, y = i / (W * W);
			visit(l, x - 1, y, z);
			visit(l, x + 1, y, z);
			visit(l, x, y, z - 1);
			visit(l, x, y, z + 1);
			visit(l, x, y + 1, z);
			below(l, x, y, z);
		}
		running = false;
		rest = PAUSE_TICKS;
		publish();
	}

	private static void visit(ClientLevel l, int x, int y, int z) {
		if (x < 0 || z < 0 || x >= W || z >= W || y >= H || seen.get((y * W + z) * W + x)) return;
		pos.set(ox + x, oy + y, oz + z);
		if (open(l, l.getBlockState(pos))) push(x, y, z);
		else wall[z * W + x] = true;
	}

	private static void below(ClientLevel l, int x, int y, int z) {
		if (y > 0 && seen.get(((y - 1) * W + z) * W + x)) return;
		pos.set(ox + x, oy + y - 1, oz + z);
		BlockState s = l.getBlockState(pos);
		if (open(l, s)) {
			if (y > 0) push(x, y - 1, z);
			return;
		}
		int col = z * W + x;
		int off = y - DOWN;
		if (floor[col] != NO_FLOOR && Math.abs(floor[col]) <= Math.abs(off)) return;
		floor[col] = off;
		int rgb = ColorSampler.tone(l, s, pos);
		pos.set(ox + x, oy + y, oz + z);
		int light = Math.max(l.getBrightness(LightLayer.BLOCK, pos), l.getBrightness(LightLayer.SKY, pos));
		float shade = 0.62F + 0.40F * light / 15F + Math.max(-0.26F, Math.min(0.26F, off * 0.035F));
		color[col] = ColorSampler.shaded(rgb, shade);
	}

	private static void publish() {
		int cx0 = ox >> 4, cx1 = (ox + W - 1) >> 4, cz0 = oz >> 4, cz1 = (oz + W - 1) >> 4;
		for (int cz = cz0; cz <= cz1; cz++) {
			for (int cx = cx0; cx <= cx1; cx++) {
				long k = MapStore.key(cx, cz);
				int[] data = chunks.get(k);
				for (int b = 0; b < 256; b++) {
					int x = (cx << 4) + (b & 15) - ox, z = (cz << 4) + (b >> 4) - oz;
					if (x < 0 || z < 0 || x >= W || z >= W) continue;
					int col = z * W + x;
					int c = floor[col] != NO_FLOOR ? color[col] : wall[col] ? WALL : 0;
					if (c == 0) continue;
					if (data == null) chunks.put(k, data = new int[256]);
					data[b] = c;
				}
			}
		}
		version++;
	}
}
