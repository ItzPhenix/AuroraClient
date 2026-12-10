package net.aurora.boost.compat.mixin;

import net.aurora.boost.gui.AuroraLoading;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.resources.language.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
	@Shadow private LevelLoadTracker loadTracker;
	@Shadow private LevelLoadingScreen.Reason reason;

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void aurora$render(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (!AuroraLoading.enabled() || reason != LevelLoadingScreen.Reason.OTHER) return;
		ci.cancel();
		int w = g.guiWidth(), h = g.guiHeight();
		var status = loadTracker.statusView();
		int grid = status != null ? (status.radius() * 2 + 1) * 2 : 0;
		int pw = Math.max(220, grid + 60), ph = 64 + grid + (grid > 0 ? 16 : 0);
		int x0 = w / 2 - pw / 2, y0 = h / 2 - ph / 2;
		Glass.panel(g, x0, y0, x0 + pw, y0 + ph, 16);
		Glass.logo(g, x0 + 14, y0 + 12, 20);
		String title = I18n.get("multiplayer.downloadingTerrain");
		g.text(Fonts.bold(), title, x0 + 40, y0 + 18, Theme.TEXT, false);
		int cy = y0 + 42;
		if (status != null) {
			net.aurora.boost.compat.Compat.chunkGrid(g, w / 2, cy + grid / 2, status);
			cy += grid + 14;
		}
		float p = AuroraLoading.smooth(AuroraLoading.LEVEL, loadTracker.hasProgress() ? loadTracker.serverProgress() : 0F);
		int bw = pw - 28, bx = x0 + 14;
		Glass.fill(g, bx, cy, bx + bw, cy + 4, 2, 0x26FFFFFF);
		float f = Math.max(4F, bw * Math.max(0F, Math.min(1F, p)));
		Glass.fill(g, bx, cy, bx + f, cy + 4, 2, Theme.VIOLET);
		String pct = Math.round(p * 100F) + "%";
		g.text(Fonts.small(), pct, x0 + pw - 14 - Fonts.small().width(pct), y0 + 20, Theme.TEXT_DIM, false);
	}
}
