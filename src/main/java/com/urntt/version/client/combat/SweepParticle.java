package com.urntt.version.client.combat;

import com.urntt.version.client.particle.PictureParticle;
import net.minecraft.world.World;

/**
 * The arc that a sweeping hit draws in front of the player, as 26.4.1's {@code AttackSweepParticle}: two blocks wide, at
 * full brightness, and gone after 5 ticks, in which it runs through its pictures.
 */
public final class SweepParticle extends PictureParticle {
	private static final int PICTURES = 8;
	private static final int LAST_AGE = 4;
	private static final float HALF_WIDTH = 1.0F;
	/** The light of a block and of the sky as particles store it, both at their brightest. */
	private static final int BRIGHTEST = 240 << 16 | 240;

	SweepParticle(final World world, final double x, final double y, final double z) {
		super(world, x, y, z);
		float brightness = this.rand.nextFloat() * 0.6F + 0.4F;
		this.setRBGColorF(brightness, brightness, brightness);
		this.motionX = 0.0;
		this.motionY = 0.0;
		this.motionZ = 0.0;
	}

	@Override
	public void onUpdate() {
		this.prevPosX = this.posX;
		this.prevPosY = this.posY;
		this.prevPosZ = this.posZ;
		if (this.particleAge++ >= LAST_AGE) {
			this.setDead();
		}
	}

	/** The number of the picture that is shown, from 0 to 7. */
	public int picture() {
		return Math.min(this.particleAge, LAST_AGE) * (PICTURES - 1) / LAST_AGE;
	}

	@Override
	protected String pictureName() {
		return "sweep_" + this.picture();
	}

	@Override
	protected float halfWidth(final float partialTicks) {
		return HALF_WIDTH;
	}

	@Override
	public int getBrightnessForRender(final float partialTicks) {
		return BRIGHTEST;
	}
}
