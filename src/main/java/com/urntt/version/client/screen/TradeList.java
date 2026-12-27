package com.urntt.version.client.screen;

import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.SharedKeys;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.client.hud.ContainerScreenAccessor;
import com.urntt.version.mixin.client.screen.MerchantScreenAccessor;
import com.urntt.version.mixin.client.screen.ScreenTooltipInvoker;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMerchant;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;

/**
 * {@link Features#TRADE_LIST}: a panel to the left of a villager's trades that lists all of them, as in 26.4.1 ({@code
 * MerchantScreen}). A click selects one and puts what it costs into the slots, which 26.4.1's server does by itself, and a
 * key does so again.
 */
public final class TradeList implements ScreenPart {
	static final String TITLE = "screen.version.trades";
	/** How wide the panel is, with a gap between it and the window. */
	private static final int WIDTH = 106;

	private static final ResourceLocation WINDOW = new ResourceLocation("textures/gui/container/villager.png");
	private static final int BORDER = 5;
	/** Vanilla's window has nothing but its background here, from {@link #BORDER} on. */
	private static final int BLANK_WIDTH = 160;
	private static final int BLANK_HEIGHT = 10;
	private static final int WINDOW_WIDTH = 176;

	private static final int ROWS = 7;
	private static final int ROW_WIDTH = 88;
	private static final int ROW_HEIGHT = 20;
	private static final int TOP = 18;
	private static final int TITLE_Y = 6;
	private static final int TITLE_COLOR = 0x404040;
	private static final int FIRST_COST = 5;
	private static final int SECOND_COST = 35;
	private static final int ARROW = 55;
	private static final int RESULT = 68;
	private static final int ITEM_SIZE = 16;

	private static final int SCROLLER = BORDER + ROW_WIDTH + 1;
	private static final int SCROLLER_WIDTH = 6;
	private static final int SCROLLER_HEIGHT = 27;
	private static final int GROOVE = 0xFF8B8B8B;
	private static final int GROOVE_DARK = 0xFF373737;
	private static final int GROOVE_LIGHT = 0xFFFFFFFF;

	private static final int COSTS = 2;
	/** The slots of the player in the window. */
	private static final int FIRST_SLOT = 3;
	private static final int LAST_SLOT = 38;
	private static final int PICK_UP = 0;
	private static final int QUICK_MOVE = 1;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	private final GuiMerchant screen;
	private int x;
	private int y;
	private int height;
	private int first;
	private boolean isScrolling;
	/** The trade that the player chose last from the list, or -1, for the key that chooses it again. */
	private int lastChosen = -1;

	TradeList(final GuiMerchant screen) {
		this.screen = screen;
	}

	@Override
	public void init(final List<GuiButton> buttons) {
		ContainerScreenAccessor window = (ContainerScreenAccessor) this.screen;
		this.x = window.version$getLeft() - WIDTH;
		this.y = window.version$getTop();
		this.height = window.version$getHeight();
		// The arrows of 1.8.9. The screen goes on using them, so they stay where they are.
		buttons.clear();
	}

	static boolean isOn() {
		return VersionRules.client(Features.TRADE_LIST) == GameVersion.V26_4_1;
	}

	/** Where the window with the trades starts: in the middle if there is enough room to its left, as without the panel. */
	public static int left(final int screenWidth, final int windowWidth) {
		int middle = (screenWidth - windowWidth) / 2;
		return isOn() ? Math.max(middle, Math.min(WIDTH, screenWidth - windowWidth)) : middle;
	}

	private MerchantRecipeList trades() {
		MerchantRecipeList trades = this.screen.getMerchant().getRecipes(this.minecraft.thePlayer);
		return trades == null ? new MerchantRecipeList() : trades;
	}

	private int lastFirst() {
		return Math.max(this.trades().size() - ROWS, 0);
	}

	@Override
	public void draw(final int mouseX, final int mouseY) {
		MerchantRecipeList trades = this.trades();
		this.first = Math.min(this.first, this.lastFirst());
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		this.drawPanel();
		for (int row = 0; row < Math.min(trades.size(), ROWS); row++) {
			this.drawTrade(trades.get(this.first + row), this.y + TOP + row * ROW_HEIGHT, mouseX, mouseY);
		}
		this.drawScroller();
	}

	/** Puts the panel together from the edges and the background of vanilla's window, so that it fits to every resource pack. */
	private void drawPanel() {
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.getTextureManager().bindTexture(WINDOW);
		int panelWidth = WIDTH - 1;
		for (int fromX = BORDER; fromX < panelWidth - BORDER; fromX += BLANK_WIDTH) {
			for (int fromY = BORDER; fromY < this.height - BORDER; fromY += BLANK_HEIGHT) {
				this.screen.drawTexturedModalRect(this.x + fromX, this.y + fromY, BORDER, BORDER,
						Math.min(BLANK_WIDTH, panelWidth - BORDER - fromX), Math.min(BLANK_HEIGHT, this.height - BORDER - fromY));
			}
		}
		int right = panelWidth - BORDER;
		int bottom = this.height - BORDER;
		this.screen.drawTexturedModalRect(this.x, this.y, 0, 0, right, BORDER);
		this.screen.drawTexturedModalRect(this.x, this.y + bottom, 0, bottom, right, BORDER);
		this.screen.drawTexturedModalRect(this.x, this.y + BORDER, 0, BORDER, BORDER, bottom - BORDER);
		this.screen.drawTexturedModalRect(this.x + right, this.y, WINDOW_WIDTH - BORDER, 0, BORDER, this.height);

		String title = I18n.format(TITLE);
		this.minecraft.fontRendererObj.drawString(title, this.x + (panelWidth - this.minecraft.fontRendererObj.getStringWidth(title)) / 2,
				this.y + TITLE_Y, TITLE_COLOR);
		int left = this.x + SCROLLER;
		int top = this.y + TOP;
		Gui.drawRect(left - 1, top - 1, left + SCROLLER_WIDTH, top + ROWS * ROW_HEIGHT, GROOVE_DARK);
		Gui.drawRect(left, top, left + SCROLLER_WIDTH + 1, top + ROWS * ROW_HEIGHT + 1, GROOVE_LIGHT);
		Gui.drawRect(left, top, left + SCROLLER_WIDTH, top + ROWS * ROW_HEIGHT, GROOVE);
	}

	private void drawTrade(final MerchantRecipe trade, final int top, final int mouseX, final int mouseY) {
		GuiButton row = new GuiButton(0, this.x + BORDER, top, ROW_WIDTH, ROW_HEIGHT, "");
		row.drawButton(this.minecraft, mouseX, mouseY);
		Sprites.draw("container/villager/" + (trade.isRecipeDisabled() ? "trade_arrow_out_of_stock" : "trade_arrow"),
				row.xPosition + ARROW, top + 4, 10, 9);
		RenderHelper.enableGUIStandardItemLighting();
		GlStateManager.enableRescaleNormal();
		GlStateManager.enableDepth();
		this.drawItem(trade.getItemToBuy(), row.xPosition + FIRST_COST, top + 1);
		if (trade.hasSecondItemToBuy()) {
			this.drawItem(trade.getSecondItemToBuy(), row.xPosition + SECOND_COST, top + 1);
		}
		this.drawItem(trade.getItemToSell(), row.xPosition + RESULT, top + 1);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableDepth();
	}

	private void drawItem(final ItemStack stack, final int left, final int top) {
		RenderItem items = this.minecraft.getRenderItem();
		items.zLevel = 100.0F;
		items.renderItemAndEffectIntoGUI(stack, left, top);
		items.renderItemOverlays(this.minecraft.fontRendererObj, stack, left, top);
		items.zLevel = 0.0F;
	}

	private void drawScroller() {
		int way = ROWS * ROW_HEIGHT - SCROLLER_HEIGHT;
		int last = this.lastFirst();
		Sprites.draw("container/villager/" + (last > 0 ? "scroller" : "scroller_disabled"), this.x + SCROLLER,
				this.y + TOP + (last > 0 ? way * this.first / last : 0), SCROLLER_WIDTH, SCROLLER_HEIGHT);
	}

	@Override
	public void drawTooltip(final int mouseX, final int mouseY) {
		int row = this.rowAt(mouseX, mouseY);
		if (row < 0) {
			return;
		}
		MerchantRecipe trade = this.trades().get(row);
		int column = mouseX - this.x - BORDER;
		ItemStack pointed = null;
		if (isOver(column, FIRST_COST)) {
			pointed = trade.getItemToBuy();
		} else if (isOver(column, SECOND_COST)) {
			pointed = trade.getSecondItemToBuy();
		} else if (isOver(column, RESULT)) {
			pointed = trade.getItemToSell();
		}
		if (pointed != null) {
			((ScreenTooltipInvoker) this.screen).version$drawTooltip(pointed, mouseX, mouseY);
			RenderHelper.disableStandardItemLighting();
		}
	}

	private static boolean isOver(final int column, final int item) {
		return column >= item && column < item + ITEM_SIZE;
	}

	/** The number of the trade at a place, or -1. */
	private int rowAt(final int mouseX, final int mouseY) {
		int column = mouseX - this.x - BORDER;
		int line = mouseY - this.y - TOP;
		int trade = this.first + line / ROW_HEIGHT;
		return column >= 0 && column < ROW_WIDTH && line >= 0 && line < ROWS * ROW_HEIGHT && trade < this.trades().size() ? trade : -1;
	}

	private boolean isOverPanel(final int mouseX, final int mouseY) {
		return mouseX >= this.x && mouseX < this.x + WIDTH && mouseY >= this.y && mouseY < this.y + this.height;
	}

	private void choose(final int trade) {
		this.minecraft.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
		this.lastChosen = trade;
		this.select(trade);
	}

	private boolean repeat() {
		if (this.lastChosen < 0) {
			return false;
		}
		this.choose(this.lastChosen < this.trades().size() ? this.lastChosen : 0);
		return true;
	}

	@Override
	public boolean onKey(final char letter, final int key) {
		return SharedKeys.isKey(ClientProxy.repeatKey(), key) && this.repeat();
	}

	@Override
	public boolean onPress(final int mouseX, final int mouseY, final int button) {
		if (SharedKeys.isButton(ClientProxy.repeatKey(), button) && this.repeat()) {
			return true;
		}
		if (!this.isOverPanel(mouseX, mouseY)) {
			return false;
		}
		int trade = this.rowAt(mouseX, mouseY);
		int column = mouseX - this.x - SCROLLER;
		if (button == 0 && trade >= 0) {
			this.choose(trade);
		} else if (button == 0 && column >= 0 && column < SCROLLER_WIDTH) {
			this.isScrolling = true;
			this.onDrag(mouseX, mouseY);
		}
		// Whatever the player holds is not thrown away.
		return true;
	}

	@Override
	public void onDrag(final int mouseX, final int mouseY) {
		if (this.isScrolling) {
			float way = ROWS * ROW_HEIGHT - SCROLLER_HEIGHT;
			float part = MathHelper.clamp_float((mouseY - this.y - TOP - SCROLLER_HEIGHT / 2.0F) / way, 0.0F, 1.0F);
			this.first = Math.round(part * this.lastFirst());
		}
	}

	@Override
	public void onRelease() {
		this.isScrolling = false;
	}

	@Override
	public boolean onWheel(final int mouseX, final int mouseY, final int lines) {
		if (!this.isOverPanel(mouseX, mouseY)) {
			return false;
		}
		this.first = MathHelper.clamp_int(this.first - lines, 0, this.lastFirst());
		return true;
	}

	/** Does what the arrows of 1.8.9 do, and then fills the slots. */
	private void select(final int trade) {
		((MerchantScreenAccessor) this.screen).version$select(trade);
		((ContainerMerchant) this.screen.inventorySlots).setCurrentRecipeIndex(trade);
		PacketBuffer number = new PacketBuffer(Unpooled.buffer());
		number.writeInt(trade);
		this.minecraft.getNetHandler().addToSendQueue(new C17PacketCustomPayload("MC|TrSel", number));
		if (!ClientProxy.controller().doesServerItself(Features.TRADE_LIST)) {
			this.fill(this.trades().get(trade));
		}
	}

	/** Moves items with the clicks that a player would need for it. */
	private void fill(final MerchantRecipe trade) {
		Container window = this.screen.inventorySlots;
		if (this.minecraft.thePlayer.inventory.getItemStack() != null) {
			return;
		}
		for (int cost = 0; cost < COSTS; cost++) {
			if (window.getSlot(cost).getHasStack()) {
				this.click(cost, QUICK_MOVE);
			}
			if (window.getSlot(cost).getHasStack()) {
				return;
			}
		}
		this.pay(0, trade.getItemToBuy());
		if (trade.hasSecondItemToBuy()) {
			this.pay(1, trade.getSecondItemToBuy());
		}
	}

	/** Puts as much of what {@code price} asks for into a slot as fits, not only for one trade. */
	private void pay(final int cost, final ItemStack price) {
		Container window = this.screen.inventorySlots;
		for (int slot = FIRST_SLOT; slot <= LAST_SLOT; slot++) {
			ItemStack own = window.getSlot(slot).getStack();
			ItemStack paid = window.getSlot(cost).getStack();
			if (own == null || !isPayment(own, price) || paid != null && !(own.isItemEqual(paid) && ItemStack.areItemStackTagsEqual(own, paid))) {
				continue;
			}
			this.click(slot, PICK_UP);
			this.click(cost, PICK_UP);
			if (this.minecraft.thePlayer.inventory.getItemStack() != null) {
				this.click(slot, PICK_UP);
			}
			paid = window.getSlot(cost).getStack();
			if (paid != null && paid.stackSize >= paid.getMaxStackSize()) {
				return;
			}
		}
	}

	/** As {@code MerchantRecipeList} compares them. */
	private static boolean isPayment(final ItemStack stack, final ItemStack price) {
		return ItemStack.areItemsEqual(stack, price) && (!price.hasTagCompound()
				|| stack.hasTagCompound() && NBTUtil.func_181123_a(price.getTagCompound(), stack.getTagCompound(), false));
	}

	private void click(final int slot, final int mode) {
		this.minecraft.playerController.windowClick(this.screen.inventorySlots.windowId, slot, 0, mode, this.minecraft.thePlayer);
	}
}
