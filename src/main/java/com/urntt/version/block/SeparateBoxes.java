package com.urntt.version.block;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import net.minecraft.util.AxisAlignedBB;

/**
 * Takes a shape apart into boxes that do not overlap: each as long as possible along z, then along x, then up, beginning at
 * the bottom. 26.4.1 finds the same ones ({@code BitSetDiscreteVoxelShape.forAllBoxes}).
 */
final class SeparateBoxes {
	/** Where any box begins or ends, in order. */
	private final double[] x;
	private final double[] y;
	private final double[] z;
	/** Which of the cells between these borders still belong to the shape. */
	private final boolean[][][] isFilled;

	private SeparateBoxes(final Collection<AxisAlignedBB> boxes) {
		this.x = boxes.stream().flatMapToDouble(box -> Arrays.stream(new double[] {box.minX, box.maxX})).sorted().distinct().toArray();
		this.y = boxes.stream().flatMapToDouble(box -> Arrays.stream(new double[] {box.minY, box.maxY})).sorted().distinct().toArray();
		this.z = boxes.stream().flatMapToDouble(box -> Arrays.stream(new double[] {box.minZ, box.maxZ})).sorted().distinct().toArray();
		this.isFilled = new boolean[this.x.length][this.y.length][this.z.length];
		for (AxisAlignedBB box : boxes) {
			this.set(Arrays.binarySearch(this.x, box.minX), Arrays.binarySearch(this.x, box.maxX), Arrays.binarySearch(this.y, box.minY),
					Arrays.binarySearch(this.y, box.maxY), Arrays.binarySearch(this.z, box.minZ), Arrays.binarySearch(this.z, box.maxZ), true);
		}
	}

	static List<AxisAlignedBB> of(final Collection<AxisAlignedBB> boxes) {
		return new SeparateBoxes(boxes).takeApart();
	}

	private List<AxisAlignedBB> takeApart() {
		List<AxisAlignedBB> separate = new ArrayList<>();
		for (int fromY = 0; fromY < this.y.length; fromY++) {
			for (int fromX = 0; fromX < this.x.length; fromX++) {
				for (int fromZ = 0; fromZ < this.z.length; fromZ++) {
					if (this.isFilled[fromX][fromY][fromZ]) {
						separate.add(this.take(fromX, fromY, fromZ));
					}
				}
			}
		}
		return separate;
	}

	/** Takes the box that starts at a cell out of the shape. */
	private AxisAlignedBB take(final int fromX, final int fromY, final int fromZ) {
		int toZ = fromZ + 1;
		while (this.isFilled[fromX][fromY][toZ]) {
			toZ++;
		}
		int toX = fromX + 1;
		while (this.isFull(toX, toX + 1, fromY, fromZ, toZ)) {
			toX++;
		}
		int toY = fromY + 1;
		while (this.isFull(fromX, toX, toY, fromZ, toZ)) {
			toY++;
		}
		this.set(fromX, toX, fromY, toY, fromZ, toZ, false);
		return new AxisAlignedBB(this.x[fromX], this.y[fromY], this.z[fromZ], this.x[toX], this.y[toY], this.z[toZ]);
	}

	private boolean isFull(final int fromX, final int toX, final int atY, final int fromZ, final int toZ) {
		for (int cellX = fromX; cellX < toX; cellX++) {
			for (int cellZ = fromZ; cellZ < toZ; cellZ++) {
				if (!this.isFilled[cellX][atY][cellZ]) {
					return false;
				}
			}
		}
		return true;
	}

	private void set(final int fromX, final int toX, final int fromY, final int toY, final int fromZ, final int toZ, final boolean value) {
		for (int cellX = fromX; cellX < toX; cellX++) {
			for (int cellY = fromY; cellY < toY; cellY++) {
				Arrays.fill(this.isFilled[cellX][cellY], fromZ, toZ, value);
			}
		}
	}
}
