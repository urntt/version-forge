package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.text.ServerTexts;
import net.minecraft.block.BlockTNT;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link NewerGameRule#TNT_EXPLODES}: while it is off, nothing lights TNT. Redstone, burning arrows, flint and steel, and
 * fire charges leave the block, and explosions and fire destroy it without lighting it.
 */
@Mixin(BlockTNT.class)
public abstract class TntBlockMixin {
	@Redirect(method = {"onBlockAdded", "onNeighborBlockChange"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;isBlockPowered(Lnet/minecraft/util/BlockPos;)Z"))
	private boolean version$ignorePower(final World world, final BlockPos pos) {
		return NewerGameRule.TNT_EXPLODES.isOn(world) && world.isBlockPowered(pos);
	}

	@Inject(method = "onBlockActivated", at = @At("HEAD"), cancellable = true)
	private void version$refuseLighter(final World world, final BlockPos pos, final IBlockState state, final EntityPlayer player,
			final EnumFacing side, final float hitX, final float hitY, final float hitZ, final CallbackInfoReturnable<Boolean> cir) {
		ItemStack held = player.getCurrentEquippedItem();
		if (world.isRemote || NewerGameRule.TNT_EXPLODES.isOn(world) || held == null
				|| held.getItem() != Items.flint_and_steel && held.getItem() != Items.fire_charge) {
			return;
		}
		ServerTexts.showOnActionBar(player, ServerTexts.TNT_DISABLED);
		// The item is used on the block's side instead, so it lights a fire there.
		cir.setReturnValue(false);
	}

	@Inject(method = "onEntityCollidedWithBlock", at = @At("HEAD"), cancellable = true)
	private void version$ignoreArrow(final World world, final BlockPos pos, final IBlockState state, final Entity entity, final CallbackInfo ci) {
		if (!NewerGameRule.TNT_EXPLODES.isOn(world)) {
			ci.cancel();
		}
	}

	@Inject(method = "onBlockDestroyedByExplosion", at = @At("HEAD"), cancellable = true)
	private void version$ignoreExplosion(final World world, final BlockPos pos, final Explosion explosion, final CallbackInfo ci) {
		if (!NewerGameRule.TNT_EXPLODES.isOn(world)) {
			ci.cancel();
		}
	}

	@Inject(method = "explode", at = @At("HEAD"), cancellable = true)
	private void version$doNotPrime(final World world, final BlockPos pos, final IBlockState state, final EntityLivingBase igniter, final CallbackInfo ci) {
		if (!NewerGameRule.TNT_EXPLODES.isOn(world)) {
			ci.cancel();
		}
	}
}
