package com.urntt.version.mixin.client.hud;

import com.urntt.version.client.debug.DebugKeys;
import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** {@link Features#DEBUG_KEYS}: F3 and C, which copy the location, take longer to crash the game. */
@Mixin(Minecraft.class)
public abstract class DebugCrashMixin {
	@ModifyConstant(method = "runTick", constant = @Constant(longValue = 6000L))
	private long version$timeUntilCrash(final long millis) {
		return DebugKeys.isNewer(Features.DEBUG_KEYS) ? DebugKeys.CRASH_MILLIS : millis;
	}
}
