package com.urntt.version.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/**
 * Items that fly through the world: picked up ones ({@link Features#PICKUP_ANIM}), thrown ones
 * ({@link Features#THROWN_ITEMS}), and fireballs ({@link Features#FIREBALLS}).
 */
public final class WorldItems {
	/** Where 1.7.10 sent a picked up item: half a block below the position, which for the own player was at the eyes. */
	private static final float OLDER_HEIGHT = -0.5F;
	private static final float OLDER_OWN_HEIGHT = 1.12F;

	/** How far the newer game's transform for items on the ground lifts them, in parts of their size. */
	private static final float LIFT = 0.25F;
	/** The newer game's fireballs are items at three times their size, those of blazes at three quarters of it. */
	private static final float FIREBALL_SCALE = 0.75F;

	private WorldItems() {
	}

	/** How high above the feet of {@code collector} an item flies, instead of {@code vanilla}. */
	public static float pickupHeight(final Entity collector, final float vanilla) {
		GameVersion version = VersionRules.client(Features.PICKUP_ANIM);
		if (version == GameVersion.V26_4_1) {
			return collector.getEyeHeight() / 2.0F;
		}
		if (version == GameVersion.V1_7_10) {
			return collector == Minecraft.getMinecraft().thePlayer ? OLDER_OWN_HEIGHT : OLDER_HEIGHT;
		}
		return vanilla;
	}

	/** Moves a thrown item to where the newer game and 1.7.10 draw it, after vanilla turned and scaled it. */
	public static void placeThrown() {
		if (VersionRules.client(Features.THROWN_ITEMS) == GameVersion.V26_4_1) {
			liftAndTurn();
		}
	}

	/** Lifts an item in the direction that is up on the screen, and shows its front, both in the scale of half a block. */
	private static void liftAndTurn() {
		GlStateManager.translate(0.0F, LIFT, 0.0F);
		GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
	}

	/** Draws a fireball as an item. {@code scale} is how wide vanilla draws it. */
	public static void drawFireball(final RenderManager manager, final float scale, final double x, final double y, final double z) {
		Minecraft client = Minecraft.getMinecraft();
		float size = scale * FIREBALL_SCALE;
		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y, (float) z);
		GlStateManager.enableRescaleNormal();
		GlStateManager.scale(size, size, size);
		GlStateManager.rotate(-manager.playerViewY, 0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(manager.playerViewX, 1.0F, 0.0F, 0.0F);
		liftAndTurn();
		client.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
		client.getRenderItem().renderItem(new ItemStack(Items.fire_charge), TransformType.GROUND);
		GlStateManager.disableRescaleNormal();
		GlStateManager.popMatrix();
	}
}
