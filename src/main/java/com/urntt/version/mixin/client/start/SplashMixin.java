package com.urntt.version.mixin.client.start;

import com.urntt.version.client.start.DarkStart;
import net.minecraftforge.fml.client.SplashProgress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Gives what Forge shows while the game starts the colors of the {@link DarkStart}. */
@Mixin(value = SplashProgress.class, remap = false)
public abstract class SplashMixin {
	@Shadow
	private static int getHex(final String name, final int usual) {
		throw new AssertionError();
	}

	@Redirect(method = "start", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fml/client/SplashProgress;getHex(Ljava/lang/String;I)I"))
	private static int version$darkColor(final String name, final int usual) {
		return DarkStart.color(name, getHex(name, usual), usual);
	}
}
