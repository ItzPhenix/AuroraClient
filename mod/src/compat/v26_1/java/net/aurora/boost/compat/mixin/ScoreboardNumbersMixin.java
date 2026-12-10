package net.aurora.boost.compat.mixin;

import net.aurora.boost.config.AuroraConfig;
import net.minecraft.network.chat.numbers.BlankFormat;
import net.minecraft.network.chat.numbers.NumberFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(net.minecraft.client.gui.Gui.class)
abstract class ScoreboardNumbersMixin {
	@ModifyVariable(method = "displayScoreboardSidebar", at = @At("STORE"), ordinal = 0, require = 0)
	private NumberFormat aurora$hideNumbers(NumberFormat format) {
		return AuroraConfig.get().scoreboardHideNumbers ? BlankFormat.INSTANCE : format;
	}
}
