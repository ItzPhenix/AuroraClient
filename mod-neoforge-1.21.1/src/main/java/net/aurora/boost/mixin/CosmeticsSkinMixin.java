package net.aurora.boost.mixin;

import net.aurora.boost.AuroraBoost;
import net.aurora.boost.feature.Cosmetics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
abstract class CosmeticsSkinMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 1)
	private void aurora$cape(CallbackInfoReturnable<PlayerSkin> cir) {
		AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
		Minecraft mc = Minecraft.getInstance();
		String me = mc.getUser() == null ? "" : mc.getUser().getName();
		String name = self.getGameProfile().getName();
		String cape = Cosmetics.of(name, me).cape();
		if (cape.isEmpty() || !(name.equalsIgnoreCase(me) || net.aurora.boost.social.Social.isAurora(name))) return;
		ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "textures/cape/" + cape + ".png");
		PlayerSkin s = cir.getReturnValue();
		cir.setReturnValue(new PlayerSkin(s.texture(), s.textureUrl(), tex, s.elytraTexture(), s.model(), s.secure()));
	}
}
