package net.aurora.boost.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.aurora.boost.feature.HotLoad;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper", remap = false)
public abstract class KeyMappingHelperMixin {
	@Inject(method = "registerKeyMapping", at = @At("HEAD"), cancellable = true, require = 0)
	private static void aurora$hotLoadKey(CallbackInfoReturnable<KeyMapping> cir, @Local(argsOnly = true) KeyMapping key) {
		if (!HotLoad.active() || key == null) return;
		HotLoad.addKey(key);
		cir.setReturnValue(key);
	}
}
