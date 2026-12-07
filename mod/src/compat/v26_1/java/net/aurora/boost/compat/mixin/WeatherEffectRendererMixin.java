package net.aurora.boost.compat.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
abstract class WeatherEffectRendererMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$hideWeather(net.minecraft.world.level.Level level, int ticks, float partialTicks, Vec3 cameraPos, WeatherRenderState state, CallbackInfo ci) {
		if (!AuroraConfig.get().hideWeather) return;
		state.rainColumns.clear();
		state.snowColumns.clear();
		state.intensity = 0.0F;
		ci.cancel();
	}
}
