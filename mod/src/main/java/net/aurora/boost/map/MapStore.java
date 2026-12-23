package net.aurora.boost.map;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.aurora.boost.AuroraBoost;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public final class MapStore {
	private static final int MAX_CHUNKS = 60_000;
	private static final int SCAN_RADIUS = 10;
	private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("aurora_map");

	private static final Map<Long, int[]> chunks = new HashMap<>();
	private static final Map<Long, Integer> age = new HashMap<>();
	private static final int PROBE_CHUNKS = 24;
	private static final int PROBE_TIMEOUT = 400;
	private static final int MIN_OVERLAP = 4;
	private static final double SAME_WORLD = 0.4;
	private static String base = "";
	private static boolean local;
	private static String legacy = "";
	private static boolean ownsLegacy;
	private static String current = "";
	private static Object lastLevel;
	private static boolean probing;
	private static int probeStart;
	private static int mismatches;
	private static final Map<Long, int[]> probe = new HashMap<>();
	private static boolean dirty;
	private static boolean busy;
	private static int generation;
	private static volatile Ready ready;
	private static long lastSave;
	private static int tickCounter;
	private static int version;
	private static final Map<String, Snapshot> pending = new ConcurrentHashMap<>();
	private static final ExecutorService writer = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "aurora-map-save");
		t.setDaemon(true);
		t.setPriority(Thread.NORM_PRIORITY - 1);
		return t;
	});

	private static final class Snapshot {
		final Map<Long, int[]> chunks;

		Snapshot(Map<Long, int[]> chunks) {
			this.chunks = chunks;
		}
	}

	private record Ready(int generation, Runnable apply) {
	}

	private MapStore() {
	}

	public static long key(int cx, int cz) {
		return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
	}

	public static synchronized int[] chunk(int cx, int cz) {
		return stored(key(cx, cz));
	}

	private static int[] stored(long k) {
		int[] p = probing ? probe.get(k) : null;
		return p != null ? p : chunks.get(k);
	}

	public static int version() {
		return version;
	}

	public static synchronized int colorAt(int wx, int wz) {
		int[] c = stored(key(wx >> 4, wz >> 4));
		return c == null ? 0 : c[((wz & 15) << 4) | (wx & 15)];
	}

	private static String idFor(Minecraft mc) {
		return file(Waypoints.worldKey(mc), mc);
	}

	private static String file(String key, Minecraft mc) {
		return (key + "_" + Waypoints.dimension(mc)).replaceAll("[^A-Za-z0-9._-]", "_");
	}

	private static int interval(int dx, int dz) {
		int d = Math.max(Math.abs(dx), Math.abs(dz));
		return d <= 1 ? 20 : d <= 3 ? 80 : 120 + d * 40;
	}

	public static void tick(Minecraft mc) {
		MapTrail.tick(mc);
		CaveMap.tick(mc);
		ClientLevel level = mc.level;
		if (level == null || mc.player == null) {
			if (!current.isEmpty()) {
				saveNow();
				current = "";
				base = "";
				lastLevel = null;
				probing = false;
				busy = false;
				generation++;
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
			local = mc.getSingleplayerServer() != null;
			ownsLegacy = local && Waypoints.ownsLegacy(mc);
			legacy = local ? file(Waypoints.legacyKey(mc), mc) : "";
			lastLevel = level;
			MapDetail.clear();
			startProbe();
		}
		collect();
		if (probing && !busy && (probe.size() >= PROBE_CHUNKS || tickCounter - probeStart > PROBE_TIMEOUT)) finishProbe();
		tickCounter++;
		int pcx = mc.player.getBlockX() >> 4;
		int pcz = mc.player.getBlockZ() >> 4;
		boolean ceiling = level.dimensionType().hasCeiling();
		int py = mc.player.getBlockY();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		long until = System.nanoTime() + 2_000_000L;
		for (int n = 0; n < 6; n++) {
			long bestScore = Long.MAX_VALUE;
			int bx = 0;
			int bz = 0;
			for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
				for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
					Integer a = age.get(key(pcx + dx, pcz + dz));
					int due = a == null ? 0 : (tickCounter - a) * 1000 / interval(dx, dz);
					if (a != null && (n > 0 || due <= 1000)) continue;
					long score = a == null ? -1000L + dx * dx + dz * dz : 1_000_000_000L - due;
					if (score >= bestScore || level.getChunk(pcx + dx, pcz + dz, ChunkStatus.FULL, false) == null) continue;
					bestScore = score;
					bx = pcx + dx;
					bz = pcz + dz;
				}
			}
			if (bestScore == Long.MAX_VALUE) break;
			scanChunk(level, bx, bz, py, ceiling, pos);
			if (bestScore >= 0 || System.nanoTime() > until) break;
		}
		if (dirty && System.currentTimeMillis() - lastSave > 90_000) saveNow();
	}

	private static boolean scanChunk(ClientLevel level, int cx, int cz, int py, boolean ceiling, BlockPos.MutableBlockPos pos) {
		ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.FULL, false);
		long k = key(cx, cz);
		if (chunk == null) return false;
		int[] data = new int[256];
		int[] tone = new int[256];
		short[] height = new short[256];
		boolean any = false;
		for (int z = 0; z < 16; z++) {
			for (int x = 0; x < 16; x++) {
				int c = ColorSampler.sample(level, chunk, (cx << 4) + x, (cz << 4) + z, py, ceiling, pos);
				data[(z << 4) | x] = c;
				tone[(z << 4) | x] = ColorSampler.lastTone;
				height[(z << 4) | x] = (short) ColorSampler.lastHeight;
				if (c != 0) any = true;
			}
		}
		age.put(k, any ? tickCounter : tickCounter - 80);
		if (!any) return true;
		MapDetail.put(k, tone, height);
		if (probing) {
			synchronized (MapStore.class) {
				probe.put(k, data);
				version++;
			}
			return true;
		}
		boolean restart = false;
		synchronized (MapStore.class) {
			if (chunks.size() >= MAX_CHUNKS && !chunks.containsKey(k)) return true;
			int[] old = chunks.put(k, data);
			if (old != null) {
				double sim = similarity(old, data);
				if (sim >= 0 && sim < 0.3 && !local) restart = ++mismatches >= 12;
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

	private static double matchScore(Map<Long, int[]> stored, Map<Long, int[]> seen) {
		int overlap = 0;
		double sum = 0;
		for (Map.Entry<Long, int[]> e : seen.entrySet()) {
			int[] o = stored.get(e.getKey());
			if (o == null) continue;
			double s = similarity(o, e.getValue());
			if (s < 0) continue;
			overlap++;
			sum += s;
		}
		return overlap < MIN_OVERLAP ? -1 : sum / overlap;
	}

	private static Runnable adoptLegacy(Map<Long, int[]> seen, String old, boolean own) {
		double best = 0.6;
		Map<Long, int[]> found = null;
		String from = "";
		for (String v : variants(old)) {
			if (v.equals(old) && !own) continue;
			Map<Long, int[]> m = read(v);
			double score = m == null ? -1 : matchScore(m, seen);
			if (score < best) continue;
			best = score;
			found = m;
			from = v;
		}
		if (found == null) return MapStore::merge;
		Map<Long, int[]> map = found;
		String source = from;
		long percent = Math.round(best * 100);
		return () -> {
			replace(map);
			merge();
			saveNow();
			writer.execute(() -> {
				try {
					Files.move(DIR.resolve(source + ".bin"), DIR.resolve(source + ".bin.alt"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
				} catch (IOException e) {
					AuroraBoost.LOGGER.warn("Alte Karte nicht umbenannt: {}", e.toString());
				}
			});
			AuroraBoost.LOGGER.info("Bisherige Karte uebernommen: {} Chunks, Uebereinstimmung {}", map.size(), percent + " %");
		};
	}

	private static java.util.List<String> variants(String base) {
		java.util.List<String> list = new java.util.ArrayList<>();
		list.add(base);
		java.util.Set<String> found = new java.util.TreeSet<>();
		for (String id : pending.keySet()) if (id.startsWith(base + "~")) found.add(id);
		try (var st = Files.list(DIR)) {
			st.map(p -> p.getFileName().toString()).filter(n -> n.startsWith(base + "~") && n.endsWith(".bin"))
				.map(n -> n.substring(0, n.length() - 4)).forEach(found::add);
		} catch (IOException | RuntimeException ignored) {
		}
		list.addAll(found);
		return list;
	}

	private static synchronized void startProbe() {
		String id = base;
		current = id;
		chunks.clear();
		age.clear();
		probe.clear();
		dirty = false;
		version++;
		probing = true;
		probeStart = tickCounter;
		mismatches = 0;
		background(() -> {
			Map<Long, int[]> m = read(id);
			return () -> replace(m);
		});
	}

	private static synchronized void finishProbe() {
		Map<Long, int[]> seen = new HashMap<>(probe);
		if (local && chunks.isEmpty()) {
			String old = legacy;
			boolean own = ownsLegacy;
			background(() -> adoptLegacy(seen, old, own));
			return;
		}
		double here = local ? -1 : matchScore(chunks, seen);
		if (here < 0 || here >= SAME_WORLD) {
			merge();
			return;
		}
		String root = base;
		String now = current;
		background(() -> otherWorld(seen, root, now));
	}

	private static Runnable otherWorld(Map<Long, int[]> seen, String root, String now) {
		java.util.List<String> all = variants(root);
		for (String v : all) {
			if (v.equals(now)) continue;
			Map<Long, int[]> m = read(v);
			if (m != null && matchScore(m, seen) >= SAME_WORLD) return () -> switchTo(v, m);
		}
		int n = 2;
		while (all.contains(root + "~" + n)) n++;
		String fresh = root + "~" + n;
		AuroraBoost.LOGGER.info("Ganz andere Welt unter '{}' erkannt: beginne neue Karte {}", root, fresh);
		return () -> switchTo(fresh, null);
	}

	private static void switchTo(String id, Map<Long, int[]> m) {
		current = id;
		replace(m);
		merge();
	}

	private static void merge() {
		probing = false;
		chunks.putAll(probe);
		probe.clear();
		dirty = true;
		version++;
	}

	private static void replace(Map<Long, int[]> m) {
		chunks.clear();
		if (m != null) chunks.putAll(m);
		version++;
	}

	private static void background(java.util.function.Supplier<Runnable> work) {
		int g = ++generation;
		busy = true;
		writer.execute(() -> {
			Runnable result = null;
			try {
				result = work.get();
			} catch (RuntimeException e) {
				AuroraBoost.LOGGER.warn("Karte nicht geladen: {}", e.toString());
			}
			ready = new Ready(g, result);
		});
	}

	private static void collect() {
		Ready r = ready;
		if (r == null) return;
		ready = null;
		if (r.generation != generation) return;
		busy = false;
		if (r.apply != null) {
			synchronized (MapStore.class) {
				r.apply.run();
			}
		}
	}

	private static Map<Long, int[]> read(String id) {
		Snapshot queued = pending.get(id);
		if (queued != null) return new HashMap<>(queued.chunks);
		Path f = DIR.resolve(id + ".bin");
		if (!Files.exists(f)) return null;
		Map<Long, int[]> out = new HashMap<>();
		try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(f), 65536), 65536))) {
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
		String id = current;
		Snapshot snapshot = new Snapshot(new HashMap<>(chunks));
		pending.put(id, snapshot);
		writer.execute(() -> write(id, snapshot));
	}

	public static void flush() {
		saveNow();
		try {
			writer.submit(() -> {
			}).get(15, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (ExecutionException | TimeoutException e) {
			AuroraBoost.LOGGER.warn("Kartendaten nicht fertig gespeichert: {}", e.toString());
		}
	}

	private static void write(String id, Snapshot snapshot) {
		if (pending.get(id) != snapshot) return;
		try {
			Files.createDirectories(DIR);
			Path tmp = DIR.resolve(id + ".tmp");
			try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp), 65536), 65536))) {
				out.writeInt(snapshot.chunks.size());
				for (Map.Entry<Long, int[]> e : snapshot.chunks.entrySet()) {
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
			Files.move(tmp, DIR.resolve(id + ".bin"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			pending.remove(id, snapshot);
		} catch (IOException | RuntimeException e) {
			AuroraBoost.LOGGER.warn("Kartendaten nicht speicherbar: {}", e.toString());
			synchronized (MapStore.class) {
				if (id.equals(current)) dirty = true;
			}
		}
	}
}
