package net.aurora.boost.compat.mixin;

import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.gui.AuroraLoading;
import net.aurora.boost.gui.WorldLoadingFx;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.resources.language.I18n;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReceivingLevelScreen.class)
public abstract class ReceivingLevelScreenMixin {
	@Shadow @Final private long createdAt;
	@Shadow @Final private ReceivingLevelScreen.Reason reason;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void aurora$render(GuiGraphics gg, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (!AuroraLoading.enabled() || reason != ReceivingLevelScreen.Reason.OTHER) return;
		ci.cancel();
		float t = Math.min(0.92F, (System.currentTimeMillis() - createdAt) / 5000F);
		WorldLoadingFx.draw(new GuiGraphicsExtractor(gg), I18n.get("multiplayer.downloadingTerrain"), AuroraLoading.smooth(AuroraLoading.LEVEL, t));
	}
}
