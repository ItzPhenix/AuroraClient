package net.aurora.boost.mixin;

import net.aurora.boost.feature.CpsCounter;
import net.aurora.boost.feature.Zoom;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Inject(method = "onPress", at = @At("HEAD"))
	private void aurora$cps(long window, int button, int action, int mods, CallbackInfo ci) {
		if (action == 1 && net.minecraft.client.Minecraft.getInstance().screen == null) CpsCounter.click(button);
	}

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void aurora$scroll(long window, double xo, double yo, CallbackInfo ci) {
		if (Zoom.onScroll(yo)) ci.cancel();
	}
}
