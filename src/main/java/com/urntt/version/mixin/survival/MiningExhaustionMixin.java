package com.urntt.version.mixin.survival;

import com.urntt.version.feature.Features;
import com.urntt.version.survival.Exhaustion;
import net.minecraft.block.Block;
import net.minecraft.block.BlockIce;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#EXHAUSTION} of mining a block. */
@Mixin({Block.class, BlockIce.class})
public abstract class MiningExhaustionMixin {
	@Redirect(method = "harvestBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;addExhaustion(F)V"))
	private void version$exhaust(final EntityPlayer player, final float vanilla) {
		player.addExhaustion(Exhaustion.of(player, vanilla, Exhaustion.MINE));
	}
}
