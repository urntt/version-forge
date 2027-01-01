package com.urntt.version.mixin.water;

import com.urntt.version.feature.Features;
import com.urntt.version.water.BubbleColumns;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#BUBBLE_COLUMNS}: moves entities after each of their ticks, as the newer game does after they moved. */
@Mixin(World.class)
public abstract class ColumnEntitiesMixin {
	@Inject(method = "updateEntityWithOptionalForce", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;onUpdate()V"))
	private void version$startInColumn(final Entity entity, final boolean isUpdate, final CallbackInfo ci) {
		if (entity.ticksExisted == 1) {
			BubbleColumns.onFirstTick(entity);
		}
	}

	@Inject(method = "updateEntityWithOptionalForce",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;onUpdate()V", shift = At.Shift.AFTER))
	private void version$moveInColumn(final Entity entity, final boolean isUpdate, final CallbackInfo ci) {
		BubbleColumns.onTicked(entity);
	}
}
