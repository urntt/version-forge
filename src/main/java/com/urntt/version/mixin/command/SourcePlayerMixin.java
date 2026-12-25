package com.urntt.version.mixin.command;

import com.urntt.version.command.CommandSource;
import com.urntt.version.feature.Features;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#EXECUTE_COMMAND}: 1.8.9's commands without a name are for the player that they run as. */
@Mixin(CommandBase.class)
public abstract class SourcePlayerMixin {
	@Inject(method = "getCommandSenderAsPlayer", at = @At("HEAD"), cancellable = true)
	private static void version$player(final ICommandSender sender, final CallbackInfoReturnable<EntityPlayerMP> cir) {
		if (sender instanceof CommandSource && ((CommandSource) sender).player() instanceof EntityPlayerMP) {
			cir.setReturnValue((EntityPlayerMP) ((CommandSource) sender).player());
		}
	}
}
