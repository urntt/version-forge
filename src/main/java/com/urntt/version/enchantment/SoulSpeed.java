package com.urntt.version.enchantment;

import com.urntt.version.feature.Features;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;

/**
 * Soul Speed of {@link Features#WALKER_ENCHANTS}: the wearer is faster on soul sand, which does not slow them, and wears the
 * boots out. The server changes the speed as it does for the Speed effect, so clients without the mod know it, too.
 */
public final class SoulSpeed {
	private static final UUID MODIFIER = UUID.fromString("87f46a96-686f-4796-b035-22e16ee9e038");
	private static final double BASE = 0.0405;
	private static final double PER_LEVEL = 0.0105;
	private static final float WEAR_CHANCE = 0.04F;
	/** How far below the feet the block that affects the movement is ({@code Entity.getBlockPosBelowThatAffectsMyMovement}). */
	private static final double DEPTH = 0.500001F;

	private SoulSpeed() {
	}

	/** The level of what {@code wearer} has on their feet. */
	public static int level(final EntityLivingBase wearer) {
		return NewerEnchantment.SOUL_SPEED.level(wearer.getEquipmentInSlot(FrostWalker.BOOTS), wearer.worldObj);
	}

	public static boolean isOnSoulSand(final Entity entity) {
		return entity.worldObj.getBlockState(new BlockPos(entity.posX, entity.posY - DEPTH, entity.posZ)).getBlock() == Blocks.soul_sand;
	}

	/** Called on the server in every tick. {@code moved} says whether {@code wearer} is in another block than before. */
	public static void tick(final EntityLivingBase wearer, final boolean moved) {
		IAttributeInstance speed = wearer.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
		AttributeModifier active = speed.getModifier(MODIFIER);
		int level = level(wearer);
		if (level == 0 && active == null) {
			return;
		}
		boolean isFlying = wearer instanceof EntityPlayer && ((EntityPlayer) wearer).capabilities.isFlying;
		boolean onSoulSand = isOnSoulSand(wearer);
		// A jump does not end it.
		boolean applies = level > 0 && !wearer.isRiding() && !isFlying && (onSoulSand || active != null && !wearer.onGround);
		double amount = BASE + PER_LEVEL * (level - 1);
		if (active != null && (!applies || active.getAmount() != amount)) {
			speed.removeModifier(active);
			active = null;
		}
		if (applies && active == null) {
			speed.applyModifier(new AttributeModifier(MODIFIER, "Soul Speed", amount, 0).setSaved(false));
		}
		if (applies && moved && onSoulSand && wearer.onGround && wearer.getRNG().nextFloat() < WEAR_CHANCE) {
			ItemStack boots = wearer.getEquipmentInSlot(FrostWalker.BOOTS);
			boots.damageItem(1, wearer);
			if (boots.stackSize == 0) {
				wearer.setCurrentItemOrArmor(FrostWalker.BOOTS, null);
			}
		}
	}
}
