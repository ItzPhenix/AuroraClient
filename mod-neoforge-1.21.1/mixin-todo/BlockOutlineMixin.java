package net.aurora.boost.mixin;

import net.aurora.boost.feature.Visuals;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LevelRenderer.class)
abstract class BlockOutlineMixin {
	@ModifyVariable(method = {"submitHitOutline", "renderHitOutline"}, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
	private int aurora$color(int color) {
		return Visuals.outlineOn() && color != -16777216 ? Visuals.outlineColor() : color;
	}

	@ModifyVariable(method = {"submitHitOutline", "renderHitOutline"}, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
	private float aurora$width(float width) {
		return Visuals.outlineOn() && width < 6.9F ? Visuals.outlineWidth(width) : width;
	}
}
