package net.aurora.boost.compat.mixin;

import net.aurora.boost.compat.Compat;
import net.aurora.boost.gui.AuroraLoading;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
	@Shadow @Final private Minecraft minecraft;
	@Shadow @Final private ReloadInstance reload;
	@Shadow @Final private boolean fadeIn;
	@Shadow private float currentProgress;
	@Shadow private long fadeOutStart;
	@Shadow private long fadeInStart;

	@Inject(method = "registerTextures", at = @At("TAIL"))
	private static void aurora$registerTextures(TextureManager textureManager, CallbackInfo ci) {
		AuroraLoading.register(textureManager);
	}

	@Inject(method = "isReadyToFadeOut", at = @At("HEAD"), cancellable = true)
	private void aurora$ready(CallbackInfoReturnable<Boolean> cir) {
		if (!AuroraLoading.enabled()) return;
		cir.setReturnValue((!fadeIn || fadeInStart > -1L && Util.getMillis() - fadeInStart >= AuroraLoading.MIN_SHOW) && net.aurora.boost.gui.TitleBackdrop.settled());
	}

	@Inject(method = "update", at = @At("HEAD"), cancellable = true)
	private void aurora$update(DeltaTracker delta, CallbackInfo ci) {
		if (!AuroraLoading.enabled()) return;
		ci.cancel();
		long now = Util.getMillis();
		if (fadeIn && fadeInStart == -1L) fadeInStart = now;
		float k = 1.0F - (float) Math.pow(0.85F, delta.getRealtimeDeltaTicks());
		currentProgress = Math.max(0F, Math.min(1F, currentProgress + (reload.getActualProgress() - currentProgress) * k));
		float out = fadeOutStart > -1L ? (float) (now - fadeOutStart) / AuroraLoading.FADE_OUT : -1F;
		if (out >= 2F) Compat.setOverlay(minecraft, null);
	}

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void aurora$render(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (!AuroraLoading.enabled()) return;
		ci.cancel();
		long now = Util.getMillis();
		float out = fadeOutStart > -1L ? (float) (now - fadeOutStart) / AuroraLoading.FADE_OUT : -1F;
		float in = fadeInStart > -1L ? (float) (now - fadeInStart) / AuroraLoading.FADE_IN : -1F;
		Screen screen = Compat.screen(minecraft);
		float bg;
		if (out >= 1F) {
			if (screen != null) g.extractWithoutMouse(() -> screen.extractRenderStateWithTooltipAndSubtitles(g));
			g.nextStratum();
			bg = 1F - Math.max(0F, Math.min(1F, out - 1F));
		} else if (fadeIn) {
			if (screen != null && in < 1F) screen.extractRenderStateWithTooltipAndSubtitles(g);
			g.nextStratum();
			bg = Math.max(0.15F, Math.min(1F, in));
		} else {
			bg = 1F;
		}
		float content = out < 0F ? (fadeIn ? Math.max(0F, Math.min(1F, in)) : 1F) : 1F - Math.max(0F, Math.min(1F, out));
		AuroraLoading.draw(g, bg, content, AuroraLoading.smooth(AuroraLoading.OVERLAY, out >= 0F ? 1F : reload.getActualProgress()));
	}
}
