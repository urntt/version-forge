package com.urntt.version.gametest;

import java.util.Collection;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;

/** Names of the states of blocks, such as {@code piston[facing=up,extended=false]}. */
final class BlockStates {
	private BlockStates() {
	}

	/** A state from {@code block[property=value,...]}. */
	static IBlockState of(final String text) {
		String[] parts = text.split("[\\[\\],]");
		IBlockState state = Block.getBlockFromName(parts[0]).getDefaultState();
		for (int i = 1; i < parts.length; i++) {
			String[] setting = parts[i].split("=");
			for (IProperty<?> property : state.getPropertyNames()) {
				if (property.getName().equals(setting[0])) {
					state = with(state, property, setting[1]);
				}
			}
		}
		return state;
	}

	private static <T extends Comparable<T>> IBlockState with(final IBlockState state, final IProperty<T> property, final String name) {
		Collection<T> values = property.getAllowedValues();
		return state.withProperty(property, values.stream().filter(value -> property.getName(value).equals(name)).findFirst().get());
	}
}
