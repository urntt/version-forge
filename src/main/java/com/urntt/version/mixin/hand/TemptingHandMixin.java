package com.urntt.version.mixin.hand;

import com.urntt.version.hand.Offhand;
import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Animals also follow what is in the {@link Offhand}. */
@Mixin(EntityAITempt.class)
public abstract class TemptingHandMixin {
	@Shadow
	private Item temptItem;

	@Redirect(method = "shouldExecute",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;getCurrentEquippedItem()Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$getTemptingItem(final EntityPlayer player) {
		return Offhand.held(player, this.temptItem);
	}
}
