package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.FrameCounter;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Counts the frames the game has completely drawn, for screenshots. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "runGameLoop", at = @At("RETURN"))
	private void version$countFrame(final CallbackInfo info) {
		FrameCounter.countFrame();
	}
}
