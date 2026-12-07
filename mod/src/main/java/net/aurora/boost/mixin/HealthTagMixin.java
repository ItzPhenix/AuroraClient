package net.aurora.boost.mixin;

import net.aurora.boost.feature.Visuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
abstract class HealthTagMixin {
	@Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
	private void aurora$health(Entity entity, EntityRenderState state, float partialTicks, CallbackInfo ci) {
		if (!(entity instanceof LivingEntity le)) return;
		Minecraft mc = Minecraft.getInstance();
		if (le == mc.player || le == mc.getCameraEntity()) return;
		var cam = net.aurora.boost.compat.Compat.camera(mc).position();
		Component hp = Visuals.healthTag(le, le.distanceToSqr(cam));
		if (hp == null) return;
		if (state.nameTag != null) {
			state.nameTag = state.nameTag.copy().append(Component.literal("  ")).append(hp);
		} else {
			state.nameTag = hp;
			state.nameTagAttachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getYRot(partialTicks));
		}
	}
}
