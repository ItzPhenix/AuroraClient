package net.aurora.boost.mixin;

import net.aurora.boost.feature.Freecam;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin {
	@Inject(method = "tick", at = @At("TAIL"), require = 0)
	private void aurora$freecam(boolean slow, float factor, CallbackInfo ci) {
		if (Freecam.isActive()) {
			Input in = (Input) (Object) this;
			in.up = false;
			in.down = false;
			in.left = false;
			in.right = false;
			in.jumping = false;
			in.shiftKeyDown = false;
			in.forwardImpulse = 0;
			in.leftImpulse = 0;
		}
	}
}
