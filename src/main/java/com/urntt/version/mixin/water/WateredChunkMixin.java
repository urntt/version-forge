package com.urntt.version.mixin.water;

import com.urntt.version.water.WateredChunk;
import com.urntt.version.water.Waterlogging;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Waterlogging}: keeps where there is water in blocks. */
@Mixin(Chunk.class)
public abstract class WateredChunkMixin implements WateredChunk {
	/** Also read by the threads that draw chunks. */
	@Unique
	private volatile int[] version$water = new int[0];

	@Override
	public int[] version$water() {
		return this.version$water;
	}

	@Override
	public void version$setWater(final int[] places) {
		this.version$water = places;
	}

	@Inject(method = "setBlockState", at = @At("RETURN"))
	private void version$changeBlock(final BlockPos pos, final IBlockState state, final CallbackInfoReturnable<IBlockState> cir) {
		if (this.version$water.length > 0) {
			Chunk self = (Chunk) (Object) this;
			IBlockState before = cir.getReturnValue();
			Waterlogging.onBlockChanged(self.getWorld(), self, pos, before != null && before.getBlock() != state.getBlock());
		}
	}
}
