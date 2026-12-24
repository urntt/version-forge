package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.Breeding;
import com.urntt.version.advancement.Trigger;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Tells whose animals have a child. */
@Mixin(EntityAIMate.class)
public abstract class BredAnimalsMixin {
	@Shadow
	private EntityAnimal theAnimal;
	@Shadow
	private EntityAnimal targetMate;

	@ModifyArg(method = "spawnBaby", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;spawnEntityInWorld(Lnet/minecraft/entity/Entity;)Z", ordinal = 0))
	private Entity version$noticeChild(final Entity child) {
		EntityPlayer player = this.theAnimal.getPlayerInLove() != null ? this.theAnimal.getPlayerInLove() : this.targetMate.getPlayerInLove();
		if (player != null) {
			Trigger.BRED_ANIMALS.fire(player, new Breeding(this.theAnimal, this.targetMate, child));
		}
		return child;
	}
}
