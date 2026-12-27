package com.urntt.version.mixin.potion;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.potion.PotionEvents;
import com.urntt.version.potion.PotionItems;
import com.urntt.version.potion.TippedArrow;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#TIPPED_ARROWS}: arrows that carry a potion ({@code Arrow}). */
@Mixin(EntityArrow.class)
public abstract class ArrowPotionMixin extends Entity implements TippedArrow {
	@Unique
	private static final String version$SAVED = "VersionPotion";
	/** How long the potion lasts on an arrow that sticks in a block. */
	@Unique
	private static final int version$DRYING_TICKS = 600;
	@Unique
	private static final int version$COMPOUND = 10;

	@Shadow
	private boolean inGround;
	@Shadow
	private int ticksInGround;
	@Unique
	private ItemStack version$potion;

	private ArrowPotionMixin(final World world) {
		super(world);
	}

	@Override
	public ItemStack version$potion() {
		return this.version$potion;
	}

	@Override
	public void version$setPotion(final ItemStack potion) {
		this.version$potion = potion;
	}

	@Unique
	private boolean version$isTipped() {
		return this.version$potion != null && VersionRules.version(Features.TIPPED_ARROWS, this.worldObj) == GameVersion.V26_4_1;
	}

	/** Where vanilla tells that the arrow has hurt a living entity. */
	@Redirect(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;setArrowCountInEntity(I)V"))
	private void version$onHurt(final EntityLivingBase victim, final int arrows) {
		victim.setArrowCountInEntity(arrows);
		this.version$affect(victim);
	}

	@Override
	public void version$affect(final EntityLivingBase victim) {
		if (this.version$isTipped()) {
			for (PotionEffect effect : PotionItems.effects(this.version$potion)) {
				victim.addPotionEffect(effect);
			}
		}
	}

	@Inject(method = "onUpdate", at = @At("RETURN"))
	private void version$dry(final CallbackInfo info) {
		if (!this.worldObj.isRemote && this.version$potion != null && this.inGround && this.ticksInGround >= version$DRYING_TICKS) {
			this.version$potion = null;
			PotionEvents.tell(this);
		}
	}

	@ModifyArg(method = "onCollideWithPlayer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/player/InventoryPlayer;addItemStackToInventory(Lnet/minecraft/item/ItemStack;)Z"))
	private ItemStack version$pickUp(final ItemStack arrow) {
		return this.version$isTipped() ? this.version$potion.copy() : arrow;
	}

	@Inject(method = "writeEntityToNBT", at = @At("RETURN"))
	private void version$save(final NBTTagCompound tag, final CallbackInfo info) {
		if (this.version$potion != null) {
			tag.setTag(version$SAVED, this.version$potion.writeToNBT(new NBTTagCompound()));
		}
	}

	@Inject(method = "readEntityFromNBT", at = @At("RETURN"))
	private void version$load(final NBTTagCompound tag, final CallbackInfo info) {
		ItemStack potion = tag.hasKey(version$SAVED, version$COMPOUND)
				? ItemStack.loadItemStackFromNBT(tag.getCompoundTag(version$SAVED)) : null;
		this.version$potion = PotionItems.isTipped(potion) ? potion : null;
	}
}
