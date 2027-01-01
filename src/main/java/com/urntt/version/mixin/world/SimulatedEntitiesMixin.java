package com.urntt.version.mixin.world;

import com.urntt.version.world.SimulationDistance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets entities and block entities wait outside the {@link SimulationDistance}. */
@Mixin(World.class)
public abstract class SimulatedEntitiesMixin {
	@Inject(method = "updateEntityWithOptionalForce", at = @At("HEAD"), cancellable = true)
	private void version$waitOutside(final Entity entity, final boolean isUpdate, final CallbackInfo info) {
		if (isUpdate && !(entity instanceof EntityPlayer) && !SimulationDistance.runsEntitiesAt((World) (Object) this, entity.posX, entity.posZ)) {
			info.cancel();
		}
	}

	@Redirect(method = "updateEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;isBlockLoaded(Lnet/minecraft/util/BlockPos;)Z"))
	private boolean version$runsBlockEntity(final World world, final BlockPos pos) {
		return world.isBlockLoaded(pos) && SimulationDistance.runsBlockAt(world, pos);
	}
}
