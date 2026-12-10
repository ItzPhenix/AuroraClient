package net.aurora.boost;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.gui.AuroraScreen;
import net.aurora.boost.gui.HudEditScreen;
import net.aurora.boost.gui.UiRow;
import net.aurora.boost.gui.UiWidget;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.HudManager;
import net.aurora.boost.mixin.CreateWorldScreenInvoker;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;

public final class ClickTest {
	private static final Gson GSON = new Gson();
	private static Path dir;
	private static long ticks;
	private static String lastCmd = "";
	private static boolean createWorld;
	private static Screen lastScreen;

	private ClickTest() {
	}

	static void install() {
		AuroraBoost.LOGGER.info("CLICKTEST aktiv");
		dir = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir();
		ClientTickEvents.END_CLIENT_TICK.register(ClickTest::tick);
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			ScreenMouseEvents.beforeMouseClick(screen).register((s, e) ->
				log("mouseClicked screen={} button={} x={} y={}", name(s), e.button(), fmt(e.x()), fmt(e.y())));
			ScreenMouseEvents.afterMouseClick(screen).register((s, e, consumed) -> {
				log("mouseClicked-ergebnis screen={} button={} consumed={}", name(s), e.button(), consumed);
				return consumed;
			});
			ScreenMouseEvents.beforeMouseRelease(screen).register((s, e) -> log("mouseReleased screen={} button={}", name(s), e.button()));
			ScreenMouseEvents.beforeMouseScroll(screen).register((s, x, y, sx, sy) -> log("mouseScrolled screen={} delta={}", name(s), sy));
		});
	}

	private static void log(String msg, Object... args) {
		AuroraBoost.LOGGER.info("CLICKTEST " + msg, args);
	}

	private static String name(Screen s) {
		return s == null ? "null" : s.getClass().getSimpleName();
	}

	private static String fmt(double d) {
		return String.format(Locale.ROOT, "%.1f", d);
	}

	private static void tick(Minecraft mc) {
		ticks++;
		if (ticks == 1) mc.options.pauseOnLostFocus = false;
		try {
			if (net.aurora.boost.compat.Compat.screen(mc) != lastScreen) {
				lastScreen = net.aurora.boost.compat.Compat.screen(mc);
				log("bildschirm {} titel='{}'", name(lastScreen), lastScreen == null ? "" : lastScreen.getTitle().getString());
			}
			commands(mc);
			if (createWorld && net.aurora.boost.compat.Compat.screen(mc) instanceof CreateWorldScreen cws) {
				createWorld = false;
				log("erstelle Testwelt");
				((CreateWorldScreenInvoker) cws).aurora$onCreate();
			}
			writeState(mc);
		} catch (java.nio.file.FileSystemException busy) {
		} catch (Throwable t) {
			AuroraBoost.LOGGER.error("CLICKTEST Fehler", t);
		}
	}

	private static void commands(Minecraft mc) throws IOException {
		Path file = dir.resolve("clicktest-cmd.txt");
		if (!Files.exists(file)) return;
		Path work = dir.resolve("clicktest-cmd.work");
		Files.move(file, work, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		List<String> lines = Files.readAllLines(work, StandardCharsets.UTF_8);
		Files.deleteIfExists(work);
		for (String line : lines) {
			String[] p = line.trim().split(" ", 3);
			if (p.length < 2) continue;
			lastCmd = p[0];
			String arg = p.length > 2 ? p[2] : "";
			log("befehl {} {} {}", p[0], p[1], arg);
			switch (p[1]) {
				case "shot" -> Screenshot.grab(mc.gameDirectory, "aurora_click_" + arg + ".png", net.aurora.boost.compat.Compat.mainTarget(mc), 1,
					c -> log("screenshot {} -> {}", arg, c.getString()));
				case "world" -> {
					net.aurora.boost.compat.Compat.setScreen(mc, new TitleScreen());
					CreateWorldScreen.testWorld(mc, () -> net.aurora.boost.compat.Compat.setScreen(mc, new TitleScreen()));
					createWorld = true;
				}
				case "log" -> log("marke {}", arg);
				case "quit" -> mc.stop();
				default -> log("unbekannter befehl {}", p[1]);
			}
		}
	}

	private static JsonArray rect(int x, int y, int w, int h) {
		JsonArray a = new JsonArray();
		a.add(x);
		a.add(y);
		a.add(w);
		a.add(h);
		return a;
	}

	private static void widget(JsonArray out, UiWidget w, double scroll) {
		if (w instanceof UiRow row) {
			for (UiWidget c : row.children()) widget(out, c, scroll);
			return;
		}
		JsonObject o = new JsonObject();
		o.addProperty("id", w.id);
		o.addProperty("type", w.getClass().getSimpleName());
		o.add("rect", rect(w.x, (int) Math.round(w.y - scroll), w.w, w.h));
		o.addProperty("value", w.debugValue());
		out.add(o);
	}

	private static void writeState(Minecraft mc) throws IOException {
		var win = mc.getWindow();
		JsonObject s = new JsonObject();
		s.addProperty("tick", ticks);
		s.addProperty("lastCmd", lastCmd);
		s.addProperty("pid", ProcessHandle.current().pid());
		Screen screen = net.aurora.boost.compat.Compat.screen(mc);
		s.addProperty("screen", screen == null ? null : name(screen));
		s.addProperty("level", mc.level != null);
		s.addProperty("player", mc.player != null);
		s.addProperty("focused", win.isFocused());
		s.addProperty("mouseGrabbed", mc.mouseHandler.isMouseGrabbed());
		s.addProperty("mouseX", net.aurora.boost.compat.Compat.mouseX(mc));
		s.addProperty("mouseY", net.aurora.boost.compat.Compat.mouseY(mc));
		JsonObject w = new JsonObject();
		w.addProperty("w", win.getScreenWidth());
		w.addProperty("h", win.getScreenHeight());
		w.addProperty("fbW", win.getWidth());
		w.addProperty("fbH", win.getHeight());
		w.addProperty("guiW", win.getGuiScaledWidth());
		w.addProperty("guiH", win.getGuiScaledHeight());
		w.addProperty("scale", win.getGuiScale());
		s.add("window", w);
		s.add("config", GSON.toJsonTree(AuroraConfig.get()));
		JsonObject o = new JsonObject();
		o.addProperty("renderDistance", mc.options.renderDistance().get());
		o.addProperty("clouds", String.valueOf(mc.options.cloudStatus().get()));
		o.addProperty("particles", String.valueOf(mc.options.particles().get()));
		o.addProperty("framerateLimit", mc.options.framerateLimit().get());
		o.addProperty("entityShadows", mc.options.entityShadows().get());
		s.add("options", o);

		if (screen != null && !(screen instanceof AuroraScreen) && !(screen instanceof HudEditScreen)) {
			JsonArray bs = new JsonArray();
			for (var c : screen.children()) {
				if (c instanceof net.minecraft.client.gui.components.AbstractButton aw && net.aurora.boost.compat.Compat.visible(aw)) {
					JsonObject b = new JsonObject();
					b.addProperty("text", aw.getMessage().getString());
					b.add("rect", rect(aw.getX(), aw.getY(), aw.getWidth(), aw.getHeight()));
					bs.add(b);
				}
			}
			s.add("buttons", bs);
			s.addProperty("title", screen.getTitle().getString());
		}
		if (screen instanceof AuroraScreen a) {
			JsonObject m = new JsonObject();
			m.addProperty("tab", a.tab().name());
			m.addProperty("scroll", a.scroll());
			m.addProperty("contentTop", a.contentTop());
			m.addProperty("contentBottom", a.contentBottom());
			m.addProperty("tooltip", a.lastTooltip());
			JsonObject tabs = new JsonObject();
			for (AuroraScreen.Tab t : AuroraScreen.Tab.values()) {
				int[] r = a.tabRect(t);
				tabs.add(t.name(), rect(r[0], r[1], r[2], r[3]));
			}
			m.add("tabs", tabs);
			JsonArray ws = new JsonArray();
			for (UiWidget x : a.debugWidgets()) widget(ws, x, a.scroll());
			m.add("widgets", ws);
			s.add("aurora", m);
		}
		if (screen instanceof HudEditScreen h) {
			JsonObject m = new JsonObject();
			UiWidget d = h.doneButton(), r = h.resetButton();
			m.add("done", rect(d.x, d.y, d.w, d.h));
			m.add("reset", rect(r.x, r.y, r.w, r.h));
			JsonArray els = new JsonArray();
			for (HudElement e : HudManager.ELEMENTS) {
				JsonObject eo = new JsonObject();
				eo.addProperty("id", e.id);
				eo.addProperty("enabled", e.config().enabled);
				boolean shown;
				try {
					shown = e.config().enabled && e.prepare(mc, true);
				} catch (RuntimeException ex) {
					shown = false;
				}
				eo.addProperty("shown", shown);
				if (shown) {
					HudManager.Box b = HudManager.box(e, h.width, h.height);
					eo.add("rect", rect(b.x(), b.y(), b.w(), b.h()));
				}
				eo.addProperty("anchor", String.valueOf(e.config().anchor));
				eo.addProperty("cx", e.config().x);
				eo.addProperty("cy", e.config().y);
				els.add(eo);
			}
			m.add("elements", els);
			s.add("hudEdit", m);
		}
		Path tmp = dir.resolve("clicktest-state.json.tmp");
		Files.writeString(tmp, GSON.toJson(s), StandardCharsets.UTF_8);
		Files.move(tmp, dir.resolve("clicktest-state.json"), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
	}
}
