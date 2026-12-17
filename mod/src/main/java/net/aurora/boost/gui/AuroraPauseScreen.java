package net.aurora.boost.gui;

import net.aurora.boost.util.LiquidGlass;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.MouseButtonEvent;

public class AuroraPauseScreen extends net.aurora.boost.compat.CompatPauseScreen {
	private final MediaCard media = new MediaCard();
	private MenuChrome.Layout layout;
	private boolean dirty = true;
	private boolean hidHud;
	private MenuAvatar avatar;

	public AuroraPauseScreen() {
		super(true);
	}

	@Override
	protected void init() {
		super.init();
		for (GuiEventListener e : children()) if (e instanceof StringWidget s) net.aurora.boost.compat.Compat.setVisible(s, false);
		Minecraft mc = Minecraft.getInstance();
		avatar = net.aurora.boost.config.AuroraConfig.get().auroraMenuSkin ? new MenuAvatar() : null;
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
		int sw = width / 2 + 40;
		for (int i = 0; i < 10; i++) g.fill(0, 0, sw - i * sw / 11, height, 0x09040610);
		g.fillGradient(0, 0, width, height / 4, 0x30040610, 0x00040610);
		g.fillGradient(0, height * 2 / 3, width, height, 0x00040610, 0x50040610);
		LiquidGlass.capture(g);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
		if (dirty) {
			layout = MenuChrome.layout(this);
			dirty = false;
		}
		Minecraft mc = Minecraft.getInstance();
		String sub;
		if (mc.getSingleplayerServer() != null) sub = mc.getSingleplayerServer().getWorldData().getLevelName();
		else if (mc.getCurrentServer() != null) sub = mc.getCurrentServer().name;
		else sub = "";
		MenuChrome.panel(g, layout, Tr.get("menu.paused"), sub);
		int rx0 = width / 2 + 4, rx1 = width - 8;
		int free = rx1 - rx0;
		boolean showMedia = free >= 160 && media.active();
		int mw = Math.min(MediaCard.W - 32, free);
		int my0 = height - MediaCard.H - (height < 330 ? 10 : 16);
		if (avatar != null) AuroraTitleScreen.avatarBlock(g, mc, avatar, rx0, 10, rx1, showMedia ? my0 - 6 : height - 10, mouseX, mouseY);
		for (Renderable r : ((net.aurora.boost.mixin.ScreenAccessor) this).aurora$renderables()) net.aurora.boost.compat.Compat.render(r, g, mouseX, mouseY, a);
		if (showMedia) media.draw(g, rx1 - mw, my0, mw, mouseX, mouseY);
		else media.hide();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (media.click(event.x(), event.y())) return true;
		return super.mouseClicked(event, doubleClick);
	}
}
