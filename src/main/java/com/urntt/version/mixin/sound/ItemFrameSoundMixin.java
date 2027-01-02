package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: what players do with an item frame ({@code ItemFrame}). */
@Mixin(EntityItemFrame.class)
public abstract class ItemFrameSoundMixin {
	@Shadow
	public abstract ItemStack getDisplayedItem();

	@Inject(method = "interactFirst", at = @At("HEAD"))
	private void version$soundUse(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		if (this.getDisplayedItem() != null) {
			MoreSounds.play((Entity) (Object) this, "entity.item_frame.rotate_item");
		} else if (player.getHeldItem() != null) {
			MoreSounds.play((Entity) (Object) this, "entity.item_frame.add_item");
		}
	}

	/** The second way out is the one on which only the item falls. */
	@Inject(method = "attackEntityFrom", at = @At(value = "RETURN", ordinal = 1))
	private void version$soundEmptying(final DamageSource source, final float amount, final CallbackInfoReturnable<Boolean> cir) {
		MoreSounds.play((Entity) (Object) this, "entity.item_frame.remove_item");
	}
}
