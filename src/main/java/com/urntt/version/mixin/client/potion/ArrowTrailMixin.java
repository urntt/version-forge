package com.urntt.version.mixin.client.potion;

import com.urntt.version.client.potion.CarriedPotions;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tipped arrows give off particles in the color of their potion. */
@Mixin(EntityArrow.class)
public abstract class ArrowTrailMixin extends Entity {
	@Shadow
	private boolean inGround;
	@Shadow
	private int ticksInGround;

	private ArrowTrailMixin(final World world) {
		super(world);
	}

	@Inject(method = "onUpdate", at = @At("RETURN"))
	private void version$trail(final CallbackInfo info) {
		if (this.worldObj.isRemote) {
			CarriedPotions.trail((EntityArrow) (Object) this, this.inGround, this.ticksInGround);
		}
	}
}
