package net.aurora.boost.mixin;

import net.aurora.boost.feature.FpsLimiter;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Minecraft.class, priority = 400)
abstract class FramerateLimitMixin {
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
