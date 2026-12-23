package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.FireSpread;
import com.urntt.version.gamerule.NewerGameRule;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFire;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@link NewerGameRule#FIRE_SPREAD_RADIUS_AROUND_PLAYER} for burning blocks: away from the players, a fire neither spreads nor
 * goes out, but keeps looking for a player who comes closer.
 */
@Mixin(BlockFire.class)
public abstract class FireSpreadMixin {
	private static final int EXTRA_DELAY = 10;

	@Redirect(method = "updateTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/GameRules;getBoolean(Ljava/lang/String;)Z"))
	private boolean version$burnNearPlayers(final GameRules rules, final String name, final World world, final BlockPos pos,
			final IBlockState state, final Random random) {
		if (!rules.getBoolean(name) || FireSpread.isAllowed(world, pos)) {
			return rules.getBoolean(name);
		}
		Block self = (Block) (Object) this;
		world.scheduleUpdate(pos, self, self.tickRate(world) + random.nextInt(EXTRA_DELAY));
		return false;
	}
}
