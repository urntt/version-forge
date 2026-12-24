package com.urntt.version.client.potion;

import com.urntt.version.VersionMod;
import com.urntt.version.potion.PotionItems;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** What lingering potions and tipped arrows look like. */
public final class PotionModels {
	private static final ResourceLocation LINGERING = new ResourceLocation(VersionMod.MOD_ID, "lingering_potion");
	private static final ResourceLocation TIPPED = new ResourceLocation(VersionMod.MOD_ID, "tipped_arrow");
	private static final ModelResourceLocation LINGERING_MODEL = new ModelResourceLocation(LINGERING, "inventory");
	private static final ModelResourceLocation TIPPED_MODEL = new ModelResourceLocation(TIPPED, "inventory");

	private PotionModels() {
	}

	/** Lets the game load the models. Those that are named replace vanilla's, so vanilla's are among them. */
	public static void register() {
		ModelBakery.registerItemVariants(Items.potionitem, new ResourceLocation("bottle_drinkable"), new ResourceLocation("bottle_splash"),
				LINGERING);
		ModelBakery.registerItemVariants(Items.arrow, new ResourceLocation("arrow"), TIPPED);
	}

	/** The model of {@code stack}, or {@code null} if vanilla knows it. */
	public static ModelResourceLocation of(final ItemStack stack) {
		return PotionItems.lingersHere(stack) ? LINGERING_MODEL : PotionItems.isTippedHere(stack) ? TIPPED_MODEL : null;
	}
}
