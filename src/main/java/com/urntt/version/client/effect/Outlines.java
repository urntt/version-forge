package com.urntt.version.client.effect;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.effect.Glowing;
import com.urntt.version.feature.Features;
import com.urntt.version.network.GlowPayload;
import com.urntt.version.tick.Ticks;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

/**
 * {@link Features#GLOWING}: draws the shapes of the entities that glow, from which vanilla's shader for the players that a
 * spectator highlights makes outlines. Vanilla's shapes are only those of players' bodies; these have all that an entity
 * wears and holds, too.
 */
public final class Outlines {
	/** Vanilla draws with the first three. */
	private static final int TEXTURE_UNIT = OpenGlHelper.defaultTexUnit + 3;
	/** So that what is a little translucent gives a clear outline, too. */
	private static final float ALPHA_SCALE = 4.0F;
	private static boolean drawing;

	private final List<Entity> entities = new ArrayList<>();
	private final FloatBuffer color = GLAllocation.createDirectFloatBuffer(4);
	/** A texture unit has no effect without one. */
	private DynamicTexture texture;
	private boolean shown;

	/** Whether a shape is being drawn, which is not to have any names or leashes. */
	public static boolean areDrawing() {
		return drawing;
	}

	/** Whether any entity glows in this frame. */
	public boolean areShown() {
		return this.shown;
	}

	/** Finds the entities that glow at the start of a frame. */
	public void find(final World world, final ICamera camera, final double x, final double y, final double z) {
		this.entities.clear();
		if (ClientProxy.controller().draws(Features.GLOWING)) {
			for (Entity entity : world.loadedEntityList) {
				if (((Glowing) entity).version$isMarked() && isSeen(entity, camera, x, y, z)) {
					this.entities.add(entity);
				}
			}
		}
		this.shown = !this.entities.isEmpty();
	}

	/** Apart from what is in the way. */
	private static boolean isSeen(final Entity entity, final ICamera camera, final double x, final double y, final double z) {
		Minecraft minecraft = Minecraft.getMinecraft();
		Entity viewer = minecraft.getRenderViewEntity();
		if (entity == viewer && minecraft.gameSettings.thirdPersonView == 0
				&& !(viewer instanceof EntityLivingBase && ((EntityLivingBase) viewer).isPlayerSleeping())) {
			return false;
		}
		return entity.isInRangeToRender3d(x, y, z) && (entity.ignoreFrustumCheck || entity.riddenByEntity == minecraft.thePlayer
				|| camera.isBoundingBoxInFrustum(entity.getEntityBoundingBox()));
	}

	/** Draws the shapes, each in the color of its entity. */
	public void draw(final RenderManager renderer, final float partialTicks) {
		if (this.entities.isEmpty()) {
			return;
		}
		drawing = true;
		this.beginColoring();
		// Those in front hide others, which vanilla does without.
		GlStateManager.depthFunc(GL11.GL_LEQUAL);
		try {
			for (Entity entity : this.entities) {
				this.setColor(color(entity));
				renderer.renderEntityStatic(entity, Ticks.drawnPart(entity, partialTicks), true);
			}
		} finally {
			drawing = false;
			endColoring();
			this.entities.clear();
		}
	}

	/** Whatever the first texture units make of a pixel, this one replaces its color and keeps how solid it is. */
	private void beginColoring() {
		if (this.texture == null) {
			this.texture = new DynamicTexture(1, 1);
			this.texture.updateDynamicTexture();
		}
		GlStateManager.setActiveTexture(TEXTURE_UNIT);
		GlStateManager.enableTexture2D();
		GlStateManager.bindTexture(this.texture.getGlTextureId());
		GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, OpenGlHelper.GL_COMBINE);
		GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, OpenGlHelper.GL_COMBINE_RGB, GL11.GL_REPLACE);
		GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, OpenGlHelper.GL_SOURCE0_RGB, OpenGlHelper.GL_CONSTANT);
		GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, OpenGlHelper.GL_OPERAND0_RGB, GL11.GL_SRC_COLOR);
		GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, OpenGlHelper.GL_COMBINE_ALPHA, GL11.GL_REPLACE);
		GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, OpenGlHelper.GL_SOURCE0_ALPHA, OpenGlHelper.GL_PREVIOUS);
		GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, OpenGlHelper.GL_OPERAND0_ALPHA, GL11.GL_SRC_ALPHA);
		GL11.glTexEnvf(GL11.GL_TEXTURE_ENV, GL11.GL_ALPHA_SCALE, ALPHA_SCALE);
		GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
		// Shimmering and shining parts are blended, which must not change the color either.
		GL14.glBlendEquation(GL14.GL_MAX);
	}

	private static void endColoring() {
		GL14.glBlendEquation(GL14.GL_FUNC_ADD);
		GlStateManager.setActiveTexture(TEXTURE_UNIT);
		GL11.glTexEnvf(GL11.GL_TEXTURE_ENV, GL11.GL_ALPHA_SCALE, 1.0F);
		GlStateManager.disableTexture2D();
		GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
	}

	private void setColor(final int rgb) {
		this.color.clear();
		this.color.put((rgb >> 16 & 0xFF) / 255.0F).put((rgb >> 8 & 0xFF) / 255.0F).put((rgb & 0xFF) / 255.0F).put(1.0F);
		this.color.flip();
		GlStateManager.setActiveTexture(TEXTURE_UNIT);
		GL11.glTexEnv(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_COLOR, this.color);
		GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
	}

	/** Other clients' players have their teams even on servers without the mod. */
	private static int color(final Entity entity) {
		int ofTeam = Glowing.color(entity, Glowing.WHITE);
		return ofTeam == Glowing.WHITE ? ((Glowing) entity).version$color() : ofTeam;
	}

	/** Called when the server tells the color of an entity. */
	public static void onTold(final GlowPayload glow) {
		World world = Minecraft.getMinecraft().theWorld;
		Entity entity = world == null ? null : world.getEntityByID(glow.entityId());
		if (entity != null) {
			((Glowing) entity).version$setColor(glow.color());
		}
	}
}
