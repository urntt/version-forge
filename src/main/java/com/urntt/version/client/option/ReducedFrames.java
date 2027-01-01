package com.urntt.version.client.option;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.opengl.Display;

/**
 * Lets the game draw fewer frames while its window is minimized or while nobody has touched the mouse and the keyboard for a
 * while, as 26.4.1 does ({@code FramerateLimitTracker}).
 */
public final class ReducedFrames {
	private static final int MINIMIZED_FRAMES = 10;
	private static final int IDLE_FRAMES = 30;
	private static final int LONG_IDLE_FRAMES = 10;
	private static final long IDLE_TIME = 60_000L;
	private static final long LONG_IDLE_TIME = 600_000L;
	private static final int OFF = 0;
	private static final int IDLE = 2;

	private long lastInput = Minecraft.getSystemTime();

	/** How many frames per second the game may draw instead of {@code vanilla}. */
	public int limit(final int vanilla) {
		return this.limit(vanilla, !Display.isVisible(), Minecraft.getSystemTime());
	}

	int limit(final int vanilla, final boolean isMinimized, final long now) {
		int option = NewerOption.REDUCED_FRAMES.value();
		if (option == OFF) {
			return vanilla;
		}
		if (isMinimized) {
			return Math.min(vanilla, MINIMIZED_FRAMES);
		}
		long idle = option == IDLE ? now - this.lastInput : 0L;
		return idle > LONG_IDLE_TIME ? Math.min(vanilla, LONG_IDLE_FRAMES) : idle > IDLE_TIME ? Math.min(vanilla, IDLE_FRAMES) : vanilla;
	}

	/** Also comes for each move of the mouse. */
	@SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
	public void onMouse(final MouseEvent event) {
		this.onInput();
	}

	@SubscribeEvent
	public void onKey(final InputEvent.KeyInputEvent event) {
		this.onInput();
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
	public void onScreenMouse(final GuiScreenEvent.MouseInputEvent.Pre event) {
		this.onInput();
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
	public void onScreenKey(final GuiScreenEvent.KeyboardInputEvent.Pre event) {
		this.onInput();
	}

	private void onInput() {
		this.lastInput = Minecraft.getSystemTime();
	}
}
