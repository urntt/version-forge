package com.urntt.version.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBed;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#FREE_PLACING}: 1.8.9 only places beds and doors with a click on the top of a block. */
@Mixin({ItemBed.class, ItemDoor.class})
public abstract class SidePlacingMixin {
	@Unique
	private static boolean version$isAnySideFine(final World world) {
		return VersionRules.version(Features.FREE_PLACING, world) == GameVersion.V26_4_1;
	}

	@Redirect(method = "onItemUse", at = @At(value = "FIELD", target = "Lnet/minecraft/util/EnumFacing;UP:Lnet/minecraft/util/EnumFacing;",
			opcode = Opcodes.GETSTATIC))
	private EnumFacing version$takeSide(final ItemStack stack, final EntityPlayer player, final World world, final BlockPos pos,
			final EnumFacing side, final float hitX, final float hitY, final float hitZ) {
		return version$isAnySideFine(world) ? side : EnumFacing.UP;
	}
}
