package net.aurora.boost.compat.mixin;

import net.aurora.boost.gui.VideoReplace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Minecraft.class)
abstract class VideoSettingsMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, require = 1)
	private Screen aurora$replaceVideo(Screen screen) {
		return VideoReplace.replace(((Minecraft) (Object) this).screen, screen);
	}
}
