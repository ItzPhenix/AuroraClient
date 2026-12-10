package net.aurora.boost.gui;

import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.input.MouseButtonEvent;

public class AuroraPauseScreen extends net.aurora.boost.compat.CompatPauseScreen {
	private final MediaCard media = new MediaCard();
	private MenuChrome.Layout layout;
	private boolean dirty = true;
	private boolean hidHud;
	private net.minecraft.client.gui.components.PlayerSkinWidget skin;

	public AuroraPauseScreen() {
		super(true);
	}

	@Override
	protected void init() {
		super.init();
		for (GuiEventListener e : children()) if (e instanceof StringWidget s) net.aurora.boost.compat.Compat.setVisible(s, false);
		Minecraft mc = Minecraft.getInstance();
		if (net.aurora.boost.config.AuroraConfig.get().auroraMenuSkin) {
			java.util.function.Supplier<net.minecraft.world.entity.player.PlayerSkin> base = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
			String name = mc.getUser().getName();
			skin = addRenderableWidget(new net.minecraft.client.gui.components.PlayerSkinWidget(60, 100, mc.getEntityModels(), () -> net.aurora.boost.skin.LocalSkin.apply(base.get(), name)));
		} else skin = null;
		dirty = true;
		if (!net.aurora.boost.compat.Compat.hudHidden(mc)) {
			net.aurora.boost.compat.Compat.hideHud(mc);
			hidHud = net.aurora.boost.compat.Compat.hudHidden(mc);
		}
	}

	@Override
	public void removed() {
		super.removed();
		if (hidHud) {
			net.aurora.boost.compat.Compat.showHud(Minecraft.getInstance());
			hidHud = false;
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		int sw = Math.max(180, (int) (width * 0.5F));
		for (int i = 0; i < 12; i++) g.fill(0, 0, sw - i * sw / 13, height, 0x0A040610);
		g.fillGradient(0, 0, width, height / 4, 0x38040610, 0x00040610);
		g.fillGradient(0, height * 2 / 3, width, height, 0x00040610, 0x58040610);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (dirty) {
			layout = MenuChrome.layout(this, 34, true, 0.5F);
			dirty = false;
		}
		Minecraft mc = Minecraft.getInstance();
		String sub;
		if (mc.getSingleplayerServer() != null) sub = mc.getSingleplayerServer().getWorldData().getLevelName();
		else if (mc.getCurrentServer() != null) sub = mc.getCurrentServer().name;
		else sub = "";
		MenuChrome.panel(g, layout, Tr.get("menu.paused"), sub);
		int free = width - 8 - (layout.x() + layout.w() + 10);
		boolean showMedia = free >= 170 && media.active();
		if (skin != null) placeSkin(g, mc, showMedia);
		for (Renderable r : ((net.aurora.boost.mixin.ScreenAccessor) this).aurora$renderables()) net.aurora.boost.compat.Compat.render(r, g, mouseX, mouseY, a);
		if (free >= 170) {
			int mw = Math.min(MediaCard.W, free);
			media.draw(g, width - mw - (free > MediaCard.W + 6 ? 14 : 8), height - MediaCard.H - (height < 330 ? 8 : 14), mw, mouseX, mouseY);
		} else media.hide();
	}

	private void placeSkin(GuiGraphicsExtractor g, Minecraft mc, boolean showMedia) {
		int rx0 = layout.x() + layout.w() + 10;
		int rx1 = width - 8;
		int top = 8 + 22;
		int low = showMedia ? height - MediaCard.H - (height < 330 ? 8 : 14) - 8 : height - 12;
		int availW = rx1 - rx0;
		int availH = low - top;
		int sh = Math.min(Math.max(90, Math.min(240, (int) (height * 0.56))), Math.min(availH, (int) (availW / 0.6F)));
		if (sh < 60) {
			net.aurora.boost.compat.Compat.setVisible(skin, false);
			return;
		}
		net.aurora.boost.compat.Compat.setVisible(skin, true);
		int sw = Math.round(sh * 0.6F);
		skin.setWidth(sw);
		skin.setHeight(sh);
		int cx = rx0 + availW / 2;
		skin.setX(cx - sw / 2);
		int sy = Math.max(top, Math.min(low - sh, height / 2 - sh / 2 - 4));
		skin.setY(sy);
		int fy = sy + sh;
		for (int i = 0; i < 5; i++) {
			int rw = sw / 2 - i * sw / 14;
			g.fill(cx - rw, fy - 2 - i / 2, cx + rw, fy + 1 + i / 2, 0x16000000);
		}
		String n = mc.getUser().getName();
		var f = Fonts.bold();
		int nw = f.width(n) + 16;
		int ny = sy - 22;
		Glass.tile(g, cx - nw / 2F, ny, cx + nw / 2F, ny + 16, 8, 0x700B1020, 0.6F);
		g.text(f, n, cx - f.width(n) / 2, ny + 4, Theme.TEXT, false);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (media.click(event.x(), event.y())) return true;
		return super.mouseClicked(event, doubleClick);
	}
}
