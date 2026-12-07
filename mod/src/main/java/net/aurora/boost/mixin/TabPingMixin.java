package net.aurora.boost.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.Visuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
abstract class TabPingMixin {
	@Inject(method = "extractPingIcon", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$ping(GuiGraphicsExtractor g, int slotWidth, int xo, int yo, PlayerInfo info, CallbackInfo ci) {
		if (!AuroraConfig.get().tabPingNumbers) return;
		ci.cancel();
		Font f = Minecraft.getInstance().font;
		int ms = info.getLatency();
		String s = ms < 0 ? "?" : String.valueOf(Math.min(9999, ms));
		float w = f.width(s);
		float k = Math.min(1F, 12F / w);
		g.pose().pushMatrix();
		g.pose().translate(xo + slotWidth - 1 - w * k, yo + (1 - k) * 4);
		g.pose().scale(k, k);
		g.text(f, s, 0, 0, Visuals.pingColor(ms), true);
		g.pose().popMatrix();
	}
}
