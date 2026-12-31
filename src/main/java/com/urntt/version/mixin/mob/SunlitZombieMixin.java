package com.urntt.version.mixin.mob;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.monster.EntityZombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#BABY_ZOMBIE_SUN}: vanilla asks this before it looks whether the sun shines on the zombie. */
@Mixin(EntityZombie.class)
public abstract class SunlitZombieMixin {
	@Redirect(method = "onLivingUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/monster/EntityZombie;isChild()Z"))
	private boolean version$isSafeFromSun(final EntityZombie zombie) {
		return zombie.isChild() && VersionRules.version(Features.BABY_ZOMBIE_SUN, zombie) != GameVersion.V26_4_1;
	}
}
