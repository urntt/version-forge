package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandGameRule;
import net.minecraft.command.ICommandSender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.8.9 takes any text for a rule that is a number; the {@link NewerGameRule}s refuse it, as 26.4.1 does. */
@Mixin(CommandGameRule.class)
public abstract class NumericRuleMixin {
	@Inject(method = "processCommand", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/GameRules;setOrCreateGameRule(Ljava/lang/String;Ljava/lang/String;)V"))
	private void version$checkNumber(final ICommandSender sender, final String[] args, final CallbackInfo ci) throws CommandException {
		NewerGameRule rule = NewerGameRule.byId(args[0]);
		if (rule != null && rule.isNumber()) {
			CommandBase.parseInt(CommandBase.buildString(args, 1), rule.minimum());
		}
	}
}
