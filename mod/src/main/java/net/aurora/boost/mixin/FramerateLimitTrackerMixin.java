package net.aurora.boost.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.aurora.boost.feature.FpsLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FramerateLimitTracker.class, priority = 400)
abstract class FramerateLimitTrackerMixin {
	@Inject(method = "getFramerateLimit", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$afk(CallbackInfoReturnable<Integer> cir) {
		if (net.aurora.boost.feature.AfkMode.active()) cir.setReturnValue(Math.max(1, net.aurora.boost.config.AuroraConfig.get().afkFps));
	}

	@Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$limit(CallbackInfoReturnable<Integer> cir) {
		int adjusted = FpsLimiter.adjust(cir.getReturnValueI());
		if (adjusted != cir.getReturnValueI()) cir.setReturnValue(adjusted);
	}
}
