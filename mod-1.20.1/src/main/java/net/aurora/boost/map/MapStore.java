package net.aurora.boost.map;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.aurora.boost.AuroraBoost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;

public final class MapStore {
	private static final int MAX_CHUNKS = 60_000;
	private static final int SCAN_RADIUS = 7;
	private static final Path DIR = net.aurora.boost.Platform.configDir().resolve("aurora_map");

	private static final Map<Long, int[]> chunks = new HashMap<>();
	private static final Map<Long, Integer> age = new HashMap<>();
	private static final int PROBE_CHUNKS = 24;
	private static final int PROBE_TIMEOUT = 400;
	private static final int MIN_OVERLAP = 4;
	private static final double SAME_WORLD = 0.4;
	private static String base = "";
	private static String current = "";
	private static Object lastLevel;
	private static boolean probing;
	private static int probeStart;
	private static int mismatches;
	private static final Map<Long, int[]> probe = new HashMap<>();
	private static boolean dirty;
	private static long lastSave;
	private static int tickCounter;
	private static int version;

	private MapStore() {
	}

	public static long key(int cx, int cz) {
		return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
	}

	public static synchronized int[] chunk(int cx, int cz) {
		return chunks.get(key(cx, cz));
	}

	public static int version() {
		return version;
	}

	public static synchronized int colorAt(int wx, int wz) {
		int[] c = chunks.get(key(wx >> 4, wz >> 4));
		return c == null ? 0 : c[((wz & 15) << 4) | (wx & 15)];
	}

	private static String idFor(Minecraft mc) {
		return (Waypoints.worldKey(mc) + "_" + Waypoints.dimension(mc)).replaceAll("[^A-Za-z0-9._-]", "_");
	}

	public static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null) {
			if (!current.isEmpty()) {
				saveNow();
				current = "";
				base = "";
				lastLevel = null;
				probing = false;
				synchronized (MapStore.class) {
					chunks.clear();
					age.clear();
					probe.clear();
				}
			}
			return;
		}
		String id = idFor(mc);
		if (!id.equals(base) || level != lastLevel) {
			if (!current.isEmpty()) saveNow();
			base = id;
			lastLevel = level;
			startProbe();
		}
		if (probing && tickCounter - probeStart > PROBE_TIMEOUT) finishProbe();
		tickCounter++;
		int pcx = mc.player.getBlockX() >> 4;
		int pcz = mc.player.getBlockZ() >> 4;
		boolean ceiling = level.dimensionType().hasCeiling();
		int py = mc.player.getBlockY();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		long bestScore = Long.MAX_VALUE;
		int bx = 0;
		int bz = 0;
		for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
			for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
				Integer a = age.get(key(pcx + dx, pcz + dz));
				if (a != null && tickCounter - a <= 100) continue;
				long score = a == null ? -1000L + Math.abs(dx) + Math.abs(dz) : a;
				if (score < bestScore) {
					bestScore = score;
					bx = pcx + dx;
					bz = pcz + dz;
				}
			}
		}
		if (bestScore != Long.MAX_VALUE) scanChunk(level, bx, bz, py, ceiling, pos);
		if (dirty && System.currentTimeMillis() - lastSave > 90_000) saveNow();
	}

	private static boolean scanChunk(ClientLevel level, int cx, int cz, int py, boolean ceiling, BlockPos.MutableBlockPos pos) {
		ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.FULL, false);
		long k = key(cx, cz);
		if (chunk == null) {
			age.put(k, tickCounter);
			return false;
		}
		int[] data = new int[256];
		boolean any = false;
		for (int z = 0; z < 16; z++) {
			for (int x = 0; x < 16; x++) {
				int c = ColorSampler.sample(level, chunk, (cx << 4) + x, (cz << 4) + z, py, ceiling, pos);
				data[(z << 4) | x] = c;
				if (c != 0) any = true;
			}
		}
		age.put(k, tickCounter);
		if (!any) return true;
		if (probing) {
			synchronized (MapStore.class) {
				probe.put(k, data);
			}
			if (probe.size() >= PROBE_CHUNKS) finishProbe();
			return true;
		}
		boolean restart = false;
		synchronized (MapStore.class) {
			if (chunks.size() >= MAX_CHUNKS && !chunks.containsKey(k)) return true;
			int[] old = chunks.put(k, data);
			if (old != null) {
				double sim = similarity(old, data);
				if (sim >= 0 && sim < 0.3) restart = ++mismatches >= 12;
				else if (sim >= 0.6 && mismatches > 0) mismatches--;
			}
			if (old == null || !java.util.Arrays.equals(old, data)) {
				dirty = true;
				version++;
			}
		}
		if (restart) {
			mismatches = 0;
			saveNow();
			startProbe();
		}
		return true;
	}

	private static double similarity(int[] a, int[] b) {
		int n = 0;
		int same = 0;
		for (int i = 0; i < 256; i++) {
			if (a[i] == 0 || b[i] == 0) continue;
			n++;
			int d = Math.abs(((a[i] >> 16) & 255) - ((b[i] >> 16) & 255)) + Math.abs(((a[i] >> 8) & 255) - ((b[i] >> 8) & 255)) + Math.abs((a[i] & 255) - (b[i] & 255));
			if (d < 60) same++;
		}
		return n < 64 ? -1 : (double) same / n;
	}

	private static double matchScore(Map<Long, int[]> stored) {
		int overlap = 0;
		double sum = 0;
		for (Map.Entry<Long, int[]> e : probe.entrySet()) {
			int[] o = stored.get(e.getKey());
			if (o == null) continue;
			double s = similarity(o, e.getValue());
			if (s < 0) continue;
			overlap++;
			sum += s;
		}
		return overlap < MIN_OVERLAP ? -1 : sum / overlap;
	}

	private static java.util.List<String> variants() {
		java.util.List<String> list = new java.util.ArrayList<>();
		list.add(base);
		try (var st = Files.list(DIR)) {
			st.map(p -> p.getFileName().toString()).filter(n -> n.startsWith(base + "~") && n.endsWith(".bin"))
				.map(n -> n.substring(0, n.length() - 4)).sorted().forEach(list::add);
		} catch (IOException | RuntimeException ignored) {
		}
		return list;
	}

	private static synchronized void startProbe() {
		current = base;
		load(base);
		probe.clear();
		probing = true;
		probeStart = tickCounter;
		mismatches = 0;
	}

	private static synchronized void finishProbe() {
		probing = false;
		double here = matchScore(chunks);
		if (here >= 0 && here < SAME_WORLD) {
			String chosen = null;
			java.util.List<String> all = variants();
			for (String v : all) {
				if (v.equals(current)) continue;
				Map<Long, int[]> m = read(v);
				if (m != null && matchScore(m) >= SAME_WORLD) {
					chosen = v;
					break;
				}
			}
			if (chosen == null) {
				int n = 2;
				while (all.contains(base + "~" + n)) n++;
				chosen = base + "~" + n;
				AuroraBoost.LOGGER.info("Ganz andere Welt unter '{}' erkannt: beginne neue Karte {}", base, chosen);
			}
			saveNow();
			current = chosen;
			load(chosen);
		}
		for (Map.Entry<Long, int[]> e : probe.entrySet()) chunks.put(e.getKey(), e.getValue());
		probe.clear();
		dirty = true;
		version++;
	}

	private static synchronized void load(String id) {
		chunks.clear();
		age.clear();
		dirty = false;
		Map<Long, int[]> m = read(id);
		if (m != null) {
			chunks.putAll(m);
			version++;
		}
	}

	private static Map<Long, int[]> read(String id) {
		Path f = DIR.resolve(id + ".bin");
		if (!Files.exists(f)) return null;
		Map<Long, int[]> out = new HashMap<>();
		try (DataInputStream in = new DataInputStream(new GZIPInputStream(Files.newInputStream(f)))) {
			int n = in.readInt();
			for (int i = 0; i < n && i < MAX_CHUNKS; i++) {
				int cx = in.readInt();
				int cz = in.readInt();
				int[] d = new int[256];
				for (int j = 0; j < 256; j++) {
					int r = in.readUnsignedByte();
					int g = in.readUnsignedByte();
					int b = in.readUnsignedByte();
					d[j] = (r | g | b) == 0 ? 0 : 0xFF000000 | (r << 16) | (g << 8) | b;
				}
				out.put(key(cx, cz), d);
			}
			return out;
		} catch (IOException | RuntimeException e) {
			AuroraBoost.LOGGER.warn("Kartendaten nicht lesbar ({}): {}", id, e.toString());
			return null;
		}
	}

	public static synchronized void saveNow() {
		if (current.isEmpty() || !dirty) return;
		dirty = false;
		lastSave = System.currentTimeMillis();
		try {
			Files.createDirectories(DIR);
			Path tmp = DIR.resolve(current + ".tmp");
			try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp)))) {
				out.writeInt(chunks.size());
				for (Map.Entry<Long, int[]> e : chunks.entrySet()) {
					long k = e.getKey();
					out.writeInt((int) (k >> 32));
					out.writeInt((int) k);
					for (int c : e.getValue()) {
						out.writeByte((c >> 16) & 255);
						out.writeByte((c >> 8) & 255);
						out.writeByte(c & 255);
					}
				}
			}
			Files.move(tmp, DIR.resolve(current + ".bin"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			AuroraBoost.LOGGER.warn("Kartendaten nicht speicherbar: {}", e.toString());
		}
	}
}
