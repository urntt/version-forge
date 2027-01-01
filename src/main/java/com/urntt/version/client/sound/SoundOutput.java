package com.urntt.version.client.sound;

import com.sun.jna.Function;
import com.sun.jna.Platform;
import com.sun.jna.WString;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.mixin.client.sound.PlayingSoundsAccessor;
import com.urntt.version.mixin.client.sound.SoundManagerAccessor;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundManager;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.BufferUtils;
import org.lwjgl.LWJGLException;
import org.lwjgl.MemoryUtil;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALC11;
import org.lwjgl.openal.ALCcontext;
import org.lwjgl.openal.ALCdevice;
import org.lwjgl.openal.EFX10;

/**
 * Where the sounds go and, with {@link NewerOption#DIRECTIONAL_AUDIO}, whether they are mixed for headphones, so that one
 * hears where each comes from. The game starts its sounds again when either changes, like 26.4.1's.
 *
 * <p>1.8.9 always takes the system's device, and its OpenAL Soft 1.15 mixes for headphones only if a file says so.
 */
public final class SoundOutput {
	/** The device that the system chooses. */
	public static final String DEFAULT = "";

	private static final Logger LOGGER = LogManager.getLogger();
	/** Names the file with the settings of OpenAL Soft. */
	private static final String SETTINGS_VARIABLE = "ALSOFT_CONF";
	/** What LWJGL asks for when nobody says otherwise. */
	private static final int FREQUENCY = 44100;
	private static final int REFRESH = 60;

	private final Path settings;
	/** What the sounds were last started with, or {@code null} until they are. The thread that starts them sets it. */
	private volatile Choice current;
	private boolean isSettingsVariableSet;

	/** @param settings where to put the file with the settings of OpenAL Soft */
	public SoundOutput(final Path settings) {
		this.settings = settings;
	}

	private static Choice wanted() {
		return ClientProxy.controller().isEnabled()
				? new Choice(ClientProxy.config().soundDevice(), NewerOption.DIRECTIONAL_AUDIO.isOn())
				: new Choice(DEFAULT, false);
	}

	/** Starts the sounds again if the player has chosen something else. */
	@SubscribeEvent
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.END && this.isRunning() && !wanted().equals(this.current)) {
			this.current = null;
			sounds().reloadSoundSystem();
		}
	}

	private static SoundManager sounds() {
		return ((SoundManagerAccessor) Minecraft.getMinecraft().getSoundHandler()).version$sounds();
	}

	/** Whether the sounds have started. While they do, nothing else may ask for devices. */
	private boolean isRunning() {
		return this.current != null && ((PlayingSoundsAccessor) sounds()).version$isLoaded();
	}

	/** Opens the chosen device, or else the system's. The game's sounds call this on their own thread when they start. */
	public void open() throws LWJGLException {
		if (AL.isCreated()) {
			// A song that began while the game loaded its resources again can keep 1.8.9 from closing the device, and there can only be one.
			AL.destroy();
		}
		Choice choice = wanted();
		this.current = choice;
		this.mixForHeadphones(choice.isDirectional);
		if (choice.device.equals(DEFAULT) || !open(choice.device)) {
			AL.create();
		}
	}

	/** The names of the devices that there are right now. */
	public List<String> devices() {
		if (!this.isRunning() || !AL.isCreated()) {
			return Collections.emptyList();
		}
		try {
			Method getString = ALC10.class.getDeclaredMethod("nalcGetString", long.class, int.class);
			getString.setAccessible(true);
			boolean hasAll = ALC10.alcIsExtensionPresent(null, "ALC_ENUMERATE_ALL_EXT");
			ByteBuffer names = (ByteBuffer) getString.invoke(null, 0L, hasAll ? ALC11.ALC_ALL_DEVICES_SPECIFIER : ALC10.ALC_DEVICE_SPECIFIER);
			return names == null ? Collections.emptyList() : split(names, systemCharset());
		} catch (ReflectiveOperationException | RuntimeException e) {
			LOGGER.warn("Could not ask for the sound devices", e);
			return Collections.emptyList();
		}
	}

	/** The names in {@code names}, each of which ends with a zero. */
	static List<String> split(final ByteBuffer names, final Charset charset) {
		byte[] bytes = new byte[names.remaining()];
		names.duplicate().get(bytes);
		List<String> split = new ArrayList<>();
		int start = 0;
		for (int index = 0; index <= bytes.length; index++) {
			if (index == bytes.length || bytes[index] == 0) {
				if (index > start) {
					split.add(new String(bytes, start, index - start, charset));
				}
				start = index + 1;
			}
		}
		return split;
	}

	/** What OpenAL Soft writes names in: the code page of Windows, for which LWJGL wrongly takes UTF-8. */
	private static Charset systemCharset() {
		try {
			return Charset.forName(System.getProperty("sun.jnu.encoding", Charset.defaultCharset().name()));
		} catch (IllegalArgumentException e) {
			return Charset.defaultCharset();
		}
	}

	/**
	 * Does what {@code AL.create} does for the device with {@code name}, which LWJGL would write in UTF-8.
	 *
	 * @return whether there is such a device
	 */
	private static boolean open(final String name) {
		try {
			AL.create(null, FREQUENCY, REFRESH, false, false);
			byte[] bytes = name.getBytes(systemCharset());
			ByteBuffer written = BufferUtils.createByteBuffer(bytes.length + 1);
			written.put(bytes).put((byte) 0).flip();
			Method openDevice = ALC10.class.getDeclaredMethod("nalcOpenDevice", long.class);
			openDevice.setAccessible(true);
			long handle = (Long) openDevice.invoke(null, MemoryUtil.getAddress(written));
			if (handle == 0L) {
				LOGGER.warn("There is no sound device {}, so the sounds go to the system's", name);
				AL.destroy();
				return false;
			}
			ALCdevice device = register(handle);
			set("device", device);
			Method attributes = ALCcontext.class.getDeclaredMethod("createAttributeList", int.class, int.class, int.class);
			attributes.setAccessible(true);
			ALCcontext context = ALC10.alcCreateContext(device, (IntBuffer) attributes.invoke(null, FREQUENCY, REFRESH, 0));
			set("context", context);
			ALC10.alcMakeContextCurrent(context);
			if (ALC10.alcIsExtensionPresent(device, "ALC_EXT_EFX")) {
				// LWJGL only looks for the effects, which other mods use, if it opens the device itself.
				Method effects = EFX10.class.getDeclaredMethod("initNativeStubs");
				effects.setAccessible(true);
				effects.invoke(null);
			}
			return true;
		} catch (ReflectiveOperationException | LWJGLException | RuntimeException e) {
			LOGGER.warn("Could not open the sound device {}", name, e);
			AL.destroy();
			return false;
		}
	}

	private static ALCdevice register(final long handle) throws ReflectiveOperationException {
		Constructor<ALCdevice> constructor = ALCdevice.class.getDeclaredConstructor(long.class);
		constructor.setAccessible(true);
		ALCdevice device = constructor.newInstance(handle);
		Field devices = ALC10.class.getDeclaredField("devices");
		devices.setAccessible(true);
		@SuppressWarnings("unchecked")
		Map<Long, ALCdevice> known = (Map<Long, ALCdevice>) devices.get(null);
		known.put(handle, device);
		return device;
	}

	private static void set(final String field, final Object value) throws ReflectiveOperationException {
		Field target = AL.class.getDeclaredField(field);
		target.setAccessible(true);
		target.set(null, value);
	}

	/** Tells OpenAL Soft, which reads its settings again whenever it starts, how to mix. */
	private void mixForHeadphones(final boolean isDirectional) {
		if (!isDirectional && !this.isSettingsVariableSet) {
			return;
		}
		try {
			if (isDirectional) {
				Files.createDirectories(this.settings.toAbsolutePath().getParent());
				Files.write(this.settings, headphoneSettings(Platform.isWindows()).getBytes(StandardCharsets.US_ASCII));
			}
			setVariable(SETTINGS_VARIABLE, isDirectional ? shortest(this.settings) : System.getenv(SETTINGS_VARIABLE));
			this.isSettingsVariableSet = isDirectional;
		} catch (IOException | RuntimeException | LinkageError e) {
			LOGGER.warn("Could not mix the sounds for headphones", e);
		}
	}

	/** OpenAL Soft only has the measurements for 44100 Hz in stereo, which of Windows' two ways only DirectSound always offers. */
	static String headphoneSettings(final boolean isWindows) {
		return "[general]\nhrtf = true\nchannels = stereo\n" + (isWindows ? "drivers = dsound,\n" : "");
	}

	/** The path as seen from the game's directory if it is in there, as OpenAL Soft cannot open all others. */
	private static String shortest(final Path path) {
		Path absolute = path.toAbsolutePath().normalize();
		Path here = Paths.get("").toAbsolutePath().normalize();
		return (absolute.startsWith(here) ? here.relativize(absolute) : absolute).toString();
	}

	/** Changes a variable of the process, which Java itself cannot. */
	private static void setVariable(final String name, final String value) {
		if (Platform.isWindows()) {
			Function.getFunction("kernel32", "SetEnvironmentVariableW", Function.ALT_CONVENTION)
					.invokeInt(new Object[]{new WString(name), value == null ? null : new WString(value)});
		} else if (value == null) {
			Function.getFunction("c", "unsetenv").invokeInt(new Object[]{name});
		} else {
			Function.getFunction("c", "setenv").invokeInt(new Object[]{name, value, 1});
		}
	}

	private static final class Choice {
		private final String device;
		private final boolean isDirectional;

		private Choice(final String device, final boolean isDirectional) {
			this.device = device;
			this.isDirectional = isDirectional;
		}

		@Override
		public boolean equals(final Object other) {
			return other instanceof Choice && ((Choice) other).device.equals(this.device)
					&& ((Choice) other).isDirectional == this.isDirectional;
		}

		@Override
		public int hashCode() {
			return Objects.hash(this.device, this.isDirectional);
		}
	}
}
