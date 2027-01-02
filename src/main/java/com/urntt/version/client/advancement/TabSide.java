package com.urntt.version.client.advancement;

import com.urntt.version.client.screen.Sprites;
import com.urntt.version.client.toast.Toasts;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

/** The sides of the window that have tabs, in the order in which they fill up. */
enum TabSide {
	ABOVE("above", new String[] {"left", "middle", "right"}, 28, 32, 8, 6, 9),
	BELOW("below", new String[] {"left", "middle", "right"}, 28, 32, 8, 6, 6),
	LEFT("left", new String[] {"top", "middle", "bottom"}, 32, 28, 5, 10, 5),
	RIGHT("right", new String[] {"top", "middle", "bottom"}, 32, 28, 5, 6, 5);

	/** So much of the tabs lies behind the window. */
	private static final int OVERLAP = 4;

	private final String picture;
	private final String[] places;
	private final int width;
	private final int height;
	private final int count;
	private final int iconX;
	private final int iconY;

	TabSide(final String picture, final String[] places, final int width, final int height, final int count, final int iconX, final int iconY) {
		this.picture = picture;
		this.places = places;
		this.width = width;
		this.height = height;
		this.count = count;
		this.iconX = iconX;
		this.iconY = iconY;
	}

	/** The side of the tab with that number of all, or null if there is no room. */
	static TabSide of(final int number) {
		return number < 0 || number >= room() ? null : number < ABOVE.count ? ABOVE : number < ABOVE.count + BELOW.count ? BELOW
				: number < room() - RIGHT.count ? LEFT : RIGHT;
	}

	static int room() {
		return ABOVE.count + BELOW.count + LEFT.count + RIGHT.count;
	}

	/** Which one it is on this side. */
	private int index(final int number) {
		int index = number;
		for (TabSide side : values()) {
			if (side == this) {
				break;
			}
			index -= side.count;
		}
		return index;
	}

	/** Its place, from the corner of the window. */
	int x(final int number) {
		switch (this) {
			case LEFT:
				return OVERLAP - this.width;
			case RIGHT:
				return AdvancementsScreen.WIDTH - OVERLAP;
			default:
				return (this.width + OVERLAP) * this.index(number);
		}
	}

	int y(final int number) {
		switch (this) {
			case ABOVE:
				return OVERLAP - this.height;
			case BELOW:
				return AdvancementsScreen.HEIGHT - OVERLAP;
			default:
				return this.height * this.index(number);
		}
	}

	boolean isAt(final int number, final int mouseX, final int mouseY) {
		int x = this.x(number);
		int y = this.y(number);
		return mouseX > x && mouseX < x + this.width && mouseY > y && mouseY < y + this.height;
	}

	void draw(final int left, final int top, final int number, final boolean isSelected) {
		int index = this.index(number);
		String place = this.places[index == 0 ? 0 : index == this.count - 1 ? 2 : 1];
		Sprites.draw("advancements/tab_" + this.picture + "_" + place + (isSelected ? "_selected" : ""), left + this.x(number), top + this.y(number),
				this.width, this.height);
	}

	void drawIcon(final Minecraft client, final int left, final int top, final int number, final ItemStack icon) {
		Toasts.drawItem(client, icon, left + this.x(number) + this.iconX, top + this.y(number) + this.iconY);
	}
}
