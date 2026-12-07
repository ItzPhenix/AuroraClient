package net.aurora.boost.compat.mixin;

import net.aurora.boost.feature.Crosshair;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class GuiCrosshairMixin {
	@Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$crosshair(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
		if (Crosshair.active()) ci.cancel();
	}
}
