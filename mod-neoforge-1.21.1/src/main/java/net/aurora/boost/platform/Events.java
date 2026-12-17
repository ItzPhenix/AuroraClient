package net.aurora.boost.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.aurora.boost.gfx.KeyEvent;
import net.aurora.boost.gfx.MouseButtonEvent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;

public final class Events {
	private Events() {
	}

	public record Layer(ResourceLocation id, BiConsumer<GuiGraphicsExtractor, DeltaTracker> fn) {
	}

	public interface MouseAllow {
		boolean test(Screen s, MouseButtonEvent e);
	}

	public interface KeyAllow {
		boolean test(Screen s, KeyEvent e);
	}

	public interface ScrollAllow {
		boolean test(Screen s, double mx, double my, double h, double v);
	}

	private static final class Hooks {
		final List<Compat.Extract> extract = new ArrayList<>();
		final List<MouseAllow> mouse = new ArrayList<>();
		final List<KeyAllow> key = new ArrayList<>();
		final List<KeyAllow> afterKey = new ArrayList<>();
		final List<ScrollAllow> scroll = new ArrayList<>();
		final List<Consumer<Screen>> remove = new ArrayList<>();
	}

	public static final List<Layer> LAYERS = new ArrayList<>();
	public static final Map<ResourceLocation, Compat.HudWrap> WRAPS = new java.util.HashMap<>();
	private static final Map<Screen, Hooks> HOOKS = new WeakHashMap<>();

	private static Hooks hooks(Screen s) {
		return HOOKS.computeIfAbsent(s, x -> new Hooks());
	}

	private static Hooks peek(Screen s) {
		return HOOKS.get(s);
	}

	public static void hud(ResourceLocation id, BiConsumer<GuiGraphicsExtractor, DeltaTracker> fn) {
		LAYERS.add(new Layer(id, fn));
	}

	public static void wrapHud(ResourceLocation id, Compat.HudWrap w) {
		WRAPS.put(id, w);
	}

	public static void afterExtract(Screen screen, Compat.Extract e) {
		hooks(screen).extract.add(e);
	}

	public static void allowMouseClick(Screen screen, MouseAllow a) {
		hooks(screen).mouse.add(a);
	}

	public static void allowKeyPress(Screen screen, KeyAllow a) {
		hooks(screen).key.add(a);
	}

	public static void afterKeyPress(Screen screen, KeyAllow a) {
		hooks(screen).afterKey.add(a);
	}

	public static void allowMouseScroll(Screen screen, ScrollAllow a) {
		hooks(screen).scroll.add(a);
	}

	public static void onRemove(Screen screen, Consumer<Screen> c) {
		hooks(screen).remove.add(c);
	}

	public static void runExtract(Screen screen, GuiGraphicsExtractor g, int mx, int my, float a) {
		Hooks h = peek(screen);
		if (h != null) for (Compat.Extract e : new ArrayList<>(h.extract)) e.run(screen, g, mx, my, a);
	}

	public static boolean mouseAllowed(Screen screen, MouseButtonEvent e) {
		Hooks h = peek(screen);
		if (h != null) for (MouseAllow a : new ArrayList<>(h.mouse)) if (!a.test(screen, e)) return false;
		return true;
	}

	public static boolean keyAllowed(Screen screen, KeyEvent e) {
		Hooks h = peek(screen);
		if (h != null) for (KeyAllow a : new ArrayList<>(h.key)) if (!a.test(screen, e)) return false;
		return true;
	}

	public static void keyAfter(Screen screen, KeyEvent e) {
		Hooks h = peek(screen);
		if (h != null) for (KeyAllow a : new ArrayList<>(h.afterKey)) a.test(screen, e);
	}

	public static boolean scrollAllowed(Screen screen, double mx, double my, double hs, double vs) {
		Hooks h = peek(screen);
		if (h != null) for (ScrollAllow a : new ArrayList<>(h.scroll)) if (!a.test(screen, mx, my, hs, vs)) return false;
		return true;
	}

	public static void removed(Screen screen) {
		Hooks h = HOOKS.remove(screen);
		if (h != null) for (Consumer<Screen> c : h.remove) c.accept(screen);
	}
}
