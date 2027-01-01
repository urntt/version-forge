package com.urntt.version.client.advancement;

import com.urntt.version.VersionMod;
import com.urntt.version.advancement.Shown;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.input.MouseWheel;
import com.urntt.version.feature.Features;
import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/** {@link Features#ADVANCEMENTS}: shows the trees of advancements, as in 26.4.1 ({@code AdvancementsScreen}). */
public final class AdvancementsScreen extends GuiScreen {
	static final int WIDTH = 252;
	static final int HEIGHT = 140;
	private static final ResourceLocation WINDOW = new ResourceLocation(VersionMod.MOD_ID, "textures/gui/advancements/window.png");
	private static final int TEXTURE_SIZE = 256;
	/** Where the inside of the window begins. */
	private static final int INSIDE_X = 9;
	private static final int INSIDE_Y = 18;
	private static final int LINE_HEIGHT = 9;
	private static final int TITLE_COLOR = 0xFF404040;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int BLACK = 0xFF000000;
	private static final int BUTTON_WIDTH = 200;
	private static final int BUTTON_HEIGHT = 20;
	private static final int BUTTON_BOTTOM = 27;
	private static final int SCREEN_TITLE_Y = 12;
	private static final double WHEEL_STEP = 16.0;

	/** The one to go back to, or null. */
	private final GuiScreen earlier;
	private final ClientAdvancements advancements = ClientProxy.advancements();
	private Map<ResourceLocation, AdvancementTab> tabs = new LinkedHashMap<>();
	private int version;
	private int left;
	private int top;
	private boolean isDragging;
	private double dragX;
	private double dragY;

	public AdvancementsScreen(final GuiScreen earlier) {
		this.earlier = earlier;
	}

	@Override
	public void initGui() {
		this.left = (this.width - WIDTH) / 2;
		this.top = (this.height - HEIGHT) / 2;
		this.buttonList.add(new GuiButton(0, (this.width - BUTTON_WIDTH) / 2, this.height - BUTTON_BOTTOM, BUTTON_WIDTH, BUTTON_HEIGHT,
				I18n.format("gui.done")));
		this.readNews();
	}

	private void readNews() {
		Map<ResourceLocation, AdvancementTab> newTabs = new LinkedHashMap<>();
		for (Shown root : this.advancements.roots()) {
			if (newTabs.size() < TabSide.room()) {
				newTabs.put(root.id, new AdvancementTab(root, this.advancements.tree(root), this.tabs.get(root.id), this.mc));
			}
		}
		this.tabs = newTabs;
		if (!newTabs.isEmpty() && !newTabs.containsKey(this.advancements.selected())) {
			this.advancements.select(newTabs.keySet().iterator().next());
		}
		this.version = this.advancements.version();
	}

	/** Null if there are none. */
	private AdvancementTab selected() {
		return this.tabs.get(this.advancements.selected());
	}

	@Override
	public void updateScreen() {
		if (this.version != this.advancements.version()) {
			this.readNews();
		}
		if (this.selected() != null) {
			int mouseX = Mouse.getX() * this.width / this.mc.displayWidth;
			int mouseY = this.height - 1 - Mouse.getY() * this.height / this.mc.displayHeight;
			this.selected().tick(mouseX - this.left - INSIDE_X, mouseY - this.top - INSIDE_Y);
		}
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
		this.drawDefaultBackground();
		super.drawScreen(mouseX, mouseY, partialTicks);
		this.drawCenteredString(this.fontRendererObj, I18n.format("gui.advancements"), this.width / 2, SCREEN_TITLE_Y, WHITE);
		this.drawInside();
		this.drawWindow();
		AdvancementTab selected = this.selected();
		if (selected != null) {
			GlStateManager.pushMatrix();
			GlStateManager.translate(this.left + INSIDE_X, this.top + INSIDE_Y, 0.0F);
			selected.drawDetails(this.mc, this.left, this.width);
			GlStateManager.popMatrix();
		}
		int hovered = this.tabAt(mouseX, mouseY);
		if (hovered >= 0) {
			this.drawHoveringText(Collections.singletonList(this.tab(hovered).root().display.title.getFormattedText()), mouseX, mouseY);
			RenderHelper.disableStandardItemLighting();
		}
	}

	private void drawInside() {
		AdvancementTab selected = this.selected();
		int insideX = this.left + INSIDE_X;
		int insideY = this.top + INSIDE_Y;
		if (selected == null) {
			Gui.drawRect(insideX, insideY, insideX + AdvancementTab.WIDTH, insideY + AdvancementTab.HEIGHT, BLACK);
			int middle = insideX + AdvancementTab.WIDTH / 2;
			this.drawCenteredString(this.fontRendererObj, I18n.format("advancements.empty"), middle,
					insideY + (AdvancementTab.HEIGHT - LINE_HEIGHT) / 2, WHITE);
			this.drawCenteredString(this.fontRendererObj, I18n.format("advancements.sad_label"), middle, insideY + AdvancementTab.HEIGHT - LINE_HEIGHT,
					WHITE);
			return;
		}
		int scale = new ScaledResolution(this.mc).getScaleFactor();
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		GL11.glScissor(insideX * scale, this.mc.displayHeight - (insideY + AdvancementTab.HEIGHT) * scale, AdvancementTab.WIDTH * scale,
				AdvancementTab.HEIGHT * scale);
		GlStateManager.pushMatrix();
		GlStateManager.translate(insideX, insideY, 0.0F);
		selected.draw(this.mc);
		GlStateManager.popMatrix();
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
	}

	private void drawWindow() {
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		this.mc.getTextureManager().bindTexture(WINDOW);
		drawModalRectWithCustomSizedTexture(this.left, this.top, 0.0F, 0.0F, WIDTH, HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
		if (this.tabs.size() > 1) {
			for (int number = 0; number < this.tabs.size(); number++) {
				TabSide.of(number).draw(this.left, this.top, number, this.tab(number) == this.selected());
			}
			for (int number = 0; number < this.tabs.size(); number++) {
				TabSide.of(number).drawIcon(this.mc, this.left, this.top, number, this.tab(number).root().display.icon);
			}
		}
		String title = this.selected() == null ? I18n.format("gui.advancements") : this.selected().root().display.title.getFormattedText();
		this.fontRendererObj.drawString(title, this.left + 8, this.top + 6, TITLE_COLOR);
	}

	private AdvancementTab tab(final int number) {
		return this.tabs.values().stream().skip(number).findFirst().get();
	}

	/** The number of the tab under the mouse, or -1. A single one is not to be seen. */
	private int tabAt(final int mouseX, final int mouseY) {
		for (int number = 0; this.tabs.size() > 1 && number < this.tabs.size(); number++) {
			if (TabSide.of(number).isAt(number, mouseX - this.left, mouseY - this.top)) {
				return number;
			}
		}
		return -1;
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int button) throws IOException {
		int clicked = button == 0 ? this.tabAt(mouseX, mouseY) : -1;
		if (clicked >= 0) {
			this.advancements.select(this.tab(clicked).root().id);
		}
		super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	protected void mouseClickMove(final int mouseX, final int mouseY, final int button, final long heldFor) {
		// Finer than the pixels of the interface.
		double x = Mouse.getEventX() * (double) this.width / this.mc.displayWidth;
		double y = -Mouse.getEventY() * (double) this.height / this.mc.displayHeight;
		if (button == 0 && this.isDragging && this.selected() != null) {
			this.selected().scroll(x - this.dragX, y - this.dragY);
		}
		this.isDragging = button == 0;
		this.dragX = x;
		this.dragY = y;
	}

	@Override
	protected void mouseReleased(final int mouseX, final int mouseY, final int button) {
		this.isDragging = false;
		super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		double turned = MouseWheel.turned();
		if (turned != 0.0 && this.selected() != null) {
			this.selected().scroll(0.0, turned * WHEEL_STEP);
		}
	}

	@Override
	protected void actionPerformed(final GuiButton button) {
		this.close();
	}

	@Override
	protected void keyTyped(final char typed, final int key) {
		if (key == Keyboard.KEY_ESCAPE || key != Keyboard.KEY_NONE && key == ClientProxy.advancementsKey().getKeyCode()) {
			this.close();
		}
	}

	private void close() {
		this.mc.displayGuiScreen(this.earlier);
		if (this.mc.currentScreen == null) {
			this.mc.setIngameFocus();
		}
	}
}
