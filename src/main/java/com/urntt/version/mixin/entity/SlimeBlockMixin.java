package com.urntt.version.mixin.entity;

import com.urntt.version.VersionRules;
import com.urntt.version.entity.Bouncing;
import com.urntt.version.entity.Restitution;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.block.BlockSlime;
import net.minecraft.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#SLIME_BOUNCE}, and which entities have bounced. */
@Mixin(BlockSlime.class)
public abstract class SlimeBlockMixin {
	/** Vanilla only gets here with someone who falls and does not sneak. */
	@Redirect(method = "onLanded", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;motionY:D", opcode = Opcodes.PUTFIELD))
	private void version$bounce(final Entity entity, final double reversed) {
		if (VersionRules.version(Features.SLIME_BOUNCE, entity) == GameVersion.V26_4_1) {
			Restitution.bounce(entity, 1.0);
		} else {
			((Bouncing) entity).version$bounce();
			entity.motionY = reversed;
		}
	}
}
