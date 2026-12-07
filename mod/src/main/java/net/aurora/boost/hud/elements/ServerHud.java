package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class ServerHud extends TextHudElement {
	public ServerHud() {
		super("server", false, HudAnchor.TOP_RIGHT, 4, 98);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		if (mc.level == null || mc.getConnection() == null) {
			if (preview) out.add(new Line("Server", "play.example.net", Theme.CYAN));
			return;
		}
		ServerData server = mc.getCurrentServer();
		String name = mc.isLocalServer() || server == null ? Tr.get("hud.singleplayer") : server.ip;
		out.add(new Line(mc.isLocalServer() ? Tr.get("hud.world") : "Server", name, Theme.CYAN));
		out.add(new Line(Tr.get("hud.players"), String.valueOf(mc.getConnection().getOnlinePlayers().size()), Theme.TEXT));
		out.add(new Line(Tr.get("hud.dimension"), mc.level.dimension().identifier().getPath(), Theme.TEXT));
	}
}
