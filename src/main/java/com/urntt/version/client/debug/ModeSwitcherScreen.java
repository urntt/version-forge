package com.urntt.version.client.debug;

import com.urntt.version.VersionMod;
import com.urntt.version.client.GameKey;
import com.urntt.version.feature.Features;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldSettings;
import org.lwjgl.input.Keyboard;

/**
 * {@link Features#MODE_SWITCHER}: the screen of 26.4.1 ({@code GameModeSwitcherScreen}) that is open while the player holds
 * F3 after pressing F4 too. F4 or the mouse select a game mode, which the player gets when they release F3.
 */
public final class ModeSwitcherScreen extends GuiScreen {
	private static final ResourceLocation PANEL = texture("container/gamemode_switcher");
	private static final ResourceLocation SLOT = texture("sprites/gamemode_switcher/slot");
	private static final ResourceLocation SELECTION = texture("sprites/gamemode_switcher/selection");
	private static final int PANEL_FILE_SIZE = 128;
	private static final int PANEL_WIDTH = 125;
	private static final int PANEL_HEIGHT = 75;
	private static final int PANEL_LEFT = 62;
	private static final int PANEL_TOP = 58;
	private static final int SLOT_SIZE = 26;
	private static final int SLOT_DISTANCE = 31;
	private static final int SLOTS_WIDTH = Mode.values().length * SLOT_DISTANCE - (SLOT_DISTANCE - SLOT_SIZE);
	private static final int SLOTS_TOP = 31;
	private static final int ICON_OFFSET = 5;
	private static final int NAME_TOP = 51;
	private static final int HINT_TOP = 5;
	private static final int WHITE = 0xFFFFFF;

	private final DebugKeys keys;
	private Mode selected;
	private int firstMouseX;
	private int firstMouseY;
	private boolean knowsMouse;

	/** Selects the mode the player had before, or the most useful one if there is none. */
	ModeSwitcherScreen(final DebugKeys keys, final WorldSettings.GameType previous) {
		this.keys = keys;
		WorldSettings.GameType current = Minecraft.getMinecraft().playerController.getCurrentGameType();
		WorldSettings.GameType other = current == WorldSettings.GameType.CREATIVE
				? WorldSettings.GameType.SURVIVAL : WorldSettings.GameType.CREATIVE;
		this.selected = Mode.of(previous == null ? other : previous);
	}

	private static ResourceLocation texture(final String name) {
		return new ResourceLocation(VersionMod.MOD_ID, "textures/gui/" + name + ".png");
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
		int middle = this.width / 2;
		int centerY = this.height / 2;
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		this.drawTexture(PANEL, middle - PANEL_LEFT, centerY - PANEL_TOP, PANEL_WIDTH, PANEL_HEIGHT, PANEL_FILE_SIZE);
		this.drawCenteredString(this.fontRendererObj, I18n.format("gameMode." + this.selected.type.getName()), middle,
				centerY - NAME_TOP, WHITE);
		this.drawCenteredString(this.fontRendererObj, I18n.format(DebugTexts.NEXT_MODE, EnumChatFormatting.AQUA
				+ "[ " + GameKey.SWITCH_MODE.keyName() + " ]" + EnumChatFormatting.RESET), middle, centerY + HINT_TOP, WHITE);

		if (!this.knowsMouse) {
			this.firstMouseX = mouseX;
			this.firstMouseY = mouseY;
			this.knowsMouse = true;
		}
		// A mouse that merely happens to be over a mode does not select it.
		boolean hasMoved = mouseX != this.firstMouseX || mouseY != this.firstMouseY;
		int y = centerY - SLOTS_TOP;
		for (Mode mode : Mode.values()) {
			int x = middle - SLOTS_WIDTH / 2 + mode.ordinal() * SLOT_DISTANCE;
			GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
			GlStateManager.enableBlend();
			this.drawTexture(SLOT, x, y, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE);
			if (this.selected == mode) {
				this.drawTexture(SELECTION, x, y, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE);
			}
			this.drawIcon(mode.icon, x + ICON_OFFSET, y + ICON_OFFSET);
			if (hasMoved && mouseX >= x && mouseX < x + SLOT_SIZE && mouseY >= y && mouseY < y + SLOT_SIZE) {
				this.selected = mode;
			}
		}
	}

	private void drawTexture(final ResourceLocation texture, final int x, final int y, final int width, final int height, final int fileSize) {
		this.mc.getTextureManager().bindTexture(texture);
		drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, width, height, fileSize, fileSize);
	}

	private void drawIcon(final ItemStack icon, final int x, final int y) {
		RenderHelper.enableGUIStandardItemLighting();
		GlStateManager.enableRescaleNormal();
		this.itemRender.renderItemAndEffectIntoGUI(icon, x, y);
		GlStateManager.disableRescaleNormal();
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableDepth();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
	}

	@Override
	protected void keyTyped(final char typed, final int key) throws IOException {
		if (GameKey.SWITCH_MODE.is(key)) {
			this.knowsMouse = false;
			this.selected = this.selected.next();
		} else {
			super.keyTyped(typed, key);
		}
	}

	@Override
	public void handleKeyboardInput() throws IOException {
		super.handleKeyboardInput();
		if (GameKey.COMBINATION.is(Keyboard.getEventKey()) && !Keyboard.getEventKeyState()) {
			if (this.selected.type != this.mc.playerController.getCurrentGameType()) {
				this.keys.changeMode(this.selected.type);
			}
			this.mc.displayGuiScreen(null);
		}
	}

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	/** The modes in the order F4 goes through them. */
	private enum Mode {
		CREATIVE(WorldSettings.GameType.CREATIVE, new ItemStack(Blocks.grass)),
		SURVIVAL(WorldSettings.GameType.SURVIVAL, new ItemStack(Items.iron_sword)),
		ADVENTURE(WorldSettings.GameType.ADVENTURE, new ItemStack(Items.filled_map)),
		SPECTATOR(WorldSettings.GameType.SPECTATOR, new ItemStack(Items.ender_eye));

		private final WorldSettings.GameType type;
		private final ItemStack icon;

		Mode(final WorldSettings.GameType type, final ItemStack icon) {
			this.type = type;
			this.icon = icon;
		}

		private static Mode of(final WorldSettings.GameType type) {
			for (Mode mode : values()) {
				if (mode.type == type) {
					return mode;
				}
			}
			return SURVIVAL;
		}

		private Mode next() {
			return values()[(this.ordinal() + 1) % values().length];
		}
	}
}
