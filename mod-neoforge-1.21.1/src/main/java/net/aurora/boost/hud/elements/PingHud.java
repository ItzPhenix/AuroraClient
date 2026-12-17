package net.aurora.boost.hud.elements;

import java.util.List;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.hud.TextHudElement;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class PingHud extends TextHudElement {
	public PingHud() {
		super("ping", false, HudAnchor.TOP_LEFT, 4, 23);
	}

	@Override
	protected void lines(Minecraft mc, List<Line> out, boolean preview) {
		if (mc.player == null || mc.getConnection() == null) {
			if (preview) out.add(new Line("Ping", "42 ms", Theme.GOOD));
			return;
		}
		if (mc.isLocalServer()) {
			out.add(new Line("Ping", Tr.get("hud.local"), Theme.GOOD));
			return;
		}
		PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
		int ms = info != null ? info.getLatency() : 0;
		int color = ms < 80 ? Theme.GOOD : ms < 180 ? Theme.WARN : Theme.BAD;
		out.add(new Line("Ping", ms + " ms", color));
	}
}
