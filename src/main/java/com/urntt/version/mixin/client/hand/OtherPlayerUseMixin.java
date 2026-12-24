package com.urntt.version.mixin.client.hand;

import com.mojang.authlib.GameProfile;
import com.urntt.version.hand.Offhand;
import com.urntt.version.hand.TwoHandedPlayer;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 1.8.9's server only tells that another player uses an item, so the client takes that of the main hand. */
@Mixin(EntityOtherPlayerMP.class)
public abstract class OtherPlayerUseMixin extends AbstractClientPlayer {
	@Shadow
	private boolean isItemInUse;

	protected OtherPlayerUseMixin(final World world, final GameProfile profile) {
		super(world, profile);
	}

	/** Asked while the player does not use an item yet. */
	@Redirect(method = "onUpdate",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityOtherPlayerMP;isEating()Z", ordinal = 0))
	private boolean version$startWithOffhand(final EntityOtherPlayerMP player) {
		ItemStack offhand = ((TwoHandedPlayer) player).version$usesOffhand() ? Offhand.get(player) : null;
		if (offhand == null || !player.isEating()) {
			return player.isEating();
		}
		player.setItemInUse(offhand, offhand.getMaxItemUseDuration());
		this.isItemInUse = true;
		return false;
	}
}
