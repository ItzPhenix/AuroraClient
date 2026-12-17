package net.aurora.boost.feature;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipFile;
import net.aurora.boost.util.Tr;
import org.jetbrains.annotations.Nullable;

public final class HotLoadFlow {
	public record Plan(List<HotLoad.Report> batch, String source, boolean modrinth, List<Path> downloads) {
		public HotLoad.Verdict verdict() {
			HotLoad.Verdict v = HotLoad.Verdict.OK;
			for (HotLoad.Report r : batch) if (r.total().ordinal() > v.ordinal()) v = r.total();
			return v;
		}

		public HotLoad.Report main() {
			return batch.get(batch.size() - 1);
		}

		public void discard() {
			for (Path p : downloads) {
				try {
					Files.deleteIfExists(p);
				} catch (IOException ignored) {
				}
			}
		}
	}

	public static final class UserError extends Exception {
		public UserError(String msg) {
			super(msg);
		}
	}

	public interface Progress {
		void step(String text);
	}

	private HotLoadFlow() {
	}

	public static Plan fromModrinth(String projectId, String title, Progress p) throws Exception {
		p.step(Tr.get("hot.busy.fetch", title));
		ModrinthClient.Version v = ModrinthClient.latest(projectId);
		if (v == null) throw new UserError(Tr.get("hot.err.noversion", ModrinthClient.gameVersion()));
		Path jar = download(v);
		List<Path> files = new ArrayList<>(List.of(jar));
		List<Path> dl = new ArrayList<>(files);
		Set<String> tried = new HashSet<>(Set.of(v.projectId()));
		return resolve(files, dl, new ArrayList<>(v.requiredProjects()), tried, p, Tr.get("hot.src.modrinth"), true);
	}

	public static Plan fromFile(Path jar, Progress p) throws Exception {
		if (!jar.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) throw new UserError(Tr.get("hot.err.notjar"));
		p.step(Tr.get("hot.busy.check", jar.getFileName().toString()));
		String known = ModrinthClient.identify(jar);
		String source = known != null ? Tr.get("hot.src.known", known) : Tr.get("hot.src.unknown");
		return resolve(new ArrayList<>(List.of(jar)), new ArrayList<>(), new ArrayList<>(), new HashSet<>(), p, source, false);
	}

	private static Path download(ModrinthClient.Version v) throws Exception {
		try {
			return ModrinthClient.download(v);
		} catch (ModrinthClient.HashMismatch e) {
			throw new UserError(Tr.get("hot.err.hash"));
		}
	}

	private static Plan resolve(List<Path> files, List<Path> dl, List<String> pendingProjects, Set<String> tried, Progress p, String source, boolean modrinth) throws Exception {
		List<HotLoad.Report> reps = List.of();
		for (int round = 0; round < 5; round++) {
			p.step(Tr.get("hot.busy.check", files.get(files.size() - 1).getFileName().toString()));
			reps = HotLoad.analyzeAll(files);
			Set<String> missing = new LinkedHashSet<>();
			for (HotLoad.Report r : reps) collectMissing(r, missing);
			if (missing.isEmpty()) break;
			boolean added = false;
			for (String proj : new ArrayList<>(pendingProjects)) {
				pendingProjects.remove(proj);
				if (!tried.add(proj)) continue;
				added |= tryDependency(proj, missing, files, dl, pendingProjects, p);
			}
			for (String id : missing) {
				if (!tried.add("id:" + id)) continue;
				added |= tryDependency(id, missing, files, dl, pendingProjects, p);
			}
			if (!added) break;
		}
		return new Plan(HotLoad.order(reps), source, modrinth, dl);
	}

	private static boolean tryDependency(String project, Set<String> missing, List<Path> files, List<Path> dl, List<String> pending, Progress p) {
		try {
			ModrinthClient.Version dv = ModrinthClient.latest(project);
			if (dv == null) return false;
			p.step(Tr.get("hot.busy.deps", dv.file()));
			Path dj = ModrinthClient.download(dv);
			String id = peekId(dj);
			if (id != null && missing.contains(id)) {
				files.add(0, dj);
				dl.add(dj);
				pending.addAll(dv.requiredProjects());
				return true;
			}
			Files.deleteIfExists(dj);
		} catch (Exception ignored) {
		}
		return false;
	}

	private static void collectMissing(HotLoad.Report r, Set<String> out) {
		out.addAll(r.missing);
		for (HotLoad.Report n : r.nested) collectMissing(n, out);
	}

	static @Nullable String peekId(Path jar) {
		try (ZipFile z = new ZipFile(jar.toFile())) {
			var e = z.getEntry("fabric.mod.json");
			if (e == null) return null;
			try (InputStream in = z.getInputStream(e)) {
				return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject().get("id").getAsString();
			}
		} catch (Exception e) {
			return null;
		}
	}
}
