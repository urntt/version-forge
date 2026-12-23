package com.urntt.version.mixin.survival;

import net.minecraft.tileentity.TileEntitySign;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Vanilla has a method for this only on the client. */
@Mixin(TileEntitySign.class)
public interface SignAccessor {
	@Accessor("isEditable")
	void version$setEditable(boolean isEditable);
}
