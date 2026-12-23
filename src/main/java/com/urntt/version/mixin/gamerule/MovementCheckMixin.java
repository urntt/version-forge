package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** {@link NewerGameRule#DISABLE_PLAYER_MOVEMENT_CHECK}: while it is on, a server lets players move as fast as they like. */
@Mixin(NetHandlerPlayServer.class)
public abstract class MovementCheckMixin {
	@Shadow
	public EntityPlayerMP playerEntity;

	/** The square of how much farther than expected a player may move at once. */
	@ModifyConstant(method = "processPlayer", constant = @Constant(doubleValue = 100.0))
	private double version$allowedDistance(final double distanceSquared) {
		return NewerGameRule.DISABLE_PLAYER_MOVEMENT_CHECK.isOn(this.playerEntity.worldObj) ? Double.MAX_VALUE : distanceSquared;
	}
}
