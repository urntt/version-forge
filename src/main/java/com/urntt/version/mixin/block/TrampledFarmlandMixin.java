package com.urntt.version.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@link Features#TRAMPLING}: who turns farmland into dirt by falling on it ({@code FarmlandBlock.fallOn}). Vanilla first asks
 * the rule, which also keeps a mob from being hurt by the fall.
 */
@Mixin(BlockFarmland.class)
public abstract class TrampledFarmlandMixin {
	@Unique
	private static final String version$GRIEFING = "mobGriefing";
	/** The width of the box squared, times its height. */
	@Unique
	private static final float version$SMALL = 0.512F;

	@Redirect(method = "onFallenUpon", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/GameRules;getBoolean(Ljava/lang/String;)Z"))
	private boolean version$askLater(final GameRules rules, final String rule) {
		return VersionRules.server(Features.TRAMPLING) == GameVersion.V26_4_1 || rules.getBoolean(rule);
	}

	@Redirect(method = "onFallenUpon", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;)Z"))
	private boolean version$trample(final World world, final BlockPos pos, final IBlockState dirt, final World sameWorld, final BlockPos samePos,
			final Entity entity, final float distance) {
		if (VersionRules.server(Features.TRAMPLING) == GameVersion.V26_4_1) {
			boolean isAllowed = entity instanceof EntityPlayer ? !MinecraftServer.getServer().isBlockProtected(world, pos, (EntityPlayer) entity)
					: world.getGameRules().getBoolean(version$GRIEFING);
			if (!isAllowed || entity.width * entity.width * entity.height <= version$SMALL) {
				return false;
			}
		}
		return world.setBlockState(pos, dirt);
	}
}
