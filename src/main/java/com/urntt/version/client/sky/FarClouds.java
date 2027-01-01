package com.urntt.version.client.sky;

import com.urntt.version.client.option.NewerOption;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

/**
 * {@link NewerOption#CLOUD_DISTANCE}: draws 1.8.9's clouds as far as the player chooses, and the farther away the more
 * transparent, which is how 26.4.1 lets them end ({@code CloudRenderer}, {@code clouds.fsh}).
 */
public final class FarClouds {
	private static final ResourceLocation TEXTURE = new ResourceLocation("textures/environment/clouds.png");
	private static final int CHUNK = 16;
	/** What the game's option for clouds says if they have sides. */
	private static final int FANCY = 2;
	/** The pixels of the texture to a side, each of which is a cloud or a gap. */
	private static final int TEXTURE_SIZE = 256;
	private static final float FANCY_CELL = 12.0F;
	private static final float FAST_CELL = 8.0F;
	private static final float THICKNESS = 4.0F;
	private static final float ABOVE_HEIGHT = 0.33F;
	/** How far fancy clouds are moved to the south, in pixels. */
	private static final double FANCY_SOUTH = 0.33;
	private static final double SPEED = 0.03F;
	private static final float OPACITY = 0.8F;
	private static final float DOWN = 0.7F;
	private static final float EAST_WEST = 0.9F;
	private static final float NORTH_SOUTH = 0.8F;
	private static final float UP = 1.0F;
	/** Keeps two sides at the same place apart. */
	private static final float GAP = 9.765625E-4F;
	/** In how many parts to each side the clouds are drawn, between whose corners they fade evenly. */
	private static final int PARTS = 16;
	/** The clouds are made anew after the camera has moved by this part of their distance. */
	private static final float OUTDATED = 1.0F / 64.0F;
	private static final float USUAL_LEAST_OPACITY = 0.1F;
	private static final float LEAST_OPACITY = 1.0F / 255.0F;
	private static final int WHITE = 255;

	private int list;
	private Made made;

	/** Whether the clouds of this frame are these. */
	public static boolean areDrawn(final Minecraft minecraft, final float partialTicks) {
		World world = minecraft.theWorld;
		Entity viewer = minecraft.getRenderViewEntity();
		if (NewerOption.CLOUD_DISTANCE.value() == 0 || world.provider.getCloudRenderer() != null || !world.provider.isSurfaceWorld()) {
			return false;
		}
		// These fogs hide the clouds, whatever their distance is.
		Material around = ActiveRenderInfo.getBlockAtEntityViewpoint(world, viewer, partialTicks).getMaterial();
		return around != Material.water && around != Material.lava
				&& !(viewer instanceof EntityLivingBase && ((EntityLivingBase) viewer).isPotionActive(Potion.blindness));
	}

	/** How far the clouds are drawn, in blocks. */
	public static float distance() {
		return NewerOption.CLOUD_DISTANCE.value() * CHUNK;
	}

	/** @param ticks how long the clouds have moved */
	public void draw(final Minecraft minecraft, final int ticks, final float partialTicks) {
		Entity viewer = minecraft.getRenderViewEntity();
		boolean isFancy = minecraft.gameSettings.shouldRenderClouds() == FANCY;
		float cell = isFancy ? FANCY_CELL : FAST_CELL;
		double x = viewer.prevPosX + (viewer.posX - viewer.prevPosX) * partialTicks + (ticks + partialTicks) * SPEED;
		double y = viewer.lastTickPosY + (viewer.posY - viewer.lastTickPosY) * partialTicks;
		double z = viewer.prevPosZ + (viewer.posZ - viewer.prevPosZ) * partialTicks + (isFancy ? FANCY_SOUTH * cell : 0.0);
		float above = (float) (CloudHeight.of(minecraft.theWorld.provider.getCloudHeight()) - y) + ABOVE_HEIGHT;
		Vec3 color = minecraft.theWorld.getCloudColour(partialTicks);
		Made wanted = new Made(x, above, z, cell, isFancy, distance(), color);
		if (this.made == null || wanted.replaces(this.made)) {
			if (this.list == 0) {
				this.list = GLAllocation.generateDisplayLists(1);
			}
			this.made = wanted;
			GL11.glNewList(this.list, GL11.GL_COMPILE);
			wanted.make();
			GL11.glEndList();
		}

		minecraft.getTextureManager().bindTexture(TEXTURE);
		GlStateManager.disableFog();
		GlStateManager.disableCull();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
		GlStateManager.pushMatrix();
		GlStateManager.translate((float) (this.made.x - x), above, (float) (this.made.z - z));
		if (isFancy) {
			// First only how far away they are, so that nobody sees one side of a cloud through another.
			GlStateManager.colorMask(false, false, false, false);
			GlStateManager.callList(this.list);
			GlStateManager.colorMask(true, true, true, true);
		}
		GlStateManager.alphaFunc(GL11.GL_GREATER, LEAST_OPACITY);
		GlStateManager.callList(this.list);
		GlStateManager.alphaFunc(GL11.GL_GREATER, USUAL_LEAST_OPACITY);
		GlStateManager.popMatrix();
		// The colors of the corners are the last ones that OpenGL has seen.
		GlStateManager.resetColor();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.disableBlend();
		GlStateManager.enableCull();
		GlStateManager.enableFog();
	}

	/** Clouds as they are seen from one place. */
	private static final class Made {
		/** Where the camera is on the texture, in blocks. */
		private final double x;
		private final double z;
		/** How far their lower side is above the camera. */
		private final float above;
		private final float cell;
		private final boolean isFancy;
		private final float distance;
		private final int red;
		private final int green;
		private final int blue;

		private Made(final double x, final float above, final double z, final float cell, final boolean isFancy, final float distance, final Vec3 color) {
			this.x = x;
			this.above = above;
			this.z = z;
			this.cell = cell;
			this.isFancy = isFancy;
			this.distance = distance;
			this.red = Math.round((float) color.xCoord * WHITE);
			this.green = Math.round((float) color.yCoord * WHITE);
			this.blue = Math.round((float) color.zCoord * WHITE);
		}

		private int cellX() {
			return MathHelper.floor_double(this.x / this.cell);
		}

		private int cellZ() {
			return MathHelper.floor_double(this.z / this.cell);
		}

		private boolean seesBottom() {
			return this.above > -THICKNESS;
		}

		private boolean seesTop() {
			return this.above <= THICKNESS;
		}

		private boolean replaces(final Made older) {
			float step = this.distance * OUTDATED;
			return this.isFancy != older.isFancy || this.distance != older.distance || this.cellX() != older.cellX() || this.cellZ() != older.cellZ()
					|| this.seesBottom() != older.seesBottom() || this.seesTop() != older.seesTop()
					|| this.red != older.red || this.green != older.green || this.blue != older.blue
					|| Math.abs(this.x - older.x) > step || Math.abs(this.above - older.above) > step || Math.abs(this.z - older.z) > step;
		}

		private void make() {
			int cells = MathHelper.ceiling_float_int(this.distance / this.cell) + 1;
			int part = MathHelper.ceiling_float_int(cells / (float) PARTS);
			Tessellator tessellator = Tessellator.getInstance();
			WorldRenderer buffer = tessellator.getWorldRenderer();
			buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
			for (int fromX = -cells; fromX <= cells; fromX += part) {
				for (int fromZ = -cells; fromZ <= cells; fromZ += part) {
					int toX = Math.min(fromX + part, cells + 1);
					int toZ = Math.min(fromZ + part, cells + 1);
					if (this.isInSight(fromX, toX, fromZ, toZ)) {
						this.addPart(buffer, fromX, toX, fromZ, toZ);
					}
				}
			}
			tessellator.draw();
		}

		private boolean isInSight(final int fromX, final int toX, final int fromZ, final int toZ) {
			float nearestX = Math.max(0.0F, Math.max(this.offsetX(fromX), -this.offsetX(toX)));
			float nearestZ = Math.max(0.0F, Math.max(this.offsetZ(fromZ), -this.offsetZ(toZ)));
			return nearestX * nearestX + nearestZ * nearestZ < this.distance * this.distance;
		}

		private void addPart(final WorldRenderer buffer, final int fromX, final int toX, final int fromZ, final int toZ) {
			if (!this.isFancy) {
				this.addLevel(buffer, fromX, toX, fromZ, toZ, 0.0F, UP);
				return;
			}
			if (this.seesBottom()) {
				this.addLevel(buffer, fromX, toX, fromZ, toZ, 0.0F, DOWN);
			}
			if (this.seesTop()) {
				this.addLevel(buffer, fromX, toX, fromZ, toZ, THICKNESS - GAP, UP);
			}
			// The sides that look at the camera, and all of those around it, which it may be between.
			for (int x = fromX; x < toX; x++) {
				if (x >= 0) {
					this.addSideX(buffer, this.offsetX(x), x, fromZ, toZ);
				}
				if (x <= 0) {
					this.addSideX(buffer, this.offsetX(x + 1) - GAP, x, fromZ, toZ);
				}
			}
			for (int z = fromZ; z < toZ; z++) {
				if (z >= 0) {
					this.addSideZ(buffer, this.offsetZ(z), z, fromX, toX);
				}
				if (z <= 0) {
					this.addSideZ(buffer, this.offsetZ(z + 1) - GAP, z, fromX, toX);
				}
			}
		}

		private void addLevel(final WorldRenderer buffer, final int fromX, final int toX, final int fromZ, final int toZ, final float y, final float light) {
			this.add(buffer, this.offsetX(fromX), y, this.offsetZ(toZ), fromX, toZ, light);
			this.add(buffer, this.offsetX(toX), y, this.offsetZ(toZ), toX, toZ, light);
			this.add(buffer, this.offsetX(toX), y, this.offsetZ(fromZ), toX, fromZ, light);
			this.add(buffer, this.offsetX(fromX), y, this.offsetZ(fromZ), fromX, fromZ, light);
		}

		private void addSideX(final WorldRenderer buffer, final float offset, final int x, final int fromZ, final int toZ) {
			float middle = x + 0.5F;
			this.add(buffer, offset, 0.0F, this.offsetZ(toZ), middle, toZ, EAST_WEST);
			this.add(buffer, offset, THICKNESS, this.offsetZ(toZ), middle, toZ, EAST_WEST);
			this.add(buffer, offset, THICKNESS, this.offsetZ(fromZ), middle, fromZ, EAST_WEST);
			this.add(buffer, offset, 0.0F, this.offsetZ(fromZ), middle, fromZ, EAST_WEST);
		}

		private void addSideZ(final WorldRenderer buffer, final float offset, final int z, final int fromX, final int toX) {
			float middle = z + 0.5F;
			this.add(buffer, this.offsetX(fromX), THICKNESS, offset, fromX, middle, NORTH_SOUTH);
			this.add(buffer, this.offsetX(toX), THICKNESS, offset, toX, middle, NORTH_SOUTH);
			this.add(buffer, this.offsetX(toX), 0.0F, offset, toX, middle, NORTH_SOUTH);
			this.add(buffer, this.offsetX(fromX), 0.0F, offset, fromX, middle, NORTH_SOUTH);
		}

		/** Where the western side of a cell is, which is counted from the camera's. */
		private float offsetX(final int x) {
			return (float) ((this.cellX() + x) * (double) this.cell - this.x);
		}

		private float offsetZ(final int z) {
			return (float) ((this.cellZ() + z) * (double) this.cell - this.z);
		}

		private void add(final WorldRenderer buffer, final float x, final float y, final float z, final float cellX, final float cellZ, final float light) {
			float height = this.above + y;
			float away = MathHelper.sqrt_float(x * x + height * height + z * z);
			float opacity = OPACITY * Math.max(1.0F - away / this.distance, 0.0F);
			buffer.pos(x, y, z)
					.tex((Math.floorMod(this.cellX(), TEXTURE_SIZE) + cellX) / TEXTURE_SIZE, (Math.floorMod(this.cellZ(), TEXTURE_SIZE) + cellZ) / TEXTURE_SIZE)
					.color(this.red * light / WHITE, this.green * light / WHITE, this.blue * light / WHITE, opacity)
					.endVertex();
		}
	}
}
