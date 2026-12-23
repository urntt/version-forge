package com.urntt.version.mixin.combat;

import com.urntt.version.combat.AttackStrength;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every player has an {@link AttackStrength}. */
@Mixin(EntityPlayer.class)
public abstract class AttackStrengthMixin implements AttackStrength.Holder {
	@Unique
	private final AttackStrength version$strength = new AttackStrength();

	@Override
	public AttackStrength version$attackStrength() {
		return this.version$strength;
	}

	/** The server calls this for each packet about the player's movement instead, see {@link ServerAttackStrengthMixin}. */
	@Inject(method = "onUpdate", at = @At("RETURN"))
	private void version$chargeOnClient(final CallbackInfo info) {
		EntityPlayer player = (EntityPlayer) (Object) this;
		if (player.worldObj.isRemote) {
			this.version$strength.tick(player);
		}
	}

	@Inject(method = "dropOneItem", at = @At("RETURN"))
	private void version$startOverAfterDropping(final boolean all, final CallbackInfoReturnable<EntityItem> info) {
		if (info.getReturnValue() != null) {
			this.version$strength.reset();
		}
	}
}
