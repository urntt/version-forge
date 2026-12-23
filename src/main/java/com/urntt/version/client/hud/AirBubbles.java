package com.urntt.version.client.hud;

import com.urntt.version.VersionMod;
import com.urntt.version.client.sound.NewerSounds;
import com.urntt.version.feature.Features;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

/**
 * {@link Features#AIR_BUBBLES}: the air bubbles of 26.4.1 ({@code Hud.extractAirBubbles}). The full and the popping
 * bubble are those of 1.8.9's {@code icons.png}, so that they match the player's resource pack.
 */
public final class AirBubbles {
	public static final ResourceLocation EMPTY_TEXTURE =
			new ResourceLocation(VersionMod.MOD_ID, "textures/gui/sprites/hud/air_empty.png");
	public static final int BUBBLES = 10;
	private static final int MAX_AIR = 300;
	private static final int SIZE = 9;
	private static final int DISTANCE = 8;
	/** A bubble pops for the last two ticks of its air. */
	private static final int POPPING_TICKS = 2;
	private static final int FULL_U = 16;
	private static final int POPPING_U = 25;
	private static final int ICONS_V = 18;

	/** The bubble whose popping was heard last, or 0; each pops over several frames. */
	private int lastPopped;

	/** Whether there are bubbles to draw for {@code player}. */
	public static boolean areShown(final EntityPlayer player, final boolean underwater) {
		return underwater || air(player) < MAX_AIR;
	}

	/**
	 * Draws the bubbles from right to left. The icons' texture has to be bound, and is again afterwards.
	 *
	 * @param right the right end of the bubbles
	 * @param top the top of the bubbles
	 * @param tick the HUD's tick, on every other of which the bubbles tremble when all of them are empty
	 */
	public void draw(final Gui gui, final EntityPlayer player, final boolean underwater, final int right, final int top,
			final int tick, final Random random) {
		int air = air(player);
		int full = bubbles(air - POPPING_TICKS);
		int popping = bubbles(air);
		int empty = BUBBLES - bubbles(air != 0 && underwater ? air + 1 : air);
		if (!underwater) {
			this.lastPopped = 0;
		}
		for (int bubble = 1; bubble <= BUBBLES; bubble++) {
			int x = right - (bubble - 1) * DISTANCE - SIZE;
			if (bubble <= full) {
				gui.drawTexturedModalRect(x, top, FULL_U, ICONS_V, SIZE, SIZE);
			} else if (bubble == popping && full != popping && underwater) {
				gui.drawTexturedModalRect(x, top, POPPING_U, ICONS_V, SIZE, SIZE);
				this.pop(bubble, player, empty);
			} else if (bubble > BUBBLES - empty) {
				Minecraft.getMinecraft().getTextureManager().bindTexture(EMPTY_TEXTURE);
				int shift = empty == BUBBLES && tick % 2 == 0 ? random.nextInt(2) : 0;
				Gui.drawModalRectWithCustomSizedTexture(x, top + shift, 0.0F, 0.0F, SIZE, SIZE, SIZE, SIZE);
				Minecraft.getMinecraft().getTextureManager().bindTexture(Gui.icons);
			}
		}
	}

	private static int air(final EntityPlayer player) {
		return MathHelper.clamp_int(player.getAir(), 0, MAX_AIR);
	}

	/** How many bubbles {@code air} ticks of air are, counting started ones. */
	private static int bubbles(final int air) {
		return MathHelper.ceiling_float_int((float) (air * BUBBLES) / MAX_AIR);
	}

	/** The fewer bubbles are left, the louder and higher the sound. */
	private void pop(final int bubble, final EntityPlayer player, final int empty) {
		if (this.lastPopped != bubble) {
			this.lastPopped = bubble;
			NewerSounds.play(NewerSounds.BUBBLE_POP, player.posX, player.posY, player.posZ, 0.5F + 0.1F * Math.max(0, empty - 2),
					1.0F + 0.1F * Math.max(0, empty - 4));
		}
	}
}
