package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.NewerOption;
import net.minecraft.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lets {@link NewerOption#ENTITY_DISTANCE} change up to which distance entities are drawn: the same ones as in 26.4.1. */
@Mixin(Entity.class)
public abstract class EntityDistanceMixin {
	@Redirect(method = "isInRangeToRenderDist", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/entity/Entity;renderDistanceWeight:D"))
	private double version$scaleDistance(final Entity entity) {
		return entity.renderDistanceWeight * NewerOption.ENTITY_DISTANCE.share();
	}
}
