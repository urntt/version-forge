package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.AdvancementEvents;
import net.minecraft.block.BlockPumpkin;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Tells who stands next to a golem when it is built. */
@Mixin(BlockPumpkin.class)
public abstract class GolemSummonMixin {
	@Unique
	private static final double version$RANGE = 5.0;

	@ModifyArg(method = "trySpawnGolem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;spawnEntityInWorld(Lnet/minecraft/entity/Entity;)Z"))
	private Entity version$noticeGolem(final Entity golem) {
		AdvancementEvents.summon(golem, version$RANGE);
		return golem;
	}
}
