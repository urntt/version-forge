package com.urntt.version.mixin.client.recipe;

import net.minecraftforge.oredict.ShapedOreRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The size of a recipe with items from Forge's ore dictionary. */
@Mixin(value = ShapedOreRecipe.class, remap = false)
public interface ShapedOreRecipeAccessor {
	@Accessor("width")
	int version$getWidth();

	@Accessor("height")
	int version$getHeight();
}
