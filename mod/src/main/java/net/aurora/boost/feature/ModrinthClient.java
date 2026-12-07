package net.aurora.boost.feature;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import net.aurora.boost.AuroraBoost;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

public final class ModrinthClient {
	private static final String API = "https://api.modrinth.com/v2";
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();

	public record Hit(String id, String slug, String title, String description, String author, long downloads) {
	}

	public record Version(String id, String projectId, String number, String url, String file, String sha512, List<String> requiredProjects) {
	}

	private ModrinthClient() {
	}

	private static String userAgent() {
		String v = FabricLoader.getInstance().getModContainer(AuroraBoost.MOD_ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
		return "AuroraBoost/" + v + " (Aurora Client)";
	}

	public static String gameVersion() {
		return FabricLoader.getInstance().getModContainer("minecraft").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
	}

	private static String enc(String s) {
		return URLEncoder.encode(s, StandardCharsets.UTF_8);
	}

	private static HttpResponse<String> get(String url) throws IOException, InterruptedException {
		HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20)).header("User-Agent", userAgent()).GET().build();
		return HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
	}

	private static JsonElement json(String url) throws IOException, InterruptedException {
		HttpResponse<String> r = get(url);
		if (r.statusCode() == 404) return null;
		if (r.statusCode() != 200) throw new IOException("HTTP " + r.statusCode());
		return JsonParser.parseString(r.body());
	}

	private static String str(JsonObject o, String k) {
		JsonElement e = o.get(k);
		return e == null || e.isJsonNull() ? "" : e.getAsString();
	}

	public static List<Hit> search(String query) throws IOException, InterruptedException {
		String facets = "[[\"project_type:mod\"],[\"categories:fabric\"],[\"versions:" + gameVersion() + "\"]]";
		JsonElement e = json(API + "/search?limit=20&index=relevance&query=" + enc(query) + "&facets=" + enc(facets));
		List<Hit> out = new ArrayList<>();
		if (e == null) return out;
		for (JsonElement h : e.getAsJsonObject().getAsJsonArray("hits")) {
			JsonObject o = h.getAsJsonObject();
			out.add(new Hit(str(o, "project_id"), str(o, "slug"), str(o, "title"), str(o, "description"), str(o, "author"), o.has("downloads") ? o.get("downloads").getAsLong() : 0));
		}
		return out;
	}

	public static @Nullable Version latest(String projectIdOrSlug) throws IOException, InterruptedException {
		String q = "?loaders=" + enc("[\"fabric\"]") + "&game_versions=" + enc("[\"" + gameVersion() + "\"]");
		JsonElement e = json(API + "/project/" + enc(projectIdOrSlug) + "/version" + q);
		if (e == null || !e.isJsonArray() || e.getAsJsonArray().isEmpty()) return null;
		JsonArray arr = e.getAsJsonArray();
		JsonObject pick = null;
		for (JsonElement v : arr) if ("release".equals(str(v.getAsJsonObject(), "version_type"))) {
			pick = v.getAsJsonObject();
			break;
		}
		if (pick == null) pick = arr.get(0).getAsJsonObject();
		JsonObject file = null;
		for (JsonElement f : pick.getAsJsonArray("files")) if (f.getAsJsonObject().has("primary") && f.getAsJsonObject().get("primary").getAsBoolean()) file = f.getAsJsonObject();
		if (file == null) file = pick.getAsJsonArray("files").get(0).getAsJsonObject();
		List<String> req = new ArrayList<>();
		for (JsonElement d : pick.getAsJsonArray("dependencies")) {
			JsonObject o = d.getAsJsonObject();
			if ("required".equals(str(o, "dependency_type")) && !str(o, "project_id").isEmpty()) req.add(str(o, "project_id"));
		}
		return new Version(str(pick, "id"), str(pick, "project_id"), str(pick, "version_number"), str(file, "url"), str(file, "filename"), str(file.getAsJsonObject("hashes"), "sha512"), req);
	}

	public static Path download(Version v) throws IOException, InterruptedException {
		if (!v.url().startsWith("https://cdn.modrinth.com/")) throw new IOException("Unerwartete Download-Adresse");
		if (!v.file().endsWith(".jar") || v.file().contains("/") || v.file().contains("\\") || v.file().contains("..")) throw new IOException("Unerwarteter Dateiname");
		Path dir = HotLoad.workDir().resolve("dl");
		Files.createDirectories(dir);
		Path part = dir.resolve(v.file() + ".part");
		HttpRequest req = HttpRequest.newBuilder(URI.create(v.url())).timeout(Duration.ofSeconds(120)).header("User-Agent", userAgent()).GET().build();
		HttpResponse<InputStream> r = HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
		if (r.statusCode() != 200) throw new IOException("HTTP " + r.statusCode());
		MessageDigest sha;
		try {
			sha = MessageDigest.getInstance("SHA-512");
		} catch (Exception e) {
			throw new IOException(e);
		}
		long size = 0;
		try (InputStream in = r.body(); var out = Files.newOutputStream(part)) {
			byte[] buf = new byte[65536];
			for (int n; (n = in.read(buf)) > 0;) {
				size += n;
				if (size > 256L * 1024 * 1024) throw new IOException("Datei zu gross");
				sha.update(buf, 0, n);
				out.write(buf, 0, n);
			}
		}
		if (!HexFormat.of().formatHex(sha.digest()).equalsIgnoreCase(v.sha512())) {
			Files.deleteIfExists(part);
			throw new HashMismatch();
		}
		Path dest = dir.resolve(v.file());
		Files.move(part, dest, StandardCopyOption.REPLACE_EXISTING);
		return dest;
	}

	public static final class HashMismatch extends IOException {
		HashMismatch() {
			super("SHA-512");
		}
	}

	public static @Nullable String identify(Path jar) {
		try {
			MessageDigest sha = MessageDigest.getInstance("SHA-512");
			try (InputStream in = Files.newInputStream(jar)) {
				byte[] buf = new byte[65536];
				for (int n; (n = in.read(buf)) > 0;) sha.update(buf, 0, n);
			}
			JsonElement e = json(API + "/version_file/" + HexFormat.of().formatHex(sha.digest()) + "?algorithm=sha512");
			if (e == null) return null;
			JsonObject v = e.getAsJsonObject();
			String title = str(v, "name");
			JsonElement p = json(API + "/project/" + enc(str(v, "project_id")));
			if (p != null) title = str(p.getAsJsonObject(), "title");
			return title + " " + str(v, "version_number");
		} catch (Exception e) {
			return null;
		}
	}
}
