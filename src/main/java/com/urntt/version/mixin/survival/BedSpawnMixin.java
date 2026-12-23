package com.urntt.version.mixin.survival;

import com.urntt.version.survival.BedSpawn;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Where a player goes to bed for {@link BedSpawn}, before vanilla finds out whether they can sleep. */
@Mixin(EntityPlayer.class)
public abstract class BedSpawnMixin {
	@Inject(method = "trySleep", at = @At("HEAD"))
	private void version$setSpawn(final BlockPos head, final CallbackInfoReturnable<EntityPlayer.EnumStatus> info) {
		BedSpawn.set((EntityPlayer) (Object) this, head);
	}
}
