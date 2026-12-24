package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.AdvancementEvents;
import net.minecraft.block.BlockSkull;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Tells who is near the wither when it is built. */
@Mixin(BlockSkull.class)
public abstract class WitherSummonMixin {
	@Unique
	private static final double version$RANGE = 50.0;

	@ModifyArg(method = "checkWitherSpawn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;spawnEntityInWorld(Lnet/minecraft/entity/Entity;)Z"))
	private Entity version$noticeWither(final Entity wither) {
		AdvancementEvents.summon(wither, version$RANGE);
		return wither;
	}
}
