package com.urntt.version.mixin.client.hud;

import net.minecraft.client.gui.inventory.GuiContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where a screen with slots is. */
@Mixin(GuiContainer.class)
public interface ContainerScreenAccessor {
	@Accessor("guiLeft")
	int version$getLeft();

	@Accessor("guiLeft")
	void version$setLeft(int left);

	@Accessor("guiTop")
	int version$getTop();

	@Accessor("xSize")
	int version$getWidth();

	@Accessor("ySize")
	int version$getHeight();
}
