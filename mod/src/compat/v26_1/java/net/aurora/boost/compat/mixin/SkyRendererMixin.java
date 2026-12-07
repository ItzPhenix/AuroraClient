package net.aurora.boost.compat.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
	@Inject(method = {"renderSunMoonAndStars", "renderSunriseAndSunset", "renderEndSky", "renderEndFlash"}, at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$hideSky(CallbackInfo ci) {
		if (AuroraConfig.get().hideSky) ci.cancel();
	}

	@Inject(method = "renderStars", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$hideStars(CallbackInfo ci) {
		if (AuroraConfig.get().hideStars) ci.cancel();
	}
}
