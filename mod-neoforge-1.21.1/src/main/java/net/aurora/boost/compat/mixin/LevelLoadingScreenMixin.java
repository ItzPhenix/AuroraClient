package net.aurora.boost.compat.mixin;

import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.gui.AuroraLoading;
import net.aurora.boost.gui.WorldLoadingFx;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
	@Shadow @Final private StoringChunkProgressListener progressListener;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void aurora$render(GuiGraphics gg, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (!AuroraLoading.enabled()) return;
		ci.cancel();
		float p = AuroraLoading.smooth(AuroraLoading.LEVEL, Math.max(0, Math.min(100, progressListener.getProgress())) / 100F);
		WorldLoadingFx.draw(new GuiGraphicsExtractor(gg), I18n.get("multiplayer.downloadingTerrain"), p);
	}
}
