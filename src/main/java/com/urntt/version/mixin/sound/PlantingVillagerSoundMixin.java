package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIHarvestFarmland;
import net.minecraft.entity.ai.EntityAIMoveToBlock;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#MORE_SOUNDS}: villagers that plant something ({@code HarvestFarmland}). */
@Mixin(EntityAIHarvestFarmland.class)
public abstract class PlantingVillagerSoundMixin extends EntityAIMoveToBlock {
	@Shadow
	@Final
	private EntityVillager theVillager;

	private PlantingVillagerSoundMixin(final EntityCreature creature, final double speed, final int range) {
		super(creature, speed, range);
	}

	@Inject(method = "updateTask", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;I)Z"))
	private void version$soundPlanting(final CallbackInfo ci) {
		BlockPos pos = this.destinationBlock.up();
		MoreSounds.play(this.theVillager.worldObj, pos.getX(), pos.getY(), pos.getZ(), MoreSounds.CROP_PLANT, 1.0F, 1.0F);
	}
}
