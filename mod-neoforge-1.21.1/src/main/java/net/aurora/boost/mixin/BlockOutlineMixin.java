package net.aurora.boost.mixin;

import net.aurora.boost.feature.Visuals;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LevelRenderer.class)
abstract class BlockOutlineMixin {
	private static final String SHAPE = "Lnet/minecraft/client/renderer/LevelRenderer;renderShape(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/phys/shapes/VoxelShape;DDDFFFF)V";

	@ModifyArg(method = "renderHitOutline", at = @At(value = "INVOKE", target = SHAPE), index = 6, require = 0)
	private float aurora$r(float v) {
		return Visuals.outlineOn() ? (Visuals.outlineColor() >> 16 & 255) / 255F : v;
	}

	@ModifyArg(method = "renderHitOutline", at = @At(value = "INVOKE", target = SHAPE), index = 7, require = 0)
	private float aurora$g(float v) {
		return Visuals.outlineOn() ? (Visuals.outlineColor() >> 8 & 255) / 255F : v;
	}

	@ModifyArg(method = "renderHitOutline", at = @At(value = "INVOKE", target = SHAPE), index = 8, require = 0)
	private float aurora$b(float v) {
		return Visuals.outlineOn() ? (Visuals.outlineColor() & 255) / 255F : v;
	}

	@ModifyArg(method = "renderHitOutline", at = @At(value = "INVOKE", target = SHAPE), index = 9, require = 0)
	private float aurora$a(float v) {
		return Visuals.outlineOn() ? (Visuals.outlineColor() >>> 24) / 255F : v;
	}
}
