package net.aurora.boost.compat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
abstract class ScreenEffectRendererMixin {
	@Inject(method = "renderWater", at = @At("HEAD"), cancellable = true, require = 0)
	private static void aurora$water(Minecraft mc, PoseStack ps, CallbackInfo ci) {
		if (AuroraConfig.get().hideWaterOverlay) ci.cancel();
	}

	@Inject(method = "renderFire", at = @At("HEAD"), cancellable = true, require = 0)
	private static void aurora$fire(Minecraft mc, PoseStack ps, CallbackInfo ci) {
		if (AuroraConfig.get().fireOverlayLower >= 100) ci.cancel();
	}

	@ModifyArg(method = "renderFire", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), index = 1, require = 0)
	private static float aurora$lower(float y) {
		int lower = AuroraConfig.get().fireOverlayLower;
		return lower <= 0 ? y : -0.3F - 0.4F * lower / 100F;
	}
}
