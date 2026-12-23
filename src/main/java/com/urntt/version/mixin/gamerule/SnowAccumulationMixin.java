package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.gamerule.SnowAccumulation;
import net.minecraft.util.BlockPos;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@link NewerGameRule#SNOW_ACCUMULATION_HEIGHT}: 1.8.9 lays one layer of snow where there is none. A higher number lets it
 * pile up, and 0 keeps it from settling at all.
 */
@Mixin(WorldServer.class)
public abstract class SnowAccumulationMixin {
	@Redirect(method = "updateBlocks", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/WorldServer;canSnowAt(Lnet/minecraft/util/BlockPos;Z)Z"))
	private boolean version$pileUp(final WorldServer world, final BlockPos pos, final boolean checkLight) {
		int height = NewerGameRule.SNOW_ACCUMULATION_HEIGHT.number(world);
		if (height == 0) {
			return false;
		}
		if (SnowAccumulation.addLayer(world, pos, height)) {
			return false;
		}
		return world.canSnowAt(pos, checkLight);
	}
}
