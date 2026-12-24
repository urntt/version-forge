package com.urntt.version.mixin.hand;

import com.urntt.version.hand.Offhand;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemMapBase;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A map in the {@link Offhand} is kept up to date like those in the inventory. */
@Mixin(EntityPlayerMP.class)
public abstract class OffhandMapMixin {
	@Shadow
	public NetHandlerPlayServer playerNetServerHandler;

	@Inject(method = "onUpdateEntity",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;onUpdate()V", shift = At.Shift.AFTER))
	private void version$sendOffhandMap(final CallbackInfo info) {
		EntityPlayerMP player = (EntityPlayerMP) (Object) this;
		ItemStack stack = Offhand.get(player);
		if (stack != null && stack.getItem().isMap()) {
			Packet<?> packet = ((ItemMapBase) stack.getItem()).createMapDataPacket(stack, player.worldObj, player);
			if (packet != null) {
				this.playerNetServerHandler.sendPacket(packet);
			}
		}
	}
}
