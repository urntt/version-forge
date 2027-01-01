package com.urntt.version.recipe;

import com.urntt.version.VersionMod;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.mixin.recipe.CraftingSlotAccessor;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** {@link NewerGameRule#DO_LIMITED_CRAFTING}: players can only make what they have learned to make. */
public final class RecipeEvents {
	/** Whether {@code player} knows the recipe of what is in a crafting grid, or does not have to. */
	private static boolean mayCraft(final EntityPlayer player, final InventoryCrafting grid) {
		boolean isHere = player.worldObj.isRemote;
		if (isHere ? !VersionMod.proxy.isCraftingLimited() : !(player instanceof EntityPlayerMP) || !KnownRecipes.isLimited((EntityPlayerMP) player)) {
			return true;
		}
		IRecipe recipe = Unlocks.get().find(grid, player.worldObj);
		return recipe == null || (isHere ? VersionMod.proxy.knowsRecipe(recipe) : KnownRecipes.of((EntityPlayerMP) player).contains(recipe));
	}

	/** Empties the result of a crafting grid, {@code result}, if the player does not know the recipe of it. */
	public static void holdBack(final Container window, final Slot result) {
		if (!(result instanceof CraftingSlotAccessor) || !result.getHasStack()) {
			return;
		}
		EntityPlayer player = ((CraftingSlotAccessor) result).version$getPlayer();
		if (mayCraft(player, ((CraftingSlotAccessor) result).version$getGrid())) {
			return;
		}
		result.inventory.setInventorySlotContents(result.getSlotIndex(), null);
		if (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null) {
			// The client finds the result itself, and the game would not tell it that there is none.
			((EntityPlayerMP) player).playerNetServerHandler.sendPacket(new S2FPacketSetSlot(window.windowId, result.slotNumber, null));
		}
	}

	/** Who makes something, because the rule was off, knows it from then on. */
	@SubscribeEvent
	public void onCrafted(final PlayerEvent.ItemCraftedEvent event) {
		if (event.player instanceof EntityPlayerMP && event.craftMatrix instanceof InventoryCrafting) {
			IRecipe recipe = Unlocks.get().find((InventoryCrafting) event.craftMatrix, event.player.worldObj);
			if (recipe != null) {
				KnownRecipes.of((EntityPlayerMP) event.player).onCrafted(recipe);
			}
		}
	}

	@SubscribeEvent
	public void onPlayerTick(final TickEvent.PlayerTickEvent event) {
		if (event.phase == TickEvent.Phase.END && event.player instanceof EntityPlayerMP) {
			KnownRecipes.of((EntityPlayerMP) event.player).tick();
		}
	}
}
