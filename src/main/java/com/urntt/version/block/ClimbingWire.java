package com.urntt.version.block;

import com.urntt.version.feature.Features;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.world.IBlockAccess;

/**
 * {@link Features#ATTACHING}: redstone wire that climbs a block which is no full cube, such as a slab. 1.8.9 leads the power
 * up there, but draws the wire apart ({@code RedstoneWireBlock.getConnectingSide}).
 */
public final class ClimbingWire {
	private static final String NONE = "none";
	private static final String SIDE = "side";
	private static final String UP = "up";

	private ClimbingWire() {
	}

	/** Connects {@code wire}, which 1.8.9 has connected with what it knows, to the wires on the blocks around. */
	public static IBlockState connect(final IBlockState wire, final IBlockAccess world, final BlockPos pos) {
		if (world.getBlockState(pos.up()).getBlock().isNormalCube()) {
			return wire;
		}
		IBlockState connected = wire;
		for (IProperty<?> property : wire.getPropertyNames()) {
			EnumFacing direction = EnumFacing.byName(property.getName());
			if (direction != null && nameOf(wire.getValue(property)).equals(NONE)) {
				String part = climb(wire.getBlock(), world, pos.offset(direction), direction);
				connected = with(connected, property, part);
			}
		}
		return connected;
	}

	private static String climb(final Block wire, final IBlockAccess world, final BlockPos beside, final EnumFacing direction) {
		if (world.getBlockState(beside.up()).getBlock() != wire || !Supports.isWhole(world, beside, EnumFacing.UP)) {
			return NONE;
		}
		return Supports.isWhole(world, beside, direction.getOpposite()) ? UP : SIDE;
	}

	private static <T extends Comparable<T>> IBlockState with(final IBlockState state, final IProperty<T> property, final String name) {
		for (T value : property.getAllowedValues()) {
			if (nameOf(value).equals(name)) {
				return state.withProperty(property, value);
			}
		}
		throw new IllegalArgumentException(property + " has no " + name);
	}

	private static String nameOf(final Comparable<?> value) {
		return value instanceof IStringSerializable ? ((IStringSerializable) value).getName() : value.toString();
	}
}
