package com.urntt.version.advancement;

import com.urntt.version.data.Situation;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;

/** A block that a player placed or used, and what they had in the hand before. */
public final class BlockUse {
	private final BlockPos pos;
	private final IBlockState state;
	/** May be null. */
	private final ItemStack item;

	public BlockUse(final BlockPos pos, final IBlockState state, final ItemStack item) {
		this.pos = pos;
		this.state = state;
		this.item = item;
	}

	Situation by(final EntityPlayer player) {
		return Situation.at(this.pos, this.state, player, this.item);
	}
}
