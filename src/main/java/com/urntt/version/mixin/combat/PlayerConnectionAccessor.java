package com.urntt.version.mixin.combat;

import com.urntt.version.feature.Features;
import net.minecraft.network.NetHandlerPlayServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Where a player was before their last movement packet, which tells how fast they are for {@link Features#SWEEP}, and what
 * they went through for {@link Features#WATER_FALL}.
 */
@Mixin(NetHandlerPlayServer.class)
public interface PlayerConnectionAccessor {
	@Accessor("lastPosX")
	double version$lastX();

	@Accessor("lastPosY")
	double version$lastY();

	@Accessor("lastPosZ")
	double version$lastZ();
}
