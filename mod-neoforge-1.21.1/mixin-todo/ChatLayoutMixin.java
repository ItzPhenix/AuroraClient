package net.aurora.boost.mixin;

import java.util.function.Consumer;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.ChatStyle;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.HudManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
abstract class ChatLayoutMixin {
	private static final String TARGET = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V";

	@Inject(method = TARGET, at = @At("HEAD"), require = 0)
	private void aurora$place(ChatComponent.ChatGraphicsAccess graphics, int screenHeight, int ticks, ChatComponent.DisplayMode mode, CallbackInfo ci) {
		HudElement chat = null;
		for (HudElement e : HudManager.ELEMENTS) if (e.id.equals("chat")) chat = e;
		if (chat == null || !chat.config().enabled) return;
		Minecraft mc = Minecraft.getInstance();
		int sw = mc.getWindow().getGuiScaledWidth();
		chat.prepare(mc, true);
		HudManager.Box b = HudManager.box(chat, sw, screenHeight);
		float k = b.scale();
		float bx = b.x(), by = b.y() + b.h();
		float home = screenHeight - 40;
		graphics.updatePose(pose -> {
			pose.translate(bx, by);
			pose.scale(k, k);
			pose.translate(0, -home);
		});
	}

	@ModifyVariable(method = TARGET, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
	private ChatComponent.ChatGraphicsAccess aurora$style(ChatComponent.ChatGraphicsAccess access) {
		if (!ChatStyle.custom()) return access;
		return new Styled(access);
	}

	private static final class Styled implements ChatComponent.ChatGraphicsAccess {
		private final ChatComponent.ChatGraphicsAccess inner;
		private final float vanilla = ChatStyle.vanillaOpacity();

		Styled(ChatComponent.ChatGraphicsAccess inner) {
			this.inner = inner;
		}

		@Override
		public void updatePose(Consumer<Matrix3x2f> updater) {
			inner.updatePose(updater);
		}

		@Override
		public void fill(int x0, int y0, int x1, int y1, int color) {
			int bg = ChatStyle.background(color, vanilla);
			if ((bg >>> 24) > 0) inner.fill(x0, y0, x1, y1, bg);
			if (x0 == -4) {
				int bar = ChatStyle.bar(color, vanilla);
				if ((bar >>> 24) > 0) inner.fill(x0, y0, x0 + 2, y1, bar);
			}
		}

		@Override
		public boolean handleMessage(int textTop, float opacity, FormattedCharSequence message) {
			return inner.handleMessage(textTop, opacity, message);
		}

		@Override
		public void handleTag(int x0, int y0, int x1, int y1, float opacity, GuiMessageTag tag) {
			inner.handleTag(x0, y0, x1, y1, opacity, tag);
		}

		@Override
		public void handleTagIcon(int left, int bottom, boolean forceVisible, GuiMessageTag tag, GuiMessageTag.Icon icon) {
			inner.handleTagIcon(left, bottom, forceVisible, tag, icon);
		}
	}
}
