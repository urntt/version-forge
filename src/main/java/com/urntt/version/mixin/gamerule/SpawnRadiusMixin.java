package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import java.util.Random;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link NewerGameRule#SPAWN_RADIUS}: how far from the world's spawn point a player without a bed appears. Forge 1.8.9 picks a
 * place in an area of its own, which {@link NewerGameRule#FORGE_AREA} keeps.
 */
@Mixin(WorldProvider.class)
public abstract class SpawnRadiusMixin {
	@Shadow
	protected World worldObj;

	@Inject(method = "getRandomizedSpawnPoint", at = @At("HEAD"), cancellable = true, remap = false)
	private void version$spawnWithin(final CallbackInfoReturnable<BlockPos> cir) {
		int radius = NewerGameRule.SPAWN_RADIUS.number(this.worldObj);
		if (radius == NewerGameRule.FORGE_AREA || this.worldObj.provider.getHasNoSky()
				|| this.worldObj.getWorldInfo().getGameType() == WorldSettings.GameType.ADVENTURE) {
			return;
		}
		BlockPos center = this.worldObj.getSpawnPoint();
		int border = MathHelper.floor_double(this.worldObj.getWorldBorder().getClosestDistance(center.getX(), center.getZ()));
		int reach = Math.max(Math.min(radius, border), 0);
		Random random = this.worldObj.rand;
		cir.setReturnValue(this.worldObj.getTopSolidOrLiquidBlock(center.add(random.nextInt(2 * reach + 1) - reach, 0,
				random.nextInt(2 * reach + 1) - reach)));
	}
}
