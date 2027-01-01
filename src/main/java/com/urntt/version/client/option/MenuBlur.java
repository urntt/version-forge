package com.urntt.version.client.option;

import com.urntt.version.client.gl.GlPrograms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiCommandBlock;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiEditSign;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Framebuffer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

/**
 * {@link NewerOption#MENU_BLUR}: blurs the world behind menus like 26.4.1 ({@code Screen.extractBlurredBackground},
 * {@code blur.json}), which gives each pixel the average of those around it, three times from side to side and up and down.
 */
public final class MenuBlur {
	private static final int TIMES = 3;
	private static final String VERTEX = "#version 120\n"
			+ "varying vec2 place;\n"
			+ "void main() {\n"
			+ "	gl_Position = gl_Vertex;\n"
			+ "	place = gl_Vertex.xy * 0.5 + 0.5;\n"
			+ "}\n";
	/** Between two pixels, OpenGL mixes both, so half as many samples are enough; the last one counts half. */
	private static final String FRAGMENT = "#version 120\n"
			+ "uniform sampler2D picture;\n"
			+ "uniform vec2 pixel;\n"
			+ "uniform float radius;\n"
			+ "varying vec2 place;\n"
			+ "void main() {\n"
			+ "	vec3 sum = texture2D(picture, place + pixel * radius).rgb * 0.5;\n"
			+ "	for (float away = 0.5 - radius; away <= radius; away += 2.0) {\n"
			+ "		sum += texture2D(picture, place + pixel * away).rgb;\n"
			+ "	}\n"
			+ "	gl_FragColor = vec4(sum / (radius + 0.5), 1.0);\n"
			+ "}\n";

	private int program;
	private int pixelPlace;
	private int radiusPlace;
	private Framebuffer other;
	private boolean isBroken;
	private boolean isDone;

	@SubscribeEvent
	public void onFrame(final TickEvent.RenderTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			this.isDone = false;
		}
	}

	/** {@code screen} draws its background next, which some do more than once. */
	public void beforeBackground(final Minecraft minecraft, final GuiScreen screen) {
		int radius = NewerOption.MENU_BLUR.value();
		if (radius == 0 || this.isDone || this.isBroken || minecraft.theWorld == null || belongsToWorld(screen)
				|| !OpenGlHelper.isFramebufferEnabled() || !GLContext.getCapabilities().OpenGL21) {
			return;
		}
		if (this.program == 0 && !this.compile()) {
			this.isBroken = true;
			return;
		}
		this.isDone = true;
		this.blur(minecraft.getFramebuffer(), radius);
	}

	/** Whether the player looks at something in the world, which 26.4.1 does not blur ({@code Screen.isInGameUi}). */
	public static boolean belongsToWorld(final GuiScreen screen) {
		return screen instanceof GuiContainer || screen instanceof GuiScreenBook || screen instanceof GuiEditSign || screen instanceof GuiCommandBlock;
	}

	private boolean compile() {
		this.program = GlPrograms.make("The blurred background of menus", VERTEX, FRAGMENT);
		if (this.program == 0) {
			return false;
		}
		this.pixelPlace = GL20.glGetUniformLocation(this.program, "pixel");
		this.radiusPlace = GL20.glGetUniformLocation(this.program, "radius");
		return true;
	}

	private void blur(final Framebuffer picture, final int radius) {
		int width = picture.framebufferWidth;
		int height = picture.framebufferHeight;
		if (this.other == null) {
			this.other = new Framebuffer(width, height, false);
		} else if (this.other.framebufferWidth != width || this.other.framebufferHeight != height) {
			this.other.createBindFramebuffer(width, height);
		}
		int filter = picture.framebufferFilter;
		mixPixels(this.other);
		mixPixels(picture);

		// OpenGL puts everything back, and the game does not hear of any of it.
		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
		OpenGlHelper.setActiveTexture(GL13.GL_TEXTURE0);
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		GL11.glDisable(GL11.GL_BLEND);
		GL11.glDisable(GL11.GL_ALPHA_TEST);
		GL11.glDisable(GL11.GL_CULL_FACE);
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
		GL11.glDepthMask(false);
		GL11.glColorMask(true, true, true, false);
		OpenGlHelper.glUseProgram(this.program);
		GL20.glUniform1f(this.radiusPlace, radius);
		for (int i = 0; i < TIMES; i++) {
			this.draw(picture, this.other, 1.0F / width, 0.0F);
			this.draw(this.other, picture, 0.0F, 1.0F / height);
		}
		OpenGlHelper.glUseProgram(0);
		picture.bindFramebuffer(true);
		GL11.glPopAttrib();

		picture.setFramebufferFilter(filter);
	}

	private static void mixPixels(final Framebuffer picture) {
		picture.setFramebufferFilter(GL11.GL_LINEAR);
		GlStateManager.bindTexture(picture.framebufferTexture);
		// Nothing but the picture itself is mixed in at its edges.
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
		GlStateManager.bindTexture(0);
	}

	private void draw(final Framebuffer from, final Framebuffer to, final float pixelX, final float pixelY) {
		to.bindFramebuffer(true);
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, from.framebufferTexture);
		GL20.glUniform2f(this.pixelPlace, pixelX, pixelY);
		GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
		GL11.glVertex2f(-1.0F, -1.0F);
		GL11.glVertex2f(1.0F, -1.0F);
		GL11.glVertex2f(-1.0F, 1.0F);
		GL11.glVertex2f(1.0F, 1.0F);
		GL11.glEnd();
	}
}
