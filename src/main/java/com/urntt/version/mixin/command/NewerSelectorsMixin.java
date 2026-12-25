package com.urntt.version.mixin.command;

import com.urntt.version.command.parse.Selector;
import com.urntt.version.feature.Features;
import java.util.List;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.PlayerSelector;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#TARGET_SELECTORS}: lets everything that takes a selector of 1.8.9 take a newer one, too. */
@Mixin(PlayerSelector.class)
public abstract class NewerSelectorsMixin {
	@Inject(method = "matchEntities", at = @At("HEAD"), cancellable = true)
	private static void version$find(final ICommandSender sender, final String text, final Class<? extends Entity> kind,
			final CallbackInfoReturnable<List<Entity>> cir) {
		if (Selector.isMeant(text)) {
			cir.setReturnValue(Selector.findFor(sender, text, kind));
		}
	}

	@Inject(method = "matchesMultiplePlayers", at = @At("HEAD"), cancellable = true)
	private static void version$canBeMany(final String text, final CallbackInfoReturnable<Boolean> cir) {
		if (Selector.isMeant(text)) {
			cir.setReturnValue(Selector.canBeMany(text));
		}
	}

	@Inject(method = "hasArguments", at = @At("HEAD"), cancellable = true)
	private static void version$isSelector(final String text, final CallbackInfoReturnable<Boolean> cir) {
		if (Selector.isMeant(text)) {
			cir.setReturnValue(true);
		}
	}
}
