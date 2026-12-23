package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link NewerGameRule#DO_WEATHER_CYCLE}: while it is off, the weather stays as it is; only the transition to it goes on, so
 * that {@code /weather} still works.
 */
@Mixin(World.class)
public abstract class WeatherCycleMixin {
	private static final float TRANSITION_PER_TICK = 0.01F;

	@Shadow
	protected WorldInfo worldInfo;
	@Shadow
	protected float prevRainingStrength;
	@Shadow
	protected float rainingStrength;
	@Shadow
	protected float prevThunderingStrength;
	@Shadow
	protected float thunderingStrength;

	@Inject(method = "updateWeatherBody", at = @At("HEAD"), cancellable = true, remap = false)
	private void version$keepWeather(final CallbackInfo ci) {
		World self = (World) (Object) this;
		if (self.isRemote || self.provider.getHasNoSky() || NewerGameRule.DO_WEATHER_CYCLE.isOn(self)) {
			return;
		}
		this.prevThunderingStrength = this.thunderingStrength;
		this.thunderingStrength = version$approach(this.thunderingStrength, this.worldInfo.isThundering());
		this.prevRainingStrength = this.rainingStrength;
		this.rainingStrength = version$approach(this.rainingStrength, this.worldInfo.isRaining());
		ci.cancel();
	}

	@Unique
	private static float version$approach(final float strength, final boolean on) {
		return MathHelper.clamp_float(strength + (on ? TRANSITION_PER_TICK : -TRANSITION_PER_TICK), 0.0F, 1.0F);
	}
}
