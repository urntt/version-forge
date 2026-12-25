package com.urntt.version.potion;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.hand.Offhand;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionHelper;
import net.minecraft.util.MathHelper;

/**
 * The items of {@link Features#LINGERING_POTIONS} and {@link Features#TIPPED_ARROWS}. They are vanilla's splash potions and
 * arrows with a mark in their data, so players without the mod and worlds opened without it have those instead.
 */
public final class PotionItems {
	/** Marks a splash potion that lingers. */
	public static final String LINGERS = "VersionLingering";
	/** The number of the potion, as {@link ItemPotion} counts, that an arrow is tipped with. */
	public static final String TIP = "VersionPotion";
	/** Where vanilla looks for the effects of a potion that is none of its own. */
	public static final String CUSTOM_EFFECTS = "CustomPotionEffects";
	/** What 26.4.1 leaves of the time that the potion lasts when someone drinks it. */
	private static final float LINGERING_PART = 0.25F;
	private static final float TIP_PART = 0.125F;
	private static final int SPLASH = 16384;
	private static final int DRINKABLE = 8192;
	private static final int COMPOUND = 10;
	private static final int LIST = 9;
	private static final int NUMBER = 99;

	private PotionItems() {
	}

	public static boolean isLingering(final ItemStack stack) {
		return stack != null && stack.getItem() == Items.potionitem && ItemPotion.isSplash(stack.getMetadata()) && stack.hasTagCompound()
				&& stack.getTagCompound().getBoolean(LINGERS);
	}

	/** Whether {@code stack} is a lingering potion on the side that the current thread belongs to. */
	public static boolean lingersHere(final ItemStack stack) {
		return isLingering(stack) && VersionRules.here(Features.LINGERING_POTIONS) == GameVersion.V26_4_1;
	}

	/** What {@code splash}, a splash potion, becomes with dragon's breath. */
	public static ItemStack lingering(final ItemStack splash) {
		ItemStack lingering = splash.copy();
		lingering.setTagInfo(LINGERS, new NBTTagByte((byte) 1));
		return lingering;
	}

	public static boolean isTipped(final ItemStack stack) {
		return stack != null && stack.getItem() == Items.arrow && stack.hasTagCompound() && stack.getTagCompound().hasKey(TIP, NUMBER);
	}

	/** Whether {@code stack} is a tipped arrow on the side that the current thread belongs to. */
	public static boolean isTippedHere(final ItemStack stack) {
		return isTipped(stack) && VersionRules.here(Features.TIPPED_ARROWS) == GameVersion.V26_4_1;
	}

	/** Arrows with what {@code potion}, a lingering potion, holds. */
	public static ItemStack tipped(final ItemStack potion, final int count) {
		ItemStack arrows = new ItemStack(Items.arrow, count);
		arrows.setTagInfo(TIP, new NBTTagInt(potion.getMetadata() & ~SPLASH));
		if (hasCustomEffects(potion)) {
			arrows.setTagInfo(CUSTOM_EFFECTS, potion.getTagCompound().getTag(CUSTOM_EFFECTS).copy());
		}
		return arrows;
	}

	private static boolean hasCustomEffects(final ItemStack stack) {
		return stack.hasTagCompound() && stack.getTagCompound().hasKey(CUSTOM_EFFECTS, LIST);
	}

	/** What a cloud of the lingering {@code potion}, or a hit by the tipped arrow {@code potion}, does. */
	public static List<PotionEffect> effects(final ItemStack potion) {
		boolean isTip = isTipped(potion);
		int number = isTip ? potion.getTagCompound().getInteger(TIP) : potion.getMetadata();
		ItemStack drink = new ItemStack(Items.potionitem, 1, number & ~SPLASH);
		if (hasCustomEffects(potion)) {
			drink.setTagInfo(CUSTOM_EFFECTS, potion.getTagCompound().getTag(CUSTOM_EFFECTS));
		}
		List<PotionEffect> whole = Items.potionitem.getEffects(drink);
		if (whole == null) {
			return Collections.emptyList();
		}
		List<PotionEffect> effects = new ArrayList<>();
		for (PotionEffect effect : whole) {
			int duration = Math.max(MathHelper.floor_float(effect.getDuration() * (isTip ? TIP_PART : LINGERING_PART)), 1);
			effects.add(new PotionEffect(effect.getPotionID(), duration, effect.getAmplifier(), effect.getIsAmbient(), effect.getIsShowParticles()));
		}
		return effects;
	}

	/** A potion whose effects are {@link #effects} without a change, for vanilla to describe. */
	public static ItemStack described(final ItemStack potion) {
		ItemStack described = new ItemStack(Items.potionitem, 1, DRINKABLE);
		described.setTagInfo(CUSTOM_EFFECTS, save(effects(potion)));
		return described;
	}

	static NBTTagList save(final List<PotionEffect> effects) {
		NBTTagList list = new NBTTagList();
		for (PotionEffect effect : effects) {
			list.appendTag(effect.writeCustomPotionEffectToNBT(new NBTTagCompound()));
		}
		return list;
	}

	static List<PotionEffect> load(final NBTTagCompound tag, final String name) {
		List<PotionEffect> effects = new ArrayList<>();
		NBTTagList list = tag.getTagList(name, COMPOUND);
		for (int i = 0; i < list.tagCount(); i++) {
			PotionEffect effect = PotionEffect.readCustomPotionEffectFromNBT(list.getCompoundTagAt(i));
			if (effect != null) {
				effects.add(effect);
			}
		}
		return effects;
	}

	/** Blue, or what a resource pack makes of it with OptiFine, which cannot tell before the game has read its settings. */
	public static int waterColor() {
		return PotionHelper.calcPotionLiquidColor(null);
	}

	/** The color that 1.8.9 gives a potion with {@code effects}. Clients draw it as they like. */
	public static int color(final List<PotionEffect> effects) {
		int color = PotionHelper.calcPotionLiquidColor(effects);
		return color == 0 ? waterColor() : color;
	}

	/** The arrow that {@code player} shoots next, or {@code null}: the one that vanilla then takes away. */
	public static ItemStack ammunition(final EntityPlayer player) {
		ItemStack offhand = Offhand.get(player);
		if (offhand != null && offhand.getItem() == Items.arrow) {
			return offhand;
		}
		for (ItemStack stack : player.inventory.mainInventory) {
			if (stack != null && stack.getItem() == Items.arrow) {
				return stack;
			}
		}
		return null;
	}
}
