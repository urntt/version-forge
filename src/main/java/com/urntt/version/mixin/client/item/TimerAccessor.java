package com.urntt.version.mixin.client.item;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Timer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Tells how far the game is between two ticks. */
@Mixin(Minecraft.class)
public interface TimerAccessor {
	@Accessor("timer")
	Timer version$timer();
}
