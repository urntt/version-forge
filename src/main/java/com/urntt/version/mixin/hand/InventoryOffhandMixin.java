package com.urntt.version.mixin.hand;

import com.urntt.version.hand.Offhand;
import com.urntt.version.hand.OffhandHolder;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps the item of the {@link Offhand} in the player's inventory. {@code getSizeInventory} does not count it, so mods that
 * go through all slots do not meet it, but whoever asks for its slot gets it.
 */
@Mixin(InventoryPlayer.class)
public abstract class InventoryOffhandMixin implements OffhandHolder {
	/** The newer game saves it under the same number; 1.8.9 leaves it out. */
	@Unique
	private static final byte version$SAVED_SLOT = -106;
	@Unique
	private static final int version$PICKED_UP_ANIMATION = 5;

	@Shadow
	public EntityPlayer player;
	@Shadow
	public ItemStack[] mainInventory;
	@Shadow
	public int currentItem;
	@Unique
	private ItemStack version$offhand;

	@Shadow
	public abstract ItemStack getCurrentItem();

	@Override
	public ItemStack version$getOffhand() {
		return this.version$offhand;
	}

	@Override
	public void version$setOffhand(final ItemStack stack) {
		this.version$offhand = stack;
	}

	@Inject(method = "getStackInSlot", at = @At("HEAD"), cancellable = true)
	private void version$getSlot(final int index, final CallbackInfoReturnable<ItemStack> cir) {
		if (index == Offhand.SLOT) {
			cir.setReturnValue(this.version$offhand);
		}
	}

	@Inject(method = "setInventorySlotContents", at = @At("HEAD"), cancellable = true)
	private void version$setSlot(final int index, final ItemStack stack, final CallbackInfo info) {
		if (index == Offhand.SLOT) {
			this.version$offhand = stack;
			info.cancel();
		}
	}

	@Inject(method = "removeStackFromSlot", at = @At("HEAD"), cancellable = true)
	private void version$emptySlot(final int index, final CallbackInfoReturnable<ItemStack> cir) {
		if (index == Offhand.SLOT) {
			cir.setReturnValue(this.version$takeOffhand(Integer.MAX_VALUE));
		}
	}

	@Inject(method = "decrStackSize", at = @At("HEAD"), cancellable = true)
	private void version$takeFromSlot(final int index, final int count, final CallbackInfoReturnable<ItemStack> cir) {
		if (index == Offhand.SLOT) {
			cir.setReturnValue(this.version$takeOffhand(count));
		}
	}

	@Unique
	private ItemStack version$takeOffhand(final int count) {
		ItemStack stack = this.version$offhand;
		if (stack != null && stack.stackSize > count) {
			return stack.splitStack(count);
		}
		this.version$offhand = null;
		return stack;
	}

	/** Items like those in the offhand go there, unless there is room in the main hand ({@code Inventory.getSlotWithRemainingSpace}). */
	@Inject(method = "storePartialItemStack", at = @At("HEAD"), cancellable = true)
	private void version$addToOffhand(final ItemStack stack, final CallbackInfoReturnable<Integer> cir) {
		int room = version$room(this.version$offhand, stack);
		if (room > 0 && version$room(this.getCurrentItem(), stack) <= 0) {
			int added = Math.min(room, stack.stackSize);
			this.version$offhand.stackSize += added;
			this.version$offhand.animationsToGo = version$PICKED_UP_ANIMATION;
			cir.setReturnValue(stack.stackSize - added);
		}
	}

	/** How many items like {@code added} fit onto {@code stack}. */
	@Unique
	private static int version$room(final ItemStack stack, final ItemStack added) {
		return stack != null && stack.isStackable() && stack.isItemEqual(added) && ItemStack.areItemStackTagsEqual(stack, added)
				? stack.getMaxStackSize() - stack.stackSize : 0;
	}

	/** Arrows in the hands are shot first ({@code ProjectileWeaponItem.getHeldProjectile}). */
	@Inject(method = "consumeInventoryItem", at = @At("HEAD"), cancellable = true)
	private void version$consumeOffhand(final Item item, final CallbackInfoReturnable<Boolean> cir) {
		if (this.version$offhand != null && this.version$offhand.getItem() == item) {
			if (--this.version$offhand.stackSize <= 0) {
				this.version$offhand = null;
			}
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "hasItem", at = @At("HEAD"), cancellable = true)
	private void version$hasInOffhand(final Item item, final CallbackInfoReturnable<Boolean> cir) {
		if (this.version$offhand != null && this.version$offhand.getItem() == item) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "hasItemStack", at = @At("HEAD"), cancellable = true)
	private void version$hasInOffhand(final ItemStack stack, final CallbackInfoReturnable<Boolean> cir) {
		if (this.version$offhand != null && this.version$offhand.isItemEqual(stack)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "clearMatchingItems", at = @At("RETURN"), cancellable = true)
	private void version$clearOffhand(final Item item, final int metadata, final int count, final NBTTagCompound tag,
			final CallbackInfoReturnable<Integer> cir) {
		ItemStack stack = this.version$offhand;
		int cleared = cir.getReturnValue();
		if (stack == null || item != null && stack.getItem() != item || metadata > -1 && stack.getMetadata() != metadata
				|| tag != null && !NBTUtil.func_181123_a(tag, stack.getTagCompound(), true) || count > 0 && cleared >= count) {
			return;
		}
		int more = count <= 0 ? stack.stackSize : Math.min(count - cleared, stack.stackSize);
		if (count != 0) {
			this.version$takeOffhand(more);
		}
		cir.setReturnValue(cleared + more);
	}

	/** Such as a map, which only shows what is around the player while they hold it. */
	@Inject(method = "decrementAnimations", at = @At("HEAD"))
	private void version$tickOffhand(final CallbackInfo info) {
		if (this.version$offhand != null && !Offhand.isActing(this.player)) {
			// Items look for themselves in the slot they are told.
			Offhand.act(this.player, () -> this.getCurrentItem().updateAnimation(this.player.worldObj, this.player, this.currentItem, true));
		}
	}

	@Inject(method = "dropAllItems", at = @At("HEAD"))
	private void version$dropOffhand(final CallbackInfo info) {
		if (this.version$offhand != null) {
			this.player.dropItem(this.version$offhand, true, false);
			this.version$offhand = null;
		}
	}

	@Inject(method = "clear", at = @At("HEAD"))
	private void version$clearOffhand(final CallbackInfo info) {
		this.version$offhand = null;
	}

	@Inject(method = "copyInventory", at = @At("HEAD"))
	private void version$copyOffhand(final InventoryPlayer other, final CallbackInfo info) {
		this.version$offhand = ItemStack.copyItemStack(((OffhandHolder) other).version$getOffhand());
	}

	@Inject(method = "writeToNBT", at = @At("HEAD"))
	private void version$saveOffhand(final NBTTagList list, final CallbackInfoReturnable<NBTTagList> cir) {
		if (this.version$offhand != null) {
			NBTTagCompound tag = new NBTTagCompound();
			tag.setByte("Slot", version$SAVED_SLOT);
			this.version$offhand.writeToNBT(tag);
			list.appendTag(tag);
		}
	}

	@Inject(method = "readFromNBT", at = @At("HEAD"))
	private void version$loadOffhand(final NBTTagList list, final CallbackInfo info) {
		this.version$offhand = null;
		for (int i = 0; i < list.tagCount(); i++) {
			NBTTagCompound tag = list.getCompoundTagAt(i);
			if (tag.getByte("Slot") == version$SAVED_SLOT) {
				this.version$offhand = ItemStack.loadItemStackFromNBT(tag);
			}
		}
	}
}
