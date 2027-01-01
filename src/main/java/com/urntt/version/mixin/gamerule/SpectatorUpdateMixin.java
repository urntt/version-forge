package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.SpectatorChunks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game only updates entities that the chunks are loaded around. Those whom {@link SpectatorChunks} ignores would see nothing more. */
@Mixin(World.class)
public abstract class SpectatorUpdateMixin {
	@Unique
	private static final int VERSION$LOADED_AROUND = 32;

	@Inject(method = "updateEntityWithOptionalForce", at = @At("HEAD"), cancellable = true)
	private void version$updateAnyway(final Entity entity, final boolean isUpdate, final CallbackInfo ci) {
		if (!isUpdate || !(entity instanceof EntityPlayerMP) || !SpectatorChunks.isIgnored((EntityPlayerMP) entity)) {
			return;
		}
		World world = (World) (Object) this;
		if (!entity.addedToChunk || !world.isAreaLoaded(new BlockPos(entity.posX, 0.0, entity.posZ), VERSION$LOADED_AROUND, true)) {
			entity.ticksExisted++;
			entity.onUpdate();
			world.updateEntityWithOptionalForce(entity, false);
			ci.cancel();
		}
	}
}
