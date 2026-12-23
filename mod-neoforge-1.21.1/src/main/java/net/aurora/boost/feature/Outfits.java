package net.aurora.boost.feature;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.util.SafeFile;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;

public final class Outfits {
	public static final int MAX = 30;
	private static final List<String> SLOTS = List.of("cape", "wing3", "hat", "pet", "aura", "back", "face", "wings", "halo", "trail", "color", "title");

	public record Outfit(String id, String name, Map<String, String> look) {
	}

	private Outfits() {
	}

	private static Path file() {
		String d = System.getProperty("aurora.data");
		return d == null || d.isBlank() ? Minecraft.getInstance().gameDirectory.toPath().resolve("config/aurora_outfits.json") : Path.of(d, "outfits.json");
	}

	private static JsonObject read() throws IOException {
		Path f = file();
		return Files.exists(f) ? JsonParser.parseString(Files.readString(f)).getAsJsonObject() : new JsonObject();
	}

	public static List<Outfit> load() {
		List<Outfit> out = new ArrayList<>();
		try {
			JsonObject root = read();
			if (!root.has("list")) return out;
			for (JsonElement e : root.getAsJsonArray("list")) {
				JsonObject o = e.getAsJsonObject(), l = o.getAsJsonObject("look");
				Map<String, String> look = new LinkedHashMap<>();
				for (String k : SLOTS) if (l.has(k)) look.put(k, l.get(k).getAsString());
				out.add(new Outfit(o.get("id").getAsString(), o.get("name").getAsString(), look));
			}
		} catch (IOException | RuntimeException e) {
			AuroraBoost.LOGGER.warn("outfits.json nicht lesbar: {}", e.toString());
		}
		return out;
	}

	private static List<String> all(String kind) {
		return switch (kind) {
			case "cape" -> Cosmetics.CAPES;
			case "wing3" -> Cosmetics.WING3;
			case "hat" -> Cosmetics.HATS;
			case "pet" -> Cosmetics.pets();
			case "aura" -> Cosmetics.auras();
			case "back" -> Cosmetics.backs();
			case "face" -> Cosmetics.faces();
			case "wings" -> Cosmetics.WINGS;
			case "halo" -> Cosmetics.HALOS;
			case "trail" -> Cosmetics.TRAILS;
			case "color" -> Cosmetics.COLORS;
			default -> Cosmetics.TITLES;
		};
	}

	private static String get(String kind) {
		AuroraConfig c = AuroraConfig.get();
		return switch (kind) {
			case "cape" -> c.cosCape;
			case "wing3" -> c.cosWing3;
			case "hat" -> c.cosHat;
			case "pet" -> c.cosPet;
			case "aura" -> c.cosAura;
			case "back" -> c.cosBack;
			case "face" -> c.cosFace;
			case "wings" -> c.cosWings;
			case "halo" -> c.cosHalo;
			case "trail" -> c.cosTrail;
			case "color" -> c.cosColor;
			default -> c.cosTitle;
		};
	}

	private static void set(String kind, String v) {
		AuroraConfig c = AuroraConfig.get();
		switch (kind) {
			case "cape" -> c.cosCape = v;
			case "wing3" -> c.cosWing3 = v;
			case "hat" -> c.cosHat = v;
			case "pet" -> c.cosPet = v;
			case "aura" -> c.cosAura = v;
			case "back" -> c.cosBack = v;
			case "face" -> c.cosFace = v;
			case "wings" -> c.cosWings = v;
			case "halo" -> c.cosHalo = v;
			case "trail" -> c.cosTrail = v;
			case "color" -> c.cosColor = v;
			default -> c.cosTitle = v;
		}
	}

	public static void wear(Map<String, String> look) {
		for (Map.Entry<String, String> e : look.entrySet()) {
			String v = e.getValue();
			set(e.getKey(), all(e.getKey()).contains(v) && Cosmetics.allowed(e.getKey(), v) ? v : "");
		}
		AuroraConfig.markDirty();
	}

	public static void random() {
		ThreadLocalRandom r = ThreadLocalRandom.current();
		Map<String, String> look = new LinkedHashMap<>();
		Map<String, Integer> chance = Map.of("cape", 100, "wing3", 65, "hat", 80, "pet", 80, "aura", 60, "back", 35, "face", 35);
		for (String k : SLOTS.subList(0, 7)) {
			List<String> own = Cosmetics.mine(k, all(k)).stream().filter(v -> !v.isEmpty()).toList();
			look.put(k, own.isEmpty() || r.nextInt(100) >= chance.get(k) ? "" : own.get(r.nextInt(own.size())));
		}
		if (!look.get("wing3").isEmpty()) look.put("wings", "");
		wear(look);
	}

	public static boolean saveCurrent() {
		try {
			JsonObject root = read();
			JsonArray list = root.has("list") ? root.getAsJsonArray("list") : new JsonArray();
			if (list.size() >= MAX) return false;
			java.util.Set<String> names = new java.util.HashSet<>();
			for (JsonElement e : list) names.add(e.getAsJsonObject().get("name").getAsString());
			int n = 1;
			while (names.contains(Tr.get("outfit.auto", n))) n++;
			JsonObject look = new JsonObject();
			for (String k : SLOTS) look.addProperty(k, get(k) == null ? "" : get(k));
			JsonObject o = new JsonObject();
			o.addProperty("id", Long.toString(System.currentTimeMillis(), 36));
			o.addProperty("name", Tr.get("outfit.auto", n));
			o.add("look", look);
			list.add(o);
			root.add("list", list);
			SafeFile.write(file(), root.toString());
			return true;
		} catch (IOException | RuntimeException e) {
			AuroraBoost.LOGGER.warn("Outfit nicht gespeichert: {}", e.toString());
			return false;
		}
	}
}
