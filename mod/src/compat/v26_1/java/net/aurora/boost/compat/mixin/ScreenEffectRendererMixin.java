package net.aurora.boost.compat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
abstract class ScreenEffectRendererMixin {
	@Inject(method = "renderWater", at = @At("HEAD"), cancellable = true, require = 0)
	private static void aurora$water(Minecraft mc, PoseStack poseStack, MultiBufferSource buffers, CallbackInfo ci) {
		if (AuroraConfig.get().hideWaterOverlay) ci.cancel();
	}

	@Inject(method = "renderFire", at = @At("HEAD"), cancellable = true, require = 0)
	private static void aurora$fireStart(PoseStack poseStack, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
		int lower = AuroraConfig.get().fireOverlayLower;
		if (lower <= 0) return;
		if (lower >= 100) {
			ci.cancel();
			return;
		}
		poseStack.pushPose();
		poseStack.translate(0.0F, -0.4F * lower / 100F, 0.0F);
	}

	@Inject(method = "renderFire", at = @At("RETURN"), require = 0)
	private static void aurora$fireEnd(PoseStack poseStack, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
		int lower = AuroraConfig.get().fireOverlayLower;
		if (lower > 0 && lower < 100) poseStack.popPose();
	}
}
