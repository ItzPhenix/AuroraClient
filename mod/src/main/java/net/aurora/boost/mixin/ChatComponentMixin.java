package net.aurora.boost.mixin;

import java.util.List;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.feature.Comfort;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
	@Shadow
	@Final
	private List<GuiMessage> allMessages;

	@Shadow
	private void refreshTrimmedMessages() {
	}

	@Unique
	private String aurora$lastKey;
	@Unique
	private String aurora$pendingKey;
	@Unique
	private GuiMessage aurora$lastMsg;
	@Unique
	private int aurora$count = 1;

	@ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
	private Component aurora$decorate(Component message) {
		String key = message.getString();
		aurora$pendingKey = key;
		int count = 1;
		if (AuroraConfig.get().chatStack && key.equals(aurora$lastKey) && !key.isBlank() && !allMessages.isEmpty() && allMessages.getFirst() == aurora$lastMsg) {
			count = aurora$count + 1;
			allMessages.removeFirst();
			refreshTrimmedMessages();
		}
		aurora$count = count;
		Component out = net.aurora.boost.feature.ChatTabs.withHead(Comfort.decorate(message));
		if (count > 1) out = out.copy().append(Component.literal(" (x" + count + ")").withStyle(ChatFormatting.GRAY));
		return out;
	}

	@Inject(method = "addMessage", at = @At("TAIL"), require = 0)
	private void aurora$remember(CallbackInfo ci) {
		GuiMessage first = allMessages.isEmpty() ? null : allMessages.getFirst();
		if (first != aurora$lastMsg) {
			aurora$lastMsg = first;
			aurora$lastKey = aurora$pendingKey;
		} else {
			aurora$count = 1;
		}
	}
}
