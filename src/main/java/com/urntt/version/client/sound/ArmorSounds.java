package com.urntt.version.client.sound;

import com.google.common.collect.ImmutableMap;
import com.urntt.version.VersionRules;
import com.urntt.version.combat.OtherEquipment;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Map;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * {@link Features#ARMOR_SOUNDS}: in 26.4.1 the server plays a sound when someone puts on armor ({@code
 * LivingEntity.onEquipItem}). Here the client notices it: for others from what the server tells about their armor, and
 * for the player from their inventory.
 */
public final class ArmorSounds {
	/** The slots of an entity's equipment: 0 is the hand, 1 the feet, and 4 the head. */
	private static final int FEET = 1;
	private static final int HEAD = 4;
	private static final int PIECES = 4;
	/** The server tells what a new entity wears right after it tells of the entity, which is no putting on. */
	private static final int NEW_ENTITY_TICKS = 5;
	/** Not by a switch or in an enum map, which would not take materials that other mods add later. */
	private static final Map<ItemArmor.ArmorMaterial, String> SOUNDS = ImmutableMap.of(ItemArmor.ArmorMaterial.LEATHER, NewerSounds.ARMOR_LEATHER,
			ItemArmor.ArmorMaterial.CHAIN, NewerSounds.ARMOR_CHAIN, ItemArmor.ArmorMaterial.IRON, NewerSounds.ARMOR_IRON,
			ItemArmor.ArmorMaterial.GOLD, NewerSounds.ARMOR_GOLD, ItemArmor.ArmorMaterial.DIAMOND, NewerSounds.ARMOR_DIAMOND);

	/** The player whose armor {@link #worn} is, or {@code null} until the server has sent the player's inventory. */
	private EntityPlayerSP player;
	private final ItemStack[] worn = new ItemStack[PIECES];

	/**
	 * Forgets the player, who left the world. A disconnect is only reported on a network thread, so it could come after
	 * the next server has sent the player's inventory.
	 */
	@SubscribeEvent
	public void onWorldUnload(final WorldEvent.Unload event) {
		// The integrated server unloads its worlds on its own thread.
		if (event.world.isRemote) {
			this.player = null;
		}
	}

	/** The server sent all of the player's inventory, as it does when they join, respawn, or change the dimension. */
	public void onInventory(final EntityPlayerSP owner) {
		// Later on, the server only sends all of it to correct the client, or when a command changed it.
		if (this.player != owner) {
			this.player = owner;
			this.remember();
		}
	}

	private void remember() {
		for (int piece = 0; piece < PIECES; piece++) {
			this.worn[piece] = ItemStack.copyItemStack(this.player.getCurrentArmor(piece));
		}
	}

	@SubscribeEvent
	public void onPlayerTick(final TickEvent.PlayerTickEvent event) {
		if (event.phase != TickEvent.Phase.END || event.player != this.player) {
			return;
		}
		for (int piece = 0; piece < PIECES; piece++) {
			playIfPutOn(this.player, FEET + piece, this.worn[piece], this.player.getCurrentArmor(piece));
		}
		this.remember();
	}

	/** The server tells that {@code entity} now has {@code stack} in {@code slot} of its equipment. */
	public static void onEquipment(final Entity entity, final int slot, final ItemStack stack) {
		if (slot >= FEET && slot <= HEAD && entity instanceof EntityLivingBase && entity.ticksExisted >= NEW_ENTITY_TICKS) {
			EntityLivingBase wearer = (EntityLivingBase) entity;
			playIfPutOn(wearer, slot, wearer.getEquipmentInSlot(slot), stack);
		}
	}

	private static void playIfPutOn(final EntityLivingBase wearer, final int slot, final ItemStack before, final ItemStack after) {
		if (VersionRules.client(Features.ARMOR_SOUNDS) != GameVersion.V26_4_1 || after == null || isSame(before, after)
				|| wearer.isSilent() || wearer instanceof EntityPlayer && ((EntityPlayer) wearer).isSpectator()) {
			return;
		}
		String sound = soundOf(after, slot);
		if (sound != null) {
			NewerSounds.play(sound, wearer.posX, wearer.posY, wearer.posZ, 1.0F, 1.0F);
		}
	}

	/** Whether {@code after} can be {@code before} after some hits: what is worn only wears off. */
	private static boolean isSame(final ItemStack before, final ItemStack after) {
		return before != null && before.getItem() == after.getItem() && before.getItemDamage() <= after.getItemDamage()
				&& ItemStack.areItemStackTagsEqual(before, after);
	}

	/** The sound of putting {@code stack} on in {@code slot}, or {@code null} if it does not belong there. */
	private static String soundOf(final ItemStack stack, final int slot) {
		Item item = stack.getItem();
		if (item instanceof ItemArmor) {
			ItemArmor armor = (ItemArmor) item;
			// Armor counts from the head on.
			return armor.armorType == HEAD - slot ? soundOf(armor.getArmorMaterial()) : null;
		}
		boolean isHead = item == Items.skull || item == Item.getItemFromBlock(Blocks.pumpkin);
		return isHead && slot == HEAD ? NewerSounds.ARMOR_GENERIC : null;
	}

	private static String soundOf(final ItemArmor.ArmorMaterial material) {
		String sound = SOUNDS.get(material);
		if (sound == null) {
			// A mod's own material.
			sound = OtherEquipment.sound(material);
		}
		return sound == null ? NewerSounds.ARMOR_GENERIC : sound;
	}
}
