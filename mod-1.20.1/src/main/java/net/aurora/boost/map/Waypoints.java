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
import net.aurora.boost.AuroraBoost;
import net.minecraft.client.Minecraft;

public final class Waypoints {
	public static final int[] PALETTE = {0xFF22D3EE, 0xFF8B5CF6, 0xFFFB923C, 0xFF4ADE80, 0xFFFACC15, 0xFF60A5FA, 0xFFF472B6, 0xFFF87171};

	public static final class Waypoint {
		public String name;
		public int x;
		public int y;
		public int z;
		public String dim;
		public int color;
		public boolean visible = true;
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
	private static final Path FILE = net.aurora.boost.Platform.configDir().resolve("aurora_boost_waypoints.json");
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
			}
		}
		return all;
	}

	public static String worldKey(Minecraft mc) {
		if (mc.getSingleplayerServer() != null) return "sp:" + mc.getSingleplayerServer().getWorldData().getLevelName();
		if (mc.getCurrentServer() != null) return "mp:" + mc.getCurrentServer().ip;
		return "unknown";
	}

	public static String dimension(Minecraft mc) {
		return mc.level == null ? "" : mc.level.dimension().location().toString();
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
		w.color = 0xFFFACC15;
		changed();
		return w;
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
			Files.writeString(FILE, GSON.toJson(all));
		} catch (IOException e) {
			AuroraBoost.LOGGER.warn("Wegpunkte nicht speicherbar: {}", e.toString());
		}
	}
}
