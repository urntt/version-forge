package com.urntt.version.client.animation;

import javax.vecmath.AxisAngle4f;
import javax.vecmath.Matrix4f;
import javax.vecmath.Vector3f;

/** A transformation built step by step, each step in the space of those before it, as OpenGL's matrices are. */
public final class Pose {
	private final Matrix4f matrix = new Matrix4f();

	public Pose() {
		this.matrix.setIdentity();
	}

	public Pose translate(final float x, final float y, final float z) {
		Matrix4f step = identity();
		step.setTranslation(new Vector3f(x, y, z));
		return this.multiply(step);
	}

	public Pose rotateX(final float degrees) {
		return this.rotate(1.0F, 0.0F, 0.0F, degrees);
	}

	public Pose rotateY(final float degrees) {
		return this.rotate(0.0F, 1.0F, 0.0F, degrees);
	}

	public Pose rotateZ(final float degrees) {
		return this.rotate(0.0F, 0.0F, 1.0F, degrees);
	}

	private Pose rotate(final float x, final float y, final float z, final float degrees) {
		Matrix4f step = identity();
		step.setRotation(new AxisAngle4f(x, y, z, (float) Math.toRadians(degrees)));
		return this.multiply(step);
	}

	public Pose scale(final float scale) {
		return this.scale(scale, scale, scale);
	}

	public Pose scale(final float x, final float y, final float z) {
		Matrix4f step = identity();
		step.setM00(x);
		step.setM11(y);
		step.setM22(z);
		return this.multiply(step);
	}

	public Pose multiply(final Matrix4f step) {
		this.matrix.mul(step);
		return this;
	}

	/** Goes back to where {@code pose} starts from. */
	public Pose undo(final Pose pose) {
		Matrix4f back = pose.matrix();
		back.invert();
		return this.multiply(back);
	}

	/** A copy of the matrix. */
	public Matrix4f matrix() {
		return new Matrix4f(this.matrix);
	}

	private static Matrix4f identity() {
		Matrix4f matrix = new Matrix4f();
		matrix.setIdentity();
		return matrix;
	}
}
