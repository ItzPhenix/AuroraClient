package net.aurora.boost.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Lightmap.class)
abstract class LightmapMixin {
	private static float aurora$oldBrightness;
	private static boolean aurora$oldNeedsUpdate;
	private static boolean aurora$boosted;
	private static boolean aurora$active;

	@Inject(method = "render", at = @At("HEAD"), require = 0)
	private void aurora$fullbrightStart(LightmapRenderState state, CallbackInfo ci) {
		AuroraConfig cfg = AuroraConfig.get();
		aurora$active = false;
		if (cfg.fullbright && net.aurora.boost.feature.ServerRules.allowed("fullbright")) {
			aurora$oldBrightness = state.brightness;
			aurora$oldNeedsUpdate = state.needsUpdate;
			state.brightness = Math.max(state.brightness, cfg.fullbrightLevel / 100F);
			state.needsUpdate = true;
			aurora$active = true;
			aurora$boosted = true;
		} else if (aurora$boosted) {
			state.needsUpdate = true;
			aurora$boosted = false;
		}
	}

	@Inject(method = "render", at = @At("RETURN"), require = 0)
	private void aurora$fullbrightEnd(LightmapRenderState state, CallbackInfo ci) {
		if (aurora$active) {
			state.brightness = aurora$oldBrightness;
			state.needsUpdate = aurora$oldNeedsUpdate;
			aurora$active = false;
		}
	}
}
