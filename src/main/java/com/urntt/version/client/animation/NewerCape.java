package com.urntt.version.client.animation;

import com.urntt.version.feature.Features;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.player.EnumPlayerModelParts;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

/**
 * {@link Features#CAPE}: a cape as 26.4.1 draws it ({@code AvatarRenderer.extractCapeState}, {@code CapeLayer}, and {@code
 * PlayerCapeModel}). It rises and swings only so far, makes room for a chestplate, and hangs on the body, also of who sneaks.
 */
public final class NewerCape {
	private static final int CHEST = 2;
	private static final float MODEL_SCALE = 0.0625F;
	private static final float RADIAN = (float) Math.PI / 180.0F;
	private static final float MOST_LEAN = 150.0F;
	private static final float MOST_SWING = 20.0F;
	private static final float LEAST_FLAP = -6.0F;
	private static final float MOST_FLAP = 32.0F;
	/** How far a sneaking player's body is lower, and how far it is bent forwards, in degrees. */
	private static final float SNEAKING_DROP = 0.2F;
	private static final float SNEAKING_BEND = 0.5F / RADIAN;
	/** Vanilla's model lowers the cape of who sneaks by itself. */
	private static final float OLDER_DROP = 0.125F;

	private NewerCape() {
	}

	public static void draw(final RenderPlayer renderer, final AbstractClientPlayer player, final float partialTicks) {
		if (!player.hasPlayerInfo() || player.isInvisible() || !player.isWearing(EnumPlayerModelParts.CAPE) || player.getLocationCape() == null) {
			return;
		}
		double x = between(player.prevChasingPosX, player.chasingPosX, partialTicks) - between(player.prevPosX, player.posX, partialTicks);
		double y = between(player.prevChasingPosY, player.chasingPosY, partialTicks) - between(player.prevPosY, player.posY, partialTicks);
		double z = between(player.prevChasingPosZ, player.chasingPosZ, partialTicks) - between(player.prevPosZ, player.posZ, partialTicks);
		float yaw = player.prevRenderYawOffset + MathHelper.wrapAngleTo180_float(player.renderYawOffset - player.prevRenderYawOffset) * partialTicks;
		double forwardX = MathHelper.sin(yaw * RADIAN);
		double forwardZ = -MathHelper.cos(yaw * RADIAN);
		float lean = MathHelper.clamp_float((float) (x * forwardX + z * forwardZ) * 100.0F, 0.0F, MOST_LEAN);
		float swing = MathHelper.clamp_float((float) (x * forwardZ - z * forwardX) * 100.0F, -MOST_SWING, MOST_SWING);
		float bob = (float) between(player.prevCameraYaw, player.cameraYaw, partialTicks);
		float walked = (float) between(player.prevDistanceWalkedModified, player.distanceWalkedModified, partialTicks);
		float flap = MathHelper.clamp_float((float) y * 10.0F, LEAST_FLAP, MOST_FLAP) + MathHelper.sin(walked * 6.0F) * 32.0F * bob;

		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		renderer.bindTexture(player.getLocationCape());
		GlStateManager.pushMatrix();
		ItemStack chest = player.getCurrentArmor(CHEST);
		if (chest != null && chest.getItem() instanceof ItemArmor) {
			GlStateManager.translate(0.0F, -0.053125F, 0.06875F);
		}
		boolean isSneaking = renderer.getMainModel().isSneak;
		if (isSneaking) {
			GlStateManager.translate(0.0F, SNEAKING_DROP, 0.0F);
		}
		// The body turns with a swing.
		GlStateManager.rotate(renderer.getMainModel().bipedBody.rotateAngleY / RADIAN, 0.0F, 1.0F, 0.0F);
		if (isSneaking) {
			GlStateManager.rotate(SNEAKING_BEND, 1.0F, 0.0F, 0.0F);
		}
		GlStateManager.translate(0.0F, 0.0F, 0.125F);
		GlStateManager.rotate(6.0F + lean / 2.0F + flap, 1.0F, 0.0F, 0.0F);
		GlStateManager.rotate(swing / 2.0F, 0.0F, 0.0F, 1.0F);
		GlStateManager.rotate(180.0F - swing / 2.0F, 0.0F, 1.0F, 0.0F);
		if (isSneaking) {
			GlStateManager.translate(0.0F, -OLDER_DROP, 0.0F);
		}
		renderer.getMainModel().renderCape(MODEL_SCALE);
		GlStateManager.popMatrix();
	}

	private static double between(final double before, final double now, final float partialTicks) {
		return before + (now - before) * partialTicks;
	}
}
