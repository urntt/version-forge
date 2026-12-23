package com.urntt.version.mixin.command;

import com.urntt.version.command.NewerCommand;
import java.util.Map;
import net.minecraft.command.CommandHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A {@link NewerCommand} that does not exist is unknown, as any other. */
@Mixin(CommandHandler.class)
public abstract class UnknownCommandMixin {
	@Redirect(method = "executeCommand", at = @At(value = "INVOKE", remap = false,
			target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
	private Object version$find(final Map<?, ?> commands, final Object name) {
		Object command = commands.get(name);
		return command instanceof NewerCommand && !((NewerCommand) command).exists() ? null : command;
	}
}
