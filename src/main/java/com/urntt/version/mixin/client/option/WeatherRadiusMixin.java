package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.NewerOption;
import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Applies {@link NewerOption#WEATHER_RADIUS} to falling rain and snow, and to the drops that rain leaves on the ground. */
@Mixin(EntityRenderer.class)
public abstract class WeatherRadiusMixin {
	@Unique
	private static final int FANCY_RADIUS = 10;
	@Unique
	private static final int FAST_RADIUS = 5;
	/** How many drops 26.4.1 lets fall on each block in a tick. */
	@Unique
	private static final float DROPS_PER_BLOCK = 0.225F;

	@ModifyConstant(method = "renderRainSnow", constant = {@Constant(intValue = FANCY_RADIUS), @Constant(intValue = FAST_RADIUS)})
	private int version$limitRadius(final int radius) {
		return Math.min(radius, NewerOption.WEATHER_RADIUS.value());
	}

	@ModifyConstant(method = "addRainParticles", constant = @Constant(intValue = FANCY_RADIUS))
	private int version$limitDropRadius(final int radius) {
		return Math.min(radius, NewerOption.WEATHER_RADIUS.value());
	}

	@ModifyConstant(method = "addRainParticles", constant = @Constant(floatValue = 100.0F))
	private float version$countDrops(final float count) {
		int radius = NewerOption.WEATHER_RADIUS.value();
		int width = 2 * radius + 1;
		return radius >= FANCY_RADIUS ? count : DROPS_PER_BLOCK * width * width;
	}
}
