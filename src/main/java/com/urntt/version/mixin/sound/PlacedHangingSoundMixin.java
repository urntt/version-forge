package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.EntityHanging;
import net.minecraft.item.ItemHangingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** {@link Features#MORE_SOUNDS}: paintings and item frames that are hung up. */
@Mixin(ItemHangingEntity.class)
public abstract class PlacedHangingSoundMixin {
	@Redirect(method = "onItemUse", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityHanging;onValidSurface()Z"))
	private boolean version$soundPlacing(final EntityHanging hanging) {
		boolean fits = hanging.onValidSurface();
		if (fits) {
			MoreSounds.play(hanging, MoreSounds.hanging(hanging, true));
		}
		return fits;
	}
}
