package net.aurora.boost.mixin;

import net.minecraft.client.ClientBrandRetriever;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientBrandRetriever.class)
abstract class ClientBrandMixin {
	@Inject(method = "getClientModName", at = @At("RETURN"), cancellable = true, require = 0)
	private static void aurora$brand(CallbackInfoReturnable<String> cir) {
		cir.setReturnValue("Aurora Client");
	}
}
