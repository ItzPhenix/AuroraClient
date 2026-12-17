package net.aurora.boost.gui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.BitSet;
import net.aurora.boost.AuroraBoost;
import net.aurora.boost.config.AuroraConfig;
import net.aurora.boost.util.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import com.mojang.blaze3d.font.GlyphInfo;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

public final class Fonts {
	private static final int[] SCALES = {1, 2, 3, 4, 5, 6, 8};
	private static final int MENU_MODE = 0, HUD_MODE = 1, WORLD_MODE = 2;
	private static final BitSet COVERED = new BitSet();

	private static final Smooth REGULAR = new Smooth("regular", MENU_MODE);
	private static final Smooth BOLD = new Smooth("bold", MENU_MODE);
	private static final Smooth TITLE = new Smooth("title", MENU_MODE);
	private static final Smooth SMALL = new Smooth("small", MENU_MODE);
	private static final Smooth ICON = new Smooth("icon", MENU_MODE);
	private static final Smooth HUD = new Smooth("regular", HUD_MODE);
	private static final Smooth WORLD = new Smooth("regular", WORLD_MODE);
	private static final Smooth MARK = new Smooth("mark", MENU_MODE);
	private static final Smooth WORLD_MARK = new Smooth("mark", WORLD_MODE);
	private static double worldScale = 2;
	static float menuScale = 1F;

	static {
		try (InputStream in = Fonts.class.getResourceAsStream("/assets/aurora_boost/font/clean/coverage.txt")) {
			for (String s : new String(in.readAllBytes(), StandardCharsets.US_ASCII).trim().split(",")) COVERED.set(Integer.parseInt(s, 16));
		} catch (IOException | RuntimeException e) {
			AuroraBoost.LOGGER.warn("Zeichenliste der Clean-Schrift fehlt: {}", e.toString());
		}
	}

	private Fonts() {
	}

	private static Font vanilla() {
		return Minecraft.getInstance().font;
	}

	public static Font ui() {
		return Theme.clean ? REGULAR : vanilla();
	}

	public static Font bold() {
		return Theme.clean ? BOLD : vanilla();
	}

	public static Font title() {
		return Theme.clean ? TITLE : vanilla();
	}

	public static Font small() {
		return Theme.clean ? SMALL : vanilla();
	}

	public static Font hud() {
		return Theme.clean ? HUD : vanilla();
	}

	public static Font world(int n) {
		worldScale = n;
		return Theme.clean ? WORLD : vanilla();
	}

	public static void icon(net.aurora.boost.gfx.GuiGraphicsExtractor g, String icon, float cx, float cy, int color) {
		centered(g, ICON, icon, cx - 6, cy - 1, color);
	}

	public static void mark(net.aurora.boost.gfx.GuiGraphicsExtractor g, String icon, float cx, float cy, int color) {
		centered(g, MARK, icon, cx - 5, cy - 2, color);
	}

	public static void worldMark(net.aurora.boost.gfx.GuiGraphicsExtractor g, int n, String icon, float cx, float cy, int color) {
		worldScale = n;
		centered(g, WORLD_MARK, icon, cx - 5, cy - 2, color);
	}

	private static void centered(net.aurora.boost.gfx.GuiGraphicsExtractor g, Font font, String icon, float x, float y, int color) {
		float s = (float) net.aurora.boost.util.Glass.scale(g);
		g.pose().pushMatrix();
		g.pose().translate(Math.round(x * s) / s, Math.round(y * s) / s);
		g.text(font, icon, 0, 0, color, false);
		g.pose().popMatrix();
	}

	public enum Icon {
		GAUGE, HUD, SPARKLES, MAP, CROSSHAIR, SHIRT, PUZZLE, USERS, INFO, SEARCH, CLOSE, CHECK, LEFT, RIGHT, PALETTE, TRIANGLE, MOON, ZAP,
		PIN, HOUSE, SKULL, STAR, FLAG, PICKAXE, SWORDS, GEM, CASTLE, TREE, HEART, ANCHOR, FLAME, BOX,
		EYE, EYE_OFF, TRASH, PENCIL, COPY, NAVIGATION, PLUS;

		public final String text = String.valueOf((char) (0xE200 + ordinal()));
	}

	private static double hudScale() {
		return net.aurora.boost.hud.HudManager.currentScale();
	}

	private static final class Smooth extends Font {
		private final int mode;

		Smooth(String face, int mode) {
			super(new Getter(face, mode), false);
			this.mode = mode;
		}

		private boolean shadow(boolean wanted) {
			return mode == HUD_MODE && wanted && AuroraConfig.get().hudBackgroundOpacity < 20;
		}

		@Override
		public int drawInBatch(String text, float x, float y, int color, boolean shadow, org.joml.Matrix4f pose, net.minecraft.client.renderer.MultiBufferSource buffer, Font.DisplayMode display, int background, int light) {
			return super.drawInBatch(text, x, y, color, shadow(shadow), pose, buffer, display, background, light);
		}

		@Override
		public int drawInBatch(net.minecraft.network.chat.Component text, float x, float y, int color, boolean shadow, org.joml.Matrix4f pose, net.minecraft.client.renderer.MultiBufferSource buffer, Font.DisplayMode display, int background, int light) {
			return super.drawInBatch(text, x, y, color, shadow(shadow), pose, buffer, display, background, light);
		}

		@Override
		public int drawInBatch(FormattedCharSequence text, float x, float y, int color, boolean shadow, org.joml.Matrix4f pose, net.minecraft.client.renderer.MultiBufferSource buffer, Font.DisplayMode display, int background, int light) {
			return super.drawInBatch(text, x, y, color, shadow(shadow), pose, buffer, display, background, light);
		}
	}

	private static final class Getter implements java.util.function.Function<ResourceLocation, FontSet> {
		private final SmoothSet set;

		Getter(String face, int mode) {
			this.set = new SmoothSet(face, mode);
		}

		@Override
		public FontSet apply(ResourceLocation id) {
			return Style.DEFAULT_FONT.equals(id) ? set : vanilla().getFontSet(id);
		}
	}

	private static final class SmoothSet extends FontSet {
		private final ResourceLocation[] byScale = new ResourceLocation[SCALES.length];
		private final int mode;

		SmoothSet(String face, int mode) {
			super(Minecraft.getInstance().getTextureManager(), Style.DEFAULT_FONT);
			this.mode = mode;
			for (int i = 0; i < SCALES.length; i++) byScale[i] = ResourceLocation.fromNamespaceAndPath(AuroraBoost.MOD_ID, "clean/" + face + "_" + SCALES[i]);
		}

		private ResourceLocation current() {
			double s = mode == WORLD_MODE ? worldScale : Minecraft.getInstance().getWindow().getGuiScale() * (mode == HUD_MODE ? hudScale() : mode == MENU_MODE ? menuScale : 1);
			double slack = mode == MENU_MODE && menuScale < 1F ? 0.01 : 0.4;
			for (int i = 0; i < SCALES.length; i++) if (SCALES[i] >= s - slack) return byScale[i];
			return byScale[SCALES.length - 1];
		}

		private FontSet pick(int codepoint) {
			return vanilla().getFontSet(COVERED.get(codepoint) ? current() : Style.DEFAULT_FONT);
		}

		@Override
		public GlyphInfo getGlyphInfo(int codepoint, boolean filterFishy) {
			return pick(codepoint).getGlyphInfo(codepoint, filterFishy);
		}

		@Override
		public BakedGlyph getGlyph(int codepoint) {
			return pick(codepoint).getGlyph(codepoint);
		}

		@Override
		public BakedGlyph getRandomGlyph(GlyphInfo info) {
			return vanilla().getFontSet(Style.DEFAULT_FONT).getRandomGlyph(info);
		}

		@Override
		public BakedGlyph whiteGlyph() {
			return vanilla().getFontSet(Style.DEFAULT_FONT).whiteGlyph();
		}
	}
}
