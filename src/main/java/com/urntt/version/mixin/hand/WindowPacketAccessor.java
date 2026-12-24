package com.urntt.version.mixin.hand;

import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S30PacketWindowItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Only clients can ask the packet itself. */
@Mixin(S30PacketWindowItems.class)
public interface WindowPacketAccessor {
	@Accessor("windowId")
	int version$getWindow();

	@Accessor("itemStacks")
	ItemStack[] version$getStacks();

	@Accessor("itemStacks")
	void version$setStacks(ItemStack[] stacks);
}
