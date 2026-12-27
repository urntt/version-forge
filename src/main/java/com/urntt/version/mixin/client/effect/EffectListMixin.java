package com.urntt.version.mixin.client.effect;

import com.urntt.version.client.hud.ActiveEffects;
import com.urntt.version.client.hud.EffectPictures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.InventoryEffectRenderer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Vanilla's list of status effects next to the inventory, where only the pictures of 1.8.9 are drawn. */
@Mixin(InventoryEffectRenderer.class)
public abstract class EffectListMixin {
	@Unique
	private static final int version$ICON_X = 6;
	@Unique
	private static final int version$ICON_Y = 7;

	/** Forge added the method. */
	@Redirect(method = "drawActivePotionEffects", at = @At(value = "INVOKE", remap = false,
			target = "Lnet/minecraft/potion/Potion;renderInventoryEffect(IILnet/minecraft/potion/PotionEffect;Lnet/minecraft/client/Minecraft;)V"))
	private void version$drawIcon(final Potion potion, final int x, final int y, final PotionEffect effect, final Minecraft minecraft) {
		if (EffectPictures.of(potion) != null) {
			ActiveEffects.drawIcon(potion, x + version$ICON_X, y + version$ICON_Y, 1.0F);
		}
		potion.renderInventoryEffect(x, y, effect, minecraft);
	}
}
