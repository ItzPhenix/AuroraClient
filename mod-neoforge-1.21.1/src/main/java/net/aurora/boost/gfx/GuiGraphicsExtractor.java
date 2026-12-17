package net.aurora.boost.gfx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

public final class GuiGraphicsExtractor {
	public final GuiGraphics g;
	private final Pose pose = new Pose();

	public GuiGraphicsExtractor(GuiGraphics g) {
		this.g = g;
	}

	public final class Pose {
		public void pushMatrix() {
			g.pose().pushPose();
		}

		public void popMatrix() {
			g.pose().popPose();
		}

		public void translate(float x, float y) {
			g.pose().translate(x, y, 0);
		}

		public void scale(float x, float y) {
			g.pose().scale(x, y, 1);
		}

		public void rotate(float rad) {
			g.pose().mulPose(com.mojang.math.Axis.ZP.rotation(rad));
		}

		public float m00() {
			return g.pose().last().pose().m00();
		}

		public float m01() {
			return g.pose().last().pose().m01();
		}

		public float m10() {
			return g.pose().last().pose().m10();
		}

		public float m11() {
			return g.pose().last().pose().m11();
		}

		public float m20() {
			return g.pose().last().pose().m30();
		}

		public float m21() {
			return g.pose().last().pose().m31();
		}

		public PoseStack stack() {
			return g.pose();
		}
	}

	public Pose pose() {
		return pose;
	}

	public GuiGraphics raw() {
		return g;
	}

	public void fill(int x0, int y0, int x1, int y1, int color) {
		g.fill(x0, y0, x1, y1, color);
	}

	public void fillGradient(int x0, int y0, int x1, int y1, int c0, int c1) {
		g.fillGradient(x0, y0, x1, y1, c0, c1);
	}

	public void horizontalLine(int x0, int x1, int y, int color) {
		g.hLine(x0, x1, y, color);
	}

	public void verticalLine(int x, int y0, int y1, int color) {
		g.vLine(x, y0, y1, color);
	}

	public void outline(int x, int y, int w, int h, int color) {
		g.renderOutline(x, y, w, h, color);
	}

	public void text(Font font, String s, int x, int y, int color) {
		g.drawString(font, s, x, y, color, false);
	}

	public void text(Font font, String s, int x, int y, int color, boolean shadow) {
		g.drawString(font, s, x, y, color, shadow);
	}

	public void text(Font font, Component c, int x, int y, int color) {
		g.drawString(font, c, x, y, color, false);
	}

	public void text(Font font, Component c, int x, int y, int color, boolean shadow) {
		g.drawString(font, c, x, y, color, shadow);
	}

	public void text(Font font, FormattedCharSequence c, int x, int y, int color) {
		g.drawString(font, c, x, y, color, false);
	}

	public void text(Font font, FormattedCharSequence c, int x, int y, int color, boolean shadow) {
		g.drawString(font, c, x, y, color, shadow);
	}

	public void centeredText(Font font, String s, int cx, int y, int color) {
		g.drawString(font, s, cx - font.width(s) / 2, y, color, false);
	}

	public void centeredText(Font font, Component c, int cx, int y, int color) {
		g.drawCenteredString(font, c, cx, y, color);
	}

	public void textWithWordWrap(Font font, net.minecraft.network.chat.FormattedText t, int x, int y, int w, int color) {
		g.drawWordWrap(font, t, x, y, w, color);
	}

	public int guiWidth() {
		return g.guiWidth();
	}

	public int guiHeight() {
		return g.guiHeight();
	}

	public void fakeItem(ItemStack stack, int x, int y) {
		g.renderFakeItem(stack, x, y);
	}

	public void item(ItemStack stack, int x, int y) {
		g.renderItem(stack, x, y);
	}

	public void itemDecorations(Font font, ItemStack stack, int x, int y) {
		g.renderItemDecorations(font, stack, x, y);
	}

	public void enableScissor(int x0, int y0, int x1, int y1) {
		org.joml.Matrix4f m = g.pose().last().pose();
		org.joml.Vector3f a = m.transformPosition(x0, y0, 0F, new org.joml.Vector3f());
		org.joml.Vector3f b = m.transformPosition(x1, y1, 0F, new org.joml.Vector3f());
		g.enableScissor((int) Math.floor(Math.min(a.x, b.x)), (int) Math.floor(Math.min(a.y, b.y)), (int) Math.ceil(Math.max(a.x, b.x)), (int) Math.ceil(Math.max(a.y, b.y)));
	}

	public void disableScissor() {
		g.disableScissor();
	}

	public void nextStratum() {
	}

	public void blurBeforeThisStratum() {
		Minecraft.getInstance().gameRenderer.processBlurEffect(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
		Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
	}

	public void blit(Pipe pipe, ResourceLocation tex, int x, int y, float u, float v, int w, int h, int regionW, int regionH, int texW, int texH) {
		blit(pipe, tex, x, y, u, v, w, h, regionW, regionH, texW, texH, 0xFFFFFFFF);
	}

	public void blit(Pipe pipe, ResourceLocation tex, int x, int y, float u, float v, int w, int h, int regionW, int regionH, int texW, int texH, int color) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		float a = (color >>> 24 & 0xFF) / 255F, r = (color >> 16 & 0xFF) / 255F, gg = (color >> 8 & 0xFF) / 255F, b = (color & 0xFF) / 255F;
		g.setColor(r, gg, b, a);
		if (pipe != null && pipe.flipV) {
			g.pose().pushPose();
			g.pose().translate(0, y + h, 0);
			g.pose().scale(1, -1, 1);
			g.blit(tex, x, 0, w, h, u, v, regionW, regionH, texW, texH);
			g.pose().popPose();
		} else {
			g.blit(tex, x, y, w, h, u, v, regionW, regionH, texW, texH);
		}
		g.setColor(1F, 1F, 1F, 1F);
		RenderSystem.disableBlend();
	}

	public void blitSprite(Pipe pipe, ResourceLocation sprite, int x, int y, int w, int h) {
		RenderSystem.enableBlend();
		g.blitSprite(sprite, x, y, w, h);
		RenderSystem.disableBlend();
	}

	public void blitSprite(Pipe pipe, net.minecraft.client.renderer.texture.TextureAtlasSprite sprite, int x, int y, int w, int h) {
		RenderSystem.enableBlend();
		g.blit(x, y, 0, w, h, sprite);
		RenderSystem.disableBlend();
	}

	public void setTooltipForNextFrame(Font font, List<FormattedCharSequence> lines, int x, int y) {
		g.renderTooltip(font, lines, x, y);
	}

	public void setTooltipForNextFrame(Font font, Component c, int x, int y) {
		g.renderTooltip(font, c, x, y);
	}
}
