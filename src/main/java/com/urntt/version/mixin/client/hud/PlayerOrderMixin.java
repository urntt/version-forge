package com.urntt.version.mixin.client.hud;

import com.urntt.version.feature.Features;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers the order in which the players came, which 1.7.10's list has, see {@link Features#TAB_LIST}. */
@Mixin(NetHandlerPlayClient.class)
public abstract class PlayerOrderMixin {
	@Shadow
	@Final
	@Mutable
	private Map<UUID, NetworkPlayerInfo> playerInfoMap;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void version$keepOrder(final CallbackInfo ci) {
		this.playerInfoMap = new LinkedHashMap<>(this.playerInfoMap);
	}
}
