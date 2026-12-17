package net.aurora.boost.map;

import java.util.ArrayList;
import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class SpawnOverlay {
	private static final int MAX = 900;
	private static final List<long[]> spots = new ArrayList<>();
	private static int ticks;
	private static EntityType<?> zombie;

	private static EntityType<?> zombie() {
		if (zombie == null) zombie = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("zombie"));
		return zombie;
	}

	private SpawnOverlay() {
	}

	public static boolean active() {
		return AuroraConfig.get().spawnOverlay && net.aurora.boost.feature.ServerRules.allowed("spawnoverlay");
	}

	public static void toggle(Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		c.spawnOverlay = !c.spawnOverlay;
		AuroraConfig.markDirty();
		spots.clear();
		ticks = 0;
		if (mc.player != null) mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(net.aurora.boost.util.Tr.get(c.spawnOverlay ? "spawnoverlay.on" : "spawnoverlay.off")), true);
	}

	public static void tick(Minecraft mc) {
		if (!active() || mc.player == null || mc.level == null) {
			spots.clear();
			return;
		}
		if (ticks++ % 10 != 0) return;
		int r = AuroraConfig.get().spawnOverlayRadius;
		BlockPos c = mc.player.blockPosition();
		Vec3 eye = net.aurora.boost.compat.Compat.camera(mc).getPosition();
		List<long[]> found = new ArrayList<>();
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
		for (int dy = -8; dy <= 6 && found.size() < MAX; dy++) {
			for (int dx = -r; dx <= r && found.size() < MAX; dx++) {
				for (int dz = -r; dz <= r && found.size() < MAX; dz++) {
					if (dx * dx + dz * dz > r * r) continue;
					p.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
					BlockState here = mc.level.getBlockState(p);
					if (!here.getCollisionShape(mc.level, p).isEmpty() || !here.getFluidState().isEmpty()) continue;
					below.set(p.getX(), p.getY() - 1, p.getZ());
					BlockState ground = mc.level.getBlockState(below);
					if (!ground.isFaceSturdy(mc.level, below, Direction.UP) || !ground.isValidSpawn(mc.level, below, zombie())) continue;
					if (mc.level.getBrightness(LightLayer.BLOCK, p) > 0) continue;
					Vec3 top = new Vec3(p.getX() + 0.5, p.getY() + 0.05, p.getZ() + 0.5);
					HitResult hit = mc.level.clip(new ClipContext(eye, top, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
					if (hit.getType() != HitResult.Type.MISS && hit.getLocation().distanceToSqr(top) > 0.04) continue;
					boolean always = mc.level.getBrightness(LightLayer.SKY, p) <= 7;
					found.add(new long[] {p.getX(), p.getY(), p.getZ(), always ? 1 : 0});
				}
			}
		}
		spots.clear();
		spots.addAll(found);
	}

	public static void render(GuiGraphicsExtractor g, Minecraft mc) {
		if (spots.isEmpty() || !active() || mc.level == null) return;
		WaypointMarkers.Proj pr = new WaypointMarkers.Proj(mc);
		int width = Math.max(1, WaypointMarkers.unit(mc) - 1);
		float gui = 1F / (float) mc.getWindow().getGuiScale();
		g.pose().pushMatrix();
		g.pose().scale(gui, gui);
		final double in = 0.22, y0 = 0.02;
		for (long[] s : spots) {
			double x = s[0], y = s[1] + y0, z = s[2];
			int col = s[3] == 1 ? 0xE0EF4444 : 0xD0FACC15;
			double[] a = pr.project(x + in, y, z + in), b = pr.project(x + 1 - in, y, z + 1 - in);
			double[] c2 = pr.project(x + 1 - in, y, z + in), d = pr.project(x + in, y, z + 1 - in);
			if (a != null && b != null) WaypointMarkers.line(g, a, b, width, col, pr);
			if (c2 != null && d != null) WaypointMarkers.line(g, c2, d, width, col, pr);
		}
		g.pose().popMatrix();
	}
}
