package com.urntt.version.command.data;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Coordinates;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.hand.Offhand;
import com.urntt.version.mixin.command.HorseChestAccessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;

/** Who has items that commands look at and replace: a block or an entity. */
public abstract class ItemHolder {
	/** What 1.8.9 calls the hand of a mob. */
	private static final int OLDER_HAND = 99;
	private static final int OLDER_SADDLE = 400;
	private static final int OLDER_HORSE_ARMOR = 401;
	/** Which places of a horse's own chest come before what it carries. */
	private static final int HORSE_GEAR = 2;

	private ItemHolder() {
	}

	/** Whether there is a place with this number. */
	public abstract boolean has(int slot);

	/** What is there, or null. */
	public abstract ItemStack get(int slot);

	/** Puts a copy of {@code stack}, which may be null, there, and answers with whether it fits. */
	public abstract boolean set(int slot, ItemStack stack);

	/** The entity, or null for a block. */
	public Entity entity() {
		return null;
	}

	/** Everything that is in these places, without the empty ones. */
	public static List<ItemStack> all(final List<ItemHolder> holders, final int[] slots) {
		return holders.stream()
				.flatMap(holder -> Arrays.stream(slots).filter(holder::has).mapToObj(holder::get))
				.filter(stack -> stack != null).collect(Collectors.toList());
	}

	/** Copies of everything that is in these places, with null for the empty ones. */
	public static List<ItemStack> copies(final List<ItemHolder> holders, final int[] slots) {
		List<ItemStack> copies = new ArrayList<>();
		for (ItemHolder holder : holders) {
			Arrays.stream(slots).filter(holder::has).forEach(slot -> copies.add(ItemStack.copyItemStack(holder.get(slot))));
		}
		return copies;
	}

	/** How many of these places there are. */
	public static int count(final List<ItemHolder> holders, final int[] slots) {
		return holders.stream().mapToInt(holder -> (int) Arrays.stream(slots).filter(holder::has).count()).sum();
	}

	/** Reads who is meant. */
	public static Reference read(final CommandReader reader) throws CommandException {
		String kind = reader.choice("entity", "block");
		reader.nextPart();
		if (kind.equals("entity")) {
			Selector selector = Selector.read(reader);
			return (source, invalidKey) -> selector.need(source).stream().map(EntityHolder::new).collect(Collectors.toList());
		}
		Coordinates coordinates = Coordinates.read(reader);
		return (source, invalidKey) -> {
			BlockPos pos = coordinates.loadedAt(source);
			TileEntity block = source.getEntityWorld().getTileEntity(pos);
			if (!(block instanceof IInventory)) {
				throw Replies.failure(source, invalidKey, pos.getX(), pos.getY(), pos.getZ());
			}
			return Collections.singletonList(new BlockHolder((IInventory) block, pos));
		};
	}

	/** Who is meant, wherever the command runs. */
	@FunctionalInterface
	public interface Reference {
		/** @param invalidKey what to say about a block that has no items */
		List<ItemHolder> in(CommandSource source, String invalidKey) throws CommandException;
	}

	/** A block that has items. */
	public static final class BlockHolder extends ItemHolder {
		public final BlockPos pos;
		private final IInventory block;

		private BlockHolder(final IInventory block, final BlockPos pos) {
			this.block = block;
			this.pos = pos;
		}

		@Override
		public boolean has(final int slot) {
			return slot < this.block.getSizeInventory();
		}

		@Override
		public ItemStack get(final int slot) {
			return this.block.getStackInSlot(slot);
		}

		@Override
		public boolean set(final int slot, final ItemStack stack) {
			this.block.setInventorySlotContents(slot, ItemStack.copyItemStack(stack));
			this.block.markDirty();
			return true;
		}
	}

	private static final class EntityHolder extends ItemHolder {
		private final Entity entity;

		private EntityHolder(final Entity entity) {
			this.entity = entity;
		}

		@Override
		public Entity entity() {
			return this.entity;
		}

		@Override
		public boolean has(final int slot) {
			if (this.entity instanceof EntityPlayer) {
				EntityPlayer player = (EntityPlayer) this.entity;
				return slot < player.inventory.mainInventory.length || slot == ItemSlots.MAIN_HAND
						|| slot == ItemSlots.OFFHAND && Offhand.applies(player) || isArmor(slot) || slot == ItemSlots.CHEST
						|| isIn(slot, ItemSlots.ENDER_CHEST, player.getInventoryEnderChest().getSizeInventory())
						|| isIn(slot, ItemSlots.CRAFTING, 4);
			}
			if (this.entity instanceof IInventory) {
				return slot < ((IInventory) this.entity).getSizeInventory();
			}
			if (this.entity instanceof EntityItem || this.entity instanceof EntityItemFrame) {
				return slot == 0;
			}
			if (this.entity instanceof EntityHorse) {
				if (isIn(slot, ItemSlots.HORSE, this.horseChest().getSizeInventory() - HORSE_GEAR) || slot == ItemSlots.SADDLE
						|| slot == ItemSlots.BODY && ((EntityHorse) this.entity).canWearArmor()) {
					return true;
				}
			}
			if (this.entity instanceof EntityVillager
					&& isIn(slot, ItemSlots.VILLAGER, ((EntityVillager) this.entity).getVillagerInventory().getSizeInventory())) {
				return true;
			}
			return this.entity instanceof EntityLivingBase && (slot == ItemSlots.MAIN_HAND || isArmor(slot));
		}

		private static boolean isIn(final int slot, final int first, final int count) {
			return slot >= first && slot < first + count;
		}

		private static boolean isArmor(final int slot) {
			return slot >= ItemSlots.FEET && slot <= ItemSlots.HEAD;
		}

		private IInventory horseChest() {
			return ((HorseChestAccessor) this.entity).version$chest();
		}

		@Override
		public ItemStack get(final int slot) {
			if (this.entity instanceof EntityPlayer) {
				return ofPlayer((EntityPlayer) this.entity, slot);
			}
			if (this.entity instanceof IInventory) {
				return ((IInventory) this.entity).getStackInSlot(slot);
			}
			if (this.entity instanceof EntityItem) {
				return ((EntityItem) this.entity).getEntityItem();
			}
			if (this.entity instanceof EntityItemFrame) {
				return ((EntityItemFrame) this.entity).getDisplayedItem();
			}
			if (slot >= ItemSlots.HORSE) {
				return this.horseChest().getStackInSlot(slot - ItemSlots.HORSE + HORSE_GEAR);
			}
			if (slot == ItemSlots.SADDLE || slot == ItemSlots.BODY) {
				return this.horseChest().getStackInSlot(slot == ItemSlots.SADDLE ? 0 : 1);
			}
			if (slot >= ItemSlots.VILLAGER) {
				return ((EntityVillager) this.entity).getVillagerInventory().getStackInSlot(slot - ItemSlots.VILLAGER);
			}
			return ((EntityLivingBase) this.entity).getEquipmentInSlot(slot == ItemSlots.MAIN_HAND ? 0 : slot - ItemSlots.FEET + 1);
		}

		private static ItemStack ofPlayer(final EntityPlayer player, final int slot) {
			if (slot == ItemSlots.CHEST) {
				return player.inventory.getItemStack();
			}
			if (slot >= ItemSlots.CRAFTING) {
				return ((ContainerPlayer) player.inventoryContainer).craftMatrix.getStackInSlot(slot - ItemSlots.CRAFTING);
			}
			if (slot >= ItemSlots.ENDER_CHEST) {
				return player.getInventoryEnderChest().getStackInSlot(slot - ItemSlots.ENDER_CHEST);
			}
			return slot == ItemSlots.OFFHAND ? Offhand.get(player) : slot == ItemSlots.MAIN_HAND ? player.inventory.getCurrentItem()
					: slot >= ItemSlots.FEET ? player.inventory.armorInventory[slot - ItemSlots.FEET] : player.inventory.mainInventory[slot];
		}

		@Override
		public boolean set(final int slot, final ItemStack stack) {
			ItemStack copy = ItemStack.copyItemStack(stack);
			if (this.entity instanceof EntityPlayer) {
				return this.setOfPlayer((EntityPlayer) this.entity, slot, copy);
			}
			if (this.entity instanceof IInventory) {
				((IInventory) this.entity).setInventorySlotContents(slot, copy);
				return true;
			}
			if (this.entity instanceof EntityItem) {
				if (copy == null) {
					this.entity.setDead();
				} else {
					((EntityItem) this.entity).setEntityItemStack(copy);
				}
				return true;
			}
			if (this.entity instanceof EntityItemFrame) {
				((EntityItemFrame) this.entity).setDisplayedItem(copy);
				return true;
			}
			if (slot >= ItemSlots.VILLAGER && slot < ItemSlots.CHEST && this.entity instanceof EntityVillager) {
				((EntityVillager) this.entity).getVillagerInventory().setInventorySlotContents(slot - ItemSlots.VILLAGER, copy);
				return true;
			}
			int older = slot == ItemSlots.MAIN_HAND ? OLDER_HAND : slot == ItemSlots.SADDLE ? OLDER_SADDLE
					: slot == ItemSlots.BODY ? OLDER_HORSE_ARMOR : slot;
			if (this.entity instanceof EntityLiving && isArmor(slot)) {
				// Any item, as in newer versions; 1.8.9 wants armor that fits.
				this.entity.setCurrentItemOrArmor(slot - ItemSlots.FEET + 1, copy);
				return true;
			}
			return this.entity.replaceItemInInventory(older, copy);
		}

		private boolean setOfPlayer(final EntityPlayer player, final int slot, final ItemStack stack) {
			if (slot == ItemSlots.CHEST) {
				player.inventory.setItemStack(stack);
				if (player instanceof EntityPlayerMP) {
					((EntityPlayerMP) player).updateHeldItem();
				}
			} else if (slot >= ItemSlots.CRAFTING) {
				((ContainerPlayer) player.inventoryContainer).craftMatrix.setInventorySlotContents(slot - ItemSlots.CRAFTING, stack);
			} else if (slot >= ItemSlots.ENDER_CHEST) {
				player.getInventoryEnderChest().setInventorySlotContents(slot - ItemSlots.ENDER_CHEST, stack);
			} else if (slot == ItemSlots.OFFHAND) {
				Offhand.set(player, stack);
			} else if (slot == ItemSlots.MAIN_HAND) {
				player.inventory.setInventorySlotContents(player.inventory.currentItem, stack);
			} else if (slot >= ItemSlots.FEET) {
				player.inventory.armorInventory[slot - ItemSlots.FEET] = stack;
			} else {
				player.inventory.setInventorySlotContents(slot, stack);
			}
			player.openContainer.detectAndSendChanges();
			return true;
		}
	}
}
