package com.urntt.version.mixin.client.item;

import com.google.common.collect.Multimap;
import com.urntt.version.client.hud.AttributeLines;
import com.urntt.version.feature.Features;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

/** The damage of {@link Features#WEAPONS} in tooltips, and the lines of {@link Features#TOOLTIP_ATTRIBUTES}. */
@Mixin(ItemStack.class)
public abstract class AttributeTooltipMixin {
	@Unique
	private static final String IS_EMPTY = "Lcom/google/common/collect/Multimap;isEmpty()Z";

	@Redirect(method = "getTooltip",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;getAttributeModifiers()Lcom/google/common/collect/Multimap;"))
	private Multimap<String, AttributeModifier> version$weaponDamage(final ItemStack stack) {
		return AttributeLines.attributes(stack);
	}

	/** Armor has newer lines too, though vanilla knows no attributes of it. */
	@Redirect(method = "getTooltip", at = @At(value = "INVOKE", target = IS_EMPTY, remap = false))
	private boolean version$hasNoLines(final Multimap<String, AttributeModifier> attributes, final EntityPlayer player,
			final boolean advanced) {
		return AttributeLines.areNewer() ? AttributeLines.of((ItemStack) (Object) this, player).isEmpty() : attributes.isEmpty();
	}

	/** Takes the place of the blank line above the attributes, and vanilla then finds none to list. */
	@Redirect(method = "getTooltip", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", ordinal = 0, remap = false),
			slice = @Slice(from = @At(value = "INVOKE", target = IS_EMPTY, remap = false)))
	private boolean version$addLines(final List<Object> tooltip, final Object blank, final EntityPlayer player, final boolean advanced) {
		return AttributeLines.areNewer() ? tooltip.addAll(AttributeLines.of((ItemStack) (Object) this, player)) : tooltip.add(blank);
	}

	@Redirect(method = "getTooltip",
			at = @At(value = "INVOKE", target = "Lcom/google/common/collect/Multimap;entries()Ljava/util/Collection;", remap = false))
	private Collection<Map.Entry<String, AttributeModifier>> version$skipOlderLines(final Multimap<String, AttributeModifier> attributes) {
		return AttributeLines.areNewer() ? Collections.emptyList() : attributes.entries();
	}
}
