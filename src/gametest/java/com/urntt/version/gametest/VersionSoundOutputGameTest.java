package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.sun.jna.Function;
import com.sun.jna.Platform;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.config.ConfigScreenAccess;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.config.VersionConfigScreen;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.client.sound.SoundOutput;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALC11;
import org.lwjgl.openal.ALCcontext;
import org.lwjgl.openal.ALCdevice;
import paulscode.sound.Library;
import paulscode.sound.SoundSystem;

/** Checks where the sounds go: to which device, and with {@link NewerOption#DIRECTIONAL_AUDIO} into which ear. */
final class VersionSoundOutputGameTest implements ClientGameTest {
	/** The only device on a computer without any, where the tests run. */
	private static final String NOWHERE = "No Output";
	private static final String MISSING = "Headphones (2- A Rather Long Name of a USB Headset)";
	private static final String SETTINGS = "ALSOFT_CONF";
	private static final String DRIVERS = "ALSOFT_DRIVERS";
	/** Where the file says how many bits each number has: 16 for whole numbers, 32 for others. */
	private static final int BITS = 34;
	/** How long after one ear the other one hears something from the side, in samples of 44100 Hz. */
	private static final int SHORTEST_DELAY = 15;
	private static final int LONGEST_DELAY = 45;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		try {
			checkDevices(context);
			checkLeftover(context);
			checkSettingsFile(context);
			checkScreen(context);
			if (Platform.isLinux()) {
				checkEars(context);
			}
		} finally {
			context.runOnClient(client -> {
				ClientProxy.config().setSoundDevice(SoundOutput.DEFAULT);
				ClientProxy.config().setOption(NewerOption.DIRECTIONAL_AUDIO, 0);
			});
			waitForSounds(context);
		}
		context.leaveWorld();
	}

	/** Waits until the sounds have started again if something has changed, and returns where they go. */
	private static String waitForSounds(final ClientGameTestContext context) {
		context.waitTicks(3);
		context.waitFor("the sounds", client -> (boolean) Internals.get(HeardSounds.engine(), SoundManager.class, "loaded") && AL.isCreated());
		return context.computeOnClient(client -> device());
	}

	/** LWJGL takes the name of one device for a list of names, and reads past its end. */
	private static String device() {
		long device = (long) Internals.get(AL.getDevice(), ALCdevice.class, "device");
		ByteBuffer names = (ByteBuffer) Internals.call(Internals.method(ALC10.class, "nalcGetString", long.class, int.class), null, device,
				ALC11.ALC_ALL_DEVICES_SPECIFIER);
		return (String) ((List<?>) Internals.call(Internals.method(SoundOutput.class, "split", ByteBuffer.class, Charset.class), null, names,
				StandardCharsets.UTF_8)).get(0);
	}

	private static ALCcontext current(final ClientGameTestContext context) {
		return context.computeOnClient(client -> AL.getContext());
	}

	private static void checkPlays(final ClientGameTestContext context, final String when) {
		ISound sound = PositionedSoundRecord.create(new ResourceLocation("note.harp"));
		context.runOnClient(client -> client.getSoundHandler().playSound(sound));
		context.waitFor("a sound " + when, client -> HeardSounds.source(sound) != null);
	}

	private static void checkDevices(final ClientGameTestContext context) {
		List<String> devices = context.computeOnClient(client -> ClientProxy.soundOutput().devices());
		LOGGER.info("There are the sound devices {}", devices);
		check(devices.equals(Collections.singletonList(NOWHERE)), "there should be a device without output, but there are " + devices);
		ALCcontext first = current(context);
		for (String device : new String[] {NOWHERE, MISSING, SoundOutput.DEFAULT}) {
			context.runOnClient(client -> ClientProxy.config().setSoundDevice(device));
			check(waitForSounds(context).equals(NOWHERE), "the sounds should go to the only device with the chosen device '" + device + "'");
			ALCcontext next = current(context);
			check(next != first, "the sounds should start again after a choice");
			checkPlays(context, "after the choice of '" + device + "'");
			check(current(context) == next, "the sounds should only start again after a choice");
			first = next;
		}
		context.runOnClient(client -> ClientProxy.config().setSoundDevice(MISSING));
		waitForSounds(context);
		first = current(context);
		Settings.configure(context, config -> config.setEnabled(false));
		waitForSounds(context);
		check(current(context) != first, "the sounds should go to the system's device while the mod is off");
		Settings.configure(context, config -> config.setEnabled(true));
		waitForSounds(context);
		context.runOnClient(client -> ClientProxy.config().setSoundDevice(SoundOutput.DEFAULT));
		waitForSounds(context);
	}

	/** After a song could not be read, 1.8.9 fails to close the device, and would stay silent until the next start. */
	private static void checkLeftover(final ClientGameTestContext context) {
		ALCcontext first = current(context);
		context.runOnClient(client -> {
			Object system = Internals.get(HeardSounds.engine(), SoundManager.class, "sndSystem");
			Library library = (Library) Internals.get(system, SoundSystem.class, "soundLibrary");
			((List<?>) Internals.get(library, Library.class, "streamingChannels")).add(0, null);
			HeardSounds.engine().unloadSoundSystem();
			check(AL.isCreated() && AL.getContext() == first, "1.8.9 should not have closed the device");
			HeardSounds.engine().reloadSoundSystem();
		});
		check(waitForSounds(context).equals(NOWHERE) && current(context) != first, "the sounds should start again");
		checkPlays(context, "after the device was left open");
	}

	private static String variable(final String name) {
		return Platform.isWindows() ? System.getenv(name) : (String) Function.getFunction("c", "getenv").invoke(String.class, new Object[] {name});
	}

	private static void setVariable(final String name, final String value) {
		Internals.call(Internals.method(SoundOutput.class, "setVariable", String.class, String.class), null, name, value);
	}

	private static void checkSettingsFile(final ClientGameTestContext context) {
		String usual = variable(SETTINGS);
		ALCcontext first = current(context);
		context.runOnClient(client -> ClientProxy.config().setOption(NewerOption.DIRECTIONAL_AUDIO, 1));
		waitForSounds(context);
		check(current(context) != first, "the sounds should start again with directional audio");
		checkPlays(context, "with directional audio");
		context.runOnClient(client -> {
			String file = variable(SETTINGS);
			check(file != null, "OpenAL Soft should be told its settings");
			try {
				String settings = new String(Files.readAllBytes(client.mcDataDir.toPath().resolve(file)), StandardCharsets.UTF_8);
				LOGGER.info("OpenAL Soft reads {}: {}", file, settings.replace("\n", " "));
				check(settings.contains("\nhrtf = true\n"), "OpenAL Soft should mix for headphones");
			} catch (IOException e) {
				throw new AssertionError(e);
			}
		});
		context.runOnClient(client -> ClientProxy.config().setOption(NewerOption.DIRECTIONAL_AUDIO, 0));
		waitForSounds(context);
		String after = context.computeOnClient(client -> variable(SETTINGS));
		check(usual == null ? after == null : usual.equals(after), "OpenAL Soft should have its own settings again, but reads " + after);
	}

	private static void checkScreen(final ClientGameTestContext context) {
		context.runOnClient(client -> ClientProxy.config().setSoundDevice(MISSING));
		waitForSounds(context);
		context.setScreen(() -> new VersionConfigScreen(null));
		context.runOnClient(client -> ConfigScreenAccess.scrollTo((VersionConfigScreen) client.currentScreen, SettingKeys.SOUND_DEVICE));
		context.waitForFrames(2);
		context.tryTakeScreenshot("version-sound-device");
		String[] labels = {"Sound Device: " + MISSING.substring(0, 20), "Sound Device: Chosen by the System", "Sound Device: " + NOWHERE};
		String[] chosen = {MISSING, SoundOutput.DEFAULT, NOWHERE};
		for (int i = 0; i < labels.length; i++) {
			String label = labels[i];
			String device = chosen[i];
			context.runOnClient(client -> {
				VersionConfigScreen screen = (VersionConfigScreen) client.currentScreen;
				GuiButton button = ConfigScreenAccess.buttons(screen).get(SettingKeys.SOUND_DEVICE);
				LOGGER.info("The button for the sound device says {}", button.displayString);
				check(button.displayString.startsWith(label) && ClientProxy.config().soundDevice().equals(device), "the button should say " + label
						+ ", but says " + button.displayString + " for " + ClientProxy.config().soundDevice());
				check(client.fontRendererObj.getStringWidth(button.displayString) < button.width, "the button should have room for its text");
				boolean isShort = !button.displayString.endsWith("...");
				check(ConfigScreenAccess.tooltipLines(screen, SettingKeys.SOUND_DEVICE).get(0).startsWith("Headphones") == !isShort, "the tooltip should have the whole name");
				ConfigScreenAccess.click(screen, SettingKeys.SOUND_DEVICE);
			});
			waitForSounds(context);
		}
		context.setScreen(() -> null);
		context.runOnClient(client -> ClientProxy.config().setSoundDevice(SoundOutput.DEFAULT));
		waitForSounds(context);
	}

	/** Lets OpenAL Soft write a file instead of using a device, and looks at what each ear would hear. */
	private static void checkEars(final ClientGameTestContext context) {
		String home = variable("HOME");
		String drivers = variable(DRIVERS);
		try {
			Path directory = Files.createTempDirectory("version-sound");
			for (boolean isDirectional : new boolean[] {false, true}) {
				Path recording = directory.resolve(isDirectional ? "directional.wav" : "usual.wav");
				Files.write(directory.resolve(".alsoftrc"), ("[general]\ndrivers = wave\n[wave]\nfile = " + recording + "\n").getBytes(StandardCharsets.UTF_8));
				context.runOnClient(client -> {
					setVariable("HOME", directory.toString());
					setVariable(DRIVERS, null);
					client.thePlayer.rotationYaw = 0.0F;
					client.thePlayer.rotationPitch = 0.0F;
					ClientProxy.config().setOption(NewerOption.DIRECTIONAL_AUDIO, isDirectional ? 1 : 0);
				});
				waitForSounds(context);
				if (!isDirectional) {
					// The option is what it was, so the sounds did not start again yet.
					context.runOnClient(client -> HeardSounds.engine().reloadSoundSystem());
				}
				waitForSounds(context);
				// Someone who looks to the south has the west on the right.
				context.runOnClient(client -> client.getSoundHandler().playSound(new PositionedSoundRecord(new ResourceLocation("note.harp"), 1.0F, 1.0F,
						(float) client.thePlayer.posX - 3.0F, (float) client.thePlayer.posY + client.thePlayer.getEyeHeight(), (float) client.thePlayer.posZ)));
				context.waitTicks(30);
				context.runOnClient(client -> {
					setVariable("HOME", home);
					setVariable(DRIVERS, drivers);
					HeardSounds.engine().reloadSoundSystem();
				});
				waitForSounds(context);
				checkEars(isDirectional, Files.readAllBytes(recording));
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		} finally {
			context.runOnClient(client -> {
				setVariable("HOME", home);
				setVariable(DRIVERS, drivers);
			});
		}
	}

	private static void checkEars(final boolean isDirectional, final byte[] file) {
		ByteBuffer bytes = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
		int start = new String(file, 0, 200, StandardCharsets.ISO_8859_1).indexOf("data") + 8;
		int sampleBytes = bytes.getShort(BITS) / 8;
		int samples = (file.length - start) / sampleBytes / 2;
		double[][] ears = new double[2][samples];
		double[] loudness = new double[2];
		for (int i = 0; i < samples; i++) {
			for (int ear = 0; ear < 2; ear++) {
				int place = start + (i * 2 + ear) * sampleBytes;
				ears[ear][i] = sampleBytes == 2 ? bytes.getShort(place) : bytes.getFloat(place) * Short.MAX_VALUE;
				loudness[ear] = Math.max(loudness[ear], Math.abs(ears[ear][i]));
			}
		}
		int delay = delay(ears[1], ears[0]);
		LOGGER.info("With directional audio {}, a sound on the right is {} loud in the left ear and {} in the right one, {} samples later", isDirectional,
				loudness[0], loudness[1], delay);
		check(loudness[1] > 500.0, "the right ear should hear a sound on the right, but it is only " + loudness[1] + " loud");
		if (isDirectional) {
			check(loudness[0] > loudness[1] * 0.1 && loudness[0] < loudness[1] * 0.8 && delay >= SHORTEST_DELAY && delay <= LONGEST_DELAY,
					"the left ear should hear it later and less, but " + delay + " samples later and " + Arrays.toString(loudness) + " loud");
		} else {
			check(loudness[0] < loudness[1] * 0.02, "without the option, the left ear should not hear it, but it is " + loudness[0] + " loud there");
		}
	}

	/** By how many samples the two are the most alike. */
	private static int delay(final double[] first, final double[] second) {
		int best = 0;
		double most = 0.0;
		for (int delay = 0; delay < 100; delay++) {
			double alike = 0.0;
			for (int i = 0; i + delay < first.length; i++) {
				alike += first[i] * second[i + delay];
			}
			if (Math.abs(alike) > most) {
				most = Math.abs(alike);
				best = delay;
			}
		}
		return best;
	}
}
