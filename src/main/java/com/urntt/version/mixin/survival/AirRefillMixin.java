package com.urntt.version.mixin.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.water.BubbleColumns;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#AIR_REFILL}, for every entity that can drown, on both sides, because each side counts the air itself.
 * Vanilla fills it up at once above the water ({@code EntityLivingBase.onEntityUpdate}); in 26.4.1 it comes back by 4 in
 * each tick, and under water too while nothing can drown the entity ({@code LivingEntity.baseTick}).
 */
@Mixin(EntityLivingBase.class)
public abstract class AirRefillMixin {
	private static final int FULL = 300;
	private static final int REFILL_PER_TICK = 4;

	@ModifyConstant(method = "onEntityUpdate", constant = @Constant(intValue = FULL))
	private int version$refill(final int full) {
		return this.version$isNewer() ? this.version$nextAir() : full;
	}

	/** Right after vanilla has counted the air of a living entity, and filled it up in a bubble column. */
	@Inject(method = "onEntityUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;isWet()Z"))
	private void version$refillUnderWater(final CallbackInfo ci) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		if (self.getAir() < FULL && this.version$isNewer() && !this.version$canDrown() && self.isInsideOfMaterial(Material.water)
				&& !BubbleColumns.canBreathe(self)) {
			self.setAir(this.version$nextAir());
		}
	}

	@Unique
	private int version$nextAir() {
		return Math.min(((EntityLivingBase) (Object) this).getAir() + REFILL_PER_TICK, FULL);
	}

	@Unique
	private boolean version$canDrown() {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		return !self.canBreatheUnderwater() && !self.isPotionActive(Potion.waterBreathing)
				&& !(self instanceof EntityPlayer && ((EntityPlayer) self).capabilities.disableDamage);
	}

	@Unique
	private boolean version$isNewer() {
		return VersionRules.version(Features.AIR_REFILL, (EntityLivingBase) (Object) this) == GameVersion.V26_4_1;
	}
}
