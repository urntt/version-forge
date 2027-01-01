package com.urntt.version.mixin.water;

import com.urntt.version.feature.Features;
import net.minecraft.entity.projectile.EntityArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whether an arrow sticks in a block, where {@link Features#BUBBLE_COLUMNS} does not move it. */
@Mixin(EntityArrow.class)
public interface ArrowInGroundAccessor {
	@Accessor("inGround")
	boolean version$isInGround();
}
