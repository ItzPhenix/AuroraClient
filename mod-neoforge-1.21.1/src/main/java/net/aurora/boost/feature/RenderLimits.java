package net.aurora.boost.feature;

import net.aurora.boost.compat.Compat;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public final class RenderLimits {
	private RenderLimits() {
	}

	public static boolean skipBlockEntity(BlockEntity be) {
		AuroraConfig c = AuroraConfig.get();
		if (!c.blockEntityLimiter || be instanceof BeaconBlockEntity) return false;
		Minecraft mc = Minecraft.getInstance();
		if (mc.gameRenderer == null) return false;
		Vec3 cam = Compat.camera(mc).getPosition();
		BlockPos p = be.getBlockPos();
		double dx = p.getX() + 0.5 - cam.x, dy = p.getY() + 0.5 - cam.y, dz = p.getZ() + 0.5 - cam.z;
		double max = c.blockEntityDistance;
		return dx * dx + dy * dy + dz * dz > max * max;
	}
}
