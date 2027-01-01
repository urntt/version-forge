package com.urntt.version.client.hud;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.screen.Sprites;
import com.urntt.version.client.sound.NewerMusic;
import com.urntt.version.mixin.client.sound.MusicTickerAccessor;
import java.util.function.LongSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Tells in the upper left corner which song plays, as 26.4.1 does ({@code NowPlayingToast}): for some seconds when it starts,
 * and as long as it plays while the pause menu is open, as {@link NewerOption#MUSIC_TOAST} says.
 */
public final class SongToast {
	private static final int NEVER = 0;
	private static final int ALSO_WHILE_PLAYING = 2;
	private static final long SLIDE_TIME = 600L;
	private static final long STAY_TIME = 5000L;
	private static final int HEIGHT = 30;
	private static final int TEXT_X = 30;
	private static final int TEXT_Y = 11;
	private static final int TEXT_COLOR = 0xD3D3D3;
	private static final int PADDING = 7;
	private static final String BACKGROUND = "toast/now_playing";
	private static final int BACKGROUND_WIDTH = 160;
	private static final int BACKGROUND_HEIGHT = 32;
	private static final int BACKGROUND_BORDER = 4;
	private static final String NOTES = "icon/music_notes";
	private static final int NOTES_SIZE = 16;
	private static final int NOTES_FRAMES = 8;
	private static final long NOTES_FRAME_TIME = 100L;
	/** The colors that the notes have one after the other, and how long it takes from one to the next. */
	private static final int[] NOTES_COLORS = {0xE6E6E6, 0xC4C4BC, 0x48DFFF, 0x4B55D4, 0x1BC3C3, 0x759B1B, 0xA0F826, 0xFFFF4C, 0xFFA024, 0xFFADD4,
			0xDC392F, 0xF861EC};
	private static final long NOTES_COLOR_TIME = 750L;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	private final LongSupplier clock;
	/** The last song that the game started, and its file. */
	private ISound started;
	private String file;
	/** The song that the message was last there for, and when it came. */
	private ISound shown;
	private long shownSince;

	/** @param clock tells the time in milliseconds */
	public SongToast(final LongSupplier clock) {
		this.clock = clock;
	}

	/** The game starts to play the song in the file at {@code path}. */
	public void onSong(final ISound song, final String path) {
		this.started = song;
		this.file = path;
	}

	/** The name of the song that plays, or {@code null}. */
	private String song() {
		NewerMusic newer = ClientProxy.newerMusic();
		ISound playing = newer.isOn() ? newer.playing() : ((MusicTickerAccessor) this.minecraft.getMusicTicker()).version$playing();
		return playing == null || playing != this.started || this.minecraft.gameSettings.getSoundLevel(SoundCategory.MUSIC) <= 0.0F ? null
				: ClientProxy.newerAssets().songNames().of(this.file);
	}

	/** After everything else, also on top of screens. */
	@SubscribeEvent
	public void onFrame(final TickEvent.RenderTickEvent event) {
		if (event.phase != TickEvent.Phase.END || NewerOption.MUSIC_TOAST.value() != ALSO_WHILE_PLAYING) {
			return;
		}
		String song = this.song();
		if (song == null) {
			return;
		}
		if (this.shown != this.started) {
			this.shown = this.started;
			this.shownSince = this.clock.getAsLong();
		}
		float visiblePart = visiblePart(this.clock.getAsLong() - this.shownSince);
		if (visiblePart > 0.0F && !this.minecraft.gameSettings.hideGUI && !(this.minecraft.currentScreen instanceof GuiIngameMenu)) {
			this.minecraft.entityRenderer.setupOverlayRendering();
			this.draw(song, visiblePart);
		}
	}

	/** How much of the message is to be seen after {@code time} milliseconds. */
	static float visiblePart(final long time) {
		float coming = Math.min(time / (float) SLIDE_TIME, 1.0F);
		float leaving = Math.min(Math.max(time - SLIDE_TIME - STAY_TIME, 0L) / (float) SLIDE_TIME, 1.0F);
		return coming * coming - leaving * leaving;
	}

	@SubscribeEvent
	public void onMenuDrawn(final GuiScreenEvent.DrawScreenEvent.Post event) {
		if (event.gui instanceof GuiIngameMenu && NewerOption.MUSIC_TOAST.value() != NEVER) {
			String song = this.song();
			if (song != null) {
				this.draw(song, 1.0F);
			}
		}
	}

	private void draw(final String song, final float visiblePart) {
		FontRenderer font = this.minecraft.fontRendererObj;
		int width = TEXT_X + font.getStringWidth(song) + PADDING;
		long time = this.clock.getAsLong();
		// Screens with items leave it on.
		GlStateManager.disableLighting();
		GlStateManager.pushMatrix();
		GlStateManager.translate(width * (visiblePart - 1.0F), 0.0F, 0.0F);
		Sprites.drawBox(BACKGROUND, 0, 0, 0, width, HEIGHT, width, BACKGROUND_WIDTH, BACKGROUND_HEIGHT, BACKGROUND_BORDER);
		Sprites.drawFrame(NOTES, PADDING, PADDING, NOTES_SIZE, (int) (time / NOTES_FRAME_TIME % NOTES_FRAMES), NOTES_FRAMES, notesColor(time));
		font.drawStringWithShadow(song, TEXT_X, TEXT_Y, TEXT_COLOR);
		GlStateManager.popMatrix();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	/** The color of the notes after {@code time} milliseconds. */
	static int notesColor(final long time) {
		int index = (int) (time / NOTES_COLOR_TIME % NOTES_COLORS.length);
		int from = NOTES_COLORS[index];
		int to = NOTES_COLORS[(index + 1) % NOTES_COLORS.length];
		float share = time % NOTES_COLOR_TIME / (float) NOTES_COLOR_TIME;
		int color = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			int start = from >> shift & 0xFF;
			color |= start + Math.round(((to >> shift & 0xFF) - start) * share) << shift;
		}
		return color;
	}
}
