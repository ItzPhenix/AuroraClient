package net.aurora.boost.feature;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.aurora.boost.config.AuroraConfig;

public final class Cosmetics {
	public record Cosm(String cape, String title, String color, String wings, String halo, String trail, String wing3, String hat) {
	}

	public static final Cosm EMPTY = new Cosm("", "", "", "", "", "", "", "");

	public static final List<String> CAPES = List.of("", "aurora", "flame", "ocean", "forest", "sakura", "gold", "void", "galaxy", "rainbow", "lava", "frost", "sunset", "matrix", "neon", "toxic", "candy", "carbon", "royal", "ember", "midnight", "cherry", "emerald", "steel", "pixel", "monster", "spezi", "advent2026");
	private static final java.util.Set<String> EXCLUSIVE = java.util.Set.of("cape:advent2026");
	public static final List<String> TITLES = List.of("", "pro", "legend", "builder", "pvp", "dev", "vip", "mvp", "king", "ninja", "sniper", "speed", "ghost", "elite", "fire", "ice", "champ");
	public static final List<String> COLORS = List.of("", "violet", "cyan", "gold", "red", "green", "pink", "white", "rainbow", "auroragrad", "sunfire", "oceanwave", "goldshine");
	public static final List<String> WINGS = List.of("", "angel", "dragon", "butterfly", "phoenix", "aurora", "ender", "bat");
	public static final List<String> HALOS = List.of("", "gold", "ice", "fire", "pink", "aurora");
	public static final List<String> WING3 = List.of("","angel","demon","dragon","fairy","phoenix","crystal","aurora");
	public static final List<String> HATS = List.of("","tophat","crown","wizard","cap","cowboy","pirate","santa","party","viking","bunny","cat","propeller","headphones","halo3d","devil","shades","auroracrown");
	public static final List<String> TRAILS = List.of("", "flame", "hearts", "notes", "snow", "stardust", "enchant", "soul", "magic");

	private static final Map<String, Cosm> others = new ConcurrentHashMap<>();

	private Cosmetics() {
	}

	private static volatile java.util.Set<String> owned = null;
	private static long ownedMtime = -1;

	private static void loadOwned() {
		java.nio.file.Path f = file();
		if (f == null) return;
		try {
			if (!java.nio.file.Files.exists(f)) return;
			long m = java.nio.file.Files.getLastModifiedTime(f).toMillis();
			if (m == ownedMtime) return;
			ownedMtime = m;
			JsonObject o = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject();
			if (o.has("owned") && o.get("owned").isJsonArray()) {
				java.util.Set<String> set = new java.util.HashSet<>();
				for (com.google.gson.JsonElement e : o.getAsJsonArray("owned")) set.add(e.getAsString());
				owned = set;
			}
		} catch (java.io.IOException | RuntimeException ignored) {
		}
	}

	public static boolean allowed(String kind, String id) {
		if (id == null || id.isEmpty()) return true;
		java.util.Set<String> o = owned;
		String k = kind + ":" + id;
		return o == null ? !EXCLUSIVE.contains(k) : o.contains(k);
	}

	public static List<String> mine(String kind, List<String> all) {
		loadOwned();
		return all.stream().filter(id -> allowed(kind, id)).toList();
	}

	private static String own(String kind, String v) {
		return allowed(kind, v) ? v : "";
	}

	public static Cosm self() {
		AuroraConfig c = AuroraConfig.get();
		if (ownedMtime < 0) loadOwned();
		return new Cosm(own("cape", valid(CAPES, c.cosCape)), own("title", valid(TITLES, c.cosTitle)), own("color", valid(COLORS, c.cosColor)), own("wings", valid(WINGS, c.cosWings)), own("halo", valid(HALOS, c.cosHalo)), own("trail", valid(TRAILS, c.cosTrail)), own("wing3", valid(WING3, c.cosWing3)), own("hat", valid(HATS, c.cosHat)));
	}

	private static String valid(List<String> list, String v) {
		return v != null && list.contains(v) ? v : "";
	}

	public static void receive(JsonObject cosm) {
		for (String n : cosm.keySet()) {
			if (!cosm.get(n).isJsonObject()) continue;
			JsonObject o = cosm.getAsJsonObject(n);
			others.put(n.toLowerCase(Locale.ROOT), new Cosm(str(o, "cape", CAPES), str(o, "title", TITLES), str(o, "color", COLORS), str(o, "wings", WINGS), str(o, "halo", HALOS), str(o, "trail", TRAILS), str(o, "wing3", WING3), str(o, "hat", HATS)));
		}
	}

	private static String str(JsonObject o, String k, List<String> allowed) {
		return o.has(k) && o.get(k).isJsonPrimitive() ? valid(allowed, o.get(k).getAsString()) : "";
	}

	public static Cosm of(String name, String selfName) {
		if (name == null) return EMPTY;
		if (name.equalsIgnoreCase(selfName)) return self();
		Cosm c = others.get(name.toLowerCase(Locale.ROOT));
		return c == null ? EMPTY : c;
	}

	public static int rgb(String color) {
		return switch (color) {
			case "violet" -> 0xA78BFA;
			case "cyan" -> 0x22D3EE;
			case "gold" -> 0xFACC15;
			case "red" -> 0xF87171;
			case "green" -> 0x4ADE80;
			case "pink" -> 0xF472B6;
			case "white" -> 0xFFFFFF;
			default -> -1;
		};
	}

	public static boolean isGradient(String color) {
		return switch (color) {
			case "rainbow", "auroragrad", "sunfire", "oceanwave", "goldshine" -> true;
			default -> false;
		};
	}

	public static int gradient(String color, int i, double t) {
		double u = 0.5 + 0.5 * Math.sin(i * 0.55 - t * 2.2);
		return switch (color) {
			case "rainbow" -> hsb((float) (((i * 0.07 + t * 0.35) % 1.0 + 1.0) % 1.0), 0.65F, 1.0F);
			case "auroragrad" -> mixRgb(0x8B5CF6, 0x22D3EE, u);
			case "sunfire" -> mixRgb(0xFACC15, 0xEF4444, u);
			case "oceanwave" -> mixRgb(0x0EA5E9, 0x99F6E4, u);
			case "goldshine" -> mixRgb(0xB45309, 0xFEF08A, u);
			default -> 0xFFFFFF;
		};
	}

	private static int mixRgb(int a, int b, double t) {
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return r << 16 | g << 8 | bl;
	}

	public static String badgeChar(String title) {
		int i = TITLES.indexOf(title);
		return i <= 0 ? "" : String.valueOf((char) (0xE100 + i - 1));
	}

	private static String lastKey = null;
	private static long lastMtime;
	private static int ticks;

	private static java.nio.file.Path file() {
		String d = System.getProperty("aurora.data");
		return d == null || d.isBlank() ? null : java.nio.file.Path.of(d, "cosmetics.json");
	}

	private static String key(Cosm c) {
		return c.cape() + "|" + c.title() + "|" + c.color() + "|" + c.wings() + "|" + c.halo() + "|" + c.trail() + "|" + c.wing3() + "|" + c.hat();
	}

	public static void tick() {
		if (++ticks % 40 != 0) return;
		java.nio.file.Path f = file();
		if (f == null) return;
		loadOwned();
		try {
			AuroraConfig c = AuroraConfig.get();
			if (lastKey == null) lastKey = key(self());
			if (java.nio.file.Files.exists(f)) {
				long m = java.nio.file.Files.getLastModifiedTime(f).toMillis();
				if (m != lastMtime && !key(self()).equals(lastKey) == false) {
					JsonObject o = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject();
					if (o.has("cape")) c.cosCape = valid(CAPES, o.get("cape").getAsString());
					if (o.has("title")) c.cosTitle = valid(TITLES, o.get("title").getAsString());
					if (o.has("color")) c.cosColor = valid(COLORS, o.get("color").getAsString());
					if (o.has("wings")) c.cosWings = valid(WINGS, o.get("wings").getAsString());
					if (o.has("halo")) c.cosHalo = valid(HALOS, o.get("halo").getAsString());
					if (o.has("trail")) c.cosTrail = valid(TRAILS, o.get("trail").getAsString());
					if (o.has("wing3")) c.cosWing3 = valid(WING3, o.get("wing3").getAsString());
					if (o.has("hat")) c.cosHat = valid(HATS, o.get("hat").getAsString());
					AuroraConfig.markDirty();
					lastMtime = m;
					lastKey = key(self());
					return;
				}
			}
			if (!key(self()).equals(lastKey) || !java.nio.file.Files.exists(f)) {
				Cosm cur = self();
				JsonObject o = new JsonObject();
				try {
					if (java.nio.file.Files.exists(f)) o = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject();
				} catch (RuntimeException ignored) {
					o = new JsonObject();
				}
				o.addProperty("cape", cur.cape());
				o.addProperty("title", cur.title());
				o.addProperty("color", cur.color());
				o.addProperty("wings", cur.wings());
				o.addProperty("halo", cur.halo());
				o.addProperty("trail", cur.trail());
				o.addProperty("wing3", cur.wing3());
				o.addProperty("hat", cur.hat());
				java.nio.file.Files.createDirectories(f.getParent());
				java.nio.file.Files.writeString(f, o.toString());
				lastMtime = java.nio.file.Files.getLastModifiedTime(f).toMillis();
				lastKey = key(cur);
			}
		} catch (java.io.IOException | RuntimeException e) {
		}
	}

	private static int hsb(float h, float s, float v) {
		float f = (h - (float) Math.floor(h)) * 6.0F;
		float p = v * (1 - s), q = v * (1 - s * (f - (float) Math.floor(f))), t = v * (1 - s * (1 - (f - (float) Math.floor(f))));
		float r, g, b;
		switch ((int) f) {
			case 0 -> { r = v; g = t; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = t; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = t; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return ((int) (r * 255 + .5F) << 16) | ((int) (g * 255 + .5F) << 8) | (int) (b * 255 + .5F);
	}
}
