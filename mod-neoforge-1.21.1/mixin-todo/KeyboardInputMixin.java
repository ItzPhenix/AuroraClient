package net.aurora.boost.mixin;

import net.aurora.boost.feature.Freecam;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
abstract class KeyboardInputMixin {
	@Inject(method = "tick", at = @At("TAIL"), require = 0)
	private void aurora$freecam(CallbackInfo ci) {
		if (Freecam.isActive()) {
			((net.minecraft.client.player.ClientInput) (Object) this).keyPresses = Input.EMPTY;
			((ClientInputAccessor) this).aurora$setMoveVector(Vec2.ZERO);
		}
	}
}
