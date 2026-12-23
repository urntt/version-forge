package com.urntt.version.mixin.client.hud;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.InventoryPlayer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#SAVED_HOTBARS}: what a number key does. */
@Mixin(Minecraft.class)
public abstract class HotbarKeyMixin {
	@Redirect(method = "runTick", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
			target = "Lnet/minecraft/entity/player/InventoryPlayer;currentItem:I"))
	private void version$useSavedHotbar(final InventoryPlayer inventory, final int slot) {
		if (!ClientProxy.savedHotbars().handle(slot)) {
			inventory.currentItem = slot;
		}
	}
}
