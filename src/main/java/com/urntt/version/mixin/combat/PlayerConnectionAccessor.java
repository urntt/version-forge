package com.urntt.version.mixin.combat;

import com.urntt.version.feature.Features;
import net.minecraft.network.NetHandlerPlayServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** {@link Features#SWEEP}: where a player was before their last movement packet, which tells how fast they are. */
@Mixin(NetHandlerPlayServer.class)
public interface PlayerConnectionAccessor {
	@Accessor("lastPosX")
	double version$lastX();

	@Accessor("lastPosZ")
	double version$lastZ();
}
