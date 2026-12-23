package com.urntt.version.client.combat;

import com.urntt.version.VersionMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/**
 * The arc that a sweeping hit draws in front of the player, as 26.4.1's {@code AttackSweepParticle}: two blocks wide, at
 * full brightness, and gone after 5 ticks, in which it runs through its pictures.
 */
public final class SweepParticle extends EntityFX {
	private static final int PICTURES = 8;
	private static final int LAST_AGE = 4;
	private static final float HALF_WIDTH = 1.0F;
	/** The light of a block and of the sky as particles store it, both at their brightest. */
	private static final int BRIGHTEST = 240;
	/** The layer of particles that bind a texture of their own. */
	private static final int OWN_TEXTURE_LAYER = 3;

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
	public void renderParticle(final WorldRenderer renderer, final Entity camera, final float partialTicks, final float x,
			final float xz, final float z, final float yz, final float xy) {
		Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation(VersionMod.MOD_ID,
				"textures/particle/sweep_" + this.picture() + ".png"));
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		renderer.begin(7, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
		this.corner(renderer, -1, -1, 1.0, 1.0, x, xz, z, yz, xy);
		this.corner(renderer, -1, 1, 1.0, 0.0, x, xz, z, yz, xy);
		this.corner(renderer, 1, 1, 0.0, 0.0, x, xz, z, yz, xy);
		this.corner(renderer, 1, -1, 0.0, 1.0, x, xz, z, yz, xy);
		Tessellator.getInstance().draw();
	}

	/** One corner of the square that faces the camera, {@code side} and {@code up} being -1 or 1. */
	private void corner(final WorldRenderer renderer, final int side, final int up, final double u, final double v, final float x,
			final float xz, final float z, final float yz, final float xy) {
		renderer.pos(this.posX - interpPosX + (x * side + yz * up) * HALF_WIDTH, this.posY - interpPosY + xz * up * HALF_WIDTH,
				this.posZ - interpPosZ + (z * side + xy * up) * HALF_WIDTH).tex(u, v)
				.color(this.particleRed, this.particleGreen, this.particleBlue, 1.0F).lightmap(BRIGHTEST, BRIGHTEST).endVertex();
	}

	@Override
	public int getFXLayer() {
		return OWN_TEXTURE_LAYER;
	}
}
