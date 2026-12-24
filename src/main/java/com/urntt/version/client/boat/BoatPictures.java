package com.urntt.version.client.boat;

import com.urntt.version.VersionMod;
import com.urntt.version.boat.Boats;
import com.urntt.version.boat.RowedBoat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

/** Draws newer boats ({@code AbstractBoatRenderer}). */
public final class BoatPictures {
	/** The radius of a boat's shadow. */
	public static final float SHADOW = 0.8F;
	private static final ResourceLocation TEXTURE = new ResourceLocation(VersionMod.MOD_ID, "textures/entity/boat/oak.png");
	private static final double HEIGHT = 0.375;
	private static final NewerBoatModel MODEL = new NewerBoatModel();
	/** The boats of this frame that keep water out. */
	private static final List<Drawn> DRY = new ArrayList<>();

	private BoatPictures() {
	}

	/**
	 * Draws {@code boat}.
	 *
	 * @param yaw the boat's yaw as 1.8.9 counts it
	 */
	public static void draw(final EntityBoat boat, final double x, final double y, final double z, final float yaw, final float partialTicks) {
		RowedBoat rowed = RowedBoat.of(boat);
		Drawn drawn = new Drawn(x, y, z, Boats.heading(boat) - boat.rotationYaw + yaw, rocking(boat, partialTicks));
		Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
		drawn.start();
		MODEL.draw(rowed.oar(0, partialTicks), rowed.oar(1, partialTicks));
		GlStateManager.popMatrix();
		if (!rowed.isUnderWater()) {
			DRY.add(drawn);
		}
	}

	/** By how many degrees a hit rolls the boat. */
	private static float rocking(final EntityBoat boat, final float partialTicks) {
		float time = boat.getTimeSinceHit() - partialTicks;
		float damage = Math.max(boat.getDamageTaken() - partialTicks, 0.0F);
		return time > 0.0F ? MathHelper.sin(time) * time * damage / 10.0F * boat.getForwardDirection() : 0.0F;
	}

	/** Called before the world's entities are drawn. */
	public static void startFrame() {
		DRY.clear();
	}

	/**
	 * Called after all entities, and before the water: lets the water behind the boats' insides not be drawn. The passengers' legs are
	 * there as well.
	 */
	public static void keepWaterOut() {
		if (!DRY.isEmpty()) {
			GlStateManager.colorMask(false, false, false, false);
			GlStateManager.disableAlpha();
			for (Drawn boat : DRY) {
				boat.start();
				MODEL.drawInside();
				GlStateManager.popMatrix();
			}
			GlStateManager.enableAlpha();
			GlStateManager.colorMask(true, true, true, true);
			DRY.clear();
		}
	}

	/** Where a boat is drawn. */
	private static final class Drawn {
		private final double x;
		private final double y;
		private final double z;
		private final float heading;
		private final float rocking;

		private Drawn(final double x, final double y, final double z, final float heading, final float rocking) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.heading = heading;
			this.rocking = rocking;
		}

		private void start() {
			GlStateManager.pushMatrix();
			GlStateManager.translate(this.x, this.y + HEIGHT, this.z);
			GlStateManager.rotate(180.0F - this.heading, 0.0F, 1.0F, 0.0F);
			GlStateManager.rotate(this.rocking, 1.0F, 0.0F, 0.0F);
			GlStateManager.scale(-1.0F, -1.0F, 1.0F);
			GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
		}
	}
}
