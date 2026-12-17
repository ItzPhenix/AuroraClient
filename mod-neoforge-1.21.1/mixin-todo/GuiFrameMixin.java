package net.aurora.boost.mixin;

import net.aurora.boost.util.LiquidGlass;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class GuiFrameMixin {
	@Inject(method = "render", at = @At("RETURN"))
	private void aurora$liquidFrame(CallbackInfo ci) {
		LiquidGlass.endFrame();
	}
}
