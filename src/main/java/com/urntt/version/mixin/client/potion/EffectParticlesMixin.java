package com.urntt.version.mixin.client.potion;

import com.urntt.version.client.potion.PotionColors;
import com.urntt.version.feature.Features;
import net.minecraft.entity.DataWatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#POTION_COLORS}: the particles of whoever has an effect. */
@Mixin(EntityLivingBase.class)
public abstract class EffectParticlesMixin extends Entity {
	private EffectParticlesMixin(final World world) {
		super(world);
	}

	/** Where vanilla asks for the color that the server has mixed. */
	@Redirect(method = "updatePotionEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/DataWatcher;getWatchableObjectInt(I)I"))
	private int version$color(final DataWatcher watcher, final int id) {
		int color = watcher.getWatchableObjectInt(id);
		return this.worldObj.isRemote ? PotionColors.shown(color) : color;
	}
}
