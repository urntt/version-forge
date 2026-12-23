package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.WorldItems;
import net.minecraft.client.particle.EntityPickupFX;
import net.minecraft.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Where an item flies that is picked up, see {@link WorldItems}. */
@Mixin(EntityPickupFX.class)
public abstract class PickedUpItemMixin {
	/** Who picks the item up, and how high above their feet it flies. */
	@Shadow
	private Entity field_174843_ax;
	@Shadow
	private float field_174841_aA;

	@Redirect(method = "renderParticle", at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/particle/EntityPickupFX;field_174841_aA:F", opcode = Opcodes.GETFIELD))
	private float version$height(final EntityPickupFX particle) {
		return WorldItems.pickupHeight(this.field_174843_ax, this.field_174841_aA);
	}
}
