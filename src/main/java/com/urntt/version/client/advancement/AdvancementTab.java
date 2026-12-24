package com.urntt.version.client.advancement;

import com.urntt.version.VersionMod;
import com.urntt.version.advancement.Shown;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

/** A tree of advancements, which can be larger than the window, as in 26.4.1 ({@code AdvancementTab}). */
final class AdvancementTab {
	static final int WIDTH = 234;
	static final int HEIGHT = 113;
	private static final int TILE = 16;
	private static final float DARKENING = 0.06F;
	private static final float MOST_DARKNESS = 0.3F;
	private static final float LIGHTENING = 0.12F;

	private final Shown root;
	private final Map<ResourceLocation, AdvancementBox> boxes = new LinkedHashMap<>();
	private final int right;
	private final int bottom;
	private double x;
	private double y;
	private float darkness;
	/** The one with the mouse over it, or null. */
	private AdvancementBox hovered;

	/** @param earlier the same one before the last news, or null */
	AdvancementTab(final Shown root, final List<Shown> tree, final AdvancementTab earlier, final Minecraft client) {
		this.root = root;
		for (Shown shown : tree) {
			this.boxes.put(shown.id, new AdvancementBox(shown, this.boxes.get(shown.parentId), client.fontRendererObj));
		}
		int left = this.boxes.values().stream().mapToInt(AdvancementBox::x).min().orElse(0);
		int top = this.boxes.values().stream().mapToInt(AdvancementBox::y).min().orElse(0);
		this.right = this.boxes.values().stream().mapToInt(AdvancementBox::x).max().orElse(0) + AdvancementBox.CELL_WIDTH;
		this.bottom = this.boxes.values().stream().mapToInt(AdvancementBox::y).max().orElse(0) + AdvancementBox.CELL_HEIGHT;
		if (earlier == null) {
			this.x = WIDTH / 2 - (this.right + left) / 2;
			this.y = HEIGHT / 2 - (this.bottom + top) / 2;
		} else {
			this.x = earlier.x;
			this.y = earlier.y;
			this.darkness = earlier.darkness;
		}
	}

	Shown root() {
		return this.root;
	}

	/** The mouse is seen from the corner of the window's inside. */
	void tick(final int mouseX, final int mouseY) {
		this.hovered = null;
		if (mouseX > 0 && mouseX < WIDTH && mouseY > 0 && mouseY < HEIGHT) {
			this.hovered = this.boxes.values().stream()
					.filter(box -> box.isAt(mouseX - MathHelper.floor_double(this.x), mouseY - MathHelper.floor_double(this.y))).findFirst().orElse(null);
		}
		this.darkness = this.hovered != null ? Math.min(this.darkness + DARKENING, MOST_DARKNESS) : Math.max(this.darkness - LIGHTENING, 0.0F);
	}

	/** Moves the tree, unless all of it is to be seen. */
	void scroll(final double right, final double down) {
		if (this.right > WIDTH) {
			this.x = MathHelper.clamp_double(this.x + right, WIDTH - this.right, 0.0);
		}
		if (this.bottom > HEIGHT) {
			this.y = MathHelper.clamp_double(this.y + down, HEIGHT - this.bottom, 0.0);
		}
	}

	/** Draws the tree, from the corner of the window's inside. */
	void draw(final Minecraft client) {
		int left = MathHelper.floor_double(this.x);
		int top = MathHelper.floor_double(this.y);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		client.getTextureManager().bindTexture(background(this.root.display.background));
		for (int column = -1; column <= WIDTH / TILE + 1; column++) {
			for (int row = -1; row <= HEIGHT / TILE + 1; row++) {
				Gui.drawModalRectWithCustomSizedTexture(left % TILE + column * TILE, top % TILE + row * TILE, 0.0F, 0.0F, TILE, TILE, TILE, TILE);
			}
		}
		this.boxes.values().forEach(box -> box.drawLine(left, top, true));
		this.boxes.values().forEach(box -> box.drawLine(left, top, false));
		this.boxes.values().forEach(box -> box.draw(client, left, top));
	}

	/** Those of the newer game are among the mod's pictures. The names were paths until 1.21.5. */
	static ResourceLocation background(final String name) {
		ResourceLocation id = new ResourceLocation(name);
		if (name.endsWith(".png")) {
			return id;
		}
		boolean isNewer = id.getResourceDomain().equals("minecraft") && id.getResourcePath().startsWith("gui/advancements/");
		return new ResourceLocation(isNewer ? VersionMod.MOD_ID : id.getResourceDomain(), "textures/" + id.getResourcePath() + ".png");
	}

	/** Draws what the advancement under the mouse is about, over the window. */
	void drawDetails(final Minecraft client, final int windowLeft, final int screenWidth) {
		Gui.drawRect(0, 0, WIDTH, HEIGHT, MathHelper.floor_float(this.darkness * 255.0F) << 24);
		if (this.hovered != null) {
			this.hovered.drawDetails(client, MathHelper.floor_double(this.x), MathHelper.floor_double(this.y), windowLeft, screenWidth, HEIGHT);
		}
	}
}
