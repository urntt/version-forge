package com.urntt.version.mixin.client.hud;

import com.urntt.version.client.hud.InventoryEffects;
import com.urntt.version.client.recipe.RecipeBook;
import com.urntt.version.feature.Features;
import java.util.List;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.InventoryEffectRenderer;
import net.minecraft.inventory.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#INVENTORY_EFFECTS}: keeps the inventory in the middle, or next to the open {@link RecipeBook}. {@link
 * ContainerScreenMixin} draws the list. */
@Mixin(InventoryEffectRenderer.class)
public abstract class InventoryEffectsMixin extends GuiContainer {
	@Shadow
	private boolean hasActivePotionEffects;

	private InventoryEffectsMixin(final Container slots) {
		super(slots);
	}

	@Inject(method = "updateActivePotionEffects", at = @At("HEAD"), cancellable = true)
	private void version$stayInTheMiddle(final CallbackInfo ci) {
		if (RecipeBook.isNextTo(this)) {
			this.guiLeft = RecipeBook.left(this.width, this.xSize);
			// 1.8.9's list would be where the book is.
			this.hasActivePotionEffects = false;
			ci.cancel();
		} else if (InventoryEffects.areNewer()) {
			this.guiLeft = (this.width - this.xSize) / 2;
			this.hasActivePotionEffects = false;
			ci.cancel();
		}
	}

	@Inject(method = "drawScreen", at = @At("RETURN"))
	private void version$drawTooltip(final int mouseX, final int mouseY, final float partialTicks, final CallbackInfo ci) {
		if (InventoryEffects.areNewer()) {
			List<String> tooltip = InventoryEffects.tooltip(this, mouseX, mouseY);
			if (!tooltip.isEmpty()) {
				this.drawHoveringText(tooltip, mouseX, mouseY);
			}
		}
	}
}
