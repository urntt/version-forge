package com.urntt.version.mixin.client.assets;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.assets.NewerAssetEvents;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chooses between the older and the newer textures whenever the game loads its resources. */
@Mixin(Minecraft.class)
public abstract class ResourceReloadMixin {
	@Inject(method = "refreshResources", at = @At("HEAD"))
	private void version$chooseTextures(final CallbackInfo ci) {
		NewerAssetEvents assets = ClientProxy.newerAssets();
		if (assets != null) {
			assets.blockItemTextures().beforeReload();
		}
	}
}
