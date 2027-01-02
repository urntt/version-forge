package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: something that is enchanted. Only the server knows where the table is. */
@Mixin(ContainerEnchantment.class)
public abstract class EnchantingSoundMixin {
	@Shadow
	private World worldPointer;
	@Shadow
	private BlockPos position;

	@Inject(method = "enchantItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;removeExperienceLevel(I)V"))
	private void version$soundEnchanting(final EntityPlayer player, final int choice, final CallbackInfoReturnable<Boolean> cir) {
		MoreSounds.play(this.worldPointer, this.position.getX() + 0.5, this.position.getY() + 0.5, this.position.getZ() + 0.5,
				"block.enchantment_table.use", 1.0F, this.worldPointer.rand.nextFloat() * 0.1F + 0.9F);
	}
}
