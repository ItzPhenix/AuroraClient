package net.aurora.boost.feature;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.aurora.boost.config.AuroraConfig;

public final class Cosmetics {
	public record Cosm(String cape, String title, String color, String wings, String halo, String trail, String wing3, String hat, int flap, String pet, String aura, String back, String face, Plus extra) {
	}

	public record Plus(boolean active, String font, String c1, String c2, String status, String killfx, boolean star) {
		public static final Plus NONE = new Plus(false, "", "", "", "", "", false);
	}

	public static final Cosm EMPTY = new Cosm("", "", "", "", "", "", "", "", 100, "", "", "", "", Plus.NONE);

	public static final List<String> CAPES = List.of("", "aurora", "flame", "ocean", "forest", "sakura", "gold", "void", "galaxy", "rainbow", "lava", "frost", "sunset", "matrix", "neon", "toxic", "candy", "carbon", "royal", "ember", "midnight", "cherry", "emerald", "steel", "pixel", "monster", "spezi", "advent2026", "crafti08", "storm", "honey", "alpen", "koi", "synthwave", "scales", "eclipse", "holo",
		"celestial", "abyss", "solar", "borealis", "nebula", "starfall", "thunder", "cascade", "circuit", "glitch", "blossom", "lavalamp", "tempest", "shogun", "hyperspace", "inferno", "koipond", "prism", "frostking", "cosmos", "dragonfire", "deepsea", "chrono", "grove", "sugarland", "pharaoh", "shadowclan", "rainbowsky", "bloodmoon", "reactor", "soulking", "moonlight", "bladestorm", "eventhorizon", "greatwave", "arcade");
	private static final java.util.Set<String> EXCLUSIVE = java.util.Set.of("cape:advent2026", "cape:crafti08", "title:dev");
	public static final List<String> TITLES = List.of("", "pro", "legend", "builder", "pvp", "dev", "vip", "mvp", "king", "ninja", "sniper", "speed", "ghost", "elite", "fire", "ice", "champ");
	public static final List<String> COLORS = List.of("", "violet", "cyan", "gold", "red", "green", "pink", "white", "orange", "mint", "rainbow", "auroragrad", "sunfire", "oceanwave", "goldshine", "candyflow", "nightfall", "lavaflow", "custom");
	public static final List<String> FONTS = List.of("", "pixel", "script", "scifi", "comic", "medieval", "round", "elegant", "horror");
	public static final List<String> KILLFX = List.of("", "firework", "lightning", "souls", "hearts", "confetti", "frost");
	public static final int STATUS_MAX = 32;
	public static final List<String> WINGS = List.of("", "angel", "dragon", "butterfly", "phoenix", "aurora", "ender", "bat");
	public static final List<String> HALOS = List.of("", "gold", "ice", "fire", "pink", "aurora", "toxic", "void", "rainbow");
	public static final List<String> WING3 = List.of("","angel","demon","dragon","fairy","phoenix","crystal","aurora","raven","monarch","frost","mecha","storm","sakura","void","cyber","bone","icewing","starwing","dragonlord","manta","gearwing","leafwing","candywing","scarab","shadowwing","rainbowwing","vampwing","jetwing","soulwing","moonwing","swordwing","stainedglass");
	public static final List<String> HATS = List.of("","tophat","crown","wizard","cap","cowboy","pirate","santa","party","viking","bunny","cat","propeller","headphones","halo3d","devil","shades","auroracrown","beanie","chef","graduate","flowers","antlers","unicorn","kabuto","neonhorns","witch","jester","mushroom","icecrown","saturn","froghat","dragonhorns","pumpkin","coralcrown","chickhat","steamhat","sombrero","leafcrown","flowerpot","cupcake","bow","pharaoh","pizza","ninjaband","buckethat","cloudcrown","tiara","vampcrown","mohawk","antenna","cone","lichcrown","mooncrown","bladecrown","shark");
	public static final List<String> TRAILS = List.of("", "flame", "hearts", "notes", "snow", "stardust", "enchant", "soul", "magic", "cherry", "spark", "bubbles", "glow");

	public static List<String> pets() {
		return CosmeticModels.ids("pet");
	}

	public static List<String> auras() {
		return CosmeticModels.ids("aura");
	}

	public static List<String> backs() {
		return CosmeticModels.ids("back");
	}

	public static List<String> faces() {
		return CosmeticModels.ids("face");
	}

	private static final Map<String, Cosm> others = new ConcurrentHashMap<>();

	private Cosmetics() {
	}

	private static volatile java.util.Set<String> owned = null;
	private static long ownedMtime = -1;

	private static volatile boolean plus;
	private static volatile boolean plusFromHub;

	public static boolean plus() {
		return plus;
	}

	public static void setPlus(boolean active) {
		plusFromHub = true;
		plus = active;
	}

	private static void loadOwned() {
		java.nio.file.Path f = file();
		if (f == null) return;
		try {
			if (!java.nio.file.Files.exists(f)) return;
			long m = java.nio.file.Files.getLastModifiedTime(f).toMillis();
			if (m == ownedMtime) return;
			ownedMtime = m;
			JsonObject o = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject();
			if (!plusFromHub) plus = o.has("plus") && o.get("plus").getAsBoolean();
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
		if ("title".equals(kind) && !"dev".equals(id) && !plus) return false;
		if ("color".equals(kind) && "custom".equals(id)) return plus;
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
		return new Cosm(own("cape", valid(CAPES, c.cosCape)), own("title", valid(TITLES, c.cosTitle)), own("color", valid(COLORS, c.cosColor)), own("wings", valid(WINGS, c.cosWings)), own("halo", valid(HALOS, c.cosHalo)), own("trail", valid(TRAILS, c.cosTrail)), own("wing3", valid(WING3, c.cosWing3)), own("hat", valid(HATS, c.cosHat)), flap(c.cosFlap),
			own("pet", valid(pets(), c.cosPet)), own("aura", valid(auras(), c.cosAura)), own("back", valid(backs(), c.cosBack)), own("face", valid(faces(), c.cosFace)), selfPlus(c));
	}

	private static Plus selfPlus(AuroraConfig c) {
		if (!plus) return Plus.NONE;
		return new Plus(true, valid(FONTS, c.cosFont), hex(c.cosColor1, "A78BFA"), hex(c.cosColor2, "22D3EE"), status(c.cosStatus), valid(KILLFX, c.cosKillFx), c.cosStar);
	}

	public static String hex(String v, String fallback) {
		String s = v == null ? "" : v.trim().replace("#", "");
		return s.matches("[0-9a-fA-F]{6}") ? s.toUpperCase(Locale.ROOT) : fallback;
	}

	public static String status(String v) {
		if (v == null) return "";
		String s = v.replaceAll("[\\p{Cntrl}\u00a7]", "").replaceAll("\\s+", " ").trim();
		return s.length() > STATUS_MAX ? s.substring(0, STATUS_MAX) : s;
	}

	public static int custom(Plus p, int i, double t) {
		double u = 0.5 + 0.5 * Math.sin(i * 0.55 - t * 2.2);
		return mixRgb(Integer.parseInt(hex(p.c1(), "A78BFA"), 16), Integer.parseInt(hex(p.c2(), "22D3EE"), 16), u);
	}

	public static final int FLAP_MAX = 150;

	private static int flap(int v) {
		return Math.max(0, Math.min(FLAP_MAX, v));
	}

	private static String valid(List<String> list, String v) {
		return v != null && list.contains(v) ? v : "";
	}

	public static void receive(JsonObject cosm) {
		for (String n : cosm.keySet()) {
			if (!cosm.get(n).isJsonObject()) continue;
			JsonObject o = cosm.getAsJsonObject(n);
			others.put(n.toLowerCase(Locale.ROOT), new Cosm(str(o, "cape", CAPES), str(o, "title", TITLES), str(o, "color", COLORS), str(o, "wings", WINGS), str(o, "halo", HALOS), str(o, "trail", TRAILS), str(o, "wing3", WING3), str(o, "hat", HATS), o.has("flap") && o.get("flap").isJsonPrimitive() ? flap(o.get("flap").getAsInt()) : 100,
				str(o, "pet", pets()), str(o, "aura", auras()), str(o, "back", backs()), str(o, "face", faces()), otherPlus(o)));
		}
	}

	private static Plus otherPlus(JsonObject o) {
		if (!o.has("plus") || !o.get("plus").getAsBoolean()) return Plus.NONE;
		return new Plus(true, str(o, "font", FONTS), hex(text(o, "c1"), "A78BFA"), hex(text(o, "c2"), "22D3EE"), status(text(o, "status")), str(o, "killfx", KILLFX), o.has("star") && o.get("star").getAsBoolean());
	}

	private static String text(JsonObject o, String k) {
		return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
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
			case "orange" -> 0xFB923C;
			case "mint" -> 0x5EEAD4;
			default -> -1;
		};
	}

	public static boolean isGradient(String color) {
		return switch (color) {
			case "rainbow", "auroragrad", "sunfire", "oceanwave", "goldshine", "candyflow", "nightfall", "lavaflow" -> true;
			default -> false;
		};
	}

	public static int gradient(String color, int i, double t) {
		double u = 0.5 + 0.5 * Math.sin(i * 0.55 - t * 2.2);
		return switch (color) {
			case "rainbow" -> java.awt.Color.HSBtoRGB((float) (((i * 0.07 + t * 0.35) % 1.0 + 1.0) % 1.0), 0.65F, 1.0F) & 0xFFFFFF;
			case "auroragrad" -> mixRgb(0x8B5CF6, 0x22D3EE, u);
			case "sunfire" -> mixRgb(0xFACC15, 0xEF4444, u);
			case "oceanwave" -> mixRgb(0x0EA5E9, 0x99F6E4, u);
			case "goldshine" -> mixRgb(0xB45309, 0xFEF08A, u);
			case "candyflow" -> mixRgb(0xF472B6, 0x7DD3FC, u);
			case "nightfall" -> mixRgb(0x6366F1, 0xF0ABFC, u);
			case "lavaflow" -> mixRgb(0xDC2626, 0xFDBA74, u);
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
		return c.cape() + "|" + c.title() + "|" + c.color() + "|" + c.wings() + "|" + c.halo() + "|" + c.trail() + "|" + c.wing3() + "|" + c.hat() + "|" + c.flap() + "|" + c.pet() + "|" + c.aura() + "|" + c.back() + "|" + c.face() + "|" + plusKey();
	}

	private static String plusKey() {
		AuroraConfig c = AuroraConfig.get();
		return c.cosTitle + "|" + c.cosColor + "|" + c.cosFont + "|" + c.cosColor1 + "|" + c.cosColor2 + "|" + c.cosStatus + "|" + c.cosKillFx + "|" + c.cosStar;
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
					if (o.has("flap")) c.cosFlap = flap(o.get("flap").getAsInt());
					if (o.has("pet")) c.cosPet = valid(pets(), o.get("pet").getAsString());
					if (o.has("aura")) c.cosAura = valid(auras(), o.get("aura").getAsString());
					if (o.has("back")) c.cosBack = valid(backs(), o.get("back").getAsString());
					if (o.has("face")) c.cosFace = valid(faces(), o.get("face").getAsString());
					if (o.has("font")) c.cosFont = valid(FONTS, o.get("font").getAsString());
					if (o.has("c1")) c.cosColor1 = hex(o.get("c1").getAsString(), c.cosColor1);
					if (o.has("c2")) c.cosColor2 = hex(o.get("c2").getAsString(), c.cosColor2);
					if (o.has("status")) c.cosStatus = status(o.get("status").getAsString());
					if (o.has("killfx")) c.cosKillFx = valid(KILLFX, o.get("killfx").getAsString());
					if (o.has("star")) c.cosStar = o.get("star").getAsBoolean();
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
				o.addProperty("title", valid(TITLES, c.cosTitle));
				o.addProperty("color", valid(COLORS, c.cosColor));
				o.addProperty("font", valid(FONTS, c.cosFont));
				o.addProperty("c1", hex(c.cosColor1, "A78BFA"));
				o.addProperty("c2", hex(c.cosColor2, "22D3EE"));
				o.addProperty("status", status(c.cosStatus));
				o.addProperty("killfx", valid(KILLFX, c.cosKillFx));
				o.addProperty("star", c.cosStar);
				o.addProperty("wings", cur.wings());
				o.addProperty("halo", cur.halo());
				o.addProperty("trail", cur.trail());
				o.addProperty("wing3", cur.wing3());
				o.addProperty("hat", cur.hat());
				o.addProperty("flap", cur.flap());
				o.addProperty("pet", cur.pet());
				o.addProperty("aura", cur.aura());
				o.addProperty("back", cur.back());
				o.addProperty("face", cur.face());
				net.aurora.boost.util.SafeFile.write(f, o.toString());
				lastMtime = java.nio.file.Files.getLastModifiedTime(f).toMillis();
				lastKey = key(cur);
			}
		} catch (java.io.IOException | RuntimeException e) {
		}
	}
}
