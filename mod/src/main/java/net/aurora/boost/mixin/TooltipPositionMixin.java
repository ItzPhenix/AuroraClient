package net.aurora.boost.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.ScrollTooltip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import org.joml.Vector2i;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DefaultTooltipPositioner.class)
public abstract class TooltipPositionMixin {
	@Inject(method = "positionTooltip(IIIIII)Lorg/joml/Vector2ic;", at = @At("RETURN"), cancellable = true, require = 0)
	private void aurora$scroll(int screenWidth, int screenHeight, int x, int y, int w, int h, CallbackInfoReturnable<Vector2ic> cir) {
		if (!AuroraConfig.get().scrollTooltips || (ScrollTooltip.dx == 0 && ScrollTooltip.dy == 0)) return;
		if (!(net.aurora.boost.compat.Compat.screen(Minecraft.getInstance()) instanceof AbstractContainerScreen<?>)) return;
		Vector2ic p = cir.getReturnValue();
		cir.setReturnValue(new Vector2i(p.x() + ScrollTooltip.dx, p.y() + ScrollTooltip.dy));
	}
}
