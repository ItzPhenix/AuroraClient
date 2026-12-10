package net.aurora.boost.feature;

import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.compat.Compat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;

public final class QuickRestart {
	private QuickRestart() {
	}

	public static boolean available() {
		return System.getProperty("aurora.authport") != null && System.getProperty("aurora.authkey") != null;
	}

	public static boolean request(Minecraft mc) {
		if (!available()) return false;
		JsonObject body = new JsonObject();
		IntegratedServer srv = mc.getSingleplayerServer();
		if (srv != null) {
			Path dir = srv.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
			body.addProperty("world", dir.getFileName().toString());
		} else if (mc.getCurrentServer() != null) {
			body.addProperty("server", mc.getCurrentServer().ip);
		}
		try {
			HttpRequest req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + System.getProperty("aurora.authport") + "/restart"))
				.timeout(Duration.ofSeconds(5))
				.header("x-aurora-key", System.getProperty("aurora.authkey"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(body.toString()))
				.build();
			HttpResponse<String> res = HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
			if (res.statusCode() != 200) return false;
		} catch (Exception e) {
			AuroraBoost.LOGGER.warn("Neustart ueber den Launcher nicht moeglich: {}", e.toString());
			return false;
		}
		mc.execute(() -> {
			if (mc.level != null) mc.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
			Compat.setScreen(mc, null);
			mc.stop();
		});
		return true;
	}
}
