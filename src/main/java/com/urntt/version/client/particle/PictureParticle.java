package com.urntt.version.client.particle;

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
import org.lwjgl.opengl.GL11;

/** A particle with a picture of 26.4.1, a file of its own in {@code textures/particle}, that faces the camera. */
public abstract class PictureParticle extends EntityFX {
	/** The layer of particles that bind a texture of their own. */
	private static final int OWN_TEXTURE_LAYER = 3;
	private static final int LIGHT_BITS = 16;
	private static final int LIGHT_MASK = 0xFFFF;

	protected PictureParticle(final World world, final double x, final double y, final double z) {
		super(world, x, y, z);
	}

	/** The name of the picture that it shows now. */
	protected abstract String pictureName();

	/** Half of how wide it is, in blocks. */
	protected abstract float halfWidth(float partialTicks);

	@Override
	public void renderParticle(final WorldRenderer renderer, final Entity camera, final float partialTicks, final float x,
			final float xz, final float z, final float yz, final float xy) {
		Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation(VersionMod.MOD_ID,
				"textures/particle/" + this.pictureName() + ".png"));
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		double atX = this.prevPosX + (this.posX - this.prevPosX) * partialTicks - interpPosX;
		double atY = this.prevPosY + (this.posY - this.prevPosY) * partialTicks - interpPosY;
		double atZ = this.prevPosZ + (this.posZ - this.prevPosZ) * partialTicks - interpPosZ;
		float size = this.halfWidth(partialTicks);
		int light = this.getBrightnessForRender(partialTicks);
		renderer.begin(GL11.GL_QUADS, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
		for (int corner = 0; corner < 4; corner++) {
			float side = corner < 2 ? -size : size;
			float up = corner == 1 || corner == 2 ? size : -size;
			renderer.pos(atX + x * side + yz * up, atY + xz * up, atZ + z * side + xy * up).tex(side < 0.0F ? 1.0 : 0.0, up < 0.0F ? 1.0 : 0.0)
					.color(this.particleRed, this.particleGreen, this.particleBlue, 1.0F)
					.lightmap(light >> LIGHT_BITS & LIGHT_MASK, light & LIGHT_MASK).endVertex();
		}
		Tessellator.getInstance().draw();
	}

	@Override
	public int getFXLayer() {
		return OWN_TEXTURE_LAYER;
	}
}
