package com.urntt.version.client.sound;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.urntt.version.VersionMod;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.option.TextBackground;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * {@link NewerOption#SUBTITLES}: the names of the sounds around the player in the bottom right corner, with an arrow to
 * those that are not in front, as in 26.4.1 ({@code SubtitleOverlay}). 1.8.9's sounds have no names, so the mod brings its
 * own. Other mods can name theirs with a translation, for example {@code subtitles.mod_id.item.shield.block} for the sound
 * {@code mod_id:item.shield.block}.
 */
public final class Subtitles {
	public static final String KEY_PREFIX = "subtitles.version.";
	private static final String OTHER_KEY_PREFIX = "subtitles.";
	/** What hitting a block is called, which 1.8.9 has no sound of its own for. */
	public static final String HIT = "block.hit";
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);
	private static final String FILE = "/assets/version/subtitles.json";
	private static final String STEP_PREFIX = "step.";
	/** Hitting a block plays the sound of its steps at half the pitch, which is 1 or 1.5 for steps. */
	private static final float HIGHEST_HIT_PITCH = 0.9F;
	/** How far a sound is heard that is not louder than usual. */
	private static final float RANGE = 16.0F;
	private static final long DISPLAY_MILLIS = 3_000L;
	private static final long LOOPING_BRIGHT_MILLIS = 500L;
	private static final float BRIGHT = 255.0F;
	private static final float DARK = 75.0F;
	private static final double IN_VIEW = 0.5;
	private static final int BOTTOM = 35;
	private static final int ROW_HEIGHT = 10;
	private static final int HALF_TEXT_HEIGHT = 4;
	private static final int BACKGROUND = 0xCC000000;

	private final Minecraft minecraft = Minecraft.getMinecraft();
	/** What 1.8.9's sounds are called, and the newer ones that take the place of none. */
	private final Map<String, String> names = names();
	/** In the order in which they were first heard. */
	private final List<Subtitle> subtitles = new ArrayList<>();

	/** The name of each sound that has one, without the prefix of its translation key. */
	public static Map<String, String> names() {
		try (Reader reader = new InputStreamReader(Subtitles.class.getResourceAsStream(FILE), StandardCharsets.UTF_8)) {
			return new Gson().fromJson(reader, new TypeToken<Map<String, String>>() {
			}.getType());
		} catch (IOException | JsonParseException e) {
			LOGGER.error("Could not read the names of the sounds", e);
			return Collections.emptyMap();
		}
	}

	/** The translation key of the name of {@code sound}, or {@code null} if it has none. */
	private String key(final ISound sound) {
		String event = sound.getSoundLocation().getResourcePath();
		if (event.startsWith(STEP_PREFIX) && sound.getPitch() < HIGHEST_HIT_PITCH) {
			return KEY_PREFIX + HIT;
		}
		String name = this.names.get(event);
		if (name != null) {
			return KEY_PREFIX + name;
		}
		String key = OTHER_KEY_PREFIX + sound.getSoundLocation().getResourceDomain() + '.' + event;
		return I18n.format(key).equals(key) ? null : key;
	}

	/** The game is about to play {@code sound}, however loud. */
	public void onSound(final ISound sound) {
		if (!NewerOption.SUBTITLES.isOn()) {
			this.subtitles.clear();
			return;
		}
		String key = this.key(sound);
		if (key == null) {
			return;
		}
		Vec3 position = new Vec3(sound.getXPosF(), sound.getYPosF(), sound.getZPosF());
		for (Subtitle subtitle : this.subtitles) {
			if (subtitle.key.equals(key)) {
				subtitle.refresh(position);
				return;
			}
		}
		float range = sound.getAttenuationType() == ISound.AttenuationType.NONE
				? Float.POSITIVE_INFINITY : Math.max(sound.getVolume(), 1.0F) * RANGE;
		this.subtitles.add(new Subtitle(key, range, position, sound.canRepeat() && sound.getRepeatDelay() == 0));
	}

	@SubscribeEvent
	public void onOverlayDrawn(final RenderGameOverlayEvent.Post event) {
		if (event.type == RenderGameOverlayEvent.ElementType.ALL && NewerOption.SUBTITLES.isOn() && !this.subtitles.isEmpty()) {
			this.draw(event.resolution, event.partialTicks);
		}
	}

	private void draw(final ScaledResolution screen, final float partialTicks) {
		Entity listener = this.minecraft.thePlayer;
		Vec3 ears = listener.getPositionEyes(partialTicks);
		Vec3 forwards = listener.getLook(partialTicks);
		// Level, whatever the pitch.
		Vec3 right = forwards.crossProduct(new Vec3(0.0, 1.0, 0.0));
		List<Subtitle> audible = new ArrayList<>();
		FontRenderer font = this.minecraft.fontRendererObj;
		int width = 0;
		for (Subtitle subtitle : this.subtitles) {
			subtitle.forgetOld();
			if (subtitle.isAudibleFrom(ears)) {
				audible.add(subtitle);
				width = Math.max(width, font.getStringWidth(subtitle.text()));
			}
		}
		width += font.getStringWidth("< > ");
		int halfWidth = width / 2;
		int x = screen.getScaledWidth() - halfWidth - 2;
		int y = screen.getScaledHeight() - BOTTOM;
		for (Subtitle subtitle : audible) {
			Occurrence last = subtitle.lastNear(ears);
			Vec3 direction = last.position.subtract(ears).normalize();
			int brightness = subtitle.brightness(last);
			int color = brightness << 16 | brightness << 8 | brightness;
			Gui.drawRect(x - halfWidth - 1, y - HALF_TEXT_HEIGHT - 1, x + halfWidth + 1, y + HALF_TEXT_HEIGHT + 1,
					TextBackground.of(BACKGROUND));
			GlStateManager.enableBlend();
			if (forwards.dotProduct(direction) <= IN_VIEW) {
				double rightness = right.dotProduct(direction);
				if (rightness > 0.0) {
					font.drawStringWithShadow(">", x + halfWidth - font.getStringWidth(">"), y - HALF_TEXT_HEIGHT, color);
				} else if (rightness < 0.0) {
					font.drawStringWithShadow("<", x - halfWidth, y - HALF_TEXT_HEIGHT, color);
				}
			}
			String text = subtitle.text();
			font.drawStringWithShadow(text, x - font.getStringWidth(text) / 2, y - HALF_TEXT_HEIGHT, color);
			y -= ROW_HEIGHT;
		}
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	/** Where and when a sound was heard. */
	private static final class Occurrence {
		private final Vec3 position;
		private final long time = Minecraft.getSystemTime();

		private Occurrence(final Vec3 position) {
			this.position = position;
		}
	}

	/** A kind of sound that was heard lately, perhaps in several places. */
	private static final class Subtitle {
		private final String key;
		private final float range;
		private final boolean isLooping;
		private final List<Occurrence> occurrences = new ArrayList<>();

		private Subtitle(final String key, final float range, final Vec3 position, final boolean isLooping) {
			this.key = key;
			this.range = range;
			this.isLooping = isLooping;
			this.occurrences.add(new Occurrence(position));
		}

		private String text() {
			return I18n.format(this.key);
		}

		private void refresh(final Vec3 position) {
			this.occurrences.removeIf(occurrence -> occurrence.position.squareDistanceTo(position) == 0.0);
			this.occurrences.add(new Occurrence(position));
		}

		private void forgetOld() {
			long now = Minecraft.getSystemTime();
			this.occurrences.removeIf(occurrence -> now - occurrence.time > DISPLAY_MILLIS);
		}

		private boolean isAudibleFrom(final Vec3 ears) {
			return this.lastNear(ears) != null;
		}

		/** The last place near enough, or the farther one of two that sounded at once. */
		private Occurrence lastNear(final Vec3 ears) {
			Occurrence last = null;
			for (Occurrence occurrence : this.occurrences) {
				double distance = occurrence.position.distanceTo(ears);
				if (distance < this.range && (last == null || occurrence.time > last.time
						|| occurrence.time == last.time && distance > last.position.distanceTo(ears))) {
					last = occurrence;
				}
			}
			return last;
		}

		/** Fades until the sound is forgotten. */
		private int brightness(final Occurrence occurrence) {
			long brightMillis = this.isLooping ? LOOPING_BRIGHT_MILLIS : 0L;
			float faded = Math.max(0L, Minecraft.getSystemTime() - occurrence.time - brightMillis) / (float) (DISPLAY_MILLIS - brightMillis);
			return MathHelper.floor_float(BRIGHT + (DARK - BRIGHT) * Math.min(faded, 1.0F));
		}
	}
}
