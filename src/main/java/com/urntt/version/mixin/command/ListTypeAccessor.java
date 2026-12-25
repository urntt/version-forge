package com.urntt.version.mixin.command;

import net.minecraft.nbt.NBTTagList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The type of what a list holds. */
@Mixin(NBTTagList.class)
public interface ListTypeAccessor {
	@Accessor("tagType")
	void version$setTagType(byte type);
}
