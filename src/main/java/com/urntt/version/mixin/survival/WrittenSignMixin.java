package com.urntt.version.mixin.survival;

import com.urntt.version.survival.SignEditing;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.tileentity.TileEntitySign;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Where {@link SignEditing} ends. */
@Mixin(NetHandlerPlayServer.class)
public abstract class WrittenSignMixin {
	@Redirect(method = "processUpdateSign", at = @At(value = "INVOKE", target = "Lnet/minecraft/tileentity/TileEntitySign;markDirty()V"))
	private void version$endEditing(final TileEntitySign sign) {
		sign.markDirty();
		SignEditing.onWritten(sign);
	}
}
