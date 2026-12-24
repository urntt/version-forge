package com.urntt.version.mixin.hand;

import com.urntt.version.hand.Offhand;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Which hand of a player swings, see {@link Offhand#swing}. */
@Mixin(EntityLivingBase.class)
public abstract class SwungHandMixin {
	/** When a swing really starts. */
	@Inject(method = "swingItem",
			at = @At(value = "FIELD", target = "Lnet/minecraft/entity/EntityLivingBase;isSwingInProgress:Z", opcode = Opcodes.PUTFIELD))
	private void version$swing(final CallbackInfo info) {
		if ((Object) this instanceof EntityPlayer) {
			Offhand.swing((EntityPlayer) (Object) this);
		}
	}
}
