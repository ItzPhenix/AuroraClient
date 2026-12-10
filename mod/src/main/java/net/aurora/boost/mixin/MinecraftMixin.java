package net.aurora.boost.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.FrameStats;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Inject(method = "createTitle", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$brandTitle(CallbackInfoReturnable<String> cir) {
		if (AuroraConfig.get().windowTitleBranding) cir.setReturnValue(cir.getReturnValue() + " · Aurora Client");
		net.aurora.boost.SelfTest.lastTitle = cir.getReturnValue();
	}

	@Inject(method = "runTick", at = @At("HEAD"), require = 0)
	private void aurora$frame(boolean advanceGameTime, CallbackInfo ci) {
		FrameStats.onFrame();
	}

	@ModifyArg(method = "doWorldLoad", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/LevelLoadTracker;<init>(J)V"), index = 0, require = 0)
	private long aurora$fastJoin(long delay) {
		return AuroraConfig.get().auroraLoading ? 0L : delay;
	}
}
