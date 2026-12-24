package com.urntt.version.mixin.hand;

import net.minecraft.network.play.server.S2FPacketSetSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Only clients can ask the packet itself. */
@Mixin(S2FPacketSetSlot.class)
public interface SlotPacketAccessor {
	@Accessor("windowId")
	int version$getWindow();

	@Accessor("slot")
	int version$getSlot();
}
