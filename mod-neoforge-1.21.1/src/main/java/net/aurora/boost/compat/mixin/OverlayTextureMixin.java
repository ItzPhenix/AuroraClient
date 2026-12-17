package net.aurora.boost.compat.mixin;

import net.aurora.boost.feature.HitColor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OverlayTexture.class)
public abstract class OverlayTextureMixin {
	@Shadow @Final private DynamicTexture texture;

	@Inject(method = "<init>", at = @At("TAIL"), require = 0)
	private void aurora$capture(CallbackInfo ci) {
		DynamicTexture t = texture;
		HitColor.capture(img -> {
			var pix = t.getPixels();
			for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) pix.setPixelRGBA(x, y, img.getPixelRGBA(x, y));
			com.mojang.blaze3d.systems.RenderSystem.activeTexture(33985);
			t.upload();
			com.mojang.blaze3d.systems.RenderSystem.activeTexture(33984);
		});
	}
}
