package com.urntt.version.mixin.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.client.animation.WorldItems;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderFireball;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.projectile.EntityFireball;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The fireballs of ghasts and blazes, see {@link WorldItems}. */
@Mixin(RenderFireball.class)
public abstract class FireballMixin extends Render<EntityFireball> {
	@Shadow
	private float scale;

	private FireballMixin(final RenderManager renderManager) {
		super(renderManager);
	}

	@Inject(method = "doRender(Lnet/minecraft/entity/projectile/EntityFireball;DDDFF)V", at = @At("HEAD"), cancellable = true)
	private void version$drawItem(final EntityFireball fireball, final double x, final double y, final double z, final float yaw,
			final float partialTicks, final CallbackInfo ci) {
		if (VersionRules.client(Features.FIREBALLS) == GameVersion.V26_4_1) {
			WorldItems.drawFireball(this.renderManager, this.scale, x, y, z);
			super.doRender(fireball, x, y, z, yaw, partialTicks);
			ci.cancel();
		}
	}
}
