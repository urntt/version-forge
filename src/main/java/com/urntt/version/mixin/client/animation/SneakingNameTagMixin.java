package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.NameTags;
import net.minecraft.client.renderer.entity.RendererLivingEntity;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Lets the names of players who sneak, which vanilla draws in another way, go the way of the others, and those of children be
 * as high above them, see {@link NameTags}.
 */
@Mixin(RendererLivingEntity.class)
public abstract class SneakingNameTagMixin {
	@Unique
	private static final String VERSION$RENDER_NAME = "renderName(Lnet/minecraft/entity/EntityLivingBase;DDD)V";

	/** The second time it asks. The first one is for how far away the name is seen. */
	@Redirect(method = VERSION$RENDER_NAME, at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;isSneaking()Z", ordinal = 1))
	private boolean version$isDrawnApart(final EntityLivingBase entity) {
		return !NameTags.areNewer() && entity.isSneaking();
	}

	@Redirect(method = VERSION$RENDER_NAME, at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityLivingBase;isChild()Z"))
	private boolean version$isLower(final EntityLivingBase entity) {
		return !NameTags.areNewer() && entity.isChild();
	}

	/** By which a score moves the name up. */
	@ModifyConstant(method = VERSION$RENDER_NAME, constant = @Constant(floatValue = NameTags.OLDER_SCALE))
	private float version$size(final float vanilla) {
		return NameTags.scale(vanilla);
	}
}
