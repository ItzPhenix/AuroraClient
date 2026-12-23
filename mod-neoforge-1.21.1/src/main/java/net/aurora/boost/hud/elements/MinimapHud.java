package net.aurora.boost.hud.elements;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.compat.AuroraTexture;
import net.aurora.boost.compat.Compat;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.config.HudAnchor;
import net.aurora.boost.feature.ServerRules;
import net.aurora.boost.gui.Fonts;
import net.aurora.boost.hud.HudElement;
import net.aurora.boost.hud.HudManager;
import net.aurora.boost.map.CaveMap;
import net.aurora.boost.map.MapFrame;
import net.aurora.boost.map.MapSampler;
import net.aurora.boost.map.Waypoints;
import net.aurora.boost.social.Social;
import net.aurora.boost.util.Draw;
import net.aurora.boost.util.Glass;
import net.aurora.boost.util.Theme;
import net.aurora.boost.util.Tr;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.aurora.boost.gfx.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

public final class MinimapHud extends HudElement {
	private static final int PAD = 5;
	private static final int LINE = 10;
	private static final int MAX_ICONS = 60;
	private static final int MAX_ITEMS = 40;
	private static final int MAX_DEPTH = 40;
	private static final int HOSTILE = 0xFFE5283A;
	private static final int PASSIVE = 0xFF4ADE80;
	private static final int PET = 0xFFF472B6;
	private static final ResourceLocation CONE = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "minimap_cone");
	private static final int CONE_SIZE = 128;

	private static AuroraTexture cone;
	private final List<String> info = new ArrayList<>();
	private int size;
	private boolean round;
	private boolean rotate;
	private boolean big;
	private double range = -1;
	private double speed;
	private long lastFrame;

	private double px;
	private double py;
	private double pz;
	private double bpp;
	private double cos;
	private double sin;
	private double limit;
	private double dx;
	private double dz;
	private double dist;

	public MinimapHud() {
		super("minimap", true, HudAnchor.TOP_RIGHT, 6, 6);
	}

	@Override
	public boolean prepare(Minecraft mc, boolean preview) {
		AuroraConfig c = AuroraConfig.get();
		size = Math.max(64, Math.min(192, c.minimapSize));
		big = !preview && Compat.screen(mc) == null && AuroraBoost.mapBigKey != null && AuroraBoost.mapBigKey.isDown();
		if (big) {
			double gs = mc.getWindow().getGuiScale();
			double space = Math.min(mc.getWindow().getWidth(), mc.getWindow().getHeight()) / gs * 0.72 / HudManager.scaleOf(this, (int) (mc.getWindow().getWidth() / gs), (int) (mc.getWindow().getHeight() / gs));
			size = Math.max(size, (int) space / 2 * 2);
		}
		round = c.minimapRound;
		rotate = c.minimapRotate;
		info.clear();
		if (mc.level != null && mc.player != null) lines(mc, c);
		else if (preview) {
			if (c.minimapCoords) info.add("128  64  -310");
			if (c.minimapBiome) info.add("Plains");
			if (c.minimapTime || c.minimapLight) info.add("12:00");
		}
		return preview || (mc.level != null && mc.player != null && ServerRules.allowed("minimap"));
	}

	private void lines(Minecraft mc, AuroraConfig c) {
		BlockPos p = mc.player.blockPosition();
		if (c.minimapCoords) info.add(p.getX() + "  " + p.getY() + "  " + p.getZ());
		if (c.minimapPortal) {
			if (mc.level.dimension().equals(Level.OVERWORLD)) info.add("Nether  " + Math.floorDiv(p.getX(), 8) + "  " + Math.floorDiv(p.getZ(), 8));
			else if (mc.level.dimension().equals(Level.NETHER)) info.add(Tr.get("minimap.overworld") + "  " + p.getX() * 8 + "  " + p.getZ() * 8);
		}
		if (c.minimapBiome) info.add(mc.level.getBiome(p).unwrapKey().map(k -> I18n.get(k.location().toLanguageKey("biome"))).orElse("?"));
		String last = "";
		if (c.minimapTime && mc.level.dimension().equals(Level.OVERWORLD)) {
			long minutes = (dayTime(mc) + 6000) % 24000 * 60 / 1000;
			last = String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60);
		}
		if (c.minimapLight) last += (last.isEmpty() ? "" : "   ") + Tr.get("minimap.light") + " " + mc.level.getBrightness(LightLayer.BLOCK, p);
		if (!last.isEmpty()) info.add(last);
	}

	private static long dayTime(Minecraft mc) {
		return Math.floorMod(mc.level.getDayTime(), 24000L);
	}

	@Override
	public int width() {
		return size + PAD * 2;
	}

	@Override
	public int height() {
		return size + PAD * 2 + (info.isEmpty() ? 0 : info.size() * LINE + 3);
	}

	private double zoomed(Minecraft mc, AuroraConfig c) {
		long now = System.nanoTime();
		double dt = lastFrame == 0 ? 0 : Math.min(0.25, (now - lastFrame) / 1e9);
		lastFrame = now;
		Entity body = mc.player.getVehicle() != null ? mc.player.getVehicle() : mc.player;
		double v = Math.min(60, Math.hypot(body.getX() - body.xo, body.getZ() - body.zo) * 20);
		speed += (v - speed) * (1 - Math.exp(-dt * 1.2));
		double target = c.minimapRange;
		if (c.minimapAutoZoom) target *= 1 + Math.max(0, Math.min(1.5, (speed - 8) / 18));
		if (big) target *= Math.max(1.6, Math.sqrt(size / (double) Math.max(64, c.minimapSize)));
		if (range <= 0) range = target;
		range += (target - range) * (1 - Math.exp(-dt * 11));
		if (Math.abs(target - range) < 0.05) range = target;
		return range;
	}

	private boolean place(double x, double z) {
		double rx = (x - px) / bpp, rz = (z - pz) / bpp;
		dx = rx * cos - rz * sin;
		dz = rx * sin + rz * cos;
		dist = round ? Math.sqrt(dx * dx + dz * dz) : Math.max(Math.abs(dx), Math.abs(dz));
		return dist < limit;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Minecraft mc) {
		AuroraConfig c = AuroraConfig.get();
		int half = size / 2;
		int cc = PAD + half;
		int total = size + PAD * 2;
		boolean ok = mc.player != null && mc.level != null;
		double guiPx = mc.getWindow().getGuiScale() * HudManager.currentScale();
		if (!ok) {
			MapFrame.draw(g, mc, 0, 0, total, round, guiPx);
			drawInfo(g, cc, total);
			return;
		}
		float pt = mc.getTimer().getGameTimeDeltaPartialTick(true);
		px = Mth.lerp(pt, mc.player.xo, mc.player.getX());
		py = mc.player.getY();
		pz = Mth.lerp(pt, mc.player.zo, mc.player.getZ());
		double yaw = Math.toRadians(mc.player.getViewYRot(pt));
		double phi = rotate ? Math.PI - yaw : 0;
		cos = Math.cos(phi);
		sin = Math.sin(phi);
		bpp = 2.0 * zoomed(mc, c) / size;
		limit = half - 4;
		MapSampler.compose(mc, px, pz, phi, size, bpp, round, (int) Math.round(size * Glass.scale(g)));
		g.blit(Compat.GUI_TEXTURED, MapSampler.TEXTURE, PAD, PAD, 0, 0, size, size, MapSampler.N, MapSampler.N, MapSampler.N, MapSampler.N, daylight(mc, c));
		double view = phi + yaw + Math.PI;
		if (c.minimapCone) drawCone(g, cc, view, half * 0.62);
		MapFrame.draw(g, mc, 0, 0, total, round, guiPx);

		boolean tab = mc.options.keyPlayerList.isDown();
		if (c.minimapItems && ServerRules.allowed("minimap_items")) drawItems(g, mc, cc);
		if (c.minimapMobs && ServerRules.allowed("minimap_mobs")) drawMobs(g, mc, c, cc, tab || c.minimapIcons == 2);
		if (c.minimapPlayers && ServerRules.allowed("minimap_players")) drawPlayers(g, mc, c, cc, half, tab || c.minimapIcons >= 1);
		if (c.minimapWaypoints) drawWaypoints(g, mc, cc, half);

		Draw.arrow(g, cc, cc, view - Math.PI / 2, 5.5, -3.5, 3.6, 0xFFFFFFFF, 0xFF11131C);
		drawCardinals(g, cc, half, phi, c.minimapCardinals);
		drawInfo(g, cc, total);
	}

	private static int daylight(Minecraft mc, AuroraConfig c) {
		double light = 1;
		if (c.minimapNight && !CaveMap.active() && mc.level.dimension().equals(Level.OVERWORLD)) {
			double day = Math.cos((dayTime(mc) - 6000) / 24000.0 * Math.PI * 2);
			light = 0.56 + 0.44 * Math.max(0, Math.min(1, day * 2.2 + 0.6));
		}
		int a = Math.max(30, Math.min(100, c.minimapOpacity)) * 255 / 100;
		int v = (int) Math.round(255 * light);
		return a << 24 | v << 16 | v << 8 | (int) Math.round(255 * Math.min(1, light * 1.16));
	}

	private static void drawCone(GuiGraphicsExtractor g, int cc, double view, double length) {
		if (cone == null || !cone.live(CONE)) {
			NativeImage img = new NativeImage(CONE_SIZE, CONE_SIZE, true);
			double mid = CONE_SIZE / 2.0;
			for (int y = 0; y < CONE_SIZE; y++) {
				for (int x = 0; x < CONE_SIZE; x++) {
					double ox = x + 0.5 - mid, oy = y + 0.5 - mid;
					double d = Math.hypot(ox, oy) / (mid - 2);
					double off = Math.abs(Math.atan2(ox, -oy));
					double edge = Math.max(0, Math.min(1, (0.62 - off) * d * mid / 1.5 + 0.5));
					double a = d >= 1 ? 0 : edge * (1 - d) * 0.8;
					net.aurora.boost.compat.Img.set(img, x, y, (int) (a * 255) << 24 | 0xFFFFFF);
				}
			}
			cone = AuroraTexture.smooth("aurora_minimap_cone", img);
			cone.upload();
			cone.register(CONE);
		}
		int s = (int) Math.round(length);
		g.pose().pushMatrix();
		g.pose().translate(cc, cc);
		g.pose().rotate((float) view);
		g.blit(Compat.GUI_TEXTURED, CONE, -s, -s, 0, 0, s * 2, s * 2, CONE_SIZE, CONE_SIZE, CONE_SIZE, CONE_SIZE, 0xFF000000 | Theme.lerp(Theme.VIOLET, 0xFFFFFFFF, 0.3F));
		g.pose().popMatrix();
	}

	private void drawItems(GuiGraphicsExtractor g, Minecraft mc, int cc) {
		int n = 0;
		for (Entity en : mc.level.entitiesForRendering()) {
			if (!(en instanceof ItemEntity ie) || !ie.isAlive() || Math.abs(ie.getY() - py) > MAX_DEPTH || !place(ie.getX(), ie.getZ())) continue;
			ItemStack stack = ie.getItem();
			if (stack.isEmpty()) continue;
			at(g, cc + dx, cc + dz);
			item(g, stack, 8);
			g.pose().popMatrix();
			if (++n >= MAX_ITEMS) return;
		}
	}

	private void drawMobs(GuiGraphicsExtractor g, Minecraft mc, AuroraConfig c, int cc, boolean icons) {
		int n = 0;
		for (Entity en : mc.level.entitiesForRendering()) {
			if (!(en instanceof LivingEntity le) || en instanceof Player || en instanceof ArmorStand || !le.isAlive() || le.isInvisible()) continue;
			boolean hostile = en instanceof Enemy;
			boolean pet = en instanceof TamableAnimal t && t.isOwnedBy(mc.player);
			if (!pet && !(hostile ? c.minimapHostile : c.minimapPassive)) continue;
			double dy = le.getY() - py;
			if (Math.abs(dy) > MAX_DEPTH || !place(le.getX(), le.getZ())) continue;
			at(g, cc + dx, cc + dz);
			if (!icons || n >= MAX_ICONS || !drawMobIcon(g, en.getType())) Draw.marker(g, 3, 2, 0xB0000000, depth(pet ? PET : hostile ? HOSTILE : PASSIVE, dy, c.minimapHeights));
			else n++;
			g.pose().popMatrix();
		}
	}

	private static int depth(int color, double dy, boolean on) {
		if (!on || Math.abs(dy) < 5) return color;
		float t = Math.abs(dy) < 14 ? 0.22F : 0.45F;
		return 0xFF000000 | Theme.lerp(color, dy > 0 ? 0xFFFFFFFF : 0xFF101018, t);
	}

	private void drawPlayers(GuiGraphicsExtractor g, Minecraft mc, AuroraConfig c, int cc, int half, boolean heads) {
		Font font = Fonts.hud();
		for (Player pl : mc.level.players()) {
			if (pl == mc.player || pl.isInvisibleTo(mc.player)) continue;
			String name = pl.getName().getString();
			boolean aurora = Social.isAurora(name);
			boolean inside = place(pl.getX(), pl.getZ());
			if (!inside && !aurora) continue;
			int team = pl.getTeamColor() & 0xFFFFFF;
			int col = team != 0xFFFFFF ? 0xFF000000 | team : aurora ? Theme.CYAN : 0xFFE8EAF2;
			double k = inside ? 1 : (half - 6) / dist;
			at(g, cc + dx * k, cc + dz * k);
			if (!(heads && inside && drawPlayerHead(g, mc, pl, col))) Draw.marker(g, inside ? 3 : 2, inside ? 2 : 1, 0xCC000000, col);
			double dy = pl.getY() - py;
			if (inside && c.minimapHeights && Math.abs(dy) >= 5) Draw.arrow(g, 7.5, 0, dy > 0 ? -Math.PI / 2 : Math.PI / 2, 2.2, -1.6, 2, 0xFFFFFFFF, 0xFF000000);
			if (inside && c.minimapNames) small(g, font, name, 0, 6, col);
			g.pose().popMatrix();
		}
	}

	private void drawWaypoints(GuiGraphicsExtractor g, Minecraft mc, int cc, int half) {
		Font font = Fonts.hud();
		for (Waypoints.Waypoint wp : Waypoints.visibleHere(mc)) {
			if (place(wp.x + 0.5, wp.z + 0.5)) {
				at(g, cc + dx, cc + dz);
				if (wp.tracked) Glass.ring(g, -7, -7, 7, 7, 7, 0xFFFFFFFF);
				Draw.marker(g, 5, 4, 0xC0000000, wp.color);
				g.pose().pushMatrix();
				g.pose().scale(0.7F, 0.7F);
				Fonts.mark(g, Waypoints.icon(wp), 0, 0, 0xFF0B1322);
				g.pose().popMatrix();
				g.pose().popMatrix();
				continue;
			}
			double k = (half - 3) / dist;
			double ex = dx * k, ez = dz * k;
			at(g, cc + ex, cc + ez);
			Draw.arrow(g, 0, 0, Math.atan2(dz, dx), 4.5, -2.5, 3.2, wp.color, 0xFF000000);
			g.pose().popMatrix();
			if (!wp.tracked) continue;
			double len = Math.max(1, Math.hypot(ex, ez));
			at(g, cc + ex * (len - 13) / len, cc + ez * (len - 13) / len);
			small(g, font, distance(Math.hypot(wp.x + 0.5 - px, wp.z + 0.5 - pz)), 0, -3, 0xFFFFFFFF);
			g.pose().popMatrix();
		}
	}

	private static String distance(double m) {
		return m < 1000 ? Math.round(m) + "m" : m < 100_000 ? String.format(Locale.ROOT, "%.1fk", m / 1000) : Math.round(m / 1000) + "k";
	}

	private static void small(GuiGraphicsExtractor g, Font font, String s, int x, int y, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(0.75F, 0.75F);
		int w = font.width(s);
		Draw.rounded(g, -w / 2 - 3, -1, w - w / 2 + 3, 9, 0x90080A14);
		g.text(font, s, -w / 2, 0, color, false);
		g.pose().popMatrix();
	}

	private void drawCardinals(GuiGraphicsExtractor g, int cc, int half, double phi, boolean all) {
		Font font = Fonts.hud();
		String[] names = Tr.get("compass").split(",");
		double r = half - 7;
		for (int i = 0; i < 4; i++) {
			if (i > 0 && !all) return;
			double a = phi + i * Math.PI / 2;
			double x = Math.sin(a), y = -Math.cos(a);
			double k = round ? r : r / Math.max(Math.abs(x), Math.abs(y));
			String n = names[i * 2 % names.length];
			at(g, cc + x * k, cc + y * k);
			outlined(g, font, n, -font.width(n) / 2, -4, i == 0 ? 0xFFFF7B7B : 0xFFFFFFFF);
			g.pose().popMatrix();
		}
	}

	private static void outlined(GuiGraphicsExtractor g, Font font, String s, int x, int y, int color) {
		for (int i = 0; i < 4; i++) {
			g.pose().pushMatrix();
			g.pose().translate(i == 0 ? -0.7F : i == 1 ? 0.7F : 0, i == 2 ? -0.7F : i == 3 ? 0.7F : 0);
			g.text(font, s, x, y, 0xD0080A14, false);
			g.pose().popMatrix();
		}
		g.text(font, s, x, y, color, false);
	}

	private void drawInfo(GuiGraphicsExtractor g, int cc, int total) {
		if (info.isEmpty()) return;
		Font font = Fonts.hud();
		int w = 0;
		for (String s : info) w = Math.max(w, font.width(s));
		Draw.rounded(g, cc - w / 2 - 5, total + 1, cc + w - w / 2 + 5, total + 3 + info.size() * LINE, 0x8C080A14);
		for (int i = 0; i < info.size(); i++) {
			String s = info.get(i);
			g.text(font, s, cc - font.width(s) / 2, total + 3 + i * LINE, i == 0 ? 0xFFE8EAF2 : 0xFFB9BED6, true);
		}
	}

	private static void at(GuiGraphicsExtractor g, double x, double y) {
		double s = Glass.scale(g);
		g.pose().pushMatrix();
		g.pose().translate((float) (Math.round(x * s) / s), (float) (Math.round(y * s) / s));
	}

	private static void item(GuiGraphicsExtractor g, ItemStack stack, int px) {
		g.pose().pushMatrix();
		g.pose().translate(-px / 2F, -px / 2F);
		g.pose().scale(px / 16F, px / 16F);
		g.fakeItem(stack, 0, 0);
		g.pose().popMatrix();
	}

	private static boolean drawPlayerHead(GuiGraphicsExtractor g, Minecraft mc, Player pl, int rim) {
		var conn = mc.getConnection();
		var info = conn == null ? null : conn.getPlayerInfo(pl.getUUID());
		if (info == null) return false;
		g.fill(-5, -5, 5, 5, rim);
		net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g.g, info.getSkin().texture(), -4, -4, 8, true, false);
		return true;
	}

	private static boolean drawMobIcon(GuiGraphicsExtractor g, EntityType<?> type) {
		var egg = SpawnEggItem.byId(type);
		if (egg == null) return false;
		item(g, new ItemStack(egg), 9);
		return true;
	}
}
