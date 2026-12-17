package net.aurora.boost.mixin;

import java.util.Optional;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.feature.Cosmetics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.PlayerSkin;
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
		String cape = Cosmetics.of(self.getGameProfile().name(), me).cape();
		if (cape.isEmpty() || !(self.getGameProfile().name().equalsIgnoreCase(me) || net.aurora.boost.social.Social.isAurora(self.getGameProfile().name()))) return;
		ResourceLocation id = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "cape/" + cape);
		ResourceLocation path = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "textures/cape/" + cape + ".png");
		ClientAsset.ResourceTexture tex = new ClientAsset.ResourceTexture(id, path);
		cir.setReturnValue(cir.getReturnValue().with(PlayerSkin.Patch.create(Optional.empty(), Optional.of(tex), Optional.empty(), Optional.empty())));
	}
}
