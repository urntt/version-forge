package com.urntt.version.mixin.enchantment;

import com.urntt.version.enchantment.FrostWalker;
import com.urntt.version.enchantment.SoulSpeed;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link FrostWalker} and {@link SoulSpeed} where mobs and players walk. */
@Mixin(EntityLivingBase.class)
public abstract class WalkerMixin {
	@Unique
	private BlockPos version$block;
	@Unique
	private boolean version$wasOnGround;

	/** The server gets here with each movement that a player's client tells of. */
	@Inject(method = "onEntityUpdate", at = @At("RETURN"))
	private void version$walk(final CallbackInfo ci) {
		EntityLivingBase self = (EntityLivingBase) (Object) this;
		if (self.worldObj.isRemote || !self.isEntityAlive()) {
			return;
		}
		BlockPos block = new BlockPos(self);
		boolean moved = !block.equals(this.version$block);
		if (moved || self.onGround && !this.version$wasOnGround) {
			FrostWalker.freeze(self);
		}
		SoulSpeed.tick(self, moved);
		this.version$block = block;
		this.version$wasOnGround = self.onGround;
	}
}
