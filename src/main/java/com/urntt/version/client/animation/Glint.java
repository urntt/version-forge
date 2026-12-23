package com.urntt.version.client.animation;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import java.util.function.Predicate;
import javax.vecmath.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.model.pipeline.LightUtil;
import org.lwjgl.opengl.GL11;

/**
 * {@link Features#GLINT}: the shimmer of enchanted items and armor, drawn over them once more where they are.
 *
 * <p>The newer game draws one pattern of crossed stripes that moves slowly. 1.7.10 used 1.8.9's two layers of stripes,
 * but gave a flat item an eighth of them instead of a quarter and mirrored them, except in screens, where they were
 * brighter, sheared instead of turned, and as large as their pixels.
 */
public final class Glint {
	private static final ResourceLocation STRIPES = new ResourceLocation("textures/misc/enchanted_item_glint.png");
	private static final ResourceLocation NEWER_ITEM = new ResourceLocation(VersionMod.MOD_ID, "textures/misc/enchanted_glint_item.png");
	private static final ResourceLocation NEWER_ARMOR = new ResourceLocation(VersionMod.MOD_ID, "textures/misc/enchanted_glint_armor.png");

	/** The defaults of the newer game's options for how strong and how fast its glint is. */
	private static final float STRENGTH = 0.75F;
	private static final double SPEED = 0.5;
	private static final double MILLIS_PER_STEP = 8.0;
	private static final long SIDEWAYS_PERIOD = 110_000L;
	private static final long UPWARDS_PERIOD = 30_000L;
	private static final float NEWER_ANGLE = 10.0F;
	/** How much of the pattern a sprite of the newer game gets, across and down, as its atlases for items and blocks are. */
	private static final float NEWER_ITEM_WIDTH = 8.0F * 16.0F / 1024.0F;
	private static final float NEWER_ITEM_HEIGHT = 8.0F * 16.0F / 512.0F;
	private static final float NEWER_BLOCK_SIZE = 8.0F * 16.0F / 2048.0F;
	private static final float NEWER_ARMOR_SCALE = 0.16F;

	private static final long FIRST_PERIOD = 3000L;
	private static final long SECOND_PERIOD = 4873L;
	private static final float FIRST_ANGLE = -50.0F;
	private static final float SECOND_ANGLE = 10.0F;
	private static final float OLDER_SIZE = 0.125F;
	private static final float FIRST_SHEAR = 4.0F;
	private static final float SECOND_SHEAR = -1.0F;
	/** 1.7.10's screens drew the glint over a square that is this many pixels larger than the item on each side. */
	private static final float MARGIN = 2.0F;
	private static final float ITEM_PIXELS = 16.0F;
	private static final float STRIPE_PIXELS = 256.0F;
	private static final float[] PURPLE = {0.5F, 0.25F, 0.8F};
	private static final float DIM = 0.76F;

	private static final float CHANNEL_MAX = 255.0F;
	private static final int VERTEX_SIZE = 7;
	private static final int TEXTURE_U = 4;

	private Glint() {
	}

	/**
	 * Draws the glint over an item, which must just have been drawn.
	 *
	 * @param inScreen whether the item is drawn in a screen or the HUD
	 * @return false if vanilla has to draw it
	 */
	public static boolean drawOnItem(final IBakedModel model, final boolean inScreen) {
		GameVersion version = VersionRules.client(Features.GLINT);
		if (version == GameVersion.VANILLA) {
			return false;
		}
		TextureManager textures = Minecraft.getMinecraft().getTextureManager();
		TextureAtlasSprite sprite = model.getParticleTexture();
		Pose toSprite = new Pose().scale(1.0F / (sprite.getMaxU() - sprite.getMinU()), 1.0F / (sprite.getMaxV() - sprite.getMinV()), 1.0F)
				.translate(-sprite.getMinU(), -sprite.getMinV(), 0.0F);
		start();
		if (version == GameVersion.V26_4_1) {
			bindBlurred(textures, NEWER_ITEM);
			Pose movement = model.isGui3d() ? newer(NEWER_BLOCK_SIZE, NEWER_BLOCK_SIZE) : newer(NEWER_ITEM_WIDTH, NEWER_ITEM_HEIGHT);
			drawModel(model, movement.multiply(toSprite.matrix()), color(new float[] {1.0F, 1.0F, 1.0F}, STRENGTH), quad -> true);
		} else if (inScreen) {
			textures.bindTexture(STRIPES);
			GlStateManager.blendFunc(GL11.GL_DST_ALPHA, GL11.GL_ONE);
			drawModel(model, sheared(FIRST_PERIOD, FIRST_SHEAR).multiply(toSprite.matrix()), color(PURPLE, 1.0F), quad -> true);
			drawModel(model, sheared(SECOND_PERIOD, SECOND_SHEAR).multiply(toSprite.matrix()), color(PURPLE, 1.0F), quad -> true);
		} else {
			textures.bindTexture(STRIPES);
			// Only the first of an item's layers had a glint.
			Predicate<BakedQuad> firstLayer = quad -> model.isGui3d() || isOn(quad, sprite);
			drawModel(model, turned(scroll(FIRST_PERIOD), FIRST_ANGLE).multiply(toSprite.matrix()), color(PURPLE, DIM), firstLayer);
			drawModel(model, turned(-scroll(SECOND_PERIOD), SECOND_ANGLE).multiply(toSprite.matrix()), color(PURPLE, DIM), firstLayer);
		}
		GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		end();
		textures.bindTexture(TextureMap.locationBlocksTexture);
		return true;
	}

	/**
	 * Draws the glint over armor, which must just have been drawn.
	 *
	 * @param armor draws the armor's model
	 * @return false if vanilla has to draw it, which 1.7.10 did in the same way
	 */
	public static boolean drawOnArmor(final Runnable armor) {
		if (VersionRules.client(Features.GLINT) != GameVersion.V26_4_1) {
			return false;
		}
		bindBlurred(Minecraft.getMinecraft().getTextureManager(), NEWER_ARMOR);
		GlStateManager.enableBlend();
		start();
		GlStateManager.color(STRENGTH, STRENGTH, STRENGTH, 1.0F);
		move(newer(NEWER_ARMOR_SCALE, NEWER_ARMOR_SCALE).matrix());
		armor.run();
		stopMoving();
		end();
		GlStateManager.disableBlend();
		return true;
	}

	/** Lets only pixels through that are exactly where something was drawn, and adds the square of their color. */
	private static void start() {
		GlStateManager.depthMask(false);
		GlStateManager.depthFunc(GL11.GL_EQUAL);
		GlStateManager.disableLighting();
		GlStateManager.blendFunc(GL11.GL_SRC_COLOR, GL11.GL_ONE);
	}

	private static void end() {
		GlStateManager.enableLighting();
		GlStateManager.depthFunc(GL11.GL_LEQUAL);
		GlStateManager.depthMask(true);
	}

	private static void bindBlurred(final TextureManager textures, final ResourceLocation texture) {
		textures.bindTexture(texture);
		textures.getTexture(texture).setBlurMipmap(true, false);
	}

	private static void drawModel(final IBakedModel model, final Pose movement, final int color, final Predicate<BakedQuad> quads) {
		move(movement.matrix());
		Tessellator tessellator = Tessellator.getInstance();
		WorldRenderer buffer = tessellator.getWorldRenderer();
		buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.ITEM);
		for (EnumFacing side : EnumFacing.values()) {
			add(buffer, model.getFaceQuads(side), color, quads);
		}
		add(buffer, model.getGeneralQuads(), color, quads);
		tessellator.draw();
		stopMoving();
	}

	private static void add(final WorldRenderer buffer, final List<BakedQuad> quads, final int color, final Predicate<BakedQuad> filter) {
		for (BakedQuad quad : quads) {
			if (filter.test(quad)) {
				LightUtil.renderQuadColor(buffer, quad, color);
			}
		}
	}

	/** Whether the quad shows a part of {@code sprite}, by its middle, because its edges may be those of the next one. */
	private static boolean isOn(final BakedQuad quad, final TextureAtlasSprite sprite) {
		int[] data = quad.getVertexData();
		float u = 0.0F;
		float v = 0.0F;
		int vertices = data.length / VERTEX_SIZE;
		for (int i = 0; i < vertices; i++) {
			u += Float.intBitsToFloat(data[i * VERTEX_SIZE + TEXTURE_U]) / vertices;
			v += Float.intBitsToFloat(data[i * VERTEX_SIZE + TEXTURE_U + 1]) / vertices;
		}
		return u > sprite.getMinU() && u < sprite.getMaxU() && v > sprite.getMinV() && v < sprite.getMaxV();
	}

	private static void move(final Matrix4f movement) {
		GlStateManager.matrixMode(GL11.GL_TEXTURE);
		GlStateManager.pushMatrix();
		ForgeHooksClient.multiplyCurrentGlMatrix(movement);
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
	}

	private static void stopMoving() {
		GlStateManager.matrixMode(GL11.GL_TEXTURE);
		GlStateManager.popMatrix();
		GlStateManager.matrixMode(GL11.GL_MODELVIEW);
	}

	/** The newer game's movement. The size is the part of the pattern that lies on a sprite. */
	private static Pose newer(final float width, final float height) {
		long time = (long) (Minecraft.getSystemTime() * SPEED * MILLIS_PER_STEP);
		return new Pose().translate(-part(time, SIDEWAYS_PERIOD), part(time, UPWARDS_PERIOD), 0.0F).rotateZ(NEWER_ANGLE)
				.scale(width, height, 1.0F);
	}

	private static Pose turned(final float scroll, final float angle) {
		// Mirrored: the stripes started at the right edge of the sprite.
		return new Pose().translate(scroll, 0.0F, 0.0F).rotateZ(angle).scale(OLDER_SIZE).translate(1.0F, 0.0F, 0.0F)
				.scale(-1.0F, 1.0F, 1.0F);
	}

	/** Each row of pixels is shifted by {@code shear} of them against the one above. */
	private static Pose sheared(final long period, final float shear) {
		Matrix4f slope = new Matrix4f();
		slope.setIdentity();
		slope.setM01(shear);
		return new Pose().translate(scroll(period), 0.0F, 0.0F).scale(1.0F / STRIPE_PIXELS).multiply(slope)
				.translate(MARGIN, MARGIN, 0.0F).scale(ITEM_PIXELS);
	}

	private static float scroll(final long period) {
		return part(Minecraft.getSystemTime(), period);
	}

	private static float part(final long time, final long period) {
		return (float) (time % period) / period;
	}

	private static int color(final float[] rgb, final float brightness) {
		int color = Math.round(CHANNEL_MAX);
		for (float channel : rgb) {
			color = color << Byte.SIZE | Math.round(channel * brightness * CHANNEL_MAX);
		}
		return color;
	}
}
