package net.aurora.boost.compat.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$distanceLimit(Entity entity, Frustum culler, double camX, double camY, double camZ, float partialTicks, CallbackInfoReturnable<Boolean> cir) {
		AuroraConfig cfg = AuroraConfig.get();
		if (!cfg.entityLimiter) return;
		Minecraft mc = Minecraft.getInstance();
		if (entity == mc.player || entity == mc.getCameraEntity() || entity.hasPassenger(e -> e instanceof Player)) return;
		boolean decoration = entity instanceof HangingEntity || entity instanceof ArmorStand || entity instanceof ItemEntity;
		double limit = decoration ? cfg.decorationDistance : cfg.entityDistance;
		if (entity.distanceToSqr(camX, camY, camZ) > limit * limit) cir.setReturnValue(false);
	}
}
