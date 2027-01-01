package com.urntt.version.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBed;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#FREE_PLACING}: beds. */
@Mixin(ItemBed.class)
public abstract class FreeBedMixin {
	@Redirect(method = "onItemUse", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;doesBlockHaveSolidTopSurface(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/BlockPos;)Z"))
	private boolean version$float(final IBlockAccess world, final BlockPos pos) {
		return VersionRules.version(Features.FREE_PLACING, (World) world) == GameVersion.V26_4_1
				|| World.doesBlockHaveSolidTopSurface(world, pos);
	}

	/** {@link SidePlacingMixin} lets the other sides through, next to which 1.8.9 would still go up. */
	@Redirect(method = "onItemUse", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/BlockPos;up()Lnet/minecraft/util/BlockPos;"))
	private BlockPos version$goToSide(final BlockPos clicked, final ItemStack stack, final EntityPlayer player, final World world,
			final BlockPos pos, final EnumFacing side, final float hitX, final float hitY, final float hitZ) {
		return clicked.offset(side);
	}
}
