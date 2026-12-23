package net.aurora.boost.map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.gui.Fonts;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;

public final class Waypoints {
	public static final int[] PALETTE = {0xFF22D3EE, 0xFF8B5CF6, 0xFFFB923C, 0xFF4ADE80, 0xFFFACC15, 0xFF60A5FA, 0xFFF472B6, 0xFFF87171, 0xFFE5E7EB, 0xFF2DD4BF, 0xFFEF4444, 0xFFA3E635};
	public static final Fonts.Icon[] ICONS = {Fonts.Icon.PIN, Fonts.Icon.HOUSE, Fonts.Icon.SKULL, Fonts.Icon.STAR, Fonts.Icon.FLAG, Fonts.Icon.PICKAXE, Fonts.Icon.SWORDS, Fonts.Icon.GEM, Fonts.Icon.CASTLE, Fonts.Icon.TREE, Fonts.Icon.HEART, Fonts.Icon.ANCHOR, Fonts.Icon.FLAME, Fonts.Icon.BOX};
	private static final int SKULL = 2, BOX = 13, MAX_DEATHS = 3;

	public static String icon(Waypoint w) {
		return ICONS[w.icon >= 0 && w.icon < ICONS.length ? w.icon : 0].text;
	}

	public static final class Waypoint {
		public String name;
		public int x;
		public int y;
		public int z;
		public String dim;
		public int color;
		public boolean visible = true;
		public int icon;
		public boolean tracked;
		public boolean death;
		public transient float focus;
		public boolean block;

		public Waypoint() {
		}

		public Waypoint(String name, int x, int y, int z, String dim, int color) {
			this.name = name;
			this.x = x;
			this.y = y;
			this.z = z;
			this.dim = dim;
			this.color = color;
		}
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aurora_boost_waypoints.json");
	private static Map<String, List<Waypoint>> all;
	private static boolean dirty;
	private static long lastSave;

	private Waypoints() {
	}

	private static synchronized Map<String, List<Waypoint>> data() {
		if (all == null) {
			all = new LinkedHashMap<>();
			try {
				if (Files.exists(FILE)) {
					Map<String, List<Waypoint>> m = GSON.fromJson(Files.readString(FILE), new TypeToken<LinkedHashMap<String, List<Waypoint>>>() {
					}.getType());
					if (m != null) all = m;
				}
			} catch (IOException | RuntimeException e) {
				AuroraBoost.LOGGER.warn("Wegpunkte nicht lesbar: {}", e.toString());
				net.aurora.boost.util.SafeFile.keepBroken(FILE);
			}
		}
		return all;
	}

	private static final String ID_FILE = "aurora_boost.id";
	private static final int NEW_WORLD_TICKS = 1200;
	private static IntegratedServer keyServer;
	private static String keyOfServer = "";

	public static String worldKey(Minecraft mc) {
		IntegratedServer srv = mc.getSingleplayerServer();
		if (srv != null) return localKey(srv);
		keyServer = null;
		if (mc.getCurrentServer() != null) return "mp:" + mc.getCurrentServer().ip;
		return "unknown";
	}

	public static String legacyKey(Minecraft mc) {
		IntegratedServer srv = mc.getSingleplayerServer();
		return srv == null ? "" : "sp:" + srv.getWorldData().getLevelName();
	}

	private static synchronized String localKey(IntegratedServer srv) {
		if (srv == keyServer) return keyOfServer;
		Path dir = srv.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
		String folder = dir.getFileName().toString();
		String name = srv.getWorldData().getLevelName();
		boolean fresh = srv.overworld() != null && srv.overworld().getGameTime() < NEW_WORLD_TICKS;
		Map<String, List<Waypoint>> d = data();
		String prefix = "sp:" + folder + "#";
		String id = "";
		boolean first = false;
		try {
			Path f = dir.resolve(ID_FILE);
			if (Files.exists(f)) id = Files.readString(f).trim();
			if (!id.matches("[0-9a-f-]{8,40}")) {
				id = "";
				first = true;
				if (!fresh) for (String k : d.keySet()) if (k.startsWith(prefix)) id = k.substring(prefix.length());
				if (id.isEmpty()) id = UUID.randomUUID().toString();
				Files.writeString(f, id);
			}
		} catch (IOException e) {
			AuroraBoost.LOGGER.warn("Welt-Kennung nicht speicherbar: {}", e.toString());
			id = "local";
		}
		String key = prefix + id;
		String old = "sp:" + name;
		if (first && !fresh && !d.containsKey(key) && d.containsKey(old) && owns(dir, name)) {
			d.put(key, d.remove(old));
			AuroraBoost.LOGGER.info("Wegpunkte von '{}' der Welt '{}' zugeordnet", old, folder);
			saveNow();
		}
		keyOfServer = key;
		keyServer = srv;
		return key;
	}

	private static boolean owns(Path dir, String name) {
		return dir.getFileName().toString().equals(name) || !sibling(dir, name);
	}

	static boolean ownsLegacy(Minecraft mc) {
		IntegratedServer srv = mc.getSingleplayerServer();
		return srv != null && owns(srv.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize(), srv.getWorldData().getLevelName());
	}

	private static boolean sibling(Path dir, String name) {
		try {
			return Files.isDirectory(dir.resolveSibling(name));
		} catch (RuntimeException e) {
			return false;
		}
	}

	public static String dimension(Minecraft mc) {
		return mc.level == null ? "" : mc.level.dimension().identifier().toString();
	}

	public static synchronized List<Waypoint> list(Minecraft mc) {
		return data().computeIfAbsent(worldKey(mc), k -> new ArrayList<>());
	}

	public static List<Waypoint> visibleHere(Minecraft mc) {
		String dim = dimension(mc);
		List<Waypoint> out = new ArrayList<>();
		if (!net.aurora.boost.feature.ServerRules.allowed("waypoints")) return out;
		for (Waypoint w : list(mc)) if (w.visible && dim.equals(w.dim)) out.add(w);
		return out;
	}

	public static Waypoint add(Minecraft mc, String name, int x, int y, int z) {
		List<Waypoint> l = list(mc);
		String n = name == null || name.isBlank() ? "Wegpunkt " + (l.size() + 1) : name.trim();
		Waypoint w = new Waypoint(n, x, y, z, dimension(mc), PALETTE[l.size() % PALETTE.length]);
		l.add(w);
		changed();
		return w;
	}

	public static Waypoint toggleBlock(Minecraft mc, int x, int y, int z) {
		String dim = dimension(mc);
		for (Waypoint w : list(mc)) {
			if (w.block && w.x == x && w.y == y && w.z == z && dim.equals(w.dim)) {
				remove(mc, w);
				return null;
			}
		}
		Waypoint w = add(mc, "Block", x, y, z);
		w.block = true;
		w.icon = BOX;
		w.color = 0xFFFACC15;
		changed();
		return w;
	}

	public static void addDeath(Minecraft mc, String name, int x, int y, int z) {
		Waypoint w = add(mc, name, x, y, z);
		w.death = true;
		w.icon = SKULL;
		w.color = 0xFFEF4444;
		List<Waypoint> l = list(mc);
		long deaths = l.stream().filter(d -> d.death).count();
		for (var it = l.iterator(); it.hasNext() && deaths > MAX_DEATHS;) {
			if (it.next().death) {
				it.remove();
				deaths--;
			}
		}
		changed();
	}

	public static void toggleTracked(Minecraft mc, Waypoint w) {
		boolean on = !w.tracked;
		for (Waypoint o : list(mc)) o.tracked = false;
		w.tracked = on;
		if (on) w.visible = true;
		changed();
	}

	public static Waypoint addHere(Minecraft mc, String name) {
		var p = mc.player.blockPosition();
		return add(mc, name, p.getX(), p.getY(), p.getZ());
	}

	public static void remove(Minecraft mc, Waypoint w) {
		list(mc).remove(w);
		changed();
	}

	public static void changed() {
		dirty = true;
	}

	public static synchronized void tick() {
		if (!dirty || System.currentTimeMillis() - lastSave < 2000) return;
		saveNow();
	}

	public static synchronized void saveNow() {
		if (all == null) return;
		dirty = false;
		lastSave = System.currentTimeMillis();
		try {
			net.aurora.boost.util.SafeFile.write(FILE, GSON.toJson(all));
		} catch (IOException e) {
			AuroraBoost.LOGGER.warn("Wegpunkte nicht speicherbar: {}", e.toString());
		}
	}
}
