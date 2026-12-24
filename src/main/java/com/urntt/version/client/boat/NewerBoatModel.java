package com.urntt.version.client.boat;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.util.MathHelper;

/** The newer boat with its two oars ({@code BoatModel}). */
final class NewerBoatModel extends ModelBase {
	private static final float PIXEL = 0.0625F;
	private static final float QUARTER = (float) (Math.PI / 2.0);
	/** How far the oars lean outwards. */
	private static final float OAR_LEAN = (float) (Math.PI / 16.0);

	private final ModelRenderer hull = new ModelRenderer(this);
	private final ModelRenderer[] oars = {new ModelRenderer(this, 62, 0), new ModelRenderer(this, 62, 20)};
	/** What of the water the hull keeps out. */
	private final ModelRenderer inside;

	NewerBoatModel() {
		this.textureWidth = 128;
		this.textureHeight = 64;
		this.addPart(0, 0, -14, -9, -3, 28, 16, 3, 0.0F, 3.0F, 1.0F).rotateAngleX = QUARTER;
		this.addPart(0, 19, -13, -7, -1, 18, 6, 2, -15.0F, 4.0F, 4.0F).rotateAngleY = 3.0F * QUARTER;
		this.addPart(0, 27, -8, -7, -1, 16, 6, 2, 15.0F, 4.0F, 0.0F).rotateAngleY = QUARTER;
		this.addPart(0, 35, -14, -7, -1, 28, 6, 2, 0.0F, 4.0F, -9.0F).rotateAngleY = 2.0F * QUARTER;
		this.addPart(0, 43, -14, -7, -1, 28, 6, 2, 0.0F, 4.0F, 9.0F);
		for (int oar = 0; oar < this.oars.length; oar++) {
			// The blade is a little beside the middle of the shaft, on the outer side of either oar.
			this.oars[oar].setTextureSize(this.textureWidth, this.textureHeight);
			this.oars[oar].addBox(-1.0F, 0.0F, -5.0F, 2, 2, 18);
			this.oars[oar].addBox(oar == 0 ? -1.001F : 0.001F, -3.0F, 8.0F, 1, 6, 7);
			this.oars[oar].setRotationPoint(3.0F, -5.0F, oar == 0 ? 9.0F : -9.0F);
			this.oars[oar].rotateAngleZ = OAR_LEAN;
		}
		this.inside = new ModelRenderer(this, 0, 0);
		this.inside.addBox(-14.0F, -9.0F, -3.0F, 28, 16, 3);
		this.inside.setRotationPoint(0.0F, -3.0F, 1.0F);
		this.inside.rotateAngleX = QUARTER;
	}

	private ModelRenderer addPart(final int u, final int v, final int x, final int y, final int z, final int width, final int height, final int depth,
			final float pointX, final float pointY, final float pointZ) {
		ModelRenderer part = new ModelRenderer(this, u, v);
		part.addBox(x, y, z, width, height, depth);
		part.setRotationPoint(pointX, pointY, pointZ);
		this.hull.addChild(part);
		return part;
	}

	/**
	 * Draws the boat.
	 *
	 * @param left  where the left oar is in its circle
	 * @param right where the right oar is
	 */
	void draw(final float left, final float right) {
		this.hull.render(PIXEL);
		turn(this.oars[0], left);
		turn(this.oars[1], right);
		this.oars[1].rotateAngleY = 2.0F * QUARTER - this.oars[1].rotateAngleY;
		for (ModelRenderer oar : this.oars) {
			oar.render(PIXEL);
		}
	}

	private static void turn(final ModelRenderer oar, final float place) {
		oar.rotateAngleX = between(MathHelper.sin(-place), (float) (-Math.PI / 3.0), (float) (-Math.PI / 12.0));
		oar.rotateAngleY = between(MathHelper.sin(1.0F - place), (float) (-Math.PI / 4.0), (float) (Math.PI / 4.0));
	}

	/** Answers with {@code low} for a wave of -1 and with {@code high} for 1. */
	private static float between(final float wave, final float low, final float high) {
		return low + (high - low) * (wave + 1.0F) / 2.0F;
	}

	void drawInside() {
		this.inside.render(PIXEL);
	}
}
