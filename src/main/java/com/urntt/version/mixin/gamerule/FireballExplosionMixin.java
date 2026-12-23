package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityLargeFireball;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * A ghast's fireball explodes without naming itself, which makes it look like a bed to
 * {@link NewerGameRule#BLOCK_EXPLOSION_DROP_DECAY}. Naming it changes nothing else: {@code Explosion.getExplosivePlacedBy}
 * only knows primed TNT and living entities, and the fireball itself is gone after the explosion.
 */
@Mixin(EntityLargeFireball.class)
public abstract class FireballExplosionMixin {
	@ModifyArg(method = "onImpact", index = 0, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;newExplosion(Lnet/minecraft/entity/Entity;DDDFZZ)Lnet/minecraft/world/Explosion;"))
	private Entity version$nameExploder(final Entity exploder) {
		return (Entity) (Object) this;
	}
}
