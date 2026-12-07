package net.aurora.boost.gfx;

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
	private final Pose pose;

	public GuiGraphicsExtractor(GuiGraphics g) {
		this.g = g;
		this.pose = new Pose(g.pose());
	}

	public static final class Pose {
		private final PoseStack stack;

		Pose(PoseStack stack) {
			this.stack = stack;
		}

		public void pushMatrix() {
			stack.pushPose();
		}

		public void popMatrix() {
			stack.popPose();
		}

		public void translate(float x, float y) {
			stack.translate(x, y, 0);
		}

		public void scale(float x, float y) {
			stack.scale(x, y, 1);
		}
	}

	public Pose pose() {
		return pose;
	}

	public void fill(int x0, int y0, int x1, int y1, int color) {
		g.fill(x0, y0, x1, y1, color);
	}

	public void fillGradient(int x0, int y0, int x1, int y1, int c0, int c1) {
		g.fillGradient(x0, y0, x1, y1, c0, c1);
	}

	public void text(Font font, String s, int x, int y, int color) {
		g.drawString(font, s, x, y, color, false);
	}

	public void text(Font font, String s, int x, int y, int color, boolean shadow) {
		g.drawString(font, s, x, y, color, shadow);
	}

	public void text(Font font, Component c, int x, int y, int color, boolean shadow) {
		g.drawString(font, c, x, y, color, shadow);
	}

	public void text(Font font, FormattedCharSequence c, int x, int y, int color, boolean shadow) {
		g.drawString(font, c, x, y, color, shadow);
	}

	public void centeredText(Font font, String s, int cx, int y, int color) {
		g.drawCenteredString(font, s, cx, y, color);
	}

	public void centeredText(Font font, Component c, int cx, int y, int color) {
		g.drawCenteredString(font, c, cx, y, color);
	}

	public int guiWidth() {
		return Minecraft.getInstance().getWindow().getGuiScaledWidth();
	}

	public int guiHeight() {
		return Minecraft.getInstance().getWindow().getGuiScaledHeight();
	}

	public void fakeItem(ItemStack stack, int x, int y) {
		g.renderFakeItem(stack, x, y);
	}

	public void item(ItemStack stack, int x, int y) {
		g.renderItem(stack, x, y);
	}

	public void enableScissor(int x0, int y0, int x1, int y1) {
		g.enableScissor(x0, y0, x1, y1);
	}

	public void disableScissor() {
		g.disableScissor();
	}

	public void blit(ResourceLocation tex, int x, int y, float u, float v, int w, int h, int uw, int vh, int tw, int th) {
		g.blit(tex, x, y, w, h, u, v, uw, vh, tw, th);
	}

	public void setTooltipForNextFrame(Font font, List<FormattedCharSequence> lines, int x, int y) {
		g.renderTooltip(font, lines, x, y);
	}
}
