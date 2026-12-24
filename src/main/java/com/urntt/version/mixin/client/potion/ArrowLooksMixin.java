package com.urntt.version.mixin.client.potion;

import com.urntt.version.VersionMod;
import com.urntt.version.client.potion.CarriedPotions;
import com.urntt.version.potion.CarriesPotion;
import net.minecraft.client.renderer.entity.RenderArrow;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tipped arrows have a texture of their own ({@code TippableArrowRenderer}). */
@Mixin(RenderArrow.class)
public abstract class ArrowLooksMixin {
	@Unique
	private static final ResourceLocation version$TIPPED = new ResourceLocation(VersionMod.MOD_ID, "textures/entity/projectiles/arrow_tipped.png");

	@Inject(method = "getEntityTexture(Lnet/minecraft/entity/projectile/EntityArrow;)Lnet/minecraft/util/ResourceLocation;", at = @At("HEAD"),
			cancellable = true)
	private void version$texture(final EntityArrow arrow, final CallbackInfoReturnable<ResourceLocation> cir) {
		if (CarriedPotions.isTipped((CarriesPotion) arrow)) {
			cir.setReturnValue(version$TIPPED);
		}
	}
}
