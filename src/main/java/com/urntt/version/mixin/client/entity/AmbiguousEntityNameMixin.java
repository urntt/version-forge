package com.urntt.version.mixin.client.entity;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link Features#NAMES}: names of their own for wither skeletons, elder guardians, and zombie villagers. */
@Mixin(Entity.class)
public abstract class AmbiguousEntityNameMixin {
	@ModifyArg(method = "getName", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/util/StatCollector;translateToLocal(Ljava/lang/String;)Ljava/lang/String;"))
	private String version$nameByKind(final String vanilla) {
		return ClientProxy.newerAssets().names().keyOf((Entity) (Object) this, vanilla);
	}
}
