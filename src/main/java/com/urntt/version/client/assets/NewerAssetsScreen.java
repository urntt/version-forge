package com.urntt.version.client.assets;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Keyboard;

/**
 * Asks whether the mod may download the sounds and textures of the newer release that it lacks, and shows how far the
 * download is. When all of them are there, the game loads them, and the screen gives way to the next one. A player who
 * has allowed downloads before only sees the download.
 */
public final class NewerAssetsScreen extends GuiScreen {
	private static final String PREFIX = "screen.version.newer_assets.";
	public static final String TITLE = PREFIX + "title";
	private static final int DOWNLOAD_ID = 0;
	private static final int DECLINE_ID = 1;
	private static final int BACK_ID = 2;
	private static final int BUTTON_WIDTH = 150;
	private static final int GAP = 10;
	private static final int TEXT_WIDTH = 310;
	private static final int BYTES_PER_KILOBYTE = 1024;
	private static final int WHITE = 0xFFFFFF;
	private static final int GRAY = 0xA0A0A0;

	private final GuiScreen next;
	private final NewerAssets assets;
	/** The running or failed download, or {@code null} while the player has not started one. */
	private Download download;

	/** @param next the screen to show afterwards, or {@code null} for the game */
	NewerAssetsScreen(final GuiScreen next, final NewerAssets assets) {
		this.next = next;
		this.assets = assets;
		assets.setAsked(true);
	}

	/** Starts the download at once, for a player who has allowed downloads before. */
	NewerAssetsScreen startIfAllowed() {
		if (this.assets.isAllowed()) {
			this.download = this.assets.startDownload();
		}
		return this;
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		int left = this.width / 2 - BUTTON_WIDTH - GAP / 2;
		int right = this.width / 2 + GAP / 2;
		int y = this.height * 3 / 4;
		if (this.isDownloading() || this.assets.missing().isEmpty() && this.assets.undecided().isEmpty()) {
			this.buttonList.add(new GuiButton(BACK_ID, this.width / 2 - BUTTON_WIDTH / 2, y, BUTTON_WIDTH, 20,
					I18n.format(this.isDownloading() ? "gui.cancel" : "gui.done")));
		} else {
			this.buttonList.add(new GuiButton(DOWNLOAD_ID, left, y, BUTTON_WIDTH, 20,
					I18n.format(PREFIX + (this.download == null ? "download" : "retry"))));
			this.buttonList.add(new GuiButton(DECLINE_ID, right, y, BUTTON_WIDTH, 20, I18n.format(PREFIX + "decline")));
		}
	}

	private boolean isDownloading() {
		return this.download != null && !this.download.isOver();
	}

	@Override
	public void updateScreen() {
		if (this.download == null || !this.download.isOver()) {
			return;
		}
		if (this.assets.missing().isEmpty()) {
			this.download = null;
			// Loads the sounds and textures again, now with the newer ones.
			this.mc.refreshResources();
			this.mc.displayGuiScreen(this.next);
		} else if (this.buttonList.get(0).id == BACK_ID) {
			this.initGui();
		}
	}

	@Override
	protected void actionPerformed(final GuiButton button) {
		switch (button.id) {
			case DOWNLOAD_ID:
				this.assets.allow(true);
				this.download = this.assets.startDownload();
				this.initGui();
				break;
			case DECLINE_ID:
				this.assets.allow(false);
				this.mc.displayGuiScreen(this.next);
				break;
			case BACK_ID:
			default:
				this.close();
				break;
		}
	}

	@Override
	protected void keyTyped(final char typedChar, final int keyCode) throws IOException {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.close();
		}
	}

	/** Leaves the question open; a download goes on with the rest of the files the next time. */
	private void close() {
		if (this.download != null) {
			this.download.cancel();
		}
		this.mc.displayGuiScreen(this.next);
	}

	/** The lines of the text under the title, so that the game test can check that they fit. */
	List<String> lines() {
		List<String> lines = new ArrayList<>();
		for (String paragraph : this.paragraphs()) {
			if (!lines.isEmpty()) {
				lines.add("");
			}
			lines.addAll(this.fontRendererObj.listFormattedStringToWidth(paragraph, Math.min(TEXT_WIDTH, this.width - 2 * GAP)));
		}
		return lines;
	}

	private List<String> paragraphs() {
		List<String> paragraphs = new ArrayList<>();
		String version = this.assets.files().minecraftVersion();
		List<NewerFile> missing = this.assets.missing();
		boolean isUndecided = !this.assets.undecided().isEmpty();
		if (missing.isEmpty() && !isUndecided) {
			paragraphs.add(I18n.format(PREFIX + "complete", this.assets.files().all().size(), version));
			return paragraphs;
		}
		if (this.isDownloading()) {
			paragraphs.add(I18n.format(PREFIX + "progress", this.download.done(), this.download.total()));
			return paragraphs;
		}
		if (this.download != null && this.download.error() != null) {
			paragraphs.add(I18n.format(PREFIX + "failed", this.download.error().getLocalizedMessage()));
		}
		int bytes = 0;
		for (NewerFile file : missing) {
			bytes += file.size();
		}
		if (!missing.isEmpty()) {
			paragraphs.add(I18n.format(PREFIX + "question", version, missing.size(), bytes / BYTES_PER_KILOBYTE));
		}
		if (isUndecided) {
			paragraphs.add(I18n.format(PREFIX + "later", version));
		}
		paragraphs.add(I18n.format(PREFIX + "otherwise"));
		return paragraphs;
	}

	/** The buttons, for the game test. */
	List<GuiButton> buttons() {
		return this.buttonList;
	}

	/** Where the text starts, which has to end above the buttons. */
	int textTop() {
		return this.height / 4;
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, I18n.format(TITLE), this.width / 2, this.height / 8, WHITE);
		int y = this.textTop();
		for (String line : this.lines()) {
			this.drawCenteredString(this.fontRendererObj, line, this.width / 2, y, GRAY);
			y += this.fontRendererObj.FONT_HEIGHT;
		}
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
