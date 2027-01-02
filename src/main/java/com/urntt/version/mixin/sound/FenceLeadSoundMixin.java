package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemLead;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: leads that are tied to a fence ({@code LeadItem}). */
@Mixin(ItemLead.class)
public abstract class FenceLeadSoundMixin {
	@Inject(method = "attachToFence", at = @At("RETURN"))
	private static void version$soundTying(final EntityPlayer player, final World world, final BlockPos fence, final CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) {
			MoreSounds.play(world, fence, MoreSounds.LEAD_TIED);
		}
	}
}
