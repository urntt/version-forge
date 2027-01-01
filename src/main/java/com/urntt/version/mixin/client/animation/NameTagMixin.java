package com.urntt.version.mixin.client.animation;

import com.urntt.version.client.animation.NameTags;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Names above mobs, players, and item frames, see {@link NameTags}. */
@Mixin(Render.class)
public abstract class NameTagMixin {
	@Shadow
	@Final
	protected RenderManager renderManager;

	@Shadow
	public abstract FontRenderer getFontRendererFromRenderManager();

	@Inject(method = "renderLivingLabel", at = @At("HEAD"), cancellable = true)
	private void version$drawName(final Entity entity, final String name, final double x, final double y, final double z, final int farthest,
			final CallbackInfo info) {
		if (NameTags.areNewer()) {
			if (entity.getDistanceSqToEntity(this.renderManager.livingPlayer) <= farthest * farthest) {
				NameTags.draw(this.getFontRendererFromRenderManager(), this.renderManager, entity, name, x, y, z);
			}
			info.cancel();
		}
	}
}
