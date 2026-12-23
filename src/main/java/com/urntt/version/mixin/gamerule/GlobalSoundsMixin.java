package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.util.BlockPos;
import net.minecraft.world.WorldManager;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link NewerGameRule#GLOBAL_SOUND_EVENTS}: while it is off, nobody hears a wither appear or the ender dragon die. 26.4.1
 * sends them to the players nearby then, but its client plays nothing for them.
 */
@Mixin(WorldManager.class)
public abstract class GlobalSoundsMixin {
	@Shadow
	@Final
	private WorldServer theWorldServer;

	@Inject(method = "broadcastSound", at = @At("HEAD"), cancellable = true)
	private void version$silence(final int soundId, final BlockPos pos, final int data, final CallbackInfo ci) {
		if (!NewerGameRule.GLOBAL_SOUND_EVENTS.isOn(this.theWorldServer)) {
			ci.cancel();
		}
	}
}
