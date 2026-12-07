package net.aurora.boost.compat.mixin;

import net.aurora.boost.gui.VideoReplace;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Gui.class)
abstract class VideoSettingsMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, require = 1)
	private Screen aurora$replaceVideo(Screen screen) {
		return VideoReplace.replace(((Gui) (Object) this).screen(), screen);
	}
}
