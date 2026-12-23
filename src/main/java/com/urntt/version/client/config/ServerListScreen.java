package com.urntt.version.client.config;

import com.urntt.version.client.ServerAddresses;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiListExtended;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Keyboard;

/**
 * Edits the server list used by the whitelist and blacklist modes: "Done" saves and is disabled while an address is
 * invalid, and "Cancel" or Escape discards the changes.
 */
public final class ServerListScreen extends GuiScreen {
	private static final int ADD_BUTTON_ID = 0;
	private static final int DONE_BUTTON_ID = 1;
	private static final int CANCEL_BUTTON_ID = 2;
	private static final int WHITE = 0xFFFFFF;
	private static final int GRAY = 0xA0A0A0;
	/** {@link GuiTextField}'s default text color. */
	private static final int DEFAULT_TEXT_COLOR = 0xE0E0E0;
	private static final int INVALID_TEXT_COLOR = 0xFF0000;
	private static final int HINT_TEXT_COLOR = 0x808080;
	/** Longest address an entry accepts; long enough for any host name with a port. */
	private static final int MAX_ADDRESS_LENGTH = 261;
	private static final int ROW_WIDTH = 310;
	private static final int ROW_HEIGHT = 24;
	private static final int WIDGET_HEIGHT = 20;
	private static final int REMOVE_BUTTON_WIDTH = 50;
	private static final int FOOTER_BUTTON_WIDTH = 100;
	private static final int SPACING = 4;
	private static final int TITLE_Y = 12;
	private static final int LIST_TOP = 40;
	private static final int LIST_BOTTOM_MARGIN = 36;

	private final GuiScreen parent;
	private final VersionConfig config;
	/** The edited addresses; kept outside {@link #initGui()} so resizing the window keeps them. */
	private final List<AddressEntry> entries = new ArrayList<>();
	private AddressList addressList;
	private GuiButton addButton;
	private GuiButton doneButton;

	public ServerListScreen(final GuiScreen parent, final VersionConfig config) {
		this.parent = parent;
		this.config = config;
		for (String address : config.servers()) {
			this.entries.add(new AddressEntry(address));
		}
	}

	/** The buttons and the entries' states, so the game test can use and inspect the screen. */
	GuiButton addButton() {
		return this.addButton;
	}

	GuiButton doneButton() {
		return this.doneButton;
	}

	/** Whether each entry may be saved, in order. */
	List<Boolean> validity() {
		List<Boolean> validity = new ArrayList<>();
		for (AddressEntry entry : this.entries) {
			validity.add(entry.valid);
		}
		return validity;
	}

	@Override
	public void initGui() {
		Keyboard.enableRepeatEvents(true);
		this.buttonList.clear();
		int x = this.width / 2 - (3 * FOOTER_BUTTON_WIDTH + 2 * SPACING) / 2;
		int y = this.height - 27;
		this.addButton = new GuiButton(ADD_BUTTON_ID, x, y, FOOTER_BUTTON_WIDTH, WIDGET_HEIGHT,
				I18n.format(SettingKeys.SERVERS_ADD));
		this.buttonList.add(this.addButton);
		this.doneButton = new GuiButton(DONE_BUTTON_ID, x + FOOTER_BUTTON_WIDTH + SPACING, y, FOOTER_BUTTON_WIDTH,
				WIDGET_HEIGHT, I18n.format("gui.done"));
		this.buttonList.add(this.doneButton);
		this.buttonList.add(new GuiButton(CANCEL_BUTTON_ID, x + 2 * (FOOTER_BUTTON_WIDTH + SPACING), y, FOOTER_BUTTON_WIDTH,
				WIDGET_HEIGHT, I18n.format("gui.cancel")));

		this.addressList = new AddressList();
		this.updateDoneButton();
	}

	@Override
	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
	}

	@Override
	public void updateScreen() {
		for (AddressEntry entry : this.entries) {
			entry.addressField.updateCursorCounter();
		}
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		this.addressList.handleMouseInput();
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int mouseButton) throws IOException {
		for (AddressEntry entry : this.entries) {
			entry.addressField.setFocused(false);
		}
		super.mouseClicked(mouseX, mouseY, mouseButton);
		this.addressList.mouseClicked(mouseX, mouseY, mouseButton);
	}

	@Override
	protected void mouseReleased(final int mouseX, final int mouseY, final int state) {
		super.mouseReleased(mouseX, mouseY, state);
		this.addressList.mouseReleased(mouseX, mouseY, state);
	}

	@Override
	protected void keyTyped(final char typedChar, final int keyCode) {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.close();
			return;
		}
		for (AddressEntry entry : this.entries) {
			if (entry.addressField.isFocused()) {
				entry.addressField.textboxKeyTyped(typedChar, keyCode);
				entry.validate();
			}
		}
		this.updateDoneButton();
	}

	@Override
	protected void actionPerformed(final GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
			case ADD_BUTTON_ID:
				this.addAddress();
				break;
			case DONE_BUTTON_ID:
				this.saveAndClose();
				break;
			case CANCEL_BUTTON_ID:
				this.close();
				break;
			default:
				break;
		}
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
		this.drawDefaultBackground();
		this.addressList.drawScreen(mouseX, mouseY, partialTicks);
		this.drawCenteredString(this.fontRendererObj, I18n.format(SettingKeys.SERVERS_TITLE), this.width / 2, TITLE_Y, WHITE);
		this.drawCenteredString(this.fontRendererObj, I18n.format(this.config.multiplayerMode().descriptionKey()),
				this.width / 2, TITLE_Y + this.fontRendererObj.FONT_HEIGHT + SPACING, GRAY);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private void close() {
		this.mc.displayGuiScreen(this.parent);
	}

	private void saveAndClose() {
		List<String> addresses = new ArrayList<>();
		for (AddressEntry entry : this.entries) {
			// Blank entries are dropped by the configuration.
			addresses.add(entry.addressField.getText().trim());
		}
		this.config.setServers(addresses);
		this.close();
	}

	private void addAddress() {
		for (AddressEntry entry : this.entries) {
			entry.addressField.setFocused(false);
		}
		AddressEntry entry = new AddressEntry("");
		this.entries.add(entry);
		entry.addressField.setFocused(true);
		this.addressList.scrollBy(this.entries.size() * ROW_HEIGHT);
		this.updateDoneButton();
	}

	private void removeAddress(final AddressEntry entry) {
		this.entries.remove(entry);
		this.updateDoneButton();
	}

	private void updateDoneButton() {
		boolean allValid = true;
		for (AddressEntry entry : this.entries) {
			allValid &= entry.valid;
		}
		if (this.doneButton != null) {
			this.doneButton.enabled = allValid;
		}
	}

	private final class AddressList extends GuiListExtended {
		private AddressList() {
			super(ServerListScreen.this.mc, ServerListScreen.this.width, ServerListScreen.this.height, LIST_TOP,
					ServerListScreen.this.height - LIST_BOTTOM_MARGIN, ROW_HEIGHT);
		}

		@Override
		public AddressEntry getListEntry(final int index) {
			return ServerListScreen.this.entries.get(index);
		}

		@Override
		protected int getSize() {
			return ServerListScreen.this.entries.size();
		}

		@Override
		public int getListWidth() {
			return ROW_WIDTH;
		}

		@Override
		protected int getScrollBarX() {
			return this.width / 2 + ROW_WIDTH / 2 + 10;
		}
	}

	private final class AddressEntry implements GuiListExtended.IGuiListEntry {
		private final GuiTextField addressField;
		private final GuiButton removeButton;
		private boolean valid;

		private AddressEntry(final String address) {
			this.addressField = new GuiTextField(0, Minecraft.getMinecraft().fontRendererObj, 0, 0,
					ROW_WIDTH - REMOVE_BUTTON_WIDTH - SPACING, WIDGET_HEIGHT);
			this.addressField.setMaxStringLength(MAX_ADDRESS_LENGTH);
			this.addressField.setText(address);
			this.removeButton = new GuiButton(0, 0, 0, REMOVE_BUTTON_WIDTH, WIDGET_HEIGHT, "");
			this.validate();
		}

		private void validate() {
			String text = this.addressField.getText();
			this.valid = text.trim().isEmpty() || ServerAddresses.isValid(text);
			this.addressField.setTextColor(this.valid ? DEFAULT_TEXT_COLOR : INVALID_TEXT_COLOR);
		}

		@Override
		public void drawEntry(final int slotIndex, final int x, final int y, final int listWidth, final int slotHeight,
				final int mouseX, final int mouseY, final boolean isSelected) {
			int left = ServerListScreen.this.width / 2 - ROW_WIDTH / 2;
			this.addressField.xPosition = left + 1;
			this.addressField.yPosition = y;
			this.addressField.drawTextBox();
			if (this.addressField.getText().isEmpty() && !this.addressField.isFocused()) {
				ServerListScreen.this.fontRendererObj.drawString(I18n.format(SettingKeys.SERVERS_HINT), left + 5,
						y + (WIDGET_HEIGHT - ServerListScreen.this.fontRendererObj.FONT_HEIGHT) / 2, HINT_TEXT_COLOR);
			}
			this.removeButton.xPosition = left + ROW_WIDTH - REMOVE_BUTTON_WIDTH;
			this.removeButton.yPosition = y;
			this.removeButton.displayString = I18n.format(SettingKeys.SERVERS_REMOVE);
			this.removeButton.drawButton(ServerListScreen.this.mc, mouseX, mouseY);
		}

		@Override
		public boolean mousePressed(final int slotIndex, final int mouseX, final int mouseY, final int mouseButton,
				final int relativeX, final int relativeY) {
			if (mouseButton == 0 && this.removeButton.mousePressed(ServerListScreen.this.mc, mouseX, mouseY)) {
				this.removeButton.playPressSound(ServerListScreen.this.mc.getSoundHandler());
				ServerListScreen.this.removeAddress(this);
				return true;
			}
			this.addressField.mouseClicked(mouseX, mouseY, mouseButton);
			return this.addressField.isFocused();
		}

		@Override
		public void mouseReleased(final int slotIndex, final int x, final int y, final int mouseButton,
				final int relativeX, final int relativeY) {
		}

		@Override
		public void setSelected(final int slotIndex, final int x, final int y) {
		}
	}
}
