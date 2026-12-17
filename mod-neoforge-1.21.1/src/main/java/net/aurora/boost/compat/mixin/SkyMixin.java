package net.aurora.boost.compat.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelRenderer.class)
abstract class SkyMixin {
	@Inject(method = "renderSky", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$hideSky(Matrix4f a, Matrix4f b, float c, Camera d, boolean e, Runnable f, CallbackInfo ci) {
		if (AuroraConfig.get().hideSky) ci.cancel();
	}

	@Inject(method = "renderSnowAndRain", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$hideWeather(net.minecraft.client.renderer.LightTexture l, float p, double x, double y, double z, CallbackInfo ci) {
		if (AuroraConfig.get().hideWeather) ci.cancel();
	}

	@Inject(method = "tickRain", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$hideRainSound(Camera camera, CallbackInfo ci) {
		if (AuroraConfig.get().hideWeather) ci.cancel();
	}
}
