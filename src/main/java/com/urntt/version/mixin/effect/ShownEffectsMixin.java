package com.urntt.version.mixin.effect;

import com.urntt.version.effect.ShownEffects;
import java.util.Collections;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells clients which effects show whenever vanilla tells them the color. */
@Mixin(EntityLivingBase.class)
public abstract class ShownEffectsMixin extends Entity implements ShownEffects {
	@Shadow
	@Final
	private Map<Integer, PotionEffect> activePotionsMap;

	@Unique
	private int[] version$shownEffects = NONE;

	private ShownEffectsMixin(final World world) {
		super(world);
	}

	@Override
	public int[] version$shownEffects() {
		return this.version$shownEffects;
	}

	@Override
	public void version$setShownEffects(final int[] effects) {
		this.version$shownEffects = effects;
	}

	@Inject(method = "updatePotionMetadata", at = @At("RETURN"))
	private void version$tellEffects(final CallbackInfo ci) {
		if (!this.worldObj.isRemote) {
			ShownEffects.update((EntityLivingBase) (Object) this, this.activePotionsMap.values());
		}
	}

	/** Spectators have no particles. */
	@Inject(method = "resetPotionEffectMetadata", at = @At("RETURN"))
	private void version$tellNoEffects(final CallbackInfo ci) {
		if (!this.worldObj.isRemote) {
			ShownEffects.update((EntityLivingBase) (Object) this, Collections.emptyList());
		}
	}
}
