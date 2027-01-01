package com.urntt.version.client.combat;

import com.urntt.version.client.particle.PictureParticle;
import com.urntt.version.feature.Features;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** {@link Features#DAMAGE_HEARTS}: a dark heart that jumps out of whom a player hit, as 26.4.1's damage indicator. */
public final class HeartParticle extends PictureParticle {
	private static final int LIFETIME = 20;
	private static final float SIZE = 0.75F;
	/** The game draws particles this large. */
	private static final float UNIT = 0.1F;
	/** It grows to its size within the first tick. */
	private static final float GROWTH = 32.0F;
	private static final double KEPT = 0.1F;
	private static final double SPEED = 0.4;
	private static final double GRAVITY = 0.02;
	private static final double DRAG = 0.7F;
	private static final float GREEN_FADE = 0.96F;
	private static final float BLUE_FADE = 0.9F;

	/** @param speedX how fast it goes to the side, as {@code speedZ}; it always jumps up, too */
	HeartParticle(final World world, final double x, final double y, final double z, final double speedX, final double speedZ) {
		super(world, x, y, z);
		this.motionX = this.motionX * KEPT + speedX * SPEED;
		this.motionY = this.motionY * KEPT + SPEED;
		this.motionZ = this.motionZ * KEPT + speedZ * SPEED;
		float brightness = this.rand.nextFloat() * 0.3F + 0.6F;
		this.setRBGColorF(brightness, brightness, brightness);
		this.particleScale *= SIZE;
		this.particleMaxAge = LIFETIME;
		this.noClip = true;
		this.onUpdate();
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
			this.motionX *= DRAG;
			this.motionY *= DRAG;
			this.motionZ *= DRAG;
		}
		this.particleGreen *= GREEN_FADE;
		this.particleBlue *= BLUE_FADE;
	}

	@Override
	protected String pictureName() {
		return "damage";
	}

	@Override
	protected float halfWidth(final float partialTicks) {
		return UNIT * this.particleScale * MathHelper.clamp_float((this.particleAge + partialTicks) / this.particleMaxAge * GROWTH, 0.0F, 1.0F);
	}
}
