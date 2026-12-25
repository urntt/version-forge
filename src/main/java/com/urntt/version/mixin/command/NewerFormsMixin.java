package com.urntt.version.mixin.command;

import com.urntt.version.command.form.NewerForms;
import java.util.List;
import net.minecraft.command.CommandEffect;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandExecuteAt;
import net.minecraft.command.CommandFill;
import net.minecraft.command.CommandXP;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.server.CommandSetBlock;
import net.minecraft.command.server.CommandTeleport;
import net.minecraft.command.server.CommandTestForBlock;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets 1.8.9's own commands understand {@link NewerForms}. */
@Mixin({CommandEffect.class, CommandExecuteAt.class, CommandFill.class, CommandSetBlock.class, CommandTeleport.class,
		CommandTestForBlock.class, CommandXP.class})
public abstract class NewerFormsMixin {
	@Inject(method = "processCommand", at = @At("HEAD"), cancellable = true)
	private void version$runNewerForm(final ICommandSender sender, final String[] args, final CallbackInfo ci) throws CommandException {
		if (NewerForms.run(((ICommand) this).getCommandName(), sender, args)) {
			ci.cancel();
		}
	}

	@Inject(method = "addTabCompletionOptions", at = @At("HEAD"), cancellable = true)
	private void version$suggestNewerForm(final ICommandSender sender, final String[] args, final BlockPos pos,
			final CallbackInfoReturnable<List<String>> cir) {
		List<String> suggestions = NewerForms.suggestions(((ICommand) this).getCommandName(), sender, args, pos);
		if (suggestions != null) {
			cir.setReturnValue(suggestions);
		}
	}
}
