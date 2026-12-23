package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@link NewerGameRule#TNT_EXPLODES}: while it is off, a dispenser keeps its TNT and does not light a TNT block with flint
 * and steel; it clicks as if it were empty.
 */
@Mixin(BlockDispenser.class)
public abstract class TntDispenserMixin {
	private static final int FAILED_SOUND = 1001;
	private static final int SMOKE = 2000;

	@Redirect(method = "dispense", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/dispenser/IBehaviorDispenseItem;dispense(Lnet/minecraft/dispenser/IBlockSource;Lnet/minecraft/item/ItemStack;)Lnet/minecraft/item/ItemStack;"))
	private ItemStack version$keepTnt(final IBehaviorDispenseItem behavior, final IBlockSource source, final ItemStack stack) {
		World world = source.getWorld();
		EnumFacing facing = BlockDispenser.getFacing(source.getBlockMetadata());
		boolean lightsTnt = stack.getItem() == Item.getItemFromBlock(Blocks.tnt) || stack.getItem() == Items.flint_and_steel
				&& world.getBlockState(source.getBlockPos().offset(facing)).getBlock() == Blocks.tnt;
		if (!lightsTnt || NewerGameRule.TNT_EXPLODES.isOn(world)) {
			return behavior.dispense(source, stack);
		}
		world.playAuxSFX(FAILED_SOUND, source.getBlockPos(), 0);
		// Numbers the direction as BehaviorDefaultDispenseItem does.
		world.playAuxSFX(SMOKE, source.getBlockPos(), facing.getFrontOffsetX() + 1 + (facing.getFrontOffsetZ() + 1) * 3);
		return stack;
	}
}
