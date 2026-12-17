package net.aurora.boost.mixin;

import net.aurora.boost.util.Glass;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GameRenderer.class)
public abstract class GlassBlurMixin {
	@ModifyVariable(method = "processBlurEffect", at = @At("STORE"), ordinal = 0, require = 0)
	private float aurora$glassBlur(float radius) {
		return Glass.takeBlur() ? Math.max(radius, 10F) : radius;
	}
}
