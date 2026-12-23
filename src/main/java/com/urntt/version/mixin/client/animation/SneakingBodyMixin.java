package com.urntt.version.mixin.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link Features#OWN_SNEAK_OFFSET}: how low sneaking players are drawn. */
@Mixin(RenderPlayer.class)
public abstract class SneakingBodyMixin {
	/** How much lower 1.8.9 draws other sneaking players, and the newer game all of them. */
	@Unique
	private static final double DROP = 0.125;
	/** 1.7.10 did not move the model down when it bent over: 3.2 of its pixels, each 15/16 of a pixel. */
	@Unique
	private static final double OLDER_RISE = 0.1875;

	@ModifyArg(method = "doRender(Lnet/minecraft/client/entity/AbstractClientPlayer;DDDFF)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/RendererLivingEntity;doRender(Lnet/minecraft/entity/EntityLivingBase;DDDFF)V"),
			index = 2)
	private double version$height(final EntityLivingBase player, final double x, final double y, final double z, final float yaw,
			final float partialTicks) {
		if (!player.isSneaking()) {
			return y;
		}
		GameVersion version = VersionRules.client(Features.OWN_SNEAK_OFFSET);
		if (version == GameVersion.V1_7_10) {
			return y + OLDER_RISE;
		}
		return version == GameVersion.V26_4_1 && player instanceof EntityPlayerSP ? y - DROP : y;
	}
}
