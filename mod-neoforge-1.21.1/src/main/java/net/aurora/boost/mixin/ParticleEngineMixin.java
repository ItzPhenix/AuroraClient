package net.aurora.boost.mixin;

import java.util.concurrent.ThreadLocalRandom;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
abstract class ParticleEngineMixin {
	@Inject(method = "add(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$limit(Particle particle, CallbackInfo ci) {
		AuroraConfig cfg = AuroraConfig.get();
		if (!cfg.particleLimiter || particle == null) return;
		if (cfg.particleDensity < 100 && ThreadLocalRandom.current().nextInt(100) >= cfg.particleDensity) {
			ci.cancel();
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.gameRenderer == null) return;
		Vec3 cam = net.aurora.boost.compat.Compat.camera(mc).getPosition();
		AABB box = particle.getBoundingBox();
		double dx = (box.minX + box.maxX) * 0.5 - cam.x;
		double dy = (box.minY + box.maxY) * 0.5 - cam.y;
		double dz = (box.minZ + box.maxZ) * 0.5 - cam.z;
		double max = cfg.particleDistance;
		if (dx * dx + dy * dy + dz * dz > max * max) ci.cancel();
	}
}
