package com.urntt.version.mixin.water;

import com.urntt.version.feature.Features;
import com.urntt.version.water.BubbleColumns;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#BUBBLE_COLUMNS}: everyone gets air in a column, on both sides, because each side counts it itself. */
@Mixin(EntityLivingBase.class)
public abstract class ColumnAirMixin {
	@Redirect(method = "onEntityUpdate",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;isInsideOfMaterial(Lnet/minecraft/block/material/Material;)Z"))
	private boolean version$needsAir(final EntityLivingBase self, final Material water) {
		return self.isInsideOfMaterial(water) && !BubbleColumns.canBreathe(self);
	}
}
