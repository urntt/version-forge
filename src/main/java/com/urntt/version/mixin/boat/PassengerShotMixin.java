package com.urntt.version.mixin.boat;

import com.urntt.version.boat.Boats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityThrowable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** What a passenger of {@link Boats} shoots or throws does not hit the other one, as vanilla does with the shooter. */
@Mixin({EntityArrow.class, EntityThrowable.class})
public abstract class PassengerShotMixin implements IProjectile {
	/** After as many ticks a projectile can hit whoever shot it. */
	@Unique
	private static final int version$LEAVING_TICKS = 5;

	@Redirect(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;canBeCollidedWith()Z"))
	private boolean version$canHit(final Entity target) {
		Entity self = (Entity) (Object) this;
		Entity shooter = self instanceof EntityArrow ? ((EntityArrow) self).shootingEntity : ((EntityThrowable) self).getThrower();
		return target.canBeCollidedWith()
				&& !(self.ticksExisted <= version$LEAVING_TICKS && shooter != null && Boats.of(shooter) != null && Boats.share(shooter, target));
	}
}
