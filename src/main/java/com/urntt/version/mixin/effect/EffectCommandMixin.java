package com.urntt.version.mixin.effect;

import com.urntt.version.effect.NewerEffect;
import java.util.Set;
import net.minecraft.command.CommandEffect;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@code /effect} does not know a {@link NewerEffect} whose feature follows 1.8.9. */
@Mixin(CommandEffect.class)
public abstract class EffectCommandMixin {
	@Redirect(method = "processCommand", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/potion/Potion;getPotionFromResourceLocation(Ljava/lang/String;)Lnet/minecraft/potion/Potion;"))
	private Potion version$findByName(final String name) {
		Potion effect = Potion.getPotionFromResourceLocation(name);
		return NewerEffect.exists(effect) ? effect : null;
	}

	@Redirect(method = "processCommand", at = @At(value = "FIELD",
			target = "Lnet/minecraft/potion/Potion;potionTypes:[Lnet/minecraft/potion/Potion;", opcode = Opcodes.GETSTATIC))
	private Potion[] version$findById() {
		return NewerEffect.known(Potion.potionTypes);
	}

	@Redirect(method = "addTabCompletionOptions", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/potion/Potion;getPotionLocations()Ljava/util/Set;"))
	private Set<ResourceLocation> version$listNames() {
		return NewerEffect.known(Potion.getPotionLocations());
	}
}
