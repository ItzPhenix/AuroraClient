package net.aurora.boost.mixin;

import net.aurora.boost.feature.ChatStyle;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.HudManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
abstract class ChatLayoutMixin {
	private static final String RENDER = "render(Lnet/minecraft/client/gui/GuiGraphics;IIIZ)V";

	@Unique
	private boolean aurora$placed;

	@Inject(method = RENDER, at = @At("HEAD"), require = 0)
	private void aurora$place(GuiGraphics graphics, int ticks, int mx, int my, boolean focused, CallbackInfo ci) {
		aurora$placed = false;
		HudElement chat = null;
		for (HudElement e : HudManager.ELEMENTS) if (e.id.equals("chat")) chat = e;
		if (chat == null || !chat.config().enabled) return;
		Minecraft mc = Minecraft.getInstance();
		int sw = mc.getWindow().getGuiScaledWidth();
		int screenHeight = graphics.guiHeight();
		chat.prepare(mc, true);
		HudManager.Box b = HudManager.box(chat, sw, screenHeight);
		float k = b.scale();
		float bx = b.x(), by = b.y() + b.h();
		float home = screenHeight - 40;
		graphics.pose().pushPose();
		graphics.pose().translate(bx, by, 0);
		graphics.pose().scale(k, k, 1F);
		graphics.pose().translate(0, -home, 0);
		aurora$placed = true;
	}

	@Inject(method = RENDER, at = @At("RETURN"), require = 0)
	private void aurora$unplace(GuiGraphics graphics, int ticks, int mx, int my, boolean focused, CallbackInfo ci) {
		if (aurora$placed) {
			graphics.pose().popPose();
			aurora$placed = false;
		}
	}

	@Redirect(method = RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"), require = 0)
	private void aurora$fill(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
		if (!ChatStyle.custom() || x0 != -4 || x1 <= 0) {
			g.fill(x0, y0, x1, y1, color);
			return;
		}
		float vanilla = ChatStyle.vanillaOpacity();
		int bg = ChatStyle.background(color, vanilla);
		if ((bg >>> 24) > 0) g.fill(x0, y0, x1, y1, bg);
		int bar = ChatStyle.bar(color, vanilla);
		if ((bar >>> 24) > 0) g.fill(x0, y0, x0 + 2, y1, bar);
	}

	@Redirect(method = RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"), require = 0)
	private int aurora$text(GuiGraphics g, net.minecraft.client.gui.Font font, net.minecraft.util.FormattedCharSequence text, int x, int y, int color) {
		int w = g.drawString(font, text, x, y, color);
		String[] id = new String[1];
		text.accept((i, style, cp) -> {
			if (id[0] == null && cp == net.aurora.boost.feature.ChatTabs.HEAD_CHAR.codePointAt(0) && style.getInsertion() != null && style.getInsertion().startsWith(net.aurora.boost.feature.ChatTabs.HEAD_TAG)) id[0] = style.getInsertion().substring(net.aurora.boost.feature.ChatTabs.HEAD_TAG.length());
			return false;
		});
		if (id[0] != null) {
			try {
				var info = Minecraft.getInstance().getConnection().getPlayerInfo(java.util.UUID.fromString(id[0]));
				if (info != null) {
					float a = (color >>> 24) / 255F;
					g.setColor(1F, 1F, 1F, a);
					net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, info.getSkin().texture(), x, y, 8);
					g.setColor(1F, 1F, 1F, 1F);
				}
			} catch (RuntimeException e) {
			}
		}
		return w;
	}
}
