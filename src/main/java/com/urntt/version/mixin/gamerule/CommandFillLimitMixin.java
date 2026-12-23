package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.command.CommandFill;
import net.minecraft.command.ICommandSender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** {@link NewerGameRule#COMMAND_MODIFICATION_BLOCK_LIMIT} for {@code /fill}, in its check and in its message. */
@Mixin(CommandFill.class)
public abstract class CommandFillLimitMixin {
	@ModifyConstant(method = "processCommand", constant = @Constant(intValue = 32768))
	private int version$limit(final int limit, final ICommandSender sender, final String[] args) {
		return NewerGameRule.COMMAND_MODIFICATION_BLOCK_LIMIT.number(sender.getEntityWorld());
	}
}
