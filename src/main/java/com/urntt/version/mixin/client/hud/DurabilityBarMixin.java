package com.urntt.version.mixin.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#DURABILITY_BAR}: 26.4.1's bar has no dark track, and its color goes by hue ({@code Item.getBarColor}). */
@Mixin(RenderItem.class)
public abstract class DurabilityBarMixin {
	@Unique
	private static final String DRAW = "Lnet/minecraft/client/renderer/entity/RenderItem;draw(Lnet/minecraft/client/renderer/WorldRenderer;IIIIIIII)V";

	@Shadow
	private void draw(final WorldRenderer buffer, final int x, final int y, final int width, final int height, final int red,
			final int green, final int blue, final int alpha) {
	}

	@Redirect(method = "renderItemOverlayIntoGUI", at = @At(value = "INVOKE", target = DRAW, ordinal = 1))
	private void version$drawTrack(final RenderItem renderer, final WorldRenderer buffer, final int x, final int y, final int width,
			final int height, final int red, final int green, final int blue, final int alpha) {
		if (!version$isNewer()) {
			this.draw(buffer, x, y, width, height, red, green, blue, alpha);
		}
	}

	@Redirect(method = "renderItemOverlayIntoGUI", at = @At(value = "INVOKE", target = DRAW, ordinal = 2))
	private void version$drawBar(final RenderItem renderer, final WorldRenderer buffer, final int x, final int y, final int width,
			final int height, final int red, final int green, final int blue, final int alpha, final FontRenderer font,
			final ItemStack stack, final int slotX, final int slotY, final String text) {
		if (version$isNewer()) {
			float health = MathHelper.clamp_float((float) (1.0 - stack.getItem().getDurabilityForDisplay(stack)), 0.0F, 1.0F);
			int color = MathHelper.hsvToRGB(health / 3.0F, 1.0F, 1.0F);
			this.draw(buffer, x, y, width, height, color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, alpha);
		} else {
			this.draw(buffer, x, y, width, height, red, green, blue, alpha);
		}
	}

	@Unique
	private static boolean version$isNewer() {
		return VersionRules.client(Features.DURABILITY_BAR) == GameVersion.V26_4_1;
	}
}
