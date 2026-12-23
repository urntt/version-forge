package com.urntt.version.mixin.tick;

import com.urntt.version.tick.Ticks;
import net.minecraft.entity.Entity;
import net.minecraft.util.ITickable;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** What does not move in a frozen world, on both sides. Entities and block entities can still be added and removed. */
@Mixin(World.class)
public abstract class FrozenWorldMixin {
	@Redirect(method = "updateEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;updateEntity(Lnet/minecraft/entity/Entity;)V"))
	private void version$moveEntity(final World world, final Entity entity) {
		if (!Ticks.isFrozen(entity)) {
			world.updateEntity(entity);
		}
	}

	/** Lightning, whose age it does not count itself. */
	@Redirect(method = "updateEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;onUpdate()V"))
	private void version$moveWeather(final Entity entity) {
		if (!Ticks.isFrozen(entity)) {
			entity.onUpdate();
		}
	}

	@Redirect(method = "updateEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ITickable;update()V"))
	private void version$moveBlockEntity(final ITickable blockEntity) {
		if (!Ticks.isFrozen((World) (Object) this)) {
			blockEntity.update();
		}
	}
}
