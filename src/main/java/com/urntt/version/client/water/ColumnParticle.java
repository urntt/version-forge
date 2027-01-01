package com.urntt.version.client.water;

import com.urntt.version.client.sound.NewerSounds;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * A bubble of a bubble column, which looks like 1.8.9's bubbles: one that rises and can pop above the water ({@code
 * BubbleColumnUpParticle}), or one that is drawn down ({@code WaterCurrentDownParticle}).
 */
final class ColumnParticle extends EntityFX {
	/** Where the bubble is in the picture of all particles. */
	private static final int PICTURE = 32;
	private static final float SIZE = 0.02F;

	private static final double LIFT = 0.005;
	private static final double DRAG = 0.85F;
	private static final double SPREAD = 0.02F;
	private static final float POPPING = 0.5F;

	private static final double SINKING = 0.05;
	private static final double CIRCLE = 0.5;
	private static final double CIRCLE_DRAG = 0.07;
	private static final float TURN = 0.08F;

	private final boolean isRising;
	private float heading;

	private ColumnParticle(final World world, final double x, final double y, final double z, final boolean isRising) {
		super(world, x, y, z);
		this.isRising = isRising;
		this.setParticleTextureIndex(PICTURE);
		this.setSize(SIZE, SIZE);
		this.particleScale *= this.rand.nextFloat() * 0.6F + 0.2F;
	}

	/** @param speed how fast it rises at first, besides a little in all directions */
	static ColumnParticle rising(final World world, final double x, final double y, final double z, final double speed) {
		ColumnParticle bubble = new ColumnParticle(world, x, y, z, true);
		bubble.motionX = (bubble.rand.nextFloat() * 2.0F - 1.0F) * SPREAD;
		bubble.motionY = speed * 0.2F + (bubble.rand.nextFloat() * 2.0F - 1.0F) * SPREAD;
		bubble.motionZ = (bubble.rand.nextFloat() * 2.0F - 1.0F) * SPREAD;
		bubble.particleMaxAge = (int) (40.0 / (bubble.rand.nextFloat() * 0.8 + 0.2));
		return bubble;
	}

	static ColumnParticle sinking(final World world, final double x, final double y, final double z) {
		ColumnParticle bubble = new ColumnParticle(world, x, y, z, false);
		bubble.motionY = -SINKING;
		bubble.noClip = true;
		bubble.particleMaxAge = (int) (bubble.rand.nextFloat() * 60.0F) + 30;
		return bubble;
	}

	@Override
	public void onUpdate() {
		this.prevPosX = this.posX;
		this.prevPosY = this.posY;
		this.prevPosZ = this.posZ;
		if (this.particleAge++ >= this.particleMaxAge) {
			this.setDead();
			return;
		}
		if (this.isRising) {
			this.motionY += LIFT;
			this.moveEntity(this.motionX, this.motionY, this.motionZ);
			this.motionX *= DRAG;
			this.motionY *= DRAG;
			this.motionZ *= DRAG;
		} else {
			this.motionX = (this.motionX + CIRCLE * MathHelper.cos(this.heading)) * CIRCLE_DRAG;
			this.motionZ = (this.motionZ + CIRCLE * MathHelper.sin(this.heading)) * CIRCLE_DRAG;
			this.moveEntity(this.motionX, this.motionY, this.motionZ);
			this.heading += TURN;
		}
		if (this.worldObj.getBlockState(new BlockPos(this)).getBlock().getMaterial() != Material.water) {
			this.setDead();
			if (this.isRising && this.worldObj.rand.nextFloat() < POPPING) {
				this.pop();
			}
		}
	}

	private void pop() {
		if (ColumnAmbience.isShown(this.worldObj, this.posX, this.posY, this.posZ)) {
			Minecraft.getMinecraft().effectRenderer.addEffect(new PoppingParticle(this.worldObj, this.posX, this.posY, this.posZ));
		}
		NewerSounds.play(NewerSounds.COLUMN_POP, this.posX, this.posY, this.posZ, 1.0F, 1.0F);
	}
}
