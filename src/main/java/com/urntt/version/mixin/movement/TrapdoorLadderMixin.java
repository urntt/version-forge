package com.urntt.version.mixin.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#TRAPDOOR_LADDER} for players, on both sides ({@code LivingEntity.trapdoorUsableAsLadder}). */
@Mixin(EntityLivingBase.class)
public abstract class TrapdoorLadderMixin {
	@Inject(method = "isOnLadder", cancellable = true, at = @At("RETURN"))
	private void version$climbTrapdoor(final CallbackInfoReturnable<Boolean> info) {
		if (!info.getReturnValueZ() && (Object) this instanceof EntityPlayer && version$isInOne((EntityPlayer) (Object) this)) {
			info.setReturnValue(true);
		}
	}

	@Unique
	private static boolean version$isInOne(final EntityPlayer player) {
		BlockPos pos = new BlockPos(player.posX, player.getEntityBoundingBox().minY, player.posZ);
		IBlockState trapdoor = player.worldObj.getBlockState(pos);
		if (!(trapdoor.getBlock() instanceof BlockTrapDoor) || !trapdoor.getValue(BlockTrapDoor.OPEN) || player.isSpectator()
				|| VersionRules.version(Features.TRAPDOOR_LADDER, player) != GameVersion.V26_4_1) {
			return false;
		}
		IBlockState ladder = player.worldObj.getBlockState(pos.down());
		return ladder.getBlock() instanceof BlockLadder && ladder.getValue(BlockLadder.FACING) == trapdoor.getValue(BlockTrapDoor.FACING);
	}
}
