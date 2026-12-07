package net.aurora.boost.feature;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.mixin.UserAccessor;
import net.minecraft.client.Minecraft;

public final class AuthRefresh {
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();

	private AuthRefresh() {
	}

	public static boolean available() {
		return System.getProperty("aurora.authport") != null && System.getProperty("aurora.authkey") != null;
	}

	public static CompletableFuture<Boolean> refresh(Minecraft mc) {
		if (!available()) return CompletableFuture.completedFuture(false);
		HttpRequest req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + System.getProperty("aurora.authport") + "/refresh"))
			.timeout(Duration.ofSeconds(25))
			.header("X-Aurora-Key", System.getProperty("aurora.authkey"))
			.POST(HttpRequest.BodyPublishers.noBody()).build();
		return HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
			if (r.statusCode() != 200) {
				AuroraBoost.LOGGER.warn("Sitzung erneuern: Launcher antwortete {}: {}", r.statusCode(), r.body());
				return false;
			}
			JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
			String token = o.get("token").getAsString();
			if (token.isBlank()) return false;
			((UserAccessor) mc.getUser()).aurora$setAccessToken(token);
			AuroraBoost.LOGGER.info("Sitzung erneuert (neues Token vom Launcher)");
			return true;
		}).exceptionally(e -> {
			AuroraBoost.LOGGER.warn("Sitzung erneuern fehlgeschlagen: {}", e.toString());
			return false;
		});
	}
}
