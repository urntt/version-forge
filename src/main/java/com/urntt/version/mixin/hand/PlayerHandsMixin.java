package com.urntt.version.mixin.hand;

import com.urntt.version.hand.Offhand;
import com.urntt.version.hand.TwoHandedPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What the {@link Offhand} of a player does, and items in use there. */
@Mixin(EntityPlayer.class)
public abstract class PlayerHandsMixin implements TwoHandedPlayer {
	@Unique
	private boolean version$isLeftHanded;
	@Unique
	private boolean version$swingsOffhand;
	@Unique
	private boolean version$usesOffhand;
	@Unique
	private int version$offhandSlot = NO_SLOT;
	/** Whether the use of the offhand's item is ending. */
	@Unique
	private boolean version$endsOffhandUse;

	@Override
	public boolean version$isLeftHanded() {
		return this.version$isLeftHanded;
	}

	@Override
	public void version$setLeftHanded(final boolean isLeftHanded) {
		this.version$isLeftHanded = isLeftHanded;
	}

	@Override
	public boolean version$swingsOffhand() {
		return this.version$swingsOffhand;
	}

	@Override
	public void version$setSwingsOffhand(final boolean swings) {
		this.version$swingsOffhand = swings;
	}

	@Override
	public boolean version$usesOffhand() {
		return this.version$usesOffhand;
	}

	@Override
	public void version$setUsesOffhand(final boolean uses) {
		this.version$usesOffhand = uses;
	}

	@Override
	public int version$offhandSlot() {
		return this.version$offhandSlot;
	}

	@Override
	public void version$setOffhandSlot(final int slot) {
		this.version$offhandSlot = slot;
	}

	/** An item is only in use as long as the hand still holds it. */
	@Redirect(method = "onUpdate",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/InventoryPlayer;getCurrentItem()Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$getUsedItem(final InventoryPlayer inventory) {
		return Offhand.inUse(inventory.player);
	}

	@Inject(method = "setItemInUse", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/EntityPlayer;itemInUse:Lnet/minecraft/item/ItemStack;",
			opcode = Opcodes.PUTFIELD))
	private void version$startUsing(final ItemStack stack, final int duration, final CallbackInfo info) {
		Offhand.use((EntityPlayer) (Object) this);
	}

	@Inject(method = "clearItemInUse", at = @At("HEAD"))
	private void version$stopUsing(final CallbackInfo info) {
		Offhand.stopUsing((EntityPlayer) (Object) this);
	}

	/** Eaten, or let go of: what remains goes to the hand it was in. */
	@Inject(method = {"onItemUseFinish", "stopUsingItem"}, at = @At("HEAD"))
	private void version$startEndOfUse(final CallbackInfo info) {
		this.version$endsOffhandUse = this.version$usesOffhand && Offhand.start((EntityPlayer) (Object) this);
	}

	@Inject(method = {"onItemUseFinish", "stopUsingItem"}, at = @At("RETURN"))
	private void version$finishEndOfUse(final CallbackInfo info) {
		if (this.version$endsOffhandUse) {
			this.version$endsOffhandUse = false;
			Offhand.end((EntityPlayer) (Object) this);
		}
	}
}
