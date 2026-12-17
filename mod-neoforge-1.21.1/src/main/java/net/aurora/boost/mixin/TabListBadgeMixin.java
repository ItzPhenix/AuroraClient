package net.aurora.boost.mixin;

import net.aurora.boost.social.Social;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
abstract class TabListBadgeMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true, require = 1)
	private void aurora$badge(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
		cir.setReturnValue(Social.decorate(cir.getReturnValue(), info.getProfile().getName()));
	}
}
