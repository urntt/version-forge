package com.urntt.version.mixin.client.water;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.water.LitChunk;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#WATER_LIGHT}: what the server sends has the light of the version that the server follows. */
@Mixin(Chunk.class)
public abstract class ReceivedLightMixin {
	@Inject(method = "fillChunk", at = @At("RETURN"))
	private void version$noteLight(final byte[] data, final int sections, final boolean isWhole, final CallbackInfo info) {
		((LitChunk) this).version$setNewerLight(ClientProxy.controller().isServers(Features.WATER_LIGHT, GameVersion.V26_4_1));
	}
}
