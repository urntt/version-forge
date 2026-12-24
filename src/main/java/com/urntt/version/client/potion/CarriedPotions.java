package com.urntt.version.client.potion;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import com.urntt.version.network.PotionPayload;
import com.urntt.version.potion.CarriesPotion;
import com.urntt.version.potion.PotionItems;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** The arrows and thrown potions that the server says more about than vanilla does. */
public final class CarriedPotions {
	/** How often an arrow that sticks in a block gives off a particle, and how many others do in each tick. */
	private static final int STUCK_TICKS = 5;
	private static final int FLYING_PARTICLES = 2;
	/** What the potion gives off when it dries. */
	private static final int DRYING_PARTICLES = 20;

	private CarriedPotions() {
	}

	/** Called when the server tells what an entity carries. */
	public static void onTold(final PotionPayload told) {
		World world = Minecraft.getMinecraft().theWorld;
		Entity entity = world == null ? null : world.getEntityByID(told.entityId());
		if (!(entity instanceof CarriesPotion)) {
			return;
		}
		CarriesPotion carrier = (CarriesPotion) entity;
		if (told.potion() == null && entity instanceof EntityArrow && isTipped(carrier)) {
			puff(entity, carrier.version$potion(), DRYING_PARTICLES);
		}
		carrier.version$setPotion(told.potion());
	}

	/** Whether the client draws an arrow as a tipped one. */
	public static boolean isTipped(final CarriesPotion arrow) {
		return PotionItems.isTipped(arrow.version$potion()) && ClientProxy.controller().draws(Features.TIPPED_ARROWS);
	}

	/** Called after each tick of an arrow ({@code Arrow.tick}). */
	public static void trail(final EntityArrow arrow, final boolean isStuck, final int stuckTicks) {
		CarriesPotion carrier = (CarriesPotion) arrow;
		if (isTipped(carrier) && (!isStuck || stuckTicks % STUCK_TICKS == 0)) {
			puff(arrow, carrier.version$potion(), isStuck ? 1 : FLYING_PARTICLES);
		}
	}

	private static void puff(final Entity entity, final ItemStack potion, final int count) {
		int color = color(potion);
		Random random = entity.worldObj.rand;
		for (int i = 0; i < count; i++) {
			PotionParticles.show(entity.posX + entity.width * (random.nextDouble() - 0.5), entity.posY + entity.height * random.nextDouble(),
					entity.posZ + entity.width * (random.nextDouble() - 0.5), color, false);
		}
	}

	/** The color of a tipped arrow. */
	public static int color(final ItemStack arrow) {
		return PotionColors.shown(PotionItems.color(PotionItems.effects(arrow)));
	}
}
