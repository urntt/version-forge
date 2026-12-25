package com.urntt.version.mixin.command;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.form.VanillaReplies;
import com.urntt.version.feature.Features;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.ServerCommandManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#EXECUTE_COMMAND}: whom 1.8.9's commands tell what they have done if they do not run as themselves. */
@Mixin(ServerCommandManager.class)
public abstract class SourceRepliesMixin {
	@Inject(method = "notifyOperators", at = @At("HEAD"), cancellable = true)
	private void version$tell(final ICommandSender sender, final ICommand command, final int flags, final String key, final Object[] args,
			final CallbackInfo ci) {
		if (sender instanceof CommandSource) {
			VanillaReplies.tell((CommandSource) sender, flags, key, args);
			ci.cancel();
		}
	}
}
