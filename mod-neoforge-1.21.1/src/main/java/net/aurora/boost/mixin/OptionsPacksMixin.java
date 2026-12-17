package net.aurora.boost.mixin;

import net.aurora.boost.gui.AuroraMenus;
import net.minecraft.client.Options;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
public abstract class OptionsPacksMixin {
	@Inject(method = "loadSelectedResourcePacks", at = @At("TAIL"))
	private void aurora$syncUiPack(PackRepository repository, CallbackInfo ci) {
		AuroraMenus.syncPack(repository);
	}
}
