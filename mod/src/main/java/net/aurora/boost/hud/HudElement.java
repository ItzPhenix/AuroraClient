package net.aurora.boost.hud;

import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class HudElement {
	public final String id;
	private final boolean defaultEnabled;
	private final HudAnchor defaultAnchor;
	private final int defaultX;
	private final int defaultY;

	protected HudElement(String id, boolean defaultEnabled, HudAnchor anchor, int x, int y) {
		this.id = id;
		this.defaultEnabled = defaultEnabled;
		this.defaultAnchor = anchor;
		this.defaultX = x;
		this.defaultY = y;
	}

	public AuroraConfig.HudElementConfig config() {
		return AuroraConfig.get().hud(id, defaultEnabled, defaultAnchor, defaultX, defaultY);
	}

	public void resetPosition() {
		AuroraConfig.HudElementConfig c = config();
		c.anchor = defaultAnchor;
		c.x = defaultX;
		c.y = defaultY;
	}

	public String nameKey() {
		return "hud." + id;
	}

	public boolean globalScale() {
		return true;
	}

	public abstract boolean prepare(Minecraft mc, boolean preview);

	public abstract int width();

	public abstract int height();

	public abstract void render(GuiGraphicsExtractor g, Minecraft mc);
}
