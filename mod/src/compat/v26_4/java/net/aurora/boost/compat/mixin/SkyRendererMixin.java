package net.aurora.boost.compat.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$hideSky(SkyRenderState state, com.mojang.renderpearl.api.commands.RenderPass renderPass, org.joml.Vector4f fogColor, CallbackInfo ci) {
		if (AuroraConfig.get().hideSky) ci.cancel();
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
	private void aurora$hideStars(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state, CallbackInfo ci) {
		if (AuroraConfig.get().hideStars) state.starBrightness = 0.0F;
	}
}
