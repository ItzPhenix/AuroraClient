package net.aurora.boost.mixin;

import net.aurora.boost.AuroraBoost;
import net.aurora.boost.feature.Cosmetics;
import net.aurora.boost.social.Social;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
abstract class CosmeticsSkinMixin {
	private String aurora$cape() {
		AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
		Minecraft mc = Minecraft.getInstance();
		String me = mc.getUser() == null ? "" : mc.getUser().getName();
		String name = self.getGameProfile().getName();
		if (!(name.equalsIgnoreCase(me) || Social.isAurora(name))) return "";
		return Cosmetics.of(name, me).cape();
	}

	@Inject(method = "getCloakTextureLocation", at = @At("RETURN"), cancellable = true)
	private void aurora$cloak(CallbackInfoReturnable<ResourceLocation> cir) {
		String cape = aurora$cape();
		if (!cape.isEmpty()) cir.setReturnValue(new ResourceLocation(AuroraBoost.MOD_ID, "textures/cape/" + cape + ".png"));
	}

	@Inject(method = "isCapeLoaded", at = @At("RETURN"), cancellable = true)
	private void aurora$loaded(CallbackInfoReturnable<Boolean> cir) {
		if (!aurora$cape().isEmpty()) cir.setReturnValue(true);
	}
}
