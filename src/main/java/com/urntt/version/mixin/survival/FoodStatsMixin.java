package com.urntt.version.mixin.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.FoodStats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#REGEN} as in 26.4.1 ({@code FoodData.tick}). Only the server counts food. */
@Mixin(FoodStats.class)
public abstract class FoodStatsMixin {
	@Unique
	private static final int version$FULL_FOOD = 20;
	/** How many ticks a player who is full and has saturation needs to heal. */
	@Unique
	private static final int version$QUICK_TICKS = 10;
	/** The exhaustion of 1 health. */
	@Unique
	private static final float version$COST = 6.0F;

	@Shadow
	private int foodLevel;
	@Shadow
	private float foodSaturationLevel;
	@Shadow
	private int foodTimer;

	@Shadow
	public abstract void addExhaustion(float exhaustion);

	/** Vanilla only asks this of players with enough food to heal, and does nothing else afterwards. */
	@Inject(method = "onUpdate", cancellable = true,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;shouldHeal()Z"))
	private void version$healQuickly(final EntityPlayer player, final CallbackInfo info) {
		if (!version$isNewer() || this.foodLevel < version$FULL_FOOD || this.foodSaturationLevel <= 0.0F
				|| !player.shouldHeal()) {
			return;
		}
		info.cancel();
		if (++this.foodTimer >= version$QUICK_TICKS) {
			float spent = Math.min(this.foodSaturationLevel, version$COST);
			player.heal(spent / version$COST);
			this.addExhaustion(spent);
			this.foodTimer = 0;
		}
	}

	@ModifyArg(method = "onUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/FoodStats;addExhaustion(F)V"))
	private float version$cost(final float vanilla) {
		return version$isNewer() ? version$COST : vanilla;
	}

	@Unique
	private static boolean version$isNewer() {
		return VersionRules.server(Features.REGEN) == GameVersion.V26_4_1;
	}
}
