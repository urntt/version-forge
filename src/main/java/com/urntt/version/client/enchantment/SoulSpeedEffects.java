package com.urntt.version.client.enchantment;

import com.urntt.version.client.sound.NewerSounds;
import com.urntt.version.enchantment.NewerEnchantment;
import com.urntt.version.enchantment.SoulSpeed;
import com.urntt.version.tick.Ticks;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/** The souls and sounds of whoever runs over soul sand with {@link SoulSpeed}. In newer versions, the server sends them. */
public final class SoulSpeedEffects {
	private static final int PERIOD = 5;
	private static final double LEAST_MOVEMENT = 1.0E-5 / 20.0;
	private static final double HEIGHT = 0.1;
	private static final double RISING = 0.1;
	private static final double DRIFT = -0.2;
	private static final float SOUND_CHANCE = 0.35F;
	private static final float VOLUME = 0.6F;

	private SoulSpeedEffects() {
	}

	/** Called in every tick of the client's world. */
	public static void tick(final World world) {
		if (!NewerEnchantment.SOUL_SPEED.exists()) {
			return;
		}
		for (Entity entity : world.loadedEntityList.toArray(new Entity[0])) {
			if (entity instanceof EntityLivingBase && entity.ticksExisted % PERIOD == 0 && !Ticks.isFrozen(entity)
					&& SoulSpeed.level((EntityLivingBase) entity) > 0 && isWalkingOnSoulSand((EntityLivingBase) entity)) {
				show(world, (EntityLivingBase) entity);
			}
		}
	}

	private static boolean isWalkingOnSoulSand(final EntityLivingBase entity) {
		double x = entity.posX - entity.prevPosX;
		double z = entity.posZ - entity.prevPosZ;
		return entity.onGround && x * x + z * z >= LEAST_MOVEMENT * LEAST_MOVEMENT && SoulSpeed.isOnSoulSand(entity)
				&& !(entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isFlying);
	}

	private static void show(final World world, final EntityLivingBase entity) {
		Random random = entity.getRNG();
		Minecraft.getMinecraft().effectRenderer.addEffect(new SoulParticle(world,
				entity.posX + (random.nextDouble() - 0.5) * entity.width, entity.getEntityBoundingBox().minY + HEIGHT,
				entity.posZ + (random.nextDouble() - 0.5) * entity.width, (entity.posX - entity.prevPosX) * DRIFT, RISING,
				(entity.posZ - entity.prevPosZ) * DRIFT));
		if (random.nextFloat() < SOUND_CHANCE) {
			NewerSounds.play(NewerSounds.SOUL_ESCAPE, entity.posX, entity.posY, entity.posZ, VOLUME, 0.6F + random.nextFloat() * 0.4F);
		}
	}
}
