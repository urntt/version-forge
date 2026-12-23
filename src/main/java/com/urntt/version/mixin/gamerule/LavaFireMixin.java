package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.FireSpread;
import com.urntt.version.gamerule.NewerGameRule;
import java.util.Random;
import net.minecraft.block.BlockStaticLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link NewerGameRule#FIRE_SPREAD_RADIUS_AROUND_PLAYER} for lava, which lights blocks near it. */
@Mixin(BlockStaticLiquid.class)
public abstract class LavaFireMixin {
	@Redirect(method = "updateTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/GameRules;getBoolean(Ljava/lang/String;)Z"))
	private boolean version$lightNearPlayers(final GameRules rules, final String name, final World world, final BlockPos pos,
			final IBlockState state, final Random random) {
		return rules.getBoolean(name) && FireSpread.isAllowed(world, pos);
	}
}
