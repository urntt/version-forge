package com.urntt.version.mixin.client.block;

import com.urntt.version.VersionRules;
import com.urntt.version.client.block.SpawnerMob;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.tileentity.TileEntityMobSpawnerRenderer;
import net.minecraft.tileentity.MobSpawnerBaseLogic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#SPAWNER_MOB}. Spawners in minecarts keep vanilla's: the newer game draws no mob in them. */
@Mixin(TileEntityMobSpawnerRenderer.class)
public abstract class SpawnerMobMixin {
	@Redirect(method = "renderTileEntityAt(Lnet/minecraft/tileentity/TileEntityMobSpawner;DDDFI)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/tileentity/TileEntityMobSpawnerRenderer;renderMob(Lnet/minecraft/tileentity/MobSpawnerBaseLogic;DDDF)V"))
	private void version$drawMob(final MobSpawnerBaseLogic spawner, final double x, final double y, final double z, final float partialTicks) {
		if (VersionRules.client(Features.SPAWNER_MOB) == GameVersion.V26_4_1) {
			SpawnerMob.draw(spawner, x, y, z, partialTicks);
		} else {
			TileEntityMobSpawnerRenderer.renderMob(spawner, x, y, z, partialTicks);
		}
	}
}
