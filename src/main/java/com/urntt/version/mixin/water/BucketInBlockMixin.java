package com.urntt.version.mixin.water;

import com.urntt.version.sound.MoreSounds;
import com.urntt.version.water.Waterlogging;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Waterlogging}: buckets pour water into blocks and take it out again ({@code BucketItem}). */
@Mixin(ItemBucket.class)
public abstract class BucketInBlockMixin extends Item {
	@Shadow
	private Block isFull;

	@Shadow
	protected abstract ItemStack fillBucket(ItemStack empty, EntityPlayer player, Item full);

	@Shadow
	public abstract boolean tryPlaceContainedLiquid(World world, BlockPos pos);

	@Inject(method = "onItemRightClick", at = @At("HEAD"), cancellable = true)
	private void version$useOnBlock(final ItemStack stack, final World world, final EntityPlayer player, final CallbackInfoReturnable<ItemStack> cir) {
		boolean isEmpty = this.isFull == Blocks.air;
		if (!isEmpty && this.isFull != Blocks.flowing_water || !Waterlogging.isNewer(world)) {
			return;
		}
		MovingObjectPosition aim = this.getMovingObjectPositionFromPlayer(world, player, isEmpty);
		if (aim == null || aim.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
			return;
		}
		BlockPos pos = aim.getBlockPos();
		if (!Waterlogging.canFill(world.getBlockState(pos), player)
				|| (isEmpty ? !Waterlogging.isIn(world, pos) : player.isSneaking() || world.provider.doesWaterVaporize())) {
			return;
		}
		ItemStack changed = ForgeEventFactory.onBucketUse(player, world, stack, aim);
		if (changed != null) {
			cir.setReturnValue(changed);
		} else if (!world.isBlockModifiable(player, pos) || !player.canPlayerEdit(pos.offset(aim.sideHit), aim.sideHit, stack)) {
			cir.setReturnValue(stack);
		} else {
			player.triggerAchievement(StatList.objectUseStats[Item.getIdFromItem(this)]);
			if (isEmpty) {
				Waterlogging.remove(world, pos);
				cir.setReturnValue(this.fillBucket(stack, player, Items.water_bucket));
			} else {
				Waterlogging.add(world, pos);
				MoreSounds.playBy(player, pos, MoreSounds.BUCKET_EMPTY);
				cir.setReturnValue(player.capabilities.isCreativeMode ? stack : new ItemStack(Items.bucket));
			}
		}
	}

	/** For dispensers; players look for the block with {@link #version$useOnBlock}. */
	@Inject(method = "tryPlaceContainedLiquid", at = @At("HEAD"), cancellable = true)
	private void version$pourIntoBlock(final World world, final BlockPos pos, final CallbackInfoReturnable<Boolean> cir) {
		if (this.isFull == Blocks.flowing_water && Waterlogging.isNewer(world) && Waterlogging.canFill(world.getBlockState(pos), null)
				&& !world.provider.doesWaterVaporize()) {
			Waterlogging.add(world, pos);
			cir.setReturnValue(true);
		}
	}
}
