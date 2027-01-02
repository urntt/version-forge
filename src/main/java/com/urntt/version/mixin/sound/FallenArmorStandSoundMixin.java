package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#MORE_SOUNDS}: armor stands that fall, which 1.8.9 makes silent. */
@Mixin(EntityLivingBase.class)
public abstract class FallenArmorStandSoundMixin {
	@Unique
	private static final String version$FALL = "game.neutral.hurt.fall.";

	/** The first sound is that of the fall, the second that of the block below. */
	@Redirect(method = "fall", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;playSound(Ljava/lang/String;FF)V"))
	private void version$soundFall(final EntityLivingBase entity, final String name, final float volume, final float pitch) {
		entity.playSound(name, volume, pitch);
		if (entity instanceof EntityArmorStand) {
			MoreSounds.play(entity.worldObj, entity.posX, entity.posY, entity.posZ,
					name.startsWith(version$FALL) ? "entity.armor_stand.fall" : "minecraft:" + name, volume, pitch);
		}
	}
}
