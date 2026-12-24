package com.urntt.version.data;

import com.google.gson.JsonElement;
import net.minecraft.util.Vec3;

/** What a data pack says about how far apart two places are ({@code DistancePredicate}). */
public final class DistanceTest {
	private final Range[] axes;
	private final Range horizontal;
	private final Range absolute;

	private DistanceTest(final Range[] axes, final Range horizontal, final Range absolute) {
		this.axes = axes;
		this.horizontal = horizontal;
		this.absolute = absolute;
	}

	public static DistanceTest parse(final JsonElement json) {
		if (json == null) {
			return new DistanceTest(new Range[] {Range.ANY, Range.ANY, Range.ANY}, Range.ANY, Range.ANY);
		}
		Fields fields = Fields.of(json);
		DistanceTest test = new DistanceTest(new Range[] {Range.parse(fields.take("x")), Range.parse(fields.take("y")),
				Range.parse(fields.take("z"))}, Range.parse(fields.take("horizontal")), Range.parse(fields.take("absolute")));
		fields.end();
		return test;
	}

	public boolean test(final Vec3 from, final Vec3 to) {
		double x = to.xCoord - from.xCoord;
		double y = to.yCoord - from.yCoord;
		double z = to.zCoord - from.zCoord;
		return this.axes[0].contains(Math.abs(x)) && this.axes[1].contains(Math.abs(y)) && this.axes[2].contains(Math.abs(z))
				&& this.horizontal.containsRoot(x * x + z * z) && this.absolute.containsRoot(x * x + y * y + z * z);
	}
}
