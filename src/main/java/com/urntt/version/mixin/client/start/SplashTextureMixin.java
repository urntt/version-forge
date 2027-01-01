package com.urntt.version.mixin.client.start;

import com.urntt.version.client.start.DarkStart;
import java.awt.image.BufferedImage;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Makes the logo that Forge shows while the game starts white on black, see {@link DarkStart}. */
@Mixin(targets = "net.minecraftforge.fml.client.SplashProgress$Texture", remap = false)
public abstract class SplashTextureMixin {
	@Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/awt/image/BufferedImage;getRGB(II)I"))
	private int version$darkPixel(final BufferedImage image, final int x, final int y, final ResourceLocation location) {
		return DarkStart.pixel(image, x, y, location);
	}
}
