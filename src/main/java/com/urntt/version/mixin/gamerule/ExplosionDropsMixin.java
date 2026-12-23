package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecartTNT;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * {@link NewerGameRule#TNT_EXPLOSION_DROP_DECAY}, {@link NewerGameRule#MOB_EXPLOSION_DROP_DECAY}, and
 * {@link NewerGameRule#BLOCK_EXPLOSION_DROP_DECAY}: 1.8.9 drops each destroyed block with a chance of 1 to the
 * explosion's size. While the rule for the explosion's cause is off, every block drops.
 */
@Mixin(Explosion.class)
public abstract class ExplosionDropsMixin {
	@Shadow
	@Final
	private World worldObj;
	@Shadow
	@Final
	private Entity exploder;

	@ModifyArg(method = "doExplosionB", index = 3, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/block/Block;dropBlockAsItemWithChance(Lnet/minecraft/world/World;Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;FI)V"))
	private float version$dropChance(final float chance) {
		return this.version$dropDecay().isOn(this.worldObj) ? chance : 1.0F;
	}

	/** Beds and ender crystals explode without an entity of their own. */
	@Unique
	private NewerGameRule version$dropDecay() {
		if (this.exploder == null) {
			return NewerGameRule.BLOCK_EXPLOSION_DROP_DECAY;
		}
		return this.exploder instanceof EntityTNTPrimed || this.exploder instanceof EntityMinecartTNT
				? NewerGameRule.TNT_EXPLOSION_DROP_DECAY
				: NewerGameRule.MOB_EXPLOSION_DROP_DECAY;
	}
}
