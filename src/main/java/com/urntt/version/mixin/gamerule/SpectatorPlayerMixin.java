package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.SpectatorChunks;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.BlockPos;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps those whom {@link SpectatorChunks} ignores from loading what they fly through, and shows them what is there. */
@Mixin(EntityPlayerMP.class)
public abstract class SpectatorPlayerMixin {
	@Unique
	private EntityPlayerMP version$self() {
		return (EntityPlayerMP) (Object) this;
	}

	/** The game looks for what a player falls on. */
	@Inject(method = "handleFalling", at = @At("HEAD"), cancellable = true)
	private void version$fallOnNothing(final double y, final boolean isOnGround, final CallbackInfo ci) {
		EntityPlayerMP player = this.version$self();
		if (SpectatorChunks.isIgnored(player) && !player.worldObj.isBlockLoaded(new BlockPos(player.posX, 0.0, player.posZ))) {
			ci.cancel();
		}
	}

	/** The game finishes the light of a chunk only when a player has it loaded, and sends none before. */
	@Redirect(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/Chunk;isPopulated()Z"))
	private boolean version$finish(final Chunk chunk) {
		if (!chunk.isPopulated() && chunk.isTerrainPopulated() && SpectatorChunks.isIgnored(this.version$self())) {
			chunk.func_150804_b(false);
		}
		return chunk.isPopulated();
	}
}
