package com.urntt.version.mixin.command;

import com.urntt.version.command.CommandResult;
import com.urntt.version.command.form.VanillaArguments;
import com.urntt.version.feature.Features;
import java.util.Arrays;
import net.minecraft.command.CommandHandler;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link Features#TARGET_SELECTORS}, {@link Features#LOCAL_COORDINATES}, and {@link Features#EXECUTE_COMMAND}: what every command
 * gets, and how many successes one with many runs had.
 */
@Mixin(CommandHandler.class)
public abstract class CommandHandlerMixin {
	@Redirect(method = "executeCommand", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/command/CommandHandler;dropFirstString([Ljava/lang/String;)[Ljava/lang/String;"))
	private String[] version$arguments(final String[] words, final ICommandSender sender, final String command) {
		return VanillaArguments.translate(sender, words[0], Arrays.copyOfRange(words, 1, words.length));
	}

	@Inject(method = "executeCommand", at = @At("RETURN"), cancellable = true)
	private void version$countSuccesses(final ICommandSender sender, final String command, final CallbackInfoReturnable<Integer> cir) {
		int successes = CommandResult.takeSuccesses();
		if (successes >= 0 && successes != cir.getReturnValue()) {
			sender.setCommandStat(CommandResultStats.Type.SUCCESS_COUNT, successes);
			cir.setReturnValue(successes);
		}
	}
}
