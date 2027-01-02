package com.urntt.version.client.recipe;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.SharedKeys;
import com.urntt.version.client.config.VersionConfig;
import com.urntt.version.client.screen.ScreenPart;
import com.urntt.version.client.screen.Sprites;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.client.hud.ContainerScreenAccessor;
import com.urntt.version.mixin.client.recipe.InventoryPlaceInvoker;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiCrafting;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StringUtils;
import net.minecraftforge.fml.client.config.GuiUtils;
import org.lwjgl.input.Keyboard;

/**
 * {@link Features#RECIPE_BOOK}: the book next to the inventory and the crafting table that lists the recipes, as in 26.4.1
 * ({@code RecipeBookComponent}). A click on one puts what it takes into the grid, and a key does so again. All recipes are
 * known from the start.
 */
public final class RecipeBook implements ScreenPart {
	private static final String TEXT = "screen.version.recipe_book";
	private static final ResourceLocation BOOK = new ResourceLocation(VersionMod.MOD_ID, "textures/gui/recipe_book.png");
	private static final int BOOK_TEXTURE = 256;
	private static final int WIDTH = 147;
	private static final int HEIGHT = 166;
	/** How far the book is left of the middle, if there is room for it next to the window. */
	private static final int OFFSET = 86;
	private static final int LEAST_SCREEN_WIDTH = 379;
	/** Where the window next to the book starts, on a screen with just enough room for both. */
	private static final int WINDOW_X = 177;
	private static final int BOTH_WIDTH = 200;

	private static final int BUTTON_WIDTH = 20;
	private static final int BUTTON_HEIGHT = 18;
	/** Where the button is, from the window's left edge and up from the middle of the screen. */
	private static final int INVENTORY_BUTTON_X = 104;
	private static final int INVENTORY_BUTTON_Y = 22;
	private static final int TABLE_BUTTON_X = 5;
	private static final int TABLE_BUTTON_Y = 49;
	private static final int TAB_WIDTH = 35;
	private static final int TAB_HEIGHT = 27;
	private static final int TAB_X = -30;
	private static final int TAB_Y = 3;
	private static final int SECOND_ICON = 11;
	private static final int SEARCH_X = 25;
	private static final int SEARCH_Y = 13;
	private static final int SEARCH_WIDTH = 81;
	private static final int SEARCH_HEIGHT = 14;
	private static final int MAGNIFIER_X = 8;
	private static final int LONGEST_SEARCH = 50;
	private static final int FILTER_X = 110;
	private static final int FILTER_Y = 12;
	private static final int FILTER_WIDTH = 26;
	private static final int FILTER_HEIGHT = 16;
	private static final int PAGE_X = 11;
	private static final int PAGE_Y = 31;
	private static final int PAGE_WIDTH = 125;
	private static final int PAGE_HEIGHT = 126;
	private static final int COLUMNS = 5;
	private static final int ROWS = 4;
	private static final int PLACES = COLUMNS * ROWS;
	private static final int PLACE_SIZE = 25;
	private static final int ARROW_WIDTH = 12;
	private static final int ARROW_HEIGHT = 17;
	private static final int ARROW_Y = 106;
	private static final int BACK_X = 27;
	private static final int FORWARD_X = 82;
	private static final int PAGE_NUMBER_Y = 110;
	private static final int ITEM_SIZE = 16;
	private static final int RESULT_BORDER = 4;
	/** How many ticks one of several recipes or ingredients is shown. */
	private static final int TURN = 30;
	/** How long new recipes grow and shrink, in milliseconds, by how much, and around which point of their place. */
	private static final float GROWING_TIME = 750.0F;
	private static final float GROWTH = 0.1F;
	private static final int GROWING_X = 8;
	private static final int GROWING_Y = 12;

	private static final int WHITE = 0xFFFFFF;
	private static final int MISSING = 0x30FF0000;
	private static final int FADED = 0x30FFFFFF;
	private static final int LEFT = 0;
	private static final int RIGHT = 1;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	private final FontRenderer font = this.minecraft.fontRendererObj;
	private final GuiContainer screen;
	private final GridFiller filler;
	private final GuiButton button = new BookButton();
	private GuiTextField search;
	private int x;
	private int y;
	private RecipeCatalog.Tab tab = RecipeCatalog.Tab.ALL;
	private List<RecipeShelf> found = Collections.emptyList();
	private int page;
	private RecipeVariants variants;
	private Supplies supplies;
	/** What {@link OwnRecipes#state} was when the list was made. */
	private Object known;
	/** Places and tabs with new recipes, and when they began to grow and shrink, in milliseconds. */
	private final Map<Object, Long> growing = new IdentityHashMap<>();
	private int time;
	/** The recipe in the grid, or null. */
	private BookRecipe lastPlaced;
	/** The recipe that the player chose last on this screen, or null, for the key that chooses it again. */
	private BookRecipe lastChosen;
	/** The recipe that there was not enough for, or null. */
	private BookRecipe missing;

	public RecipeBook(final GuiContainer screen) {
		this.screen = screen;
		this.filler = new GridFiller(screen.inventorySlots, (InventoryCrafting) screen.inventorySlots.getSlot(1).inventory);
	}

	public static boolean hasBook(final GuiScreen screen) {
		return (screen instanceof GuiInventory || screen instanceof GuiCrafting)
				&& VersionRules.client(Features.RECIPE_BOOK) == GameVersion.V26_4_1;
	}

	/** Whether the window of {@code screen} has to make room for the book. */
	public static boolean isNextTo(final GuiScreen screen) {
		return hasBook(screen) && ClientProxy.config().isRecipeBookOpen() && screen.width >= LEAST_SCREEN_WIDTH;
	}

	/** Where the window next to the open book starts. */
	public static int left(final int screenWidth, final int windowWidth) {
		return WINDOW_X + (screenWidth - windowWidth - BOTH_WIDTH) / 2;
	}

	private static VersionConfig config() {
		return ClientProxy.config();
	}

	private static boolean isOpen() {
		return config().isRecipeBookOpen();
	}

	private static boolean isFiltering() {
		return config().isRecipeBookFiltering();
	}

	private boolean isNextToWindow() {
		return this.screen.width >= LEAST_SCREEN_WIDTH;
	}

	/** On small screens, the open book takes the place of the window. */
	@Override
	public boolean replacesScreen() {
		return isOpen() && !this.isNextToWindow();
	}

	@Override
	public void init(final List<GuiButton> buttons) {
		buttons.add(this.button);
		this.x = (this.screen.width - WIDTH) / 2 - (this.isNextToWindow() ? OFFSET : 0);
		this.y = (this.screen.height - HEIGHT) / 2;
		String text = this.search == null ? "" : this.search.getText();
		this.search = new GuiTextField(0, this.font, this.x + SEARCH_X + 1, this.y + SEARCH_Y + 1, SEARCH_WIDTH - 2, SEARCH_HEIGHT - 2);
		this.search.setMaxStringLength(LONGEST_SEARCH);
		this.search.setTextColor(WHITE);
		this.search.setText(text);
		this.variants = null;
		this.moveWindow();
		this.refresh(false, true);
	}

	private void moveWindow() {
		ContainerScreenAccessor window = (ContainerScreenAccessor) this.screen;
		boolean isInventory = this.screen instanceof GuiInventory;
		if (isInventory) {
			((InventoryPlaceInvoker) this.screen).version$placeWindow();
		} else {
			int width = window.version$getWidth();
			window.version$setLeft(isNextTo(this.screen) ? left(this.screen.width, width) : (this.screen.width - width) / 2);
		}
		this.button.xPosition = window.version$getLeft() + (isInventory ? INVENTORY_BUTTON_X : TABLE_BUTTON_X);
		this.button.yPosition = this.screen.height / 2 - (isInventory ? INVENTORY_BUTTON_Y : TABLE_BUTTON_Y);
	}

	private void setOpen(final boolean isOpen) {
		config().setRecipeBook(isOpen, isFiltering());
		this.variants = null;
		this.focusSearch(false);
		this.moveWindow();
		this.refresh(false, true);
	}

	@Override
	public void close() {
		this.focusSearch(false);
	}

	private void focusSearch(final boolean isFocused) {
		if (this.search.isFocused() != isFocused) {
			this.search.setFocused(isFocused);
			Keyboard.enableRepeatEvents(isFocused);
		}
	}

	@Override
	public void tick() {
		if (!GuiScreen.isCtrlKeyDown()) {
			this.time++;
		}
		this.search.updateCursorCounter();
		if (!this.filler.supplies().isSameAs(this.supplies) || ClientProxy.ownRecipes().state() != this.known) {
			boolean isToldMore = ClientProxy.ownRecipes().state() != this.known;
			this.refresh(false, isToldMore);
		}
		if (this.screen instanceof GuiInventory) {
			// The list of status effects may have moved the window.
			this.moveWindow();
		}
	}

	/** Finds out what to list. */
	private void refresh(final boolean isFromFirstPage) {
		this.refresh(isFromFirstPage, false);
	}

	/** @param pointsOutTabs whether the tabs with new recipes grow and shrink once */
	private void refresh(final boolean isFromFirstPage, final boolean pointsOutTabs) {
		this.supplies = this.filler.supplies();
		this.known = ClientProxy.ownRecipes().state();
		RecipeCatalog catalog = RecipeCatalog.get();
		for (RecipeShelf shelf : catalog.shelves(RecipeCatalog.Tab.ALL)) {
			shelf.sort(this.supplies, this.filler.width(), this.filler.height());
		}
		String text = this.search.getText().toLowerCase(Locale.ROOT);
		this.found = new ArrayList<>(catalog.shelves(this.tab));
		this.found.removeIf(shelf -> shelf.fitting().isEmpty() || !text.isEmpty() && !this.isFound(shelf, text)
				|| isFiltering() && shelf.craftable().isEmpty());
		if (isFromFirstPage || this.page >= this.pageCount()) {
			this.page = 0;
		}
		if (pointsOutTabs && isOpen()) {
			this.pointOutTabs();
		}
		this.pointOutPlaces();
	}

	private void pointOutTabs() {
		for (RecipeCatalog.Tab each : this.tabs()) {
			if (each != RecipeCatalog.Tab.ALL
					&& RecipeCatalog.get().shelves(each).stream().anyMatch(shelf -> this.listed(shelf).stream().anyMatch(BookRecipe::isNew))) {
				this.growing.put(each, Minecraft.getSystemTime());
			}
		}
	}

	/** Lets the places of this page with new recipes grow and shrink. These recipes are not new any more then. */
	private void pointOutPlaces() {
		if (!isOpen()) {
			return;
		}
		for (int place = 0; place < this.placeCount(); place++) {
			RecipeShelf shelf = this.shelfAt(place);
			List<BookRecipe> fresh = new ArrayList<>(this.listed(shelf));
			fresh.removeIf(recipe -> !recipe.isNew());
			if (!fresh.isEmpty()) {
				BookRecipe.onSeen(fresh);
				this.growing.put(shelf, Minecraft.getSystemTime());
			}
		}
	}

	/** How large to draw a place or a tab right now. */
	private float size(final Object part) {
		Long start = this.growing.get(part);
		float progress = start == null ? 1.0F : (Minecraft.getSystemTime() - start) / GROWING_TIME;
		return progress >= 1.0F ? 1.0F : 1.0F + GROWTH * MathHelper.sin(progress * (float) Math.PI);
	}

	/** Changes the size of what is drawn until {@link GlStateManager#popMatrix()}, around a point. */
	private static void scaleAround(final float x, final float y, final float width, final float height) {
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, 0.0F);
		GlStateManager.scale(width, height, 1.0F);
		GlStateManager.translate(-x, -y, 0.0F);
	}

	private int placeCount() {
		return Math.min(PLACES, this.found.size() - this.page * PLACES);
	}

	/** Looks for the text in the descriptions of what the recipes make, or, if it has a colon, in the items' ids. */
	private boolean isFound(final RecipeShelf shelf, final String text) {
		return shelf.fitting().stream().map(BookRecipe::result).anyMatch(result -> {
			if (text.indexOf(':') >= 0) {
				return String.valueOf(Item.itemRegistry.getNameForObject(result.getItem())).contains(text);
			}
			return result.getTooltip(this.minecraft.thePlayer, false).stream()
					.anyMatch(line -> StringUtils.stripControlCodes(line).toLowerCase(Locale.ROOT).contains(text));
		});
	}

	private int pageCount() {
		return (this.found.size() + PLACES - 1) / PLACES;
	}

	private int turn() {
		return this.time / TURN;
	}

	private List<BookRecipe> listed(final RecipeShelf shelf) {
		return isFiltering() ? shelf.craftable() : shelf.fitting();
	}

	private List<RecipeCatalog.Tab> tabs() {
		List<RecipeCatalog.Tab> tabs = new ArrayList<>();
		for (RecipeCatalog.Tab each : RecipeCatalog.Tab.values()) {
			if (each == RecipeCatalog.Tab.ALL
					|| RecipeCatalog.get().shelves(each).stream().anyMatch(shelf -> !shelf.fitting().isEmpty())) {
				tabs.add(each);
			}
		}
		return tabs;
	}

	private static boolean isIn(final int mouseX, final int mouseY, final int left, final int top, final int width, final int height) {
		return mouseX >= left && mouseX < left + width && mouseY >= top && mouseY < top + height;
	}

	/** The part of the book at a place from its corner. */
	private boolean isOver(final int mouseX, final int mouseY, final int left, final int top, final int width, final int height) {
		return this.variants == null && isIn(mouseX, mouseY, this.x + left, this.y + top, width, height);
	}

	private boolean isOverBack(final int mouseX, final int mouseY) {
		return this.page > 0 && this.isOver(mouseX, mouseY, PAGE_X + BACK_X, PAGE_Y + ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT);
	}

	private boolean isOverForward(final int mouseX, final int mouseY) {
		return this.page < this.pageCount() - 1
				&& this.isOver(mouseX, mouseY, PAGE_X + FORWARD_X, PAGE_Y + ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT);
	}

	private boolean isOverFilter(final int mouseX, final int mouseY) {
		return this.isOver(mouseX, mouseY, FILTER_X, FILTER_Y, FILTER_WIDTH, FILTER_HEIGHT);
	}

	private boolean isOverSearch(final int mouseX, final int mouseY) {
		return this.isOver(mouseX, mouseY, MAGNIFIER_X, SEARCH_Y, SEARCH_X + SEARCH_WIDTH - MAGNIFIER_X, SEARCH_HEIGHT);
	}

	/** The tab that the mouse is over, or null. */
	private RecipeCatalog.Tab tabAt(final int mouseX, final int mouseY) {
		List<RecipeCatalog.Tab> tabs = this.tabs();
		for (int number = 0; number < tabs.size(); number++) {
			if (this.isOver(mouseX, mouseY, TAB_X, TAB_Y + number * TAB_HEIGHT, TAB_WIDTH, TAB_HEIGHT)) {
				return tabs.get(number);
			}
		}
		return null;
	}

	/** The number of the place on the page that the mouse is over, or -1. */
	private int placeAt(final int mouseX, final int mouseY) {
		if (!this.isOver(mouseX, mouseY, PAGE_X, PAGE_Y, COLUMNS * PLACE_SIZE, ROWS * PLACE_SIZE)) {
			return -1;
		}
		int place = (mouseY - this.y - PAGE_Y) / PLACE_SIZE * COLUMNS + (mouseX - this.x - PAGE_X) / PLACE_SIZE;
		return this.page * PLACES + place < this.found.size() ? place : -1;
	}

	private RecipeShelf shelfAt(final int place) {
		return this.found.get(this.page * PLACES + place);
	}

	private BookRecipe current(final RecipeShelf shelf) {
		List<BookRecipe> listed = this.listed(shelf);
		return listed.get(this.turn() % listed.size());
	}

	@Override
	public void draw(final int mouseX, final int mouseY) {
		if (!isOpen()) {
			return;
		}
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.getTextureManager().bindTexture(BOOK);
		Gui.drawModalRectWithCustomSizedTexture(this.x, this.y, 1.0F, 1.0F, WIDTH, HEIGHT, BOOK_TEXTURE, BOOK_TEXTURE);
		List<RecipeCatalog.Tab> tabs = this.tabs();
		for (int number = 0; number < tabs.size(); number++) {
			this.drawTab(tabs.get(number), this.y + TAB_Y + number * TAB_HEIGHT);
		}
		this.search.drawTextBox();
		if (this.search.getText().isEmpty() && !this.search.isFocused()) {
			this.font.drawStringWithShadow(EnumChatFormatting.GRAY.toString() + EnumChatFormatting.ITALIC + I18n.format(TEXT + ".search"),
					this.search.xPosition + 4, this.search.yPosition + 2, WHITE);
		}
		Sprites.draw("recipe_book/filter_" + (isFiltering() ? "enabled" : "disabled")
				+ (this.isOverFilter(mouseX, mouseY) ? "_highlighted" : ""), this.x + FILTER_X, this.y + FILTER_Y, FILTER_WIDTH, FILTER_HEIGHT);
		this.drawPage(mouseX, mouseY);
		if (this.variants != null) {
			this.variants.draw(mouseX, mouseY, this.turn());
		}
	}

	private void drawTab(final RecipeCatalog.Tab each, final int top) {
		boolean isSelected = each == this.tab;
		int left = this.x + TAB_X - (isSelected ? 2 : 0);
		scaleAround(left + TAB_WIDTH / 2.0F, top + TAB_HEIGHT / 2.0F, 1.0F, this.size(each));
		Sprites.draw(isSelected ? "recipe_book/tab_selected" : "recipe_book/tab", left, top, TAB_WIDTH, TAB_HEIGHT);
		int iconsWidth = each.secondIcon() == null ? ITEM_SIZE : ITEM_SIZE + SECOND_ICON;
		int iconX = left + (TAB_WIDTH - iconsWidth) / 2 - (each.secondIcon() == null ? 0 : 1);
		int iconY = top + (TAB_HEIGHT - ITEM_SIZE) / 2;
		drawItem(each.icon(), iconX, iconY);
		if (each.secondIcon() != null) {
			drawItem(each.secondIcon(), iconX + SECOND_ICON, iconY);
		}
		GlStateManager.popMatrix();
	}

	private void drawPage(final int mouseX, final int mouseY) {
		int pages = this.pageCount();
		if (pages > 1) {
			String number = I18n.format(TEXT + ".page", this.page + 1, pages);
			this.font.drawStringWithShadow(number, this.x + PAGE_X + (PAGE_WIDTH - this.font.getStringWidth(number)) / 2,
					this.y + PAGE_Y + PAGE_NUMBER_Y, WHITE);
		}
		int hovered = this.placeAt(mouseX, mouseY);
		for (int place = 0; place < this.placeCount(); place++) {
			this.drawPlace(this.shelfAt(place), this.x + PAGE_X + place % COLUMNS * PLACE_SIZE,
					this.y + PAGE_Y + place / COLUMNS * PLACE_SIZE, place == hovered);
		}
		if (this.page > 0) {
			Sprites.draw("recipe_book/page_backward" + (this.isOverBack(mouseX, mouseY) ? "_highlighted" : ""),
					this.x + PAGE_X + BACK_X, this.y + PAGE_Y + ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT);
		}
		if (this.page < pages - 1) {
			Sprites.draw("recipe_book/page_forward" + (this.isOverForward(mouseX, mouseY) ? "_highlighted" : ""),
					this.x + PAGE_X + FORWARD_X, this.y + PAGE_Y + ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT);
		}
	}

	private void drawPlace(final RecipeShelf shelf, final int left, final int top, final boolean isHovered) {
		List<BookRecipe> listed = this.listed(shelf);
		boolean isOneOfMany = listed.size() > 1;
		float size = this.size(shelf);
		scaleAround(left + GROWING_X, top + GROWING_Y, size, size);
		Sprites.draw("recipe_book/slot_" + (isOneOfMany ? "many_" : "") + (shelf.craftable().isEmpty() ? "uncraftable" : "craftable"),
				left, top, PLACE_SIZE, PLACE_SIZE);
		if (isHovered) {
			Sprites.draw("recipe_book/slot_highlight_back", left, top, PLACE_SIZE, PLACE_SIZE);
		}
		ItemStack result = this.current(shelf).result();
		int offset = 4;
		if (isOneOfMany && listed.stream().allMatch(recipe -> Supplies.isSameKind(recipe.result(), result))) {
			drawItem(result, left + offset + 1, top + offset + 1);
			offset--;
		}
		drawItem(result, left + offset, top + offset);
		if (isHovered) {
			Sprites.draw("recipe_book/slot_highlight_front", left, top, PLACE_SIZE, PLACE_SIZE);
		}
		GlStateManager.popMatrix();
	}

	static void drawItem(final ItemStack stack, final int left, final int top) {
		RenderHelper.enableGUIStandardItemLighting();
		GlStateManager.enableRescaleNormal();
		RenderItem items = Minecraft.getMinecraft().getRenderItem();
		items.zLevel = 100.0F;
		items.renderItemIntoGUI(stack, left, top);
		items.zLevel = 0.0F;
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableRescaleNormal();
	}

	/** Shows the recipe that there was not enough for in the grid. */
	@Override
	public void drawOverSlots() {
		if (this.missing == null) {
			return;
		}
		Slot result = this.screen.inventorySlots.getSlot(0);
		int border = this.screen instanceof GuiCrafting ? RESULT_BORDER : 0;
		this.drawMissing(this.missing.result(), result, border);
		this.minecraft.getRenderItem().renderItemOverlays(this.font, this.missing.result(), result.xDisplayPosition, result.yDisplayPosition);
		for (int cell = 0; cell < this.missing.cellCount(); cell++) {
			ItemStack shown = this.missing.shown(cell, this.turn());
			if (shown != null) {
				this.drawMissing(shown, this.gridSlot(cell), 0);
			}
		}
	}

	private Slot gridSlot(final int cell) {
		return this.filler.gridSlot(this.missing.slot(cell, this.filler.width(), this.filler.height()));
	}

	private void drawMissing(final ItemStack stack, final Slot slot, final int border) {
		int left = slot.xDisplayPosition;
		int top = slot.yDisplayPosition;
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		Gui.drawRect(left - border, top - border, left + ITEM_SIZE + border, top + ITEM_SIZE + border, MISSING);
		drawItem(stack, left, top);
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		Gui.drawRect(left, top, left + ITEM_SIZE, top + ITEM_SIZE, FADED);
		GlStateManager.enableDepth();
	}

	@Override
	public void drawTooltip(final int mouseX, final int mouseY) {
		if (this.minecraft.thePlayer.inventory.getItemStack() != null) {
			return;
		}
		List<String> tooltip = this.tooltip(mouseX, mouseY);
		if (!tooltip.isEmpty()) {
			GuiUtils.drawHoveringText(tooltip, mouseX, mouseY, this.screen.width, this.screen.height, -1, this.font);
			RenderHelper.disableStandardItemLighting();
		}
	}

	private List<String> tooltip(final int mouseX, final int mouseY) {
		ItemStack missing = this.missingAt(mouseX, mouseY);
		if (missing != null) {
			return this.describe(missing);
		}
		if (!this.replacesScreen() && this.isOverButton(mouseX, mouseY)) {
			return Collections.singletonList(I18n.format(TEXT));
		}
		if (!isOpen()) {
			return Collections.emptyList();
		}
		int place = this.placeAt(mouseX, mouseY);
		if (place >= 0) {
			RecipeShelf shelf = this.shelfAt(place);
			List<String> tooltip = this.describe(this.current(shelf).result());
			if (this.listed(shelf).size() > 1) {
				tooltip.add(I18n.format(TEXT + ".more"));
			}
			return tooltip;
		}
		RecipeCatalog.Tab hovered = this.tabAt(mouseX, mouseY);
		String key = hovered != null ? hovered.titleKey()
				: this.isOverFilter(mouseX, mouseY) ? TEXT + (isFiltering() ? ".craftable" : ".all")
				: this.isOverBack(mouseX, mouseY) ? TEXT + ".previous" : this.isOverForward(mouseX, mouseY) ? TEXT + ".next" : null;
		return key == null ? Collections.emptyList() : Collections.singletonList(I18n.format(key));
	}

	private boolean isOverButton(final int mouseX, final int mouseY) {
		return isIn(mouseX, mouseY, this.button.xPosition, this.button.yPosition, BUTTON_WIDTH, BUTTON_HEIGHT);
	}

	/** What an empty slot under the mouse shows of the recipe that there was not enough for, or null. */
	private ItemStack missingAt(final int mouseX, final int mouseY) {
		Slot hovered = this.screen.getSlotUnderMouse();
		if (this.missing == null || this.replacesScreen() || hovered == null || hovered.getHasStack()) {
			return null;
		}
		if (hovered.slotNumber == 0) {
			return this.missing.result();
		}
		for (int cell = 0; cell < this.missing.cellCount(); cell++) {
			if (this.gridSlot(cell) == hovered) {
				return this.missing.shown(cell, this.turn());
			}
		}
		return null;
	}

	/** Describes an item in the colors that the game's screens use. */
	private List<String> describe(final ItemStack stack) {
		List<String> lines = new ArrayList<>(stack.getTooltip(this.minecraft.thePlayer, this.minecraft.gameSettings.advancedItemTooltips));
		for (int line = 0; line < lines.size(); line++) {
			lines.set(line, (line == 0 ? stack.getRarity().rarityColor : EnumChatFormatting.GRAY) + lines.get(line));
		}
		return lines;
	}

	private void playClick() {
		this.minecraft.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
	}

	@Override
	public boolean onPress(final int mouseX, final int mouseY, final int button) {
		boolean isReplaced = this.replacesScreen();
		if (button == LEFT && !isReplaced && this.variants == null && this.isOverButton(mouseX, mouseY)) {
			this.playClick();
			this.setOpen(!isOpen());
			return true;
		}
		if (!isOpen()) {
			return false;
		}
		if (SharedKeys.isButton(ClientProxy.repeatKey(), button) && this.repeat()) {
			return true;
		}
		if (this.variants != null) {
			BookRecipe chosen = button == LEFT ? this.variants.recipeAt(mouseX, mouseY) : null;
			if (chosen != null) {
				this.playClick();
				this.place(chosen, GuiScreen.isShiftKeyDown());
			} else {
				this.variants = null;
			}
			return true;
		}
		this.focusSearch(button == LEFT && this.isOverSearch(mouseX, mouseY));
		if (this.search.isFocused()) {
			this.search.mouseClicked(mouseX, mouseY, button);
			this.search.setFocused(true);
			return true;
		}
		int place = this.placeAt(mouseX, mouseY);
		if (place >= 0 && button == RIGHT && this.listed(this.shelfAt(place)).size() > 1) {
			this.playClick();
			this.variants = new RecipeVariants(this.shelfAt(place), isFiltering(), this.x + PAGE_X + place % COLUMNS * PLACE_SIZE,
					this.y + PAGE_Y + place / COLUMNS * PLACE_SIZE, this.x + PAGE_X + PAGE_WIDTH / 2, this.y + PAGE_Y + PAGE_HEIGHT / 2);
		} else if (button == LEFT) {
			this.onLeftPress(mouseX, mouseY, place);
		}
		return isReplaced || this.isOver(mouseX, mouseY, 0, 0, WIDTH, HEIGHT) || this.tabAt(mouseX, mouseY) != null || this.variants != null;
	}

	private void onLeftPress(final int mouseX, final int mouseY, final int place) {
		RecipeCatalog.Tab pressed = this.tabAt(mouseX, mouseY);
		if (place >= 0) {
			this.playClick();
			this.place(this.current(this.shelfAt(place)), GuiScreen.isShiftKeyDown());
		} else if (pressed != null && pressed != this.tab) {
			this.playClick();
			this.tab = pressed;
			this.refresh(true);
		} else if (this.isOverFilter(mouseX, mouseY)) {
			this.playClick();
			config().setRecipeBook(true, !isFiltering());
			this.refresh(false, true);
		} else if (this.isOverBack(mouseX, mouseY)) {
			this.playClick();
			this.page--;
			this.pointOutPlaces();
		} else if (this.isOverForward(mouseX, mouseY)) {
			this.playClick();
			this.page++;
			this.pointOutPlaces();
		}
	}

	/** Chooses the last recipe again, if there is one, and returns whether there is. */
	private boolean repeat() {
		if (this.lastChosen == null) {
			return false;
		}
		this.playClick();
		this.place(this.lastChosen, GuiScreen.isShiftKeyDown());
		return true;
	}

	private void place(final BookRecipe recipe, final boolean asMuchAsPossible) {
		if (recipe == this.lastPlaced && this.filler.supplies().choose(recipe, 1) == null) {
			return;
		}
		this.lastPlaced = recipe;
		this.lastChosen = recipe;
		this.missing = this.filler.place(recipe, asMuchAsPossible) ? null : recipe;
		this.refresh(false);
		if (!this.isNextToWindow()) {
			this.setOpen(false);
		}
	}

	/** A click on the crafting grid ends what the book showed there. */
	@Override
	public void onSlotClicked(final Slot slot) {
		if (slot != null && (slot.slotNumber == 0 || slot.inventory instanceof InventoryCrafting)) {
			this.lastPlaced = null;
			this.missing = null;
		}
	}

	@Override
	public boolean onKey(final char letter, final int key) {
		if (!isOpen()) {
			return false;
		}
		if (key == Keyboard.KEY_ESCAPE) {
			boolean isMeant = this.variants != null || this.replacesScreen();
			if (this.variants != null) {
				this.variants = null;
			} else if (isMeant) {
				this.setOpen(false);
			}
			return isMeant;
		}
		if (this.search.isFocused()) {
			String before = this.search.getText();
			this.search.textboxKeyTyped(letter, key);
			if (!before.equals(this.search.getText())) {
				this.refresh(false);
			}
			return true;
		}
		if (key == this.minecraft.gameSettings.keyBindChat.getKeyCode() && this.variants == null) {
			this.focusSearch(true);
			return true;
		}
		return SharedKeys.isKey(ClientProxy.repeatKey(), key) && this.repeat();
	}

	/** Opens and closes the book. The book itself hears of its clicks. */
	private static final class BookButton extends GuiButton {
		private static final int ID = 0x7265;

		BookButton() {
			super(ID, 0, 0, BUTTON_WIDTH, BUTTON_HEIGHT, "");
		}

		@Override
		public void drawButton(final Minecraft minecraft, final int mouseX, final int mouseY) {
			boolean isHovered = isIn(mouseX, mouseY, this.xPosition, this.yPosition, this.width, this.height);
			Sprites.draw(isHovered ? "recipe_book/button_highlighted" : "recipe_book/button", this.xPosition, this.yPosition, this.width,
					this.height);
		}
	}
}
