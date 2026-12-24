package com.urntt.version.client.advancement;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** {@link Features#ADVANCEMENTS}: opens the advancements with their key, and in place of the achievements in the game's menu. */
public final class AdvancementsMenu {
	private static final int ACHIEVEMENTS_BUTTON = 5;

	private final Minecraft minecraft = Minecraft.getMinecraft();

	private static boolean isButton(final GuiScreen screen, final GuiButton button) {
		return screen instanceof GuiIngameMenu && button.id == ACHIEVEMENTS_BUTTON && ClientProxy.advancements().isOn();
	}

	@SubscribeEvent
	public void onOpened(final GuiScreenEvent.InitGuiEvent.Post event) {
		event.buttonList.stream().filter(button -> isButton(event.gui, button))
				.forEach(button -> button.displayString = I18n.format("gui.advancements"));
	}

	@SubscribeEvent
	public void onButton(final GuiScreenEvent.ActionPerformedEvent.Pre event) {
		if (isButton(event.gui, event.button)) {
			event.button.playPressSound(this.minecraft.getSoundHandler());
			this.minecraft.displayGuiScreen(new AdvancementsScreen(event.gui));
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public void onTick(final TickEvent.ClientTickEvent event) {
		while (event.phase == TickEvent.Phase.END && ClientProxy.advancementsKey().isPressed()) {
			if (ClientProxy.advancements().isOn() && this.minecraft.currentScreen == null) {
				this.minecraft.displayGuiScreen(new AdvancementsScreen(null));
			}
		}
	}

	/** After everything else, also on top of screens. */
	@SubscribeEvent
	public void onFrame(final TickEvent.RenderTickEvent event) {
		if (event.phase == TickEvent.Phase.END && this.minecraft.theWorld != null) {
			ClientProxy.toasts().draw(this.minecraft);
		}
	}
}
