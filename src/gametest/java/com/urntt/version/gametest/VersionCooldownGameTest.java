package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.field;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForServer;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.VersionDamageGameTest.compare;
import static com.urntt.version.gametest.VersionDamageGameTest.format;
import static com.urntt.version.gametest.VersionDamageGameTest.hold;
import static com.urntt.version.gametest.VersionDamageGameTest.spawn;

import com.urntt.version.VersionMod;
import com.urntt.version.client.hud.AttackIndicator;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.combat.AttackSpeeds;
import com.urntt.version.combat.AttackStrength;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.GuiIngameForge;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** Measures how attacks charge: what they do before they have, what starts them over, and what the player sees of it. */
final class VersionCooldownGameTest implements ClientGameTest {
	private static final float HEALTH = 100.0F;
	private static final float SOUTH = 0.0F;
	private static final float NORTH = 180.0F;
	/** Longer than any weapon needs to charge. */
	private static final Method RENDER_HOTBAR = Internals.method(GuiIngame.class, "renderTooltip", ScaledResolution.class, float.class);
	private static final int CHARGED_TICKS = 30;
	/** Until a target that was hit can be hurt again, with a tick to spare on each side. */
	/** The damage of a diamond axe that has charged. */
	private static final double AXE = 7.0;
	private static final Field EQUIPPED = field(ItemRenderer.class, "equippedProgress");
	private static final int DIP_TICKS = 12;
	private static final int REGION = 40;
	/** How far above the ground a cow has to be for the player to look at it. */
	private static final double BEFORE_EYES = 0.7;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		// So long nothing hurts a player who has just appeared.
		waitForServer(context, 60);
		checkCharging(context);
		checkResets(context);
		checkClicks(context, course);
		checkHandDip(context, course);
		checkIndicator(context, course);
		context.leaveWorld();
	}

	/** What the server makes of hits by how long the attack has charged. */
	private static void checkCharging(final ClientGameTestContext context) {
		compare(context, Features.ATTACK_COOLDOWN, "how long a hand, a sword, a pickaxe, a shovel, axes, and hoes take to charge",
				VersionCooldownGameTest::chargingTicks, "5, 12.5, 16.667, 20, 25 25 22.222 20 20, 20 10 6.667 5 20",
				"5, 12.5, 16.667, 20, 25 25 22.222 20 20, 20 10 6.667 5 20");
		compare(context, Features.ATTACK_COOLDOWN, "the damage of an iron sword 0, 6, 11, and 12 ticks after an attack",
				test -> damages(test, new ItemStack(Items.iron_sword), null, false), "7 7 7 7", "1.409 2.914 6.14 7");
		compare(context, Features.ATTACK_COOLDOWN, "the damage of such hits while falling",
				test -> damages(test, new ItemStack(Items.iron_sword), null, true), "10.5 10.5 10.5 10.5", "1.409 2.914 9.21 10.5");
		ItemStack sharp = new ItemStack(Items.iron_sword);
		sharp.addEnchantment(Enchantment.sharpness, 4);
		compare(context, Features.ATTACK_COOLDOWN, "the damage of such hits with Sharpness IV", test -> damages(test, sharp, null, false),
				"12 12 12 12", "1.609 5.514 10.74 12");
		compare(context, Features.ATTACK_COOLDOWN, "the damage of such hits with Haste II",
				test -> damages(test, new ItemStack(Items.iron_sword), new PotionEffect(Potion.digSpeed.id, 200, 1), false), "7 7 7 7",
				"1.413 3.581 7 7");
		compare(context, Features.ATTACK_COOLDOWN, "the damage of such hits with Mining Fatigue I",
				test -> damages(test, new ItemStack(Items.iron_sword), new PotionEffect(Potion.digSlowdown.id, 200, 0), false), "7 7 7 7",
				"1.407 2.627 5.239 5.936");
		Settings.choose(context, Features.SWEEP, GameVersion.V26_4_1);
		compare(context, Features.ATTACK_COOLDOWN, "the damage next to the target of such hits", VersionCooldownGameTest::sweeps, "1 1 1 1",
				"0 0 0.92 1");
		Settings.choose(context, Features.SWEEP, GameVersion.VANILLA);
	}

	private static String chargingTicks(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			return ticks(player, (Item) null) + ", " + ticks(player, Items.golden_sword) + ", " + ticks(player, Items.stone_pickaxe) + ", "
					+ ticks(player, Items.diamond_shovel) + ", "
					+ ticks(player, Items.wooden_axe, Items.stone_axe, Items.iron_axe, Items.diamond_axe, Items.golden_axe) + ", "
					+ ticks(player, Items.wooden_hoe, Items.stone_hoe, Items.iron_hoe, Items.diamond_hoe, Items.golden_hoe);
		});
	}

	private static String ticks(final EntityPlayerMP player, final Item... items) {
		List<String> ticks = new ArrayList<>();
		for (Item item : items == null ? new Item[] {null} : items) {
			player.inventory.mainInventory[player.inventory.currentItem] = item == null ? null : new ItemStack(item);
			ticks.add(format(AttackSpeeds.fullStrengthTicks(player)));
		}
		player.inventory.mainInventory[player.inventory.currentItem] = null;
		return String.join(" ", ticks);
	}

	private static String damages(final ClientGameTestContext context, final ItemStack held, final PotionEffect effect, final boolean falling) {
		hold(context, held);
		return context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			if (effect != null) {
				player.addPotionEffect(effect);
			}
			List<String> damages = new ArrayList<>();
			for (int ticks : new int[] {0, 6, 11, 12}) {
				charge(player, ticks);
				EntityCow cow = cow(server);
				player.onGround = !falling;
				player.fallDistance = falling ? 1.0F : 0.0F;
				player.attackTargetEntityWithCurrentItem(cow);
				player.onGround = true;
				player.fallDistance = 0.0F;
				damages.add(format(HEALTH - cow.getHealth()));
				world(server).removeEntity(cow);
			}
			player.clearActivePotions();
			return String.join(" ", damages);
		});
	}

	private static EntityCow cow(final MinecraftServer server) {
		return strong(spawn(server, new EntityCow(world(server))));
	}

	/** Before the eyes of the player, where it stays. */
	private static EntityCow cowBeforeEyes(final MinecraftServer server) {
		EntityCow cow = new EntityCow(world(server));
		cow.setNoAI(true);
		return strong(spawn(server, cow, 0.5, Course.GROUND + BEFORE_EYES, 2.5));
	}

	private static EntityCow strong(final EntityCow cow) {
		cow.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
		cow.setHealth(HEALTH);
		return cow;
	}

	private static void charge(final EntityPlayerMP player, final int ticks) {
		AttackStrength.of(player).reset();
		for (int tick = 0; tick < ticks; tick++) {
			AttackStrength.of(player).tick(player);
		}
	}

	private static String sweeps(final ClientGameTestContext context) {
		hold(context, new ItemStack(Items.iron_sword));
		return context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			List<String> damages = new ArrayList<>();
			for (int ticks : new int[] {0, 6, 11, 12}) {
				charge(player, ticks);
				EntityCow cow = cow(server);
				EntityCow next = cow(server);
				next.setPosition(cow.posX, cow.posY, cow.posZ + 1.5);
				player.onGround = true;
				player.attackTargetEntityWithCurrentItem(cow);
				damages.add(format(HEALTH - next.getHealth()));
				world(server).removeEntity(cow);
				world(server).removeEntity(next);
			}
			return String.join(" ", damages);
		});
	}

	/** What else starts the charging over: the strength right after each of these, from a full one. */
	private static void checkResets(final ClientGameTestContext context) {
		Settings.choose(context, Features.ATTACK_COOLDOWN, GameVersion.V26_4_1);
		hold(context, new ItemStack(Items.iron_sword));
		String strengths = context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			AttackStrength strength = AttackStrength.of(player);
			List<String> after = new ArrayList<>();
			charge(player, CHARGED_TICKS);
			after.add("nothing " + format(strength.scale(player, 0.0F)));
			player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(Items.iron_sword, 1, 7);
			strength.tick(player);
			after.add("the same item " + format(strength.scale(player, 0.0F)));
			player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(Items.golden_sword);
			strength.tick(player);
			after.add("another item " + format(strength.scale(player, 0.0F)));
			charge(player, CHARGED_TICKS);
			player.dropOneItem(false);
			after.add("dropping " + format(strength.scale(player, 0.0F)));
			charge(player, CHARGED_TICKS);
			player.dropOneItem(false);
			after.add("dropping nothing " + format(strength.scale(player, 0.0F)));
			return String.join(", ", after);
		});
		LOGGER.info("The strength of an attack after {}", strengths);
		check(strengths.equals("nothing 1, the same item 1, another item 0, dropping 0, dropping nothing 1"), "was " + strengths);
		Settings.choose(context, Features.ATTACK_COOLDOWN, GameVersion.VANILLA);
	}

	/** Real clicks: the packets of a swing and of its attack arrive one after the other. */
	private static void checkClicks(final ClientGameTestContext context, final Course course) {
		hold(context, new ItemStack(Items.diamond_axe));
		BlockPos stone = new BlockPos(0, Course.GROUND + 1, -2);
		course.place(stone, Blocks.stone.getDefaultState());
		EntityCow cow = context.computeOnServer(VersionCooldownGameTest::cowBeforeEyes);
		context.waitFor("the cow", client -> client.theWorld.getEntityByID(cow.getEntityId()) != null);
		Settings.choose(context, Features.ATTACK_SOUNDS, GameVersion.V26_4_1);
		for (GameVersion version : Features.ATTACK_COOLDOWN.versions()) {
			Settings.choose(context, Features.ATTACK_COOLDOWN, version);
			boolean newer = version == GameVersion.V26_4_1;
			look(context, course, SOUTH);
			context.waitTicks(CHARGED_TICKS);
			PlayedSounds.take(context);
			checkClick(context, cow, version, "with a charged axe", true);
			checkClick(context, cow, version, "soon after", !newer);

			look(context, course, NORTH);
			context.waitTicks(CHARGED_TICKS);
			context.pressKey(context.computeOnClient(client -> client.gameSettings.keyBindAttack));
			look(context, course, SOUTH);
			checkClick(context, cow, version, "after a miss", !newer);

			course.stand(0.5, Course.GROUND, 0.5, NORTH);
			context.waitTicks(CHARGED_TICKS);
			context.holdKey(settings -> settings.keyBindAttack);
			context.pressKey(context.computeOnClient(client -> client.gameSettings.keyBindAttack));
			context.waitTicks(4);
			context.releaseKey(settings -> settings.keyBindAttack);
			look(context, course, SOUTH);
			checkClick(context, cow, version, "after mining", !newer);
		}
		Settings.choose(context, Features.ATTACK_COOLDOWN, GameVersion.VANILLA);
		Settings.choose(context, Features.ATTACK_SOUNDS, GameVersion.VANILLA);
		context.runOnServer(server -> world(server).removeEntity(cow));
		course.clear(stone, stone);
	}

	/** Turns the player at once on both sides, away from the stone or towards the cow. */
	private static void look(final ClientGameTestContext context, final Course course, final float yaw) {
		double z = yaw == NORTH ? 8.5 : 0.5;
		course.stand(0.5, Course.GROUND, z, yaw);
	}

	/** The damage has to fit the strength the server saw. How much of it is back after some time depends on the computer. */
	private static void checkClick(final ClientGameTestContext context, final EntityCow cow, final GameVersion version, final String when,
			final boolean charged) {
		PlayedSounds.take(context);
		context.runOnServer(server -> {
			cow.setHealth(HEALTH);
			// Otherwise the cow would only take the difference to a hit just before.
			cow.hurtResistantTime = 0;
		});
		context.pressKey(context.computeOnClient(client -> client.gameSettings.keyBindAttack));
		float onClient = context.computeOnClient(client -> AttackStrength.of(client.thePlayer).lastAttack());
		GameRuleValues.waitForAnswer(context, 4);
		float onServer = context.computeOnServer(server -> AttackStrength.of(player(server)).lastAttack());
		double damage = context.computeOnServer(server -> HEALTH - cow.getHealth());
		String heard = PlayedSounds.takeNames(context, "entity.player.attack.");
		LOGGER.info("In {}, a click {} deals {} damage with the strength {} on the server and {} on the client, and sounds like \"{}\"",
				version.id(), when, damage, onServer, onClient, heard);
		check(charged ? onServer == 1.0F : onServer > 0.0F && onServer < 1.0F, "in " + version.id() + ", a click " + when
				+ " should have " + (charged ? "all" : "a part") + " of its strength, had " + onServer);
		double expected = AXE * (0.2 + 0.8 * onServer * onServer);
		check(Math.abs(damage - expected) < 0.001, "in " + version.id() + ", a click " + when + " with the strength " + onServer
				+ " should deal " + expected + " damage, dealt " + damage);
		check(Math.abs(onServer - onClient) < 0.4, "both sides should see about the same strength, was " + onServer + " and " + onClient);
		// The server tells what the hit was; both games play the weak sound up to a strength of 0.9.
		String sound = onServer > 0.9F ? "strong" : "weak";
		check(heard.equals(sound), "in " + version.id() + ", a click " + when + " should sound like \"" + sound + "\", but was \"" + heard + "\"");
	}

	/** How high the hand is in the ticks after a swing in the air, and after switching to another item. */
	private static void checkHandDip(final ClientGameTestContext context, final Course course) {
		hold(context, new ItemStack(Items.iron_sword));
		look(context, course, NORTH);
		compare(context, Features.HAND_DIP, "how high the hand is after a swing", VersionCooldownGameTest::handHeights,
				"1 1 1 1 1 1 1 1 1 1 1 1", "0.6 0.2 0.014 0.033 0.064 0.111 0.176 0.262 0.373 0.512 0.681 0.885");
	}

	private static String handHeights(final ClientGameTestContext context) {
		context.waitTicks(CHARGED_TICKS);
		context.pressKey(context.computeOnClient(client -> client.gameSettings.keyBindAttack));
		List<String> heights = new ArrayList<>();
		for (int tick = 0; tick < DIP_TICKS; tick++) {
			heights.add(context.computeOnClient(client -> {
				try {
					return format(EQUIPPED.getFloat(client.getItemRenderer()));
				} catch (IllegalAccessException e) {
					throw new AssertionError(e);
				}
			}));
			context.waitTick();
		}
		return String.join(" ", heights);
	}

	/** Which part of the screen the indicator changes, in pixels of the interface from the crosshair's middle. */
	private static void checkIndicator(final ClientGameTestContext context, final Course course) {
		hold(context, new ItemStack(Items.iron_sword));
		look(context, course, SOUTH);
		EntityCow cow = context.computeOnServer(VersionCooldownGameTest::cowBeforeEyes);
		context.waitFor("the cow", client -> client.pointedEntity != null);
		compare(context, Features.ATTACK_COOLDOWN, "what is drawn below the crosshair right after an attack, after 6 ticks, and once charged",
				test -> indicator(test, 0, true) + ", " + indicator(test, 6, true) + ", " + indicator(test, CHARGED_TICKS, true),
				"nothing, nothing, nothing", "bar, bar 8, full");
		compare(context, Features.ATTACK_COOLDOWN, "what is drawn once charged without a target", test -> indicator(test, CHARGED_TICKS, false),
				"nothing", "nothing");
		hold(context, null);
		context.waitFor("the empty hand", client -> client.thePlayer.getHeldItem() == null);
		compare(context, Features.ATTACK_COOLDOWN, "what is drawn once an empty hand has charged", test -> indicator(test, CHARGED_TICKS, true),
				"nothing", "nothing");
		hold(context, new ItemStack(Items.iron_sword));
		context.waitFor("the sword", client -> client.thePlayer.getHeldItem() != null);
		checkIndicatorPlaces(context);
		context.runOnServer(server -> world(server).removeEntity(cow));
	}

	/** The option for where it is: off, below the crosshair, and next to the hotbar, on the main hand's side. */
	private static void checkIndicatorPlaces(final ClientGameTestContext context) {
		Settings.configure(context, config -> config.setOption(NewerOption.ATTACK_INDICATOR, 0));
		compare(context, Features.ATTACK_COOLDOWN, "what is drawn below the crosshair with the indicator off", test -> indicator(test, 6, true),
				"nothing", "nothing");
		compare(context, Features.ATTACK_COOLDOWN, "what is drawn next to the hotbar then", test -> atHotbar(test, 6), "", "");
		Settings.configure(context, config -> config.setOption(NewerOption.ATTACK_INDICATOR, 2));
		compare(context, Features.ATTACK_COOLDOWN, "what is drawn below the crosshair with the indicator at the hotbar",
				test -> indicator(test, 6, true), "nothing", "nothing");
		// From 6 beside the hotbar's end, filled by 0, 9, and 16 of 18 pixels.
		compare(context, Features.ATTACK_COOLDOWN, "what is drawn next to the hotbar after 0, 6, and 11 ticks, and once charged",
				test -> atHotbar(test, 0) + ", " + atHotbar(test, 6) + ", " + atHotbar(test, 11) + ", " + atHotbar(test, CHARGED_TICKS), ", , , ",
				"background 97 -20 18x18 progress 97 -2 18x0, background 97 -20 18x18 progress 97 -11 18x9, "
						+ "background 97 -20 18x18 progress 97 -18 18x16, ");
		Settings.configure(context, config -> config.setOption(NewerOption.MAIN_HAND, 1));
		compare(context, Features.ATTACK_COOLDOWN, "the same for a left-handed player", test -> atHotbar(test, 6), "",
				"background -113 -20 18x18 progress -113 -11 18x9");
		Settings.configure(context, config -> {
			config.setOption(NewerOption.MAIN_HAND, 0);
			config.setOption(NewerOption.ATTACK_INDICATOR, 1);
		});
	}

	/** The parts of the indicator that are drawn with the hotbar: from the middle and the bottom of the screen, and how large. */
	private static String atHotbar(final ClientGameTestContext context, final int ticks) {
		return context.computeOnClient(client -> {
			charge(client, ticks);
			ScaledResolution window = new ScaledResolution(client);
			client.entityRenderer.setupOverlayRendering();
			return DrawnVertices.batches(() -> Internals.call(RENDER_HOTBAR, client.ingameGUI, window, 1.0F)).stream().map(batch -> {
				for (String part : new String[] {"background", "progress"}) {
					ResourceLocation name = new ResourceLocation(VersionMod.MOD_ID, "textures/gui/sprites/hud/hotbar_attack_indicator_" + part + ".png");
					ITextureObject texture = client.getTextureManager().getTexture(name);
					if (texture != null && texture.getGlTextureId() == batch.state.texture) {
						double left = batch.vertices.stream().mapToDouble(vertex -> vertex.x).min().orElse(0.0);
						double top = batch.vertices.stream().mapToDouble(vertex -> vertex.y).min().orElse(0.0);
						double right = batch.vertices.stream().mapToDouble(vertex -> vertex.x).max().orElse(0.0);
						double bottom = batch.vertices.stream().mapToDouble(vertex -> vertex.y).max().orElse(0.0);
						double firstRow = batch.vertices.stream().mapToDouble(vertex -> vertex.v).min().orElse(0.0) * 18.0;
						check(Math.abs(firstRow - (top - window.getScaledHeight() + 20)) < 1.0E-3, "the picture should be uncovered, not moved");
						return String.format(Locale.ROOT, "%s %.0f %.0f %.0fx%.0f", part, left - window.getScaledWidth() / 2,
								top - window.getScaledHeight(), right - left, bottom - top);
					}
				}
				return "";
			}).filter(part -> !part.isEmpty()).collect(Collectors.joining(" "));
		});
	}

	/** Lets the attack charge for this many ticks. */
	private static void charge(final Minecraft client, final int ticks) {
		AttackStrength strength = AttackStrength.of(client.thePlayer);
		strength.tick(client.thePlayer);
		strength.reset();
		for (int tick = 0; tick < ticks; tick++) {
			strength.tick(client.thePlayer);
		}
	}

	private static String indicator(final ClientGameTestContext context, final int ticks, final boolean aiming) {
		return context.computeOnClient(client -> {
			charge(client, ticks);
			Entity target = client.pointedEntity;
			if (!aiming) {
				client.pointedEntity = null;
			}
			String seen = seen(client);
			client.pointedEntity = target;
			return seen;
		});
	}

	/** Compares what is drawn with the indicator's textures over an empty screen. */
	private static String seen(final Minecraft client) {
		ScaledResolution resolution = new ScaledResolution(client);
		client.getFramebuffer().bindFramebuffer(true);
		client.entityRenderer.setupOverlayRendering();
		GlStateManager.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
		GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
		String[] names = {"nothing", "bar", "full"};
		GameRuleValues.call(client.ingameGUI, GuiIngameForge.class, "renderCrosshairs", resolution.getScaledWidth(),
				resolution.getScaledHeight());
		byte[] drawn = pixels(client, resolution);
		for (int width = 0; width <= 16; width++) {
			for (String name : names) {
				if (Arrays.equals(drawn, expected(client, resolution, name, width))) {
					return width == 0 ? name : name + " " + width;
				}
			}
		}
		return "something else";
	}

	private static byte[] expected(final Minecraft client, final ScaledResolution resolution, final String name, final int width) {
		GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
		client.getTextureManager().bindTexture(Gui.icons);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(775, 769, 1, 0);
		GlStateManager.enableAlpha();
		int x = resolution.getScaledWidth() / 2;
		int y = resolution.getScaledHeight() / 2;
		client.ingameGUI.drawTexturedModalRect(x - 7, y - 7, 0, 0, 16, 16);
		if (name.equals("bar")) {
			client.getTextureManager().bindTexture(AttackIndicator.texture("background"));
			Gui.drawModalRectWithCustomSizedTexture(x - 8, y + 9, 0, 0, 16, 4, 16, 4);
			client.getTextureManager().bindTexture(AttackIndicator.texture("progress"));
			Gui.drawModalRectWithCustomSizedTexture(x - 8, y + 9, 0, 0, width, 4, 16, 4);
		} else if (name.equals("full")) {
			client.getTextureManager().bindTexture(AttackIndicator.texture("full"));
			Gui.drawModalRectWithCustomSizedTexture(x - 8, y + 9, 0, 0, 16, 16, 16, 16);
		}
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.disableBlend();
		return pixels(client, resolution);
	}

	/** The colors around the crosshair. */
	private static byte[] pixels(final Minecraft client, final ScaledResolution resolution) {
		int size = REGION * resolution.getScaleFactor();
		ByteBuffer buffer = BufferUtils.createByteBuffer(size * size * 4);
		GL11.glReadPixels(client.displayWidth / 2 - size / 2, client.displayHeight / 2 - size / 2, size, size, GL11.GL_RGBA,
				GL11.GL_UNSIGNED_BYTE, buffer);
		byte[] colors = new byte[size * size * 4];
		buffer.get(colors);
		return colors;
	}
}
