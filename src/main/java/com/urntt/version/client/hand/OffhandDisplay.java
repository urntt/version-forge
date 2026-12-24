package com.urntt.version.client.hand;

import com.urntt.version.client.screen.Sprites;
import com.urntt.version.hand.Offhand;
import com.urntt.version.hand.OffhandSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** The offhand next to the hotbar ({@code Hud.extractItemHotbar}) and its slot in the inventory's screens. */
public final class OffhandDisplay {
	private static final int HOTBAR_HALF = 91;
	private static final int FRAME_WIDTH = 29;
	private static final int FRAME_HEIGHT = 24;
	private static final int FRAME_BOTTOM = 23;
	/** How far the item is from the hotbar's end, on its left and on its right. */
	private static final int ITEM_LEFT = 26;
	private static final int ITEM_RIGHT = 10;
	private static final int ITEM_BOTTOM = 19;
	private static final ResourceLocation INVENTORY = new ResourceLocation("textures/gui/container/inventory.png");
	/** Where the first slot's frame is in that picture. */
	private static final int SLOT_U = 7;
	private static final int SLOT_V = 83;
	private static final int SLOT_SIZE = 18;
	private static final int ICON_SIZE = 16;
	/** In creative mode it is next to the armor, which is where 1.8.9 has it. */
	private static final int CREATIVE_LEFT = 82;
	private static final int CREATIVE_TOP = 20;
	private static final int HIDDEN = -2000;

	private OffhandDisplay() {
	}

	/** Draws the frame, at the other end of the hotbar than the main hand. */
	public static void drawFrame(final EntityPlayer player, final int width, final int height) {
		if (Hands.offhand(player) == null) {
			return;
		}
		boolean isRight = Hands.isLeftHanded(player);
		int left = width / 2 + (isRight ? HOTBAR_HALF : -HOTBAR_HALF - FRAME_WIDTH);
		Sprites.draw(isRight ? "hud/hotbar_offhand_right" : "hud/hotbar_offhand_left", left, height - FRAME_BOTTOM, FRAME_WIDTH, FRAME_HEIGHT);
	}

	/** Draws the item as one of the hotbar's. */
	public static void drawItem(final EntityPlayer player, final int width, final int height, final HotbarItem painter) {
		if (Hands.offhand(player) != null) {
			int left = width / 2 + (Hands.isLeftHanded(player) ? HOTBAR_HALF + ITEM_RIGHT : -HOTBAR_HALF - ITEM_LEFT);
			Offhand.act(player, () -> painter.draw(player.inventory.currentItem, left, height - ITEM_BOTTOM));
		}
	}

	/** Shows the slot in the window of the inventory if it does something, and draws its frame. */
	public static void drawSlot(final EntityPlayer player, final int guiLeft, final int guiTop) {
		OffhandSlot slot = (OffhandSlot) player.inventoryContainer.getSlot(Offhand.WINDOW_SLOT);
		slot.show(Offhand.applies(player));
		drawSlot(slot, guiLeft, guiTop);
	}

	/** The same for {@code window} of creative mode, whose slots are other ones. */
	public static void drawCreativeSlot(final EntityPlayer player, final Container window, final CreativeTabs tab, final int guiLeft,
			final int guiTop) {
		if (tab == CreativeTabs.tabInventory && window.inventorySlots.size() > Offhand.WINDOW_SLOT) {
			Slot slot = window.inventorySlots.get(Offhand.WINDOW_SLOT);
			slot.xDisplayPosition = Offhand.applies(player) ? CREATIVE_LEFT : HIDDEN;
			slot.yDisplayPosition = CREATIVE_TOP;
			drawSlot(slot, guiLeft, guiTop);
		}
	}

	private static void drawSlot(final Slot slot, final int guiLeft, final int guiTop) {
		if (slot.xDisplayPosition < 0) {
			return;
		}
		int left = guiLeft + slot.xDisplayPosition;
		int top = guiTop + slot.yDisplayPosition;
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		Minecraft.getMinecraft().getTextureManager().bindTexture(INVENTORY);
		Gui.drawModalRectWithCustomSizedTexture(left - 1, top - 1, SLOT_U, SLOT_V, SLOT_SIZE, SLOT_SIZE, 256.0F, 256.0F);
		ItemStack stack = slot.getStack();
		if (stack == null) {
			Sprites.draw("container/slot/shield", left, top, ICON_SIZE, ICON_SIZE);
		}
	}

	/** Draws the item of a slot of the hotbar somewhere. */
	public interface HotbarItem {
		void draw(int slot, int x, int y);
	}
}
