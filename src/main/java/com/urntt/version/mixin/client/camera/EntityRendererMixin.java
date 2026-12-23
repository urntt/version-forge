package com.urntt.version.mixin.client.camera;

import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.camera.CameraLook;
import com.urntt.version.client.camera.CinematicCamera;
import com.urntt.version.client.camera.HurtTilt;
import com.urntt.version.client.camera.SneakCamera;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The camera.
 * <ul>
 *   <li>{@link Features#SNEAK_CAMERA}: how high it is, see {@link SneakCamera}.</li>
 *   <li>{@link Features#BOB_PITCH}: vanilla's view bobbing ends by turning the view up and down by the player's
 *       {@code cameraPitch}, which follows their vertical speed; 26.4.1 has no such step.</li>
 *   <li>{@link Features#HURT_TILT}: which way it tilts when the player is hurt, see {@link HurtTilt}.</li>
 *   <li>{@link Features#CINEMATIC_CAMERA}: how it follows the mouse with the cinematic camera, see
 *       {@link CinematicCamera}.</li>
 *   <li>{@link Features#TARGET_LAG}: where it looks for the entity the player aims at, see {@link CameraLook}.</li>
 * </ul>
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
	@Shadow
	private Minecraft mc;

	@Inject(method = "updateRenderer", at = @At("RETURN"))
	private void version$moveCamera(final CallbackInfo info) {
		ClientProxy.sneakCamera().beforeWorldTick(this.mc.getRenderViewEntity());
	}

	@Redirect(method = "orientCamera", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getEyeHeight()F"))
	private float version$cameraHeight(final Entity entity, final float partialTicks) {
		return ClientProxy.sneakCamera().height(entity, partialTicks);
	}

	@ModifyArg(method = "setupViewBobbing", index = 0,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;rotate(FFFF)V", ordinal = 2))
	private float version$bobPitch(final float degrees) {
		return VersionRules.client(Features.BOB_PITCH) == GameVersion.V26_4_1 ? 0.0F : degrees;
	}

	@Redirect(method = "hurtCameraEffect", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/EntityLivingBase;attackedAtYaw:F"))
	private float version$hurtDirection(final EntityLivingBase entity) {
		return ClientProxy.hurtTilt().direction(entity);
	}

	@Inject(method = "updateCameraAndRender", at = @At("HEAD"))
	private void version$startFrame(final CallbackInfo info) {
		ClientProxy.cinematicCamera().startFrame(this.mc.gameSettings, System.nanoTime());
	}

	/** The first of two calls is the cinematic camera's. */
	@Redirect(method = "updateCameraAndRender",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/EntityPlayerSP;setAngles(FF)V", ordinal = 0))
	private void version$turnSmoothly(final EntityPlayerSP player, final float yaw, final float pitch) {
		if (!ClientProxy.cinematicCamera().turn(this.mc, player)) {
			player.setAngles(yaw, pitch);
		}
	}

	@Redirect(method = "getMouseOver", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;getLook(F)Lnet/minecraft/util/Vec3;"))
	private Vec3 version$look(final Entity entity, final float partialTicks) {
		return CameraLook.of(entity, partialTicks);
	}
}
