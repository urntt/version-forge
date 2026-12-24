package com.urntt.version.mixin.client.hand;

import com.urntt.version.client.hand.OffhandKeys;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swaps a slot with the offhand, see {@link OffhandKeys}. */
@Mixin(GuiContainer.class)
public abstract class SwapKeyMixin extends GuiScreen {
	@Shadow
	private Slot theSlot;

	@Shadow
	protected abstract void handleMouseClick(Slot slot, int number, int button, int mode);

	@Inject(method = "checkHotbarKeys", at = @At("RETURN"), cancellable = true)
	private void version$swapWithOffhand(final int keyCode, final CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && OffhandKeys.press((GuiContainer) (Object) this, this.mc.thePlayer, this.theSlot, keyCode,
				(button, mode) -> this.handleMouseClick(this.theSlot, this.theSlot.slotNumber, button, mode))) {
			cir.setReturnValue(true);
		}
	}
}
