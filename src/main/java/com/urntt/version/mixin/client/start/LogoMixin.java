package com.urntt.version.mixin.client.start;

import com.urntt.version.client.start.DarkStart;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Does the same as {@link SplashMixin} for the picture that vanilla shows, and Forge only without its own: the corner of the
 * logo is also the color of the rest of the window.
 */
@Mixin(Minecraft.class)
public abstract class LogoMixin {
	@Redirect(method = "drawSplashScreen", at = @At(value = "INVOKE", target = "Ljavax/imageio/ImageIO;read(Ljava/io/InputStream;)Ljava/awt/image/BufferedImage;", remap = false))
	private BufferedImage version$darkLogo(final InputStream file) throws IOException {
		return DarkStart.logo(ImageIO.read(file));
	}

	/** OptiFine takes the picture from the resource packs again for what has the game's name. */
	@Redirect(method = "drawSplashScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureManager;getDynamicTextureLocation(Ljava/lang/String;Lnet/minecraft/client/renderer/texture/DynamicTexture;)Lnet/minecraft/util/ResourceLocation;"))
	private ResourceLocation version$keepDarkLogo(final TextureManager textures, final String name, final DynamicTexture logo) {
		return textures.getDynamicTextureLocation(DarkStart.isOn() ? "version_" + name : name, logo);
	}
}
