package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.village.VillageSiege;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link NewerGameRule#SPAWN_MONSTERS}: while it is off, no monster appears by itself and no village is besieged. */
@Mixin(WorldServer.class)
public abstract class SpawnMonstersMixin {
	@ModifyArg(method = "tick", index = 1, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/SpawnerAnimals;findChunksForSpawning(Lnet/minecraft/world/WorldServer;ZZZ)I"))
	private boolean version$spawnMonsters(final boolean allowed) {
		return allowed && NewerGameRule.SPAWN_MONSTERS.isOn((WorldServer) (Object) this);
	}

	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/village/VillageSiege;tick()V"))
	private void version$besiegeVillages(final VillageSiege siege) {
		if (NewerGameRule.SPAWN_MONSTERS.isOn((WorldServer) (Object) this)) {
			siege.tick();
		}
	}
}
