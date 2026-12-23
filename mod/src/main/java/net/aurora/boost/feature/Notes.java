package net.aurora.boost.feature;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.map.Waypoints;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

public final class Notes {
	public static final class Note {
		public String text;
		public boolean done;

		Note(String text) {
			this.text = text;
		}
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Map<String, List<Note>> data;

	private Notes() {
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("aurora_boost_notes.json");
	}

	private static Map<String, List<Note>> data() {
		if (data != null) return data;
		data = new LinkedHashMap<>();
		try {
			if (Files.exists(file())) {
				Map<String, List<Note>> m = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), new TypeToken<LinkedHashMap<String, List<Note>>>() {
				}.getType());
				if (m != null) data = m;
			}
		} catch (IOException | RuntimeException e) {
			AuroraBoost.LOGGER.warn("Notizen nicht lesbar: {}", e.toString());
			net.aurora.boost.util.SafeFile.keepBroken(file());
		}
		return data;
	}

	private static void save() {
		try {
			net.aurora.boost.util.SafeFile.write(file(), GSON.toJson(data()));
		} catch (IOException e) {
			AuroraBoost.LOGGER.warn("Notizen nicht gespeichert: {}", e.toString());
		}
	}

	public static List<Note> here(Minecraft mc) {
		String key = mc.level == null ? "general" : Waypoints.worldKey(mc);
		return data().computeIfAbsent(key, k -> new ArrayList<>());
	}

	public static void add(Minecraft mc, String text) {
		if (text.isBlank()) return;
		here(mc).add(new Note(text.trim()));
		save();
	}

	public static void toggle(Note n) {
		n.done = !n.done;
		save();
	}

	public static void remove(Minecraft mc, Note n) {
		here(mc).remove(n);
		save();
	}
}
