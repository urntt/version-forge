package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import java.util.Random;
import net.minecraft.block.BlockPortal;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link NewerGameRule#SPAWN_MONSTERS}: while it is off, no zombie pigmen come out of nether portals. */
@Mixin(BlockPortal.class)
public abstract class PortalPigmanMixin {
	@Redirect(method = "updateTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/GameRules;getBoolean(Ljava/lang/String;)Z"))
	private boolean version$spawnPigmen(final GameRules rules, final String name, final World world, final BlockPos pos,
			final IBlockState state, final Random random) {
		return rules.getBoolean(name) && NewerGameRule.SPAWN_MONSTERS.isOn(world);
	}
}
