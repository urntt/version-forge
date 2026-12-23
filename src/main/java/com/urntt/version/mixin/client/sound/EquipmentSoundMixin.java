package com.urntt.version.mixin.client.sound;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.sound.ArmorSounds;
import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.play.server.S04PacketEntityEquipment;
import net.minecraft.network.play.server.S30PacketWindowItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#ARMOR_SOUNDS}: what the server tells about the armor of others and about the player's inventory. */
@Mixin(NetHandlerPlayClient.class)
public abstract class EquipmentSoundMixin {
	@Shadow
	private Minecraft gameController;
	@Shadow
	private WorldClient clientWorldController;

	@Inject(method = "handleEntityEquipment", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/Entity;setCurrentItemOrArmor(ILnet/minecraft/item/ItemStack;)V"))
	private void version$onEquipment(final S04PacketEntityEquipment packet, final CallbackInfo ci) {
		ArmorSounds.onEquipment(this.clientWorldController.getEntityByID(packet.getEntityID()), packet.getEquipmentSlot(),
				packet.getItemStack());
	}

	/** The player's inventory is the window 0. */
	@Inject(method = "handleWindowItems", at = @At("RETURN"))
	private void version$onInventory(final S30PacketWindowItems packet, final CallbackInfo ci) {
		if (packet.func_148911_c() == 0) {
			ClientProxy.armorSounds().onInventory(this.gameController.thePlayer);
		}
	}
}
