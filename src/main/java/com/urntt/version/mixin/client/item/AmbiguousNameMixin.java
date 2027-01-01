package com.urntt.version.mixin.client.item;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.assets.NewerAssetEvents;
import com.urntt.version.feature.Features;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** {@link Features#NAMES}: names of their own for items that share one in 1.8.9. */
@Mixin(ItemStack.class)
public abstract class AmbiguousNameMixin {
	@ModifyVariable(method = "getDisplayName", at = @At(value = "STORE", ordinal = 0), ordinal = 0)
	private String version$nameByItem(final String vanilla) {
		// Other mods may ask for names before this one is ready.
		NewerAssetEvents assets = ClientProxy.newerAssets();
		return assets == null ? vanilla : assets.names().of((ItemStack) (Object) this, vanilla);
	}
}
