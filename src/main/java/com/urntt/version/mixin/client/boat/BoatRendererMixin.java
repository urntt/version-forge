package com.urntt.version.mixin.client.boat;

import com.urntt.version.boat.Boats;
import com.urntt.version.boat.ColumnBoat;
import com.urntt.version.client.boat.BoatPictures;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderBoat;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.item.EntityBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets {@link BoatPictures} draw newer boats, and boats of both versions lean on bubble columns. */
@Mixin(RenderBoat.class)
public abstract class BoatRendererMixin extends Render<EntityBoat> {
	@Unique
	private static final float version$VANILLA_SHADOW = 0.5F;

	private BoatRendererMixin(final RenderManager manager) {
		super(manager);
	}

	@Inject(method = "doRender(Lnet/minecraft/entity/item/EntityBoat;DDDFF)V", at = @At("HEAD"), cancellable = true)
	private void version$draw(final EntityBoat boat, final double x, final double y, final double z, final float yaw, final float partialTicks,
			final CallbackInfo ci) {
		boolean isNewer = Boats.isNewer(boat.worldObj);
		this.shadowSize = isNewer ? BoatPictures.SHADOW : version$VANILLA_SHADOW;
		if (isNewer) {
			BoatPictures.draw(boat, x, y, z, yaw, partialTicks);
			super.doRender(boat, x, y, z, yaw, partialTicks);
			ci.cancel();
		}
	}

	@Inject(method = "doRender(Lnet/minecraft/entity/item/EntityBoat;DDDFF)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;scale(FFF)V", ordinal = 0))
	private void version$lean(final EntityBoat boat, final double x, final double y, final double z, final float yaw, final float partialTicks,
			final CallbackInfo ci) {
		BoatPictures.lean(ColumnBoat.of(boat).angle(partialTicks));
	}
}
