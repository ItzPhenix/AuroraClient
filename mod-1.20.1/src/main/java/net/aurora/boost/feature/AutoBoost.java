package net.aurora.boost.feature;

import net.minecraft.client.OptionInstance;

public final class AutoBoost {
	private AutoBoost() {
	}

	public static void setClamped(OptionInstance<Integer> option, int value) {
		value = Math.max(net.aurora.boost.compat.Compat.intMin(option, value), Math.min(net.aurora.boost.compat.Compat.intMax(option, value), value));
		option.set(value);
	}
}
