package com.urntt.version.mixin.survival;

import com.urntt.version.feature.Features;
import net.minecraft.entity.player.EntityPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** For how many ticks nothing hurts a player who has just appeared, for {@link Features#RESPAWN_PROTECTION}. */
@Mixin(EntityPlayerMP.class)
public interface RespawnedPlayerAccessor {
	@Accessor("respawnInvulnerabilityTicks")
	void version$setProtection(int ticks);
}
