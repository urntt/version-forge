package com.urntt.version.mixin.client.option;

import com.urntt.version.client.option.NewerOption;
import net.minecraft.client.entity.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link NewerOption#FOV_EFFECTS}: what the player's speed, flying, and bow do, before other mods change it. */
@Mixin(AbstractClientPlayer.class)
public abstract class PlayerFovMixin {
	@Group(name = "version$modifier", min = 1, max = 1)
	@ModifyArg(method = "getFovModifier", index = 1, at = @At(value = "INVOKE", remap = false,
			target = "Lnet/minecraftforge/client/ForgeHooksClient;getOffsetFOV(Lnet/minecraft/entity/player/EntityPlayer;F)F"))
	private float version$weakenModifier(final float modifier) {
		return version$weaken(modifier);
	}

	/** OptiFine asks Forge in a way of its own. */
	@Group(name = "version$modifier", min = 1, max = 1)
	@ModifyArg(method = "getFovModifier", at = @At(value = "INVOKE", target = "Ljava/lang/Float;valueOf(F)Ljava/lang/Float;", remap = false))
	private float version$weakenModifierWithOptiFine(final float modifier) {
		return version$weaken(modifier);
	}

	@Unique
	private static float version$weaken(final float modifier) {
		int percentage = NewerOption.FOV_EFFECTS.value();
		return percentage == NewerOption.FOV_EFFECTS.maximum() ? modifier : 1.0F + NewerOption.FOV_EFFECTS.share() * (modifier - 1.0F);
	}
}
