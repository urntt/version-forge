package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.NewerOption;
import net.minecraft.entity.item.EntityItemFrame;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Does the same as {@link EntityDistanceMixin} for item frames, which compute their distance themselves. */
@Mixin(EntityItemFrame.class)
public abstract class ItemFrameDistanceMixin {
	@Redirect(method = "isInRangeToRenderDist", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/entity/item/EntityItemFrame;renderDistanceWeight:D"))
	private double version$scaleDistance(final EntityItemFrame entity) {
		return entity.renderDistanceWeight * NewerOption.ENTITY_DISTANCE.share();
	}
}
