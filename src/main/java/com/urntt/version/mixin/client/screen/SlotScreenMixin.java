package com.urntt.version.mixin.client.screen;

import com.urntt.version.client.screen.ScreenPart;
import com.urntt.version.client.screen.ScreenParts;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets a {@link ScreenPart} draw over the slots of a window, and hear of the clicks on them. */
@Mixin(GuiContainer.class)
public abstract class SlotScreenMixin {
	@Inject(method = "drawScreen", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/inventory/GuiContainer;drawGuiContainerForegroundLayer(II)V"))
	private void version$drawOverSlots(final int mouseX, final int mouseY, final float partialTicks, final CallbackInfo ci) {
		ScreenParts.of((GuiScreen) (Object) this).ifPresent(ScreenPart::drawOverSlots);
	}

	@Inject(method = "handleMouseClick", at = @At("HEAD"))
	private void version$tellOfClick(final Slot slot, final int number, final int button, final int mode, final CallbackInfo ci) {
		ScreenParts.of((GuiScreen) (Object) this).ifPresent(part -> part.onSlotClicked(slot));
	}
}
