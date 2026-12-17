package net.aurora.boost.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public abstract class HitParticlesMixin {
	@Unique
	private static boolean aurora$inside;

	@Inject(method = "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;)V", at = @At("TAIL"), require = 0)
	private void aurora$more(Entity entity, ParticleOptions particle, CallbackInfo ci) {
		if (aurora$inside) return;
		int n = AuroraConfig.get().hitParticles;
		if (n <= 1 || (particle != ParticleTypes.CRIT && particle != ParticleTypes.ENCHANTED_HIT)) return;
		aurora$inside = true;
		try {
			for (int i = 1; i < Math.min(n, 5); i++) ((ParticleEngine) (Object) this).createTrackingEmitter(entity, particle);
		} finally {
			aurora$inside = false;
		}
	}
}
