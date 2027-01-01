package com.urntt.version.client.screen;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.recipe.RecipeBook;
import java.io.IOException;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMerchant;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** Adds {@link ScreenPart}s to the screens that have them, and lets each of them hear of the mouse and the keys before its screen. */
public final class ScreenParts {
	private static final int NONE = -1;
	private static final int ITEM_CENTER = 8;

	/** The one that hears of the events. */
	private static ScreenParts instance;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	private GuiScreen screen;
	/** What {@link #screen} has, or null. */
	private ScreenPart part;
	private int heldButton = NONE;

	public ScreenParts() {
		instance = this;
	}

	/** What the mod adds to {@code screen}, if anything. */
	public static Optional<ScreenPart> of(final GuiScreen screen) {
		return Optional.ofNullable(instance != null && instance.screen == screen ? instance.part : null);
	}

	/** Also called when the window changes its size. */
	@SubscribeEvent
	public void onOpened(final GuiScreenEvent.InitGuiEvent.Post event) {
		// The survival inventory opens the creative one instead of itself while it is laid out.
		if (event.gui != this.minecraft.currentScreen) {
			return;
		}
		this.heldButton = NONE;
		if (event.gui != this.screen) {
			this.forget();
			this.screen = event.gui;
			if (event.gui instanceof GuiMerchant && TradeList.isOn()) {
				this.part = new TradeList((GuiMerchant) event.gui);
			} else if (RecipeBook.hasBook(event.gui)) {
				this.part = new RecipeBook((GuiContainer) event.gui);
			}
		}
		if (this.part != null) {
			this.part.init(event.buttonList);
		}
	}

	/** Before the next screen says what it wants from the keyboard. */
	@SubscribeEvent
	public void onOpening(final GuiScreenEvent.InitGuiEvent.Pre event) {
		if (event.gui != this.screen) {
			this.forget();
		}
	}

	private void forget() {
		if (this.part != null) {
			this.part.close();
		}
		this.screen = null;
		this.part = null;
	}

	private boolean has(final GuiScreen opened) {
		return this.part != null && this.screen == opened;
	}

	@SubscribeEvent
	public void onTick(final TickEvent.ClientTickEvent event) {
		if (this.minecraft.currentScreen == null) {
			this.forget();
		} else if (event.phase == TickEvent.Phase.END && this.has(this.minecraft.currentScreen)) {
			this.part.tick();
		}
	}

	@SubscribeEvent
	public void onBackgroundDrawn(final GuiScreenEvent.BackgroundDrawnEvent event) {
		if (this.has(event.gui)) {
			this.part.draw(event.getMouseX(), event.getMouseY());
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
			GlStateManager.disableBlend();
			GlStateManager.disableLighting();
			GlStateManager.disableRescaleNormal();
			GlStateManager.enableDepth();
		}
	}

	@SubscribeEvent
	public void onDraw(final GuiScreenEvent.DrawScreenEvent.Pre event) {
		if (this.has(event.gui) && this.part.replacesScreen()) {
			event.setCanceled(true);
			// Draws the part, too.
			event.gui.drawDefaultBackground();
			ItemStack held = this.minecraft.thePlayer.inventory.getItemStack();
			if (held != null) {
				RenderHelper.enableGUIStandardItemLighting();
				RenderItem items = this.minecraft.getRenderItem();
				items.zLevel = 200.0F;
				items.renderItemAndEffectIntoGUI(held, event.mouseX - ITEM_CENTER, event.mouseY - ITEM_CENTER);
				items.renderItemOverlays(this.minecraft.fontRendererObj, held, event.mouseX - ITEM_CENTER, event.mouseY - ITEM_CENTER);
				items.zLevel = 0.0F;
				RenderHelper.disableStandardItemLighting();
			}
		}
	}

	@SubscribeEvent
	public void onDrawn(final GuiScreenEvent.DrawScreenEvent.Post event) {
		if (this.has(event.gui)) {
			this.part.drawTooltip(event.mouseX, event.mouseY);
		}
	}

	@SubscribeEvent
	public void onMouse(final GuiScreenEvent.MouseInputEvent.Pre event) throws IOException {
		if (!this.has(event.gui)) {
			return;
		}
		int x = Mouse.getEventX() * event.gui.width / this.minecraft.displayWidth;
		int y = event.gui.height - Mouse.getEventY() * event.gui.height / this.minecraft.displayHeight - 1;
		int lines = ClientProxy.mouseWheel().steps();
		if (this.hear(x, y, Mouse.getEventButton(), Mouse.getEventButtonState(), lines)) {
			event.setCanceled(true);
		}
	}

	private boolean hear(final int x, final int y, final int button, final boolean isPressed, final int lines) throws IOException {
		if (lines != 0) {
			return this.part.onWheel(x, y, lines);
		}
		if (button == NONE) {
			if (this.heldButton != NONE) {
				this.part.onDrag(x, y);
			}
			return this.heldButton != NONE;
		}
		if (isPressed && this.part.onPress(x, y, button)) {
			this.heldButton = button;
			return true;
		}
		if (!isPressed && this.heldButton == button) {
			this.heldButton = NONE;
			this.part.onRelease();
			return true;
		}
		return false;
	}

	@SubscribeEvent
	public void onKey(final GuiScreenEvent.KeyboardInputEvent.Pre event) {
		if (this.has(event.gui) && Keyboard.getEventKeyState() && this.part.onKey(Keyboard.getEventCharacter(), Keyboard.getEventKey())) {
			event.setCanceled(true);
		}
	}
}
