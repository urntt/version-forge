package com.urntt.version.mixin.water;

import com.urntt.version.water.LitChunk;
import com.urntt.version.water.WaterLight;
import net.minecraft.block.Block;
import net.minecraft.util.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link WaterLight}, as light falls from the sky into a chunk, and which version of it the chunk has. */
@Mixin(Chunk.class)
public abstract class LitChunkMixin implements LitChunk {
	@Shadow
	@Final
	private World worldObj;

	@Unique
	private boolean version$hasNewerLight;

	@Override
	public boolean version$hasNewerLight() {
		return this.version$hasNewerLight;
	}

	@Override
	public void version$setNewerLight(final boolean isNewer) {
		this.version$hasNewerLight = isNewer;
	}

	/** For chunks that are made now. Those that were saved or sent are told theirs after this. */
	@Inject(method = "<init>(Lnet/minecraft/world/World;II)V", at = @At("RETURN"))
	private void version$start(final World world, final int x, final int z, final CallbackInfo info) {
		this.version$hasNewerLight = world != null && WaterLight.isNewer(world);
	}

	@Redirect(method = "getBlockLightOpacity(Lnet/minecraft/util/BlockPos;)I", at = @At(value = "INVOKE", remap = false,
			target = "Lnet/minecraft/block/Block;getLightOpacity(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/BlockPos;)I"))
	private int version$lightThrough(final Block block, final IBlockAccess world, final BlockPos pos) {
		return WaterLight.opacity(this.worldObj, block, block.getLightOpacity(world, pos));
	}
}
