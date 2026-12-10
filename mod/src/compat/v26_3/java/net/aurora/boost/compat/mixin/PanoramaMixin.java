package net.aurora.boost.compat.mixin;

import net.aurora.boost.gui.TitleBackdrop;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class PanoramaMixin {
	@Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
	private void aurora$backdrop(GuiGraphicsExtractor g, float a, CallbackInfo ci) {
		if (TitleBackdrop.draw(g)) ci.cancel();
	}
}
