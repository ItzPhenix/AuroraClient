package net.aurora.boost.compat.mixin;

import java.util.Optional;
import java.util.function.Consumer;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.gui.AuroraLoading;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.packs.resources.ReloadInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
	@Shadow @Final private Minecraft minecraft;
	@Shadow @Final private ReloadInstance reload;
	@Shadow @Final private Consumer<Optional<Throwable>> onFinish;
	@Shadow @Final private boolean fadeIn;
	@Shadow private float currentProgress;
	@Shadow private long fadeOutStart;
	@Shadow private long fadeInStart;

	@Inject(method = "registerTextures", at = @At("TAIL"))
	private static void aurora$registerTextures(Minecraft mc, CallbackInfo ci) {
		AuroraLoading.register(mc.getTextureManager());
	}

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void aurora$render(GuiGraphics gg, int mouseX, int mouseY, float a, CallbackInfo ci) {
		if (!AuroraLoading.enabled()) return;
		ci.cancel();
		GuiGraphicsExtractor g = new GuiGraphicsExtractor(gg);
		long now = Util.getMillis();
		if (fadeIn && fadeInStart == -1L) fadeInStart = now;
		float out = fadeOutStart > -1L ? (float) (now - fadeOutStart) / AuroraLoading.FADE_OUT : -1F;
		float in = fadeInStart > -1L ? (float) (now - fadeInStart) / AuroraLoading.FADE_IN : -1F;
		Screen screen = minecraft.screen;
		float bg;
		if (out >= 1F) {
			if (screen != null) screen.render(gg, 0, 0, a);
			bg = 1F - Math.max(0F, Math.min(1F, out - 1F));
		} else if (fadeIn) {
			if (screen != null && in < 1F) screen.render(gg, mouseX, mouseY, a);
			bg = Math.max(0.15F, Math.min(1F, in));
		} else {
			bg = 1F;
		}
		float actual = reload.getActualProgress();
		currentProgress = Math.max(0F, Math.min(1F, currentProgress * 0.85F + actual * 0.15F));
		float content = out < 0F ? (fadeIn ? Math.max(0F, Math.min(1F, in)) : 1F) : 1F - Math.max(0F, Math.min(1F, out));
		AuroraLoading.draw(g, bg, content, AuroraLoading.smooth(AuroraLoading.OVERLAY, out >= 0F ? 1F : actual));
		if (out >= 2F) minecraft.setOverlay(null);
		boolean ready = (!fadeIn || fadeInStart > -1L && now - fadeInStart >= AuroraLoading.MIN_SHOW) && net.aurora.boost.gui.TitleBackdrop.settled();
		if (fadeOutStart == -1L && reload.isDone() && ready) {
			fadeOutStart = Util.getMillis();
			try {
				reload.checkExceptions();
				onFinish.accept(Optional.empty());
			} catch (Throwable t) {
				onFinish.accept(Optional.of(t));
			}
			if (screen != null) screen.init(minecraft, gg.guiWidth(), gg.guiHeight());
		}
	}
}
