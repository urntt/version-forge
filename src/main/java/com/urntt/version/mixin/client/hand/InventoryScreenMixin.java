package com.urntt.version.mixin.client.hand;

import com.urntt.version.client.hand.OffhandDisplay;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.inventory.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The offhand's slot in the inventory. */
@Mixin(GuiInventory.class)
public abstract class InventoryScreenMixin extends GuiContainer {
	protected InventoryScreenMixin(final Container window) {
		super(window);
	}

	@Inject(method = "drawGuiContainerBackgroundLayer", at = @At("RETURN"))
	private void version$drawOffhandSlot(final float partialTicks, final int mouseX, final int mouseY, final CallbackInfo info) {
		OffhandDisplay.drawSlot(this.mc.thePlayer, this.guiLeft, this.guiTop);
	}
}
