package com.urntt.version.mixin.client.effect;

import com.urntt.version.client.effect.Outlines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.client.shader.ShaderGroup;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.MinecraftForgeClient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Has {@link Outlines} drawn together with vanilla's for spectators, which only has them while a key is held. */
@Mixin(RenderGlobal.class)
public abstract class GlowingWorldMixin {
	@Unique
	private final Outlines version$outlines = new Outlines();
	@Shadow
	@Final
	private Minecraft mc;
	@Shadow
	@Final
	private RenderManager renderManager;
	@Shadow
	private WorldClient theWorld;
	@Shadow
	private Framebuffer entityOutlineFramebuffer;
	@Shadow
	private ShaderGroup entityOutlineShader;

	@Shadow
	protected abstract boolean isRenderEntityOutlines();

	/** Forge draws entities in two passes, of which the second one would clear the outlines of the first. */
	@Redirect(method = "renderEntities",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderGlobal;isRenderEntityOutlines()Z"))
	private boolean version$findGlowing(final RenderGlobal self, final Entity viewer, final ICamera camera, final float partialTicks) {
		if (MinecraftForgeClient.getRenderPass() != 0) {
			return !this.version$outlines.areShown() && this.isRenderEntityOutlines();
		}
		this.version$outlines.find(this.theWorld, camera, viewer.prevPosX + (viewer.posX - viewer.prevPosX) * partialTicks,
				viewer.prevPosY + (viewer.posY - viewer.prevPosY) * partialTicks,
				viewer.prevPosZ + (viewer.posZ - viewer.prevPosZ) * partialTicks);
		return this.isRenderEntityOutlines();
	}

	@Inject(method = "isRenderEntityOutlines", at = @At("RETURN"), cancellable = true)
	private void version$showGlowing(final CallbackInfoReturnable<Boolean> info) {
		if (this.version$outlines.areShown() && this.entityOutlineFramebuffer != null && this.entityOutlineShader != null) {
			info.setReturnValue(true);
		}
	}

	/** Vanilla's outlines of all players, which come right after the one question whether there are any. */
	@Redirect(method = "renderEntities", at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/entity/Entity;isInRangeToRender3d(DDD)Z"))
	private boolean version$onlyForSpectators(final Entity entity, final double x, final double y, final double z) {
		return this.mc.thePlayer.isSpectator() && this.mc.gameSettings.keyBindSpectatorOutlines.isKeyDown()
				&& entity.isInRangeToRender3d(x, y, z);
	}

	@Inject(method = "renderEntities", at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/client/renderer/entity/RenderManager;setRenderOutlines(Z)V"))
	private void version$drawGlowing(final Entity viewer, final ICamera camera, final float partialTicks, final CallbackInfo ci) {
		this.version$outlines.draw(this.renderManager, partialTicks);
	}
}
