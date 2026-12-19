package net.aurora.boost.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.gui.screens.Screen;

final class BaseRender {
	private BaseRender() {
	}

	static MethodHandle find(Class<? extends Screen> from, Class<?>... params) {
		try {
			return MethodHandles.privateLookupIn(from, MethodHandles.lookup()).findSpecial(Screen.class, "extractRenderState", MethodType.methodType(void.class, params), from);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
