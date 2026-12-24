package com.urntt.version.client.screen;

import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMerchant;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** Adds {@link ScreenPart}s to the screens that have them, and lets each of them hear of the mouse and the keys before its screen. */
public final class ScreenParts {
	private static final int NONE = -1;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	private GuiScreen screen;
	/** What {@link #screen} has, or null. */
	private ScreenPart part;
	private int heldButton = NONE;

	/** Also called when the window changes its size. */
	@SubscribeEvent
	public void onOpened(final GuiScreenEvent.InitGuiEvent.Post event) {
		this.screen = event.gui;
		this.heldButton = NONE;
		this.part = null;
		if (event.gui instanceof GuiMerchant && TradeList.isOn()) {
			this.part = new TradeList((GuiMerchant) event.gui, event.buttonList);
		}
	}

	private boolean has(final GuiScreen opened) {
		return this.part != null && this.screen == opened;
	}

	@SubscribeEvent
	public void onTick(final TickEvent.ClientTickEvent event) {
		if (this.minecraft.currentScreen == null) {
			this.screen = null;
			this.part = null;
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
		int wheel = Mouse.getEventDWheel();
		if (this.hear(x, y, Mouse.getEventButton(), Mouse.getEventButtonState(), Integer.signum(wheel))) {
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
