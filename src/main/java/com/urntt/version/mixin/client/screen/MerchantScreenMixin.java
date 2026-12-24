package com.urntt.version.mixin.client.screen;

import com.urntt.version.client.screen.TradeList;
import net.minecraft.client.gui.GuiMerchant;
import net.minecraft.client.gui.inventory.GuiContainer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Moves the window to the right if there is no room for the {@link TradeList} next to it. */
@Mixin(GuiMerchant.class)
public abstract class MerchantScreenMixin extends GuiContainer {
	private MerchantScreenMixin() {
		super(null);
	}

	/** The width with which vanilla, which asks for nothing else, finds the left edge of the window. */
	@Redirect(method = {"initGui", "drawGuiContainerBackgroundLayer", "drawScreen"}, at = @At(value = "FIELD",
			target = "Lnet/minecraft/client/gui/GuiMerchant;width:I", opcode = Opcodes.GETFIELD))
	private int version$makeRoom(final GuiMerchant self) {
		this.guiLeft = TradeList.left(self.width, this.xSize);
		return 2 * this.guiLeft + this.xSize;
	}
}
