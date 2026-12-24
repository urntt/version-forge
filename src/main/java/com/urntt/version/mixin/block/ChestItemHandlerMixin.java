package com.urntt.version.mixin.block;

import com.urntt.version.block.ChestPairs;
import com.urntt.version.feature.Features;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.VanillaDoubleChestItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#CHEST_PAIRS} for the pipes and other machines of mods. */
@Mixin(value = VanillaDoubleChestItemHandler.class, remap = false)
public abstract class ChestItemHandlerMixin {
	@Redirect(method = "get", at = @At(value = "INVOKE", remap = true,
			target = "Lnet/minecraft/world/World;getBlockState(Lnet/minecraft/util/BlockPos;)Lnet/minecraft/block/state/IBlockState;"))
	private static IBlockState version$seePartner(final World world, final BlockPos beside, final TileEntityChest chest) {
		return ChestPairs.isNewer(world) ? ChestPairs.seen(world, beside, chest.getPos(), chest.getBlockType()) : world.getBlockState(beside);
	}
}
