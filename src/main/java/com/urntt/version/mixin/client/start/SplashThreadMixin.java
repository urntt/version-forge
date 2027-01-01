package com.urntt.version.mixin.client.start;

import com.urntt.version.client.start.DarkStart;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Clears the window in the color of the {@link DarkStart} while Forge draws on it. */
@Mixin(targets = "net.minecraftforge.fml.client.SplashProgress$3", remap = false)
public abstract class SplashThreadMixin {
	@Redirect(method = "setGL", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glClearColor(FFFF)V"))
	private void version$darkBackground(final float red, final float green, final float blue, final float alpha) {
		if (DarkStart.isBlack(red, green, blue)) {
			GL11.glClearColor(0.0F, 0.0F, 0.0F, alpha);
		} else {
			GL11.glClearColor(red, green, blue, alpha);
		}
	}
}
