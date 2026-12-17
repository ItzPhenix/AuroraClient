package net.aurora.boost.util;

import net.minecraft.client.resources.language.I18n;

public final class Tr {
	private Tr() {
	}

	public static String get(String key, Object... args) {
		return I18n.get("aurora_boost." + key, args);
	}

	public static String ellipsize(net.minecraft.client.gui.Font font, String s, int width) {
		if (font.width(s) <= width) return s;
		int dots = font.width("...");
		return font.plainSubstrByWidth(s, Math.max(0, width - dots)) + "...";
	}
}
