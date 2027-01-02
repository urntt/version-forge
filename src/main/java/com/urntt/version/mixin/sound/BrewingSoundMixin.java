package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBrewingStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: potions that are ready. */
@Mixin(TileEntityBrewingStand.class)
public abstract class BrewingSoundMixin {
	@Inject(method = "brewPotions", at = @At(value = "INVOKE", remap = false,
			target = "Lnet/minecraftforge/common/brewing/BrewingRecipeRegistry;brewPotions([Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;[I)V"))
	private void version$soundBrewing(final CallbackInfo ci) {
		TileEntity self = (TileEntity) (Object) this;
		MoreSounds.play(self.getWorld(), self.getPos(), "block.brewing_stand.brew");
	}
}
