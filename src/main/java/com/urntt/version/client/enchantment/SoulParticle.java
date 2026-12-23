package com.urntt.version.client.enchantment;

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

/** A soul that rises from the soul sand under fast boots, as newer versions' {@code EmissiveRisingParticle}. */
public final class SoulParticle extends EntityFX {
	private static final int PICTURES = 11;
	private static final double DRAG = 0.96F;
	private static final float SPREAD = 0.05F;
	private static final float SCALE = 1.5F;
	/** What a particle's scale is multiplied by for half its width. */
	private static final float HALF_WIDTH = 0.1F;
	/** The layer of particles that bind a texture of their own. */
	private static final int OWN_TEXTURE_LAYER = 3;

	SoulParticle(final World world, final double x, final double y, final double z, final double speedX, final double speedY,
			final double speedZ) {
		super(world, x, y, z, 0.0, 0.0, 0.0);
		this.motionX = this.motionX * 0.01 + speedX;
		this.motionY = this.motionY * 0.01 + speedY;
		this.motionZ = this.motionZ * 0.01 + speedZ;
		this.setPosition(x + this.spread(), y + this.spread(), z + this.spread());
		this.particleScale *= SCALE;
		this.particleMaxAge = (int) (8.0 / (this.rand.nextFloat() * 0.8 + 0.2)) + 4;
		this.noClip = false;
	}

	private float spread() {
		return (this.rand.nextFloat() - this.rand.nextFloat()) * SPREAD;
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
		this.moveEntity(this.motionX, this.motionY, this.motionZ);
		this.motionX *= DRAG;
		this.motionY *= DRAG;
		this.motionZ *= DRAG;
	}

	/** The number of the picture that is shown, from 0 to 10. */
	public int picture() {
		return Math.min(this.particleAge, this.particleMaxAge) * (PICTURES - 1) / this.particleMaxAge;
	}

	@Override
	public void renderParticle(final WorldRenderer renderer, final Entity camera, final float partialTicks, final float x,
			final float xz, final float z, final float yz, final float xy) {
		Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation(VersionMod.MOD_ID,
				"textures/particle/soul_" + this.picture() + ".png"));
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		int light = this.getBrightnessForRender(partialTicks);
		double centerX = this.prevPosX + (this.posX - this.prevPosX) * partialTicks - interpPosX;
		double centerY = this.prevPosY + (this.posY - this.prevPosY) * partialTicks - interpPosY;
		double centerZ = this.prevPosZ + (this.posZ - this.prevPosZ) * partialTicks - interpPosZ;
		float half = HALF_WIDTH * this.particleScale;
		renderer.begin(7, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
		for (int corner = 0; corner < 4; corner++) {
			int side = corner < 2 ? -1 : 1;
			int up = corner == 0 || corner == 3 ? -1 : 1;
			renderer.pos(centerX + (x * side + yz * up) * half, centerY + xz * up * half, centerZ + (z * side + xy * up) * half)
					.tex(side < 0 ? 1.0 : 0.0, up < 0 ? 1.0 : 0.0).color(1.0F, 1.0F, 1.0F, 1.0F).lightmap(light >> 16, light & 0xFFFF).endVertex();
		}
		Tessellator.getInstance().draw();
	}

	@Override
	public int getFXLayer() {
		return OWN_TEXTURE_LAYER;
	}
}
