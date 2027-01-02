package com.urntt.version.mixin.client.sound;

import com.urntt.version.client.sound.AddedSounds;
import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: bone meal, and broken eyes of ender as far as the server does not tell. 1.8.9 only shows particles for both. */
@Mixin(RenderGlobal.class)
public abstract class EffectSoundMixin {
	@Unique
	private static final int version$BROKEN_EYE = 2003;
	@Unique
	private static final int version$BONE_MEAL = 2005;

	@Shadow
	private WorldClient theWorld;

	@Inject(method = "playAuxSFX", at = @At("HEAD"))
	private void version$soundEffect(final EntityPlayer player, final int type, final BlockPos pos, final int data, final CallbackInfo ci) {
		if (type == version$BONE_MEAL) {
			AddedSounds.play("item.bone_meal.use", pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1.0F, 1.0F);
		} else if (type == version$BROKEN_EYE) {
			MoreSounds.play(this.theWorld, pos, "entity.ender_eye.death");
		}
	}
}
