package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.BiomeBlend;
import com.urntt.version.client.option.NewerOption;
import net.minecraft.world.biome.BiomeColorHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** {@link NewerOption#BIOME_BLEND}: from how many blocks around the colors come. */
@Mixin(BiomeColorHelper.class)
public abstract class BiomeColorMixin {
	private static final String ADD = "Lnet/minecraft/util/BlockPos;add(III)Lnet/minecraft/util/BlockPos;";

	@ModifyArg(method = "getColorAtPos", index = 0, at = @At(value = "INVOKE", target = ADD))
	private static int version$widenX(final int offset) {
		return offset * BiomeBlend.radius();
	}

	@ModifyArg(method = "getColorAtPos", index = 2, at = @At(value = "INVOKE", target = ADD))
	private static int version$widenZ(final int offset) {
		return offset * BiomeBlend.radius();
	}

	/** By how many colors the sum is divided. */
	@ModifyConstant(method = "getColorAtPos", constant = @Constant(intValue = 9))
	private static int version$countColors(final int count) {
		int width = 2 * BiomeBlend.radius() + 1;
		return width * width;
	}
}
