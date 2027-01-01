package com.urntt.version.client.water;

import com.urntt.version.client.particle.PictureParticle;
import net.minecraft.world.World;

/** What is left of a bubble that leaves the water, for 4 ticks ({@code BubblePopParticle}). */
final class PoppingParticle extends PictureParticle {
	private static final int PICTURES = 5;
	private static final int LIFETIME = 4;
	private static final double GRAVITY = 0.008;
	/** The game draws particles this large. */
	private static final float UNIT = 0.1F;

	PoppingParticle(final World world, final double x, final double y, final double z) {
		super(world, x, y, z);
		this.particleMaxAge = LIFETIME;
	}

	@Override
	public void onUpdate() {
		this.prevPosX = this.posX;
		this.prevPosY = this.posY;
		this.prevPosZ = this.posZ;
		if (this.particleAge++ >= this.particleMaxAge) {
			this.setDead();
		} else {
			this.motionY -= GRAVITY;
			this.moveEntity(this.motionX, this.motionY, this.motionZ);
		}
	}

	@Override
	protected String pictureName() {
		return "bubble_pop_" + Math.min(this.particleAge, LIFETIME) * (PICTURES - 1) / LIFETIME;
	}

	@Override
	protected float halfWidth(final float partialTicks) {
		return UNIT * this.particleScale;
	}
}
