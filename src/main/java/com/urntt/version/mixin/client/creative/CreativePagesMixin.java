package com.urntt.version.mixin.client.creative;

import com.urntt.version.client.creative.CreativePages;
import com.urntt.version.client.creative.CreativeTabLayout;
import com.urntt.version.client.hud.SavedHotbars;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.resources.I18n;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the creative inventory show {@link CreativePages} instead of vanilla's. */
@Mixin(GuiContainerCreative.class)
public abstract class CreativePagesMixin extends GuiContainer {
	@Shadow
	private static int selectedTabIndex;
	@Shadow(remap = false)
	private static int tabPage;

	protected CreativePagesMixin(final Container window) {
		super(window);
	}

	@Shadow
	protected abstract void func_147051_a(CreativeTabs tab);

	@Shadow
	protected abstract boolean renderCreativeInventoryHoveringText(CreativeTabs tab, int mouseX, int mouseY);

	@Inject(method = "initGui", at = @At("HEAD"))
	private void version$open(final CallbackInfo info) {
		CreativePages.open();
		selectedTabIndex = CreativePages.existing(selectedTabIndex);
		tabPage = CreativePages.existingScreen(tabPage);
	}

	@Redirect(method = {"mouseClicked", "mouseReleased", "keyTyped", "updateCreativeSearch", "updateFilteredItems", "drawScreen",
			"drawGuiContainerBackgroundLayer", "drawGuiContainerForegroundLayer", "needsScrollBars"}, at = @At(value = "FIELD",
			target = "Lnet/minecraft/creativetab/CreativeTabs;creativeTabArray:[Lnet/minecraft/creativetab/CreativeTabs;",
			opcode = Opcodes.GETSTATIC))
	private CreativeTabs[] version$pages() {
		return CreativePages.tabs();
	}

	@Redirect(method = "initGui", at = @At(value = "FIELD", ordinal = 0,
			target = "Lnet/minecraft/creativetab/CreativeTabs;creativeTabArray:[Lnet/minecraft/creativetab/CreativeTabs;",
			opcode = Opcodes.GETSTATIC))
	private CreativeTabs[] version$firstPages() {
		return CreativePages.tabs();
	}

	/** Vanilla counts the pages to know whether it needs more than one screen of them. */
	@Redirect(method = "initGui", at = @At(value = "FIELD", ordinal = 1,
			target = "Lnet/minecraft/creativetab/CreativeTabs;creativeTabArray:[Lnet/minecraft/creativetab/CreativeTabs;",
			opcode = Opcodes.GETSTATIC))
	private CreativeTabs[] version$countPages() {
		return new CreativeTabs[CreativePages.counted()];
	}

	/** Vanilla has collected the items in the order of their numbers. */
	@Inject(method = "updateFilteredItems", remap = false,
			at = @At(value = "INVOKE", ordinal = 0, target = "Ljava/util/List;iterator()Ljava/util/Iterator;"))
	private void version$listNewer(final CallbackInfo info) {
		if (CreativePages.isNewer() && selectedTabIndex == CreativeTabs.tabAllSearch.getTabIndex()) {
			CreativePages.listSearched(this.inventorySlots);
		}
	}

	@Inject(method = "func_147051_a", at = @At("HEAD"), cancellable = true)
	private void version$drawTab(final CreativeTabs tab, final CallbackInfo info) {
		if (CreativePages.isNewer()) {
			CreativeTabLayout.draw(this, this.itemRender, this.fontRendererObj, tab, tab.getTabIndex() == selectedTabIndex, this.guiLeft,
					this.guiTop, this.xSize, this.ySize);
			info.cancel();
		}
	}

	@Inject(method = "func_147049_a", at = @At("HEAD"), cancellable = true)
	private void version$isAtTab(final CreativeTabs tab, final int x, final int y, final CallbackInfoReturnable<Boolean> cir) {
		if (CreativePages.isNewer()) {
			cir.setReturnValue(CreativeTabLayout.contains(tab, tabPage, x, y, this.xSize, this.ySize));
		}
	}

	@Inject(method = "renderCreativeInventoryHoveringText", at = @At("HEAD"), cancellable = true)
	private void version$nameTab(final CreativeTabs tab, final int mouseX, final int mouseY, final CallbackInfoReturnable<Boolean> cir) {
		if (CreativePages.isNewer()) {
			boolean isThere = CreativeTabLayout.contains(tab, tabPage, mouseX - this.guiLeft, mouseY - this.guiTop, this.xSize, this.ySize);
			if (isThere) {
				this.drawCreativeTabHoveringText(I18n.format(tab.getTranslatedTabLabel()), mouseX, mouseY);
			}
			cir.setReturnValue(isThere);
		}
	}

	@Inject(method = "drawGuiContainerBackgroundLayer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/creativetab/CreativeTabs;getBackgroundImageName()Ljava/lang/String;"))
	private void version$drawExtraTabs(final float partialTicks, final int mouseX, final int mouseY, final CallbackInfo info) {
		this.version$drawExtraTabs(false);
	}

	@Inject(method = "drawGuiContainerBackgroundLayer", at = @At("RETURN"))
	private void version$drawSelectedExtraTab(final float partialTicks, final int mouseX, final int mouseY, final CallbackInfo info) {
		this.version$drawExtraTabs(true);
	}

	@Unique
	private void version$drawExtraTabs(final boolean isSelected) {
		for (CreativeTabs tab : CreativePages.extra()) {
			if (tab.getTabIndex() == selectedTabIndex == isSelected) {
				this.func_147051_a(tab);
			}
		}
	}

	@Inject(method = "drawScreen", at = @At("RETURN"))
	private void version$nameExtraTabs(final int mouseX, final int mouseY, final float partialTicks, final CallbackInfo info) {
		for (CreativeTabs tab : CreativePages.extra()) {
			this.renderCreativeInventoryHoveringText(tab, mouseX, mouseY);
		}
		// Forge forgets the inventory's on the screens of other mods.
		if (CreativePages.isNewer() && tabPage != 0) {
			this.renderCreativeInventoryHoveringText(CreativeTabs.tabInventory, mouseX, mouseY);
		}
	}

	/** The paper on the page of the saved hotbars cannot be taken. */
	@Inject(method = "handleMouseClick", at = @At("HEAD"), cancellable = true)
	private void version$keepHints(final Slot slot, final int slotNumber, final int button, final int mode, final CallbackInfo info) {
		if (slot != null && SavedHotbars.isHint(slot.getStack())) {
			info.cancel();
		}
	}

	/** Below its name, an item has the names of the pages that it is on, unless the page that is open offers it. */
	@Inject(method = "renderToolTip", at = @At("HEAD"), cancellable = true)
	private void version$describe(final ItemStack stack, final int x, final int y, final CallbackInfo info) {
		if (!CreativePages.isNewer()) {
			return;
		}
		List<String> lines = new ArrayList<>(stack.getTooltip(this.mc.thePlayer, this.mc.gameSettings.advancedItemTooltips));
		Slot slot = this.getSlotUnderMouse();
		if (!lines.isEmpty() && (slot == null || slot.inventory == this.mc.thePlayer.inventory
				|| CreativePages.namesPages(CreativePages.tabs()[selectedTabIndex]))) {
			int line = 1;
			for (String page : CreativePages.pagesOf(stack)) {
				lines.add(line++, EnumChatFormatting.BLUE + page);
			}
		}
		for (int i = 0; i < lines.size(); i++) {
			lines.set(i, (i == 0 ? stack.getRarity().rarityColor : EnumChatFormatting.GRAY) + lines.get(i));
		}
		FontRenderer font = stack.getItem().getFontRenderer(stack);
		this.drawHoveringText(lines, x, y, font == null ? this.fontRendererObj : font);
		info.cancel();
	}
}
