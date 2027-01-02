package com.urntt.version.gametest;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.client.assets.MinecraftAccessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLConstructionEvent;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Development-only mod, loaded by the {@code runClientGameTest} Gradle task, that runs the client game tests once
 * the first screen opens, normally the title screen, and then quits the game with exit code 0 on success and 1 on failure.
 */
@Mod(modid = "version_gametest", name = "version client game tests", version = "test", clientSideOnly = true,
		acceptableRemoteVersions = "*")
public final class VersionGameTestMod {
	/** Names the classes of the tests to run, separated by commas, or one of several equal parts, such as {@code 1/2}; without it, all of them run. */
	private static final String SELECTION_PROPERTY = "version.gametests";
	private static final Pattern PART = Pattern.compile("([1-9]\\d*)/([1-9]\\d*)");
	private static final List<ClientGameTest> TESTS = Arrays.asList(new VersionOneConfigGameTest(),
			new VersionClientGameTest(), new VersionAssetsGameTest(), new VersionTexturesGameTest(), new VersionMovementGameTest(), new VersionCollisionGameTest(),
			new VersionSprintGameTest(), new VersionFluidGameTest(), new VersionTouchedBlocksGameTest(),
			new VersionPoseGameTest(), new VersionPoseLooksGameTest(), new VersionCameraGameTest(), new VersionWaterFogGameTest(), new VersionFogGameTest(), new VersionVoidGameTest(), new VersionSkyGameTest(), new VersionLooksGameTest(),
			new VersionAimGameTest(), new VersionEntitiesGameTest(),
			new VersionServerRulesGameTest(), new VersionBlocksGameTest(), new VersionShapesGameTest(), new VersionBlockBoxesGameTest(),
			new VersionBlockEntitiesGameTest(), new VersionCombatGameTest(),
			new VersionDamageGameTest(), new VersionKnockbackGameTest(), new VersionCooldownGameTest(), new VersionSurvivalGameTest(), new VersionProjectilesGameTest(), new VersionMobsGameTest(), new VersionLightGameTest(),
			new VersionSoundsGameTest(), new VersionNewerSoundsGameTest(), new VersionMoreSoundsGameTest(), new VersionMoreMobSoundsGameTest(), new VersionMusicGameTest(), new VersionNamesGameTest(),
			new VersionHudGameTest(), new VersionHudTextsGameTest(), new VersionInterfaceGameTest(), new VersionHeldItemsGameTest(), new VersionItemUsesGameTest(),
			new VersionItemLooksGameTest(), new VersionHandsGameTest(), new VersionOffhandUsesGameTest(), new VersionOptionsGameTest(), new VersionViewOptionsGameTest(), new VersionChatOptionsGameTest(), new VersionSoundOptionsGameTest(), new VersionSoundOutputGameTest(), new VersionWorldOptionsGameTest(), new VersionMenuOptionsGameTest(), new VersionToolsGameTest(), new VersionKeysGameTest(), new VersionNewerRulesGameTest(), new VersionPlacingGameTest(), new VersionWaterloggingGameTest(), new VersionBubbleColumnsGameTest(), new VersionCommandsGameTest(), new VersionExecuteGameTest(), new VersionNewerCommandsGameTest(), new VersionEnchantmentsGameTest(), new VersionPotionsGameTest(), new VersionEffectsGameTest(),
			new VersionRecipeBookGameTest(), new VersionNewRecipesGameTest(), new VersionAdvancementsGameTest(), new VersionTriggersGameTest(), new VersionScreensGameTest(), new VersionCreativeGameTest(), new VersionLocatorGameTest(), new VersionRowingGameTest(), new VersionBoatsGameTest(), new VersionOtherEquipmentGameTest(),
			new VersionWorldRulesGameTest(),
			new VersionAngerGameTest(), new VersionLimitedCraftingGameTest(), new VersionSpectatorChunksGameTest(),
			new VersionPlayerRulesGameTest(), new VersionMobRulesGameTest(), new VersionEverythingGameTest(), new VersionServerGameTest(),
			new VersionViaForgeGameTest());
	/** Upper bound for the whole run, so a hanging test cannot block CI. */
	private static final long RUN_TIMEOUT_MINUTES = 40;
	/** Time allowed for a normal shutdown before the process is halted. */
	private static final long SHUTDOWN_TIMEOUT_SECONDS = 60;

	private final AtomicBoolean started = new AtomicBoolean();

	@Mod.EventHandler
	public void construct(final FMLConstructionEvent event) {
		LogWatch.begin();
		((MinecraftAccessor) Minecraft.getMinecraft()).version$defaultResourcePacks().add(0, new OtherPack());
	}

	@Mod.EventHandler
	public void init(final FMLInitializationEvent event) {
		StartQuestion.prepare();
		MinecraftForge.EVENT_BUS.register(this);
	}

	@SubscribeEvent
	public void onGuiOpen(final GuiOpenEvent event) {
		if (event.gui != null && this.started.compareAndSet(false, true)) {
			ClientGameTestContext context = new ClientGameTestContext();
			MinecraftForge.EVENT_BUS.register(context);
			startDaemon("version game test watchdog", () -> {
				sleep(TimeUnit.MINUTES.toMillis(RUN_TIMEOUT_MINUTES));
				ClientGameTestContext.LOGGER.error("Client game tests timed out after {} minutes", RUN_TIMEOUT_MINUTES);
				FMLCommonHandler.instance().exitJava(1, true);
			});
			startDaemon("version game test", () -> run(context));
		}
	}

	private static void run(final ClientGameTestContext context) {
		int exitCode;
		try {
			// Xvfb windows may never get focus; keep the game from pausing itself.
			context.runOnClient(client -> client.gameSettings.pauseOnLostFocus = false);
			StartQuestion.check(context);
			LogWatch.checkProblems();
			for (ClientGameTest test : selectedTests()) {
				String name = test.getClass().getSimpleName();
				ClientGameTestContext.LOGGER.info("Running {}", name);
				test.run(context);
				resetSettings(context);
				LogWatch.checkProblems();
				ClientGameTestContext.LOGGER.info("{} passed", name);
			}
			ClientGameTestContext.LOGGER.info("All client game tests passed");
			exitCode = 0;
		} catch (Throwable e) {
			ClientGameTestContext.LOGGER.error("Client game test failed", e);
			context.tryTakeScreenshot("version-failure");
			exitCode = 1;
		}
		final int code = exitCode;
		startDaemon("version game test shutdown watchdog", () -> {
			sleep(TimeUnit.SECONDS.toMillis(SHUTDOWN_TIMEOUT_SECONDS));
			FMLCommonHandler.instance().exitJava(code, true);
		});
		context.release();
		FMLCommonHandler.instance().exitJava(code, false);
	}

	/** What a test has chosen should not change what the next one measures. */
	private static void resetSettings(final ClientGameTestContext context) {
		Settings.configure(context, config -> Features.ALL.stream()
				.filter(feature -> config.effective().choices().get(feature) != GameVersion.VANILLA)
				.forEach(feature -> config.setVersion(feature, GameVersion.VANILLA)));
	}

	private static List<ClientGameTest> selectedTests() {
		String selection = System.getProperty(SELECTION_PROPERTY);
		if (selection == null) {
			return TESTS;
		}
		List<ClientGameTest> selected = new ArrayList<>();
		Matcher part = PART.matcher(selection);
		if (part.matches()) {
			for (int test = Integer.parseInt(part.group(1)) - 1; test < TESTS.size(); test += Integer.parseInt(part.group(2))) {
				selected.add(TESTS.get(test));
			}
			return selected;
		}
		for (String name : selection.split(",")) {
			int before = selected.size();
			for (ClientGameTest test : TESTS) {
				if (test.getClass().getSimpleName().equals(name)) {
					selected.add(test);
				}
			}
			ClientGameTestContext.check(selected.size() > before, "there is no test named " + name);
		}
		return selected;
	}

	private static void startDaemon(final String name, final Runnable task) {
		Thread thread = new Thread(task, name);
		thread.setDaemon(true);
		thread.start();
	}

	private static void sleep(final long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}
