package com.urntt.version.mixin.client.movement;

import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How many ticks are left for the second press of jump that starts to fly. */
@Mixin(EntityPlayer.class)
public interface FlyToggleAccessor {
	@Accessor("flyToggleTimer")
	int version$getFlyToggleTimer();
}
