package net.aurora.boost.mixin;

import net.aurora.boost.feature.ChatTabs;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class ChatFilterMixin {
	@Inject(method = "addMessageToDisplayQueue", at = @At("HEAD"), cancellable = true, require = 0)
	private void aurora$filter(GuiMessage message, CallbackInfo ci) {
		if (!ChatTabs.accept(message)) ci.cancel();
	}
}
