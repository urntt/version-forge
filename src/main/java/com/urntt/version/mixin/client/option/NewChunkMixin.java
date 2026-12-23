package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.BiomeBlend;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Draws as much around a new chunk again as {@link BiomeBlend} takes colors from. */
@Mixin(NetHandlerPlayClient.class)
public abstract class NewChunkMixin {
	@Redirect(method = {"handleChunkData", "handleMapChunkBulk"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/WorldClient;markBlockRangeForRenderUpdate(IIIIII)V"))
	private void version$widen(final WorldClient world, final int x1, final int y1, final int z1, final int x2, final int y2, final int z2) {
		int more = BiomeBlend.widening();
		world.markBlockRangeForRenderUpdate(x1 - more, y1, z1 - more, x2 + more, y2, z2 + more);
	}
}
