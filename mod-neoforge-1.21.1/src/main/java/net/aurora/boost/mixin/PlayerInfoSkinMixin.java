package net.aurora.boost.mixin;

import net.aurora.boost.skin.LocalSkin;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerInfo.class)
abstract class PlayerInfoSkinMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$localSkin(CallbackInfoReturnable<PlayerSkin> cir) {
		PlayerInfo self = (PlayerInfo) (Object) this;
		if (net.aurora.boost.feature.NickHider.hideSkin(self.getProfile().getName())) cir.setReturnValue(net.minecraft.client.resources.DefaultPlayerSkin.get(self.getProfile().getId()));
		else cir.setReturnValue(LocalSkin.apply(cir.getReturnValue(), self.getProfile().getName()));
	}
}
