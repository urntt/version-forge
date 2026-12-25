package com.urntt.version.mixin.client.hand;

import com.urntt.version.client.creative.CreativePages;
import com.urntt.version.client.hand.OffhandDisplay;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.inventory.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The offhand's slot in the inventory of creative mode. */
@Mixin(GuiContainerCreative.class)
public abstract class CreativeScreenMixin extends GuiContainer {
	@Shadow
	private static int selectedTabIndex;

	protected CreativeScreenMixin(final Container window) {
		super(window);
	}

	@Inject(method = "drawGuiContainerBackgroundLayer", at = @At("RETURN"))
	private void version$drawOffhandSlot(final float partialTicks, final int mouseX, final int mouseY, final CallbackInfo info) {
		OffhandDisplay.drawCreativeSlot(this.mc.thePlayer, this.inventorySlots, CreativePages.tabs()[selectedTabIndex],
				this.guiLeft, this.guiTop);
	}
}
