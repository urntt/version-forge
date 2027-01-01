package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.hud.SavingIndicator;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** What the game writes around the screen: the name of the item in the hand, messages above the hotbar, and that it saves the world. */
final class VersionHudTextsGameTest implements ClientGameTest {
	private static final String SAVING = "Saving world";
	private static final int NAME_TICKS = 40;
	private static final int BRIGHT = 200;
	private static final int CHANNELS = 4;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		checkItemNames(context);
		checkMessages(context);
		checkSaving(context);
		context.leaveWorld();
	}

	private static void checkItemNames(final ClientGameTestContext context) {
		ItemStack sword = new ItemStack(Items.iron_sword);
		sword.addEnchantment(Enchantment.sharpness, 1);
		ItemStack named = book().setStackDisplayName("Mine");
		ItemStack colored = book().setStackDisplayName("\u00a7cRed");
		// Rarities that came later do not count here.
		checkItemName(context, new ItemStack(Items.stick), "Stick", "\u00a7fStick");
		checkItemName(context, book(), "Enchanted Book", "\u00a7eEnchanted Book");
		checkItemName(context, sword, "Iron Sword", "\u00a7bIron Sword");
		checkItemName(context, named, "\u00a7oMine", "\u00a7e\u00a7oMine");
		checkItemName(context, colored, "\u00a7o\u00a7cRed", "\u00a7e\u00a7o\u00a7cRed");
		checkItemName(context, new ItemStack(Blocks.dragon_egg), "Dragon Egg", "\u00a7fDragon Egg");
	}

	private static ItemStack book() {
		return Items.enchanted_book.getEnchantedItemStack(new EnchantmentData(Enchantment.sharpness, 1));
	}

	private static void checkItemName(final ClientGameTestContext context, final ItemStack stack, final String older, final String current) {
		for (GameVersion version : new GameVersion[] {GameVersion.V1_8_9, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.ITEM_NAME_COLOR, version);
			String expected = version == GameVersion.V1_8_9 ? older : current;
			List<DrawnTexts.DrawnText> texts = context.computeOnClient(client -> {
				Internals.set(client.ingameGUI, GuiIngame.class, "remainingHighlightTicks", NAME_TICKS);
				Internals.set(client.ingameGUI, GuiIngame.class, "highlightingItemStack", stack);
				Method draw = Internals.method(GuiIngameForge.class, "renderToolHightlight", ScaledResolution.class);
				return DrawnTexts.of(() -> Internals.call(draw, client.ingameGUI, new ScaledResolution(client)));
			});
			String found = texts.stream().map(text -> text.formatted + (text.hasShadow ? "" : " without a shadow")).collect(Collectors.joining(", "));
			LOGGER.info("The name of {} is written as {} in {}", stack, found, version.id());
			check(found.equals(expected) && texts.get(0).color == 0xFFFFFF, "the name of " + stack + " should be written as " + expected + " in " + version.id()
					+ ", was " + found);
		}
		Settings.choose(context, Features.ITEM_NAME_COLOR, GameVersion.VANILLA);
	}

	private static void checkMessages(final ClientGameTestContext context) {
		for (GameVersion version : new GameVersion[] {GameVersion.V1_8_9, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.ACTION_BAR_SHADOW, version);
			String found = context.computeOnClient(client -> {
				client.ingameGUI.setRecordPlaying("A message", false);
				Method draw = Internals.method(GuiIngameForge.class, "renderRecordOverlay", int.class, int.class, float.class);
				String text = DrawnTexts.of(() -> Internals.call(draw, client.ingameGUI, 400, 240, 0.0F)).stream()
						.map(drawn -> drawn + (drawn.hasShadow ? " with a shadow" : "")).collect(Collectors.joining(", "));
				client.ingameGUI.setRecordPlaying("", false);
				return text;
			});
			int half = context.computeOnClient(client -> client.fontRendererObj.getStringWidth("A message")) / 2;
			String expected = "A message at -" + half + ", -4 in ffffff" + (version == GameVersion.V1_8_9 ? "" : " with a shadow");
			LOGGER.info("The message in {} is {}", version.id(), found);
			check(found.equals(expected), "the message should be " + expected + " in " + version.id() + ", was " + found);
		}
		Settings.choose(context, Features.ACTION_BAR_SHADOW, GameVersion.VANILLA);
	}

	private static void checkSaving(final ClientGameTestContext context) {
		save(context);
		check(!context.<Boolean>computeOnClient(client -> isShown(frame(client))), "1.8.9 should not tell that it saves the world");
		Settings.choose(context, Features.SAVING_INDICATOR, GameVersion.V26_4_1);
		// A fifth of the way there in the first tick, and of the way back in all others.
		String strengths = context.computeOnClient(client -> {
			SavingIndicator indicator = ClientProxy.savingIndicator();
			Internals.set(indicator, SavingIndicator.class, "strength", 0.0F);
			indicator.onBegin();
			indicator.onEnd();
			return strength(client) + strength(client) + strength(client) + strength(client);
		});
		LOGGER.info("In the ticks after a short save, the text is this strong: {}", strengths);
		check(strengths.equals("51 40 32 26 "), "the text should fade by a fifth in each tick, but was this strong: " + strengths);
		String longer = context.computeOnClient(client -> {
			SavingIndicator indicator = ClientProxy.savingIndicator();
			Internals.set(indicator, SavingIndicator.class, "strength", 0.0F);
			indicator.onBegin();
			String during = strength(client) + strength(client) + strength(client);
			indicator.onEnd();
			return during + strength(client);
		});
		LOGGER.info("During a save of three ticks and after it, the text is this strong: {}", longer);
		check(longer.equals("51 91 124 99 "), "the text should get stronger while the game saves, but was this strong: " + longer);

		context.waitTicks(30);
		check(!context.<Boolean>computeOnClient(client -> isShown(frame(client))), "the text should be gone after 30 ticks");
		check(isSaveShown(context), "the text should be there while the game saves");
		checkPlace(context, false);
		context.runOnClient(client -> client.displayGuiScreen(new GuiInventory(client.thePlayer)));
		checkPlace(context, false);
		context.runOnClient(client -> client.displayGuiScreen(null));
		checkPlace(context, true);
		Settings.choose(context, Features.SAVING_INDICATOR, GameVersion.VANILLA);
	}

	/** Saves the world as the game does it by itself. */
	/** Saving takes so little time here that the text can be gone before the client looks for it. */
	private static boolean isSaveShown(final ClientGameTestContext context) {
		for (int attempt = 0; attempt < 20; attempt++) {
			save(context);
			if (context.computeOnClient(client -> isShown(frame(client)))) {
				return true;
			}
			context.waitTick();
		}
		return false;
	}

	private static void save(final ClientGameTestContext context) {
		Method save = Internals.method(MinecraftServer.class, "saveAllWorlds", boolean.class);
		context.runOnServer(server -> Internals.call(save, server, true));
	}

	private static String strength(final Minecraft client) {
		ClientProxy.savingIndicator().onClientTick(new TickEvent.ClientTickEvent(TickEvent.Phase.END));
		List<DrawnTexts.DrawnText> texts = DrawnTexts.of(() -> ClientProxy.savingIndicator().onFrameDrawn(new TickEvent.RenderTickEvent(TickEvent.Phase.END, 1.0F)));
		return (texts.isEmpty() ? 0 : texts.get(0).alpha) + " ";
	}

	/** All that a frame writes. */
	private static List<DrawnTexts.DrawnText> frame(final Minecraft client) {
		return DrawnTexts.of(() -> {
			client.entityRenderer.updateCameraAndRender(1.0F, System.nanoTime());
			FMLCommonHandler.instance().onRenderTickEnd(1.0F);
		});
	}

	private static boolean isShown(final List<DrawnTexts.DrawnText> texts) {
		return texts.stream().anyMatch(text -> text.text.equals(SAVING));
	}

	/** The text is in the corner, and what is written last. Its pixels change there, also while F1 hides everything else. */
	private static void checkPlace(final ClientGameTestContext context, final boolean isHidden) {
		int changed = context.computeOnClient(client -> {
			ScaledResolution screen = new ScaledResolution(client);
			int width = client.fontRendererObj.getStringWidth(SAVING);
			client.gameSettings.hideGUI = isHidden;
			Internals.set(ClientProxy.savingIndicator(), SavingIndicator.class, "strength", 0.0F);
			Internals.set(ClientProxy.savingIndicator(), SavingIndicator.class, "lastStrength", 0.0F);
			frame(client);
			ByteBuffer before = corner(screen, width);
			Internals.set(ClientProxy.savingIndicator(), SavingIndicator.class, "strength", 1.0F);
			List<DrawnTexts.DrawnText> texts = frame(client);
			client.gameSettings.hideGUI = false;
			ByteBuffer after = corner(screen, width);
			DrawnTexts.DrawnText last = texts.get(texts.size() - 1);
			String expected = String.format("%s at %d, %d in ffffff", SAVING, screen.getScaledWidth() - width - 5, screen.getScaledHeight() - 14);
			check(last.toString().equals(expected) && last.hasShadow && last.alpha == 0xFF, "the last text should be " + expected + ", was " + last);
			int pixels = 0;
			for (int i = 0; i < after.capacity(); i += CHANNELS) {
				pixels += isWhite(after, i) && !isWhite(before, i) ? 1 : 0;
			}
			return pixels / (screen.getScaleFactor() * screen.getScaleFactor());
		});
		LOGGER.info("{} pixels of the text are seen", changed);
		// Each letter has about a dozen.
		check(changed > 90 && changed < 200, "the text should be seen, but only " + changed + " pixels are white");
	}

	private static boolean isWhite(final ByteBuffer pixels, final int index) {
		return (pixels.get(index) & 0xFF) > BRIGHT && (pixels.get(index + 1) & 0xFF) > BRIGHT && (pixels.get(index + 2) & 0xFF) > BRIGHT;
	}

	/** What is on the screen where the text is. */
	private static ByteBuffer corner(final ScaledResolution screen, final int width) {
		int scale = screen.getScaleFactor();
		ByteBuffer pixels = BufferUtils.createByteBuffer(width * scale * 9 * scale * CHANNELS);
		GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
		GL11.glReadPixels((screen.getScaledWidth() - width - 5) * scale, 5 * scale, width * scale, 9 * scale, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
		return pixels;
	}
}
