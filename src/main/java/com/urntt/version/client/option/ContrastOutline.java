package com.urntt.version.client.option;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.opengl.GL11;

/** {@link NewerOption#CONTRAST_OUTLINE}: draws the outline of a block twice, a bright line over a wider black one. */
public final class ContrastOutline {
	private static final float BORDER = 7.0F;
	/** The line is this wide up to a window of {@link #WIDTH} pixels, and grows with wider ones. */
	private static final float LINE = 2.5F;
	private static final float WIDTH = 1920.0F;
	private static final float RED = 87.0F / 255.0F;
	private static final float BLUE = 225.0F / 255.0F;

	private ContrastOutline() {
	}

	/** Runs {@code outline}, which draws the lines, as the option says. */
	public static void draw(final Runnable outline) {
		if (NewerOption.CONTRAST_OUTLINE.isOn()) {
			GlStateManager.color(0.0F, 0.0F, 0.0F, 1.0F);
			GL11.glLineWidth(BORDER);
			outline.run();
			GlStateManager.color(RED, 1.0F, BLUE, 1.0F);
			GL11.glLineWidth(Math.max(LINE, Minecraft.getMinecraft().displayWidth / WIDTH * LINE));
		}
		outline.run();
	}
}
