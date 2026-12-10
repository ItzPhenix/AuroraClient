package net.aurora.boost.feature;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.mixin.UserAccessor;
import net.minecraft.client.Minecraft;

public final class AccountSwitch {
	public record Acc(String id, String name, String uuid) {
	}

	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
	private static volatile List<Acc> accounts = List.of();
	private static volatile String current = "";
	private static volatile String message = "";
	private static volatile boolean busy;

	private AccountSwitch() {
	}

	public static boolean available() {
		return AuthRefresh.available();
	}

	public static List<Acc> accounts() {
		return accounts;
	}

	public static String current() {
		return current;
	}

	public static String message() {
		return message;
	}

	public static boolean busy() {
		return busy;
	}

	public static boolean blockedByServer(Minecraft mc) {
		return mc.level != null && mc.getSingleplayerServer() == null;
	}

	private static HttpRequest.Builder req(String path) {
		return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + System.getProperty("aurora.authport") + path))
			.timeout(Duration.ofSeconds(25))
			.header("X-Aurora-Key", System.getProperty("aurora.authkey"));
	}

	public static void refresh() {
		if (!available()) return;
		HTTP.sendAsync(req("/accounts").GET().build(), HttpResponse.BodyHandlers.ofString()).thenAccept(r -> {
			if (r.statusCode() != 200) return;
			JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
			List<Acc> out = new ArrayList<>();
			JsonArray arr = o.getAsJsonArray("accounts");
			for (JsonElement e : arr) {
				JsonObject a = e.getAsJsonObject();
				out.add(new Acc(a.get("id").getAsString(), a.get("name").getAsString(), a.has("uuid") ? a.get("uuid").getAsString() : ""));
			}
			current = o.has("current") ? o.get("current").getAsString() : "";
			accounts = out;
		}).exceptionally(e -> {
			AuroraBoost.LOGGER.debug("Kontenliste nicht abrufbar: {}", e.toString());
			return null;
		});
	}

	public static void switchTo(Minecraft mc, Acc acc) {
		if (!available() || busy) return;
		if (blockedByServer(mc)) {
			message = "blocked";
			return;
		}
		busy = true;
		message = "";
		JsonObject body = new JsonObject();
		body.addProperty("id", acc.id());
		HTTP.sendAsync(req("/switch").POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.ofString()).thenAccept(r -> {
			if (r.statusCode() != 200) {
				message = "failed";
				busy = false;
				return;
			}
			JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
			String token = o.get("token").getAsString();
			String name = o.get("name").getAsString();
			String uuid = o.get("uuid").getAsString();
			mc.execute(() -> {
				try {
					UserAccessor u = (UserAccessor) mc.getUser();
					u.aurora$setAccessToken(token);
					u.aurora$setName(name);
					u.aurora$setUuid(parse(uuid));
					net.aurora.boost.compat.Compat.rebindSession(mc);
					current = acc.id();
					message = "ok";
					AuroraBoost.LOGGER.info("Konto gewechselt zu {}", name);
					net.aurora.boost.social.Social.restart();
				} catch (RuntimeException | LinkageError e) {
					message = "failed";
					AuroraBoost.LOGGER.warn("Kontowechsel fehlgeschlagen: {}", e.toString());
				} finally {
					busy = false;
				}
			});
		}).exceptionally(e -> {
			message = "failed";
			busy = false;
			AuroraBoost.LOGGER.warn("Kontowechsel fehlgeschlagen: {}", e.toString());
			return null;
		});
	}

	private static UUID parse(String s) {
		if (s.contains("-")) return UUID.fromString(s);
		return UUID.fromString(s.replaceFirst("(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}+)", "$1-$2-$3-$4-$5"));
	}
}
