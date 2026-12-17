package net.aurora.boost.mixin;

import net.aurora.boost.compat.SceneTexture;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.LiquidGlass;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GlassBlurMixin {
	@Inject(method = "processBlurEffect", at = @At("HEAD"), cancellable = true)
	private void aurora$liquidScene(CallbackInfo ci) {
		if (!LiquidGlass.take()) return;
		SceneTexture.grab();
		if (LiquidGlass.ownBlur()) ci.cancel();
	}

	@ModifyArg(method = "processBlurEffect", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ShaderManager;getPostChain(Lnet/minecraft/resources/ResourceLocation;Ljava/util/Set;)Lnet/minecraft/client/renderer/PostChain;"), index = 0)
	private ResourceLocation aurora$glassBlur(ResourceLocation id) {
		return Glass.takeBlur() ? Glass.BLUR : id;
	}
}
