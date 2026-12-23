package com.urntt.version.client.animation;

import javax.vecmath.Matrix4f;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.block.model.ItemTransformVec3f;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraftforge.client.model.IFlexibleBakedModel;
import net.minecraftforge.client.model.IPerspectiveAwareModel;
import org.apache.commons.lang3.tuple.Pair;

/** Where a model puts an item in a view, and the model it wants to be drawn there. */
final class ModelPlace {
	private static final float SAME = 1.0E-4F;

	final IBakedModel model;
	private final Matrix4f place;

	private ModelPlace(final IBakedModel model, final Matrix4f place) {
		this.model = model;
		this.place = place;
	}

	/** Forge asks its own models, among them those of flat items, for their place, and reads vanilla's from their transforms. */
	static ModelPlace of(final IBakedModel model, final TransformType view) {
		if (model instanceof IPerspectiveAwareModel) {
			Pair<? extends IFlexibleBakedModel, Matrix4f> own = ((IPerspectiveAwareModel) model).handlePerspective(view);
			return new ModelPlace((IBakedModel) own.getLeft(), own.getRight() == null ? new Pose().matrix() : own.getRight());
		}
		ItemTransformVec3f own = model.getItemCameraTransforms().getTransform(view);
		return new ModelPlace(model, transform(own.rotation.x, own.rotation.y, own.rotation.z, own.translation.x, own.translation.y,
				own.translation.z, own.scale.x, own.scale.y, own.scale.z));
	}

	/** A transform as 1.8.9 applies it. */
	static Matrix4f transform(final float rotationX, final float rotationY, final float rotationZ, final float x, final float y,
			final float z, final float scaleX, final float scaleY, final float scaleZ) {
		return new Pose().translate(x, y, z).rotateY(rotationY).rotateX(rotationX).rotateZ(rotationZ).scale(scaleX, scaleY, scaleZ)
				.matrix();
	}

	boolean is(final Matrix4f other) {
		return this.place.epsilonEquals(other, SAME);
	}
}
