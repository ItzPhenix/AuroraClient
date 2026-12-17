package net.aurora.boost.compat.mixin;

import net.aurora.boost.gui.AuroraLoading;
import net.aurora.boost.gui.WorldLoadingFx;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.resources.language.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
	@Shadow private LevelLoadTracker loadTracker;
	@Shadow private LevelLoadingScreen.Reason reason;

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void aurora$render(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (!AuroraLoading.enabled() || reason != LevelLoadingScreen.Reason.OTHER) return;
		ci.cancel();
		float p = AuroraLoading.smooth(AuroraLoading.LEVEL, loadTracker.hasProgress() ? loadTracker.serverProgress() : 0F);
		WorldLoadingFx.draw(g, I18n.get("multiplayer.downloadingTerrain"), p);
	}
}
