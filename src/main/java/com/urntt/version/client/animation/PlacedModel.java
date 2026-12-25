package com.urntt.version.client.animation;

import javax.vecmath.Matrix4f;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraftforge.client.model.IFlexibleBakedModel;
import net.minecraftforge.client.model.IPerspectiveAwareModel;
import org.apache.commons.lang3.tuple.Pair;

/** A model that Forge puts in a certain place, whatever the view. */
final class PlacedModel extends IFlexibleBakedModel.Wrapper implements IPerspectiveAwareModel {
	private final IFlexibleBakedModel model;
	private final Matrix4f place;

	PlacedModel(final IBakedModel model, final Matrix4f place) {
		super(model, DefaultVertexFormats.ITEM);
		this.model = model instanceof IFlexibleBakedModel ? (IFlexibleBakedModel) model : new Wrapper(model, DefaultVertexFormats.ITEM);
		this.place = place;
	}

	@Override
	public Pair<? extends IFlexibleBakedModel, Matrix4f> handlePerspective(final TransformType view) {
		return Pair.of(this.model, this.place);
	}
}
