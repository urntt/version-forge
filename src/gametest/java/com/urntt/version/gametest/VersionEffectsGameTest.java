package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.Course.GROUND;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.mojang.authlib.GameProfile;
import com.urntt.version.effect.Glowing;
import com.urntt.version.effect.NewerEffect;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S1DPacketEntityEffect;
import net.minecraft.network.play.server.S1EPacketRemoveEntityEffect;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraftforge.common.util.FakePlayerFactory;

/** The status effects that 1.8.9 lacks. */
final class VersionEffectsGameTest implements ClientGameTest {
	private static final String[] NAMES = {"glowing", "levitation", "slow_falling"};
	private static final double HIGH = 100.0;
	private static final int FALLING_TICKS = 25;
	private static final double PRECISION = 1.0E-9;
	private static final double DRAG = 0.98F;
	private static final double WATER_DRAG = 0.8F;
	private static final int TICKS_TO_KICK = 90;
	private static final int WALL = 4;
	private static final int BRIGHT = 235;
	/** The part of the picture that has nothing of the HUD. */
	private static final double ABOVE_HOTBAR = 0.75;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		checkCommand(context);
		checkMovement(context, course);
		checkLanding(context);
		checkKick(context);
		checkClientsWithoutTheMod(context);
		checkIcons(context);
		checkMarks(context);
		checkOutlines(context, course);
		context.leaveWorld();
	}

	private static void choose(final ClientGameTestContext context, final GameVersion version) {
		for (Feature feature : new Feature[] {Features.GLOWING, Features.LEVITATION}) {
			Settings.choose(context, feature, version);
		}
	}

	private static void checkCommand(final ClientGameTestContext context) {
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			choose(context, version);
			String known = context.computeOnServer(server -> {
				String self = player(server).getName();
				List<String> results = new ArrayList<>();
				for (String name : NAMES) {
					results.add(Integer.toString(server.getCommandManager().executeCommand(server, "effect " + self + " " + name)));
				}
				results.add(Integer.toString(server.getCommandManager().executeCommand(server, "effect " + self + " 25")));
				results.add(Integer.toString(player(server).getActivePotionEffects().size()));
				results.addAll(server.getCommandManager().getTabCompletionOptions(server, "effect " + self + " minecraft:s", BlockPos.ORIGIN)
						.stream().sorted().collect(Collectors.toList()));
				server.getCommandManager().executeCommand(server, "effect " + self + " clear");
				return String.join(" ", results);
			});
			LOGGER.info("In {}, what /effect does with the newer effects: {}", version.id(), known);
			String expected = version == GameVersion.VANILLA ? "0 0 0 0 0 minecraft:saturation minecraft:slowness minecraft:speed minecraft:strength"
					: "1 1 1 1 3 minecraft:saturation minecraft:slow_falling minecraft:slowness minecraft:speed minecraft:strength";
			check(known.equals(expected), "in " + version.id() + ", /effect should answer: " + expected + ", was: " + known);
		}
		String looks = context.computeOnServer(server -> {
			List<String> effects = new ArrayList<>();
			for (Potion effect : new Potion[] {NewerEffect.GLOWING, NewerEffect.LEVITATION, NewerEffect.SLOW_FALLING}) {
				effects.add(effect.id + " " + effect.isBadEffect() + " " + Integer.toHexString(effect.getLiquidColor()));
			}
			return String.join(", ", effects);
		});
		check(looks.equals("24 false 94a061, 25 true ceffff, 28 false f3cfb9") || looks.equals("24 true 94a061, 25 true ceffff, 28 false f3cfb9"),
				"the effects were: " + looks);
	}

	/** One change of an entity's vertical speed within a tick. */
	private interface Fall {
		double next(double speed);
	}

	private static void checkMovement(final ClientGameTestContext context, final Course course) {
		choose(context, GameVersion.V26_4_1);
		Fall normal = speed -> (speed - 0.08) * DRAG;
		checkFall(context, "no effect", null, 0, normal);
		checkFall(context, "Levitation I", NewerEffect.LEVITATION, 0, speed -> (speed + (0.05 - speed) * 0.2) * DRAG);
		checkFall(context, "Levitation III", NewerEffect.LEVITATION, 2, speed -> (speed + (0.05 * 3 - speed) * 0.2) * DRAG);
		checkFall(context, "Slow Falling", NewerEffect.SLOW_FALLING, 0, speed -> speed <= 0.0 ? (speed - 0.01) * DRAG : normal.next(speed));
		// The effects outlast their feature, but do nothing.
		choose(context, GameVersion.VANILLA);
		checkFall(context, "Levitation while its feature is off", NewerEffect.LEVITATION, 0, normal);
		checkFall(context, "Slow Falling while its feature is off", NewerEffect.SLOW_FALLING, 0, normal);
		choose(context, GameVersion.V26_4_1);

		course.fill(new BlockPos(-2, GROUND, -2), new BlockPos(2, GROUND + 14, 2), Blocks.glass.getDefaultState());
		course.fill(new BlockPos(-1, GROUND, -1), new BlockPos(1, GROUND + 14, 1), Blocks.water.getDefaultState());
		for (GameVersion sinking : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.WATER_SINKING, sinking);
			double usual = sinking == GameVersion.VANILLA ? 0.02 : 0.005;
			checkSinking(context, "no effect and Water Sinking of " + sinking.id(), null, usual, 0.0);
			checkSinking(context, "Slow Falling and Water Sinking of " + sinking.id(), NewerEffect.SLOW_FALLING, usual / 8.0,
					sinking == GameVersion.VANILLA ? 0.0 : 0.003);
			checkSinking(context, "Levitation and Water Sinking of " + sinking.id(), NewerEffect.LEVITATION, usual, 0.0);
		}
		Settings.choose(context, Features.WATER_SINKING, GameVersion.VANILLA);
		context.runCommand("tp @a 0.5 " + GROUND + " 8.5");
		course.fill(new BlockPos(-2, GROUND, -2), new BlockPos(2, GROUND + 14, 2), Blocks.air.getDefaultState());
	}

	private static void give(final ClientGameTestContext context, final Potion effect, final int amplifier) {
		context.runOnServer(server -> {
			player(server).clearActivePotions();
			if (effect != null) {
				player(server).addPotionEffect(new PotionEffect(effect.id, 10_000, amplifier));
			}
		});
		context.waitFor("the effect", client -> client.thePlayer.getActivePotionEffects().size() == (effect == null ? 0 : 1)
				&& (effect == null || client.thePlayer.isPotionActive(effect)));
	}

	/** Puts the player into the air, each time at a little different place, so that the client's is known to be the new one. */
	private static void teleport(final ClientGameTestContext context, final double height) {
		double x = context.computeOnClient(client -> client.thePlayer.posX) < 0.5 ? 0.6 : 0.4;
		context.runCommand("tp @a " + x + " " + height + " 0.5");
		context.waitFor("the player in the air", client -> Math.abs(client.thePlayer.posX - x) < 0.01);
		// Players wait in the air for the chunks around them.
		context.waitFor("the player to move", client -> client.thePlayer.motionY != 0.0);
	}

	/** Follows the player on the client and a pig on the server for some ticks high up in the air. */
	private static void checkFall(final ClientGameTestContext context, final String what, final Potion effect, final int amplifier,
			final Fall expected) {
		give(context, effect, amplifier);
		teleport(context, HIGH);
		List<Double> own = new ArrayList<>();
		for (int tick = 0; tick < FALLING_TICKS; tick++) {
			context.waitTick();
			own.add(context.computeOnClient(client -> client.thePlayer.motionY));
		}
		List<Double> pigs = context.computeOnServer(server -> {
			EntityPig pig = new EntityPig(world(server));
			pig.setPosition(4.5, HIGH, 4.5);
			if (effect != null) {
				pig.addPotionEffect(new PotionEffect(effect.id, 10_000, amplifier));
			}
			List<Double> speeds = new ArrayList<>();
			for (int tick = 0; tick < FALLING_TICKS; tick++) {
				pig.onUpdate();
				speeds.add(pig.motionY);
			}
			return speeds;
		});
		check(follows(own, expected), "with " + what + ", the player's speeds were " + own);
		check(follows(pigs, expected), "with " + what + ", the pig's speeds were " + pigs);
		LOGGER.info("With {}, after {} ticks in the air, a player moves by {} per tick and a pig by {}", what, FALLING_TICKS,
				own.get(FALLING_TICKS - 1), pigs.get(FALLING_TICKS - 1));
	}

	private static boolean follows(final List<Double> speeds, final Fall expected) {
		for (int i = 1; i < speeds.size(); i++) {
			// Speeds that are nearly zero become zero, which is another feature.
			double before = Math.abs(speeds.get(i - 1)) < 0.005 ? 0.0 : speeds.get(i - 1);
			if (Math.abs(speeds.get(i) - expected.next(before)) > PRECISION) {
				return false;
			}
		}
		return true;
	}

	/** @param slowest the least that the player sinks in a tick */
	private static void checkSinking(final ClientGameTestContext context, final String what, final Potion effect, final double sinking,
			final double slowest) {
		give(context, effect, 0);
		teleport(context, GROUND + 12);
		check(context.computeOnClient(client -> client.thePlayer.isInWater()), "the player should be in the water");
		List<Double> speeds = new ArrayList<>();
		for (int tick = 0; tick < 12; tick++) {
			context.waitTick();
			speeds.add(context.computeOnClient(client -> client.thePlayer.motionY));
		}
		LOGGER.info("With {}, the player's speeds in water are {}", what, speeds.subList(8, 12));
		check(follows(speeds, speed -> Math.min(speed * WATER_DRAG - sinking, -slowest)), "with " + what + ", the player's speeds in water were " + speeds);
	}

	/** What a fall from 20 blocks takes. */
	private static void checkLanding(final ClientGameTestContext context) {
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			choose(context, version);
			String damages = context.computeOnServer(server -> {
				List<String> damaged = new ArrayList<>();
				for (Potion effect : new Potion[] {null, NewerEffect.SLOW_FALLING, NewerEffect.LEVITATION}) {
					EntityPig pig = new EntityPig(world(server));
					pig.setPosition(4.5, GROUND, 4.5);
					if (effect != null) {
						pig.addPotionEffect(new PotionEffect(effect.id, 100, 0));
					}
					pig.fallDistance = 8.0F;
					pig.motionY = -0.1;
					pig.onUpdate();
					pig.onUpdate();
					damaged.add(String.format(Locale.ROOT, "%.0f", pig.getMaxHealth() - pig.getHealth()));
				}
				return String.join(" ", damaged);
			});
			LOGGER.info("In {}, the damage of a landing without effects, with Slow Falling, and with Levitation: {}", version.id(), damages);
			String expected = version == GameVersion.VANILLA ? "5 5 5" : "5 0 0";
			check(damages.equals(expected), "in " + version.id() + ", the damage should be " + expected + ", was " + damages);
		}
	}

	private static void checkKick(final ClientGameTestContext context) {
		choose(context, GameVersion.V26_4_1);
		give(context, NewerEffect.LEVITATION, 0);
		context.runOnServer(server -> server.setAllowFlight(false));
		context.runCommand("tp @a 0.5 " + HIGH + " 0.5");
		waitForAnswer(context, TICKS_TO_KICK);
		String floating = context.computeOnServer(server -> server.getConfigurationManager().getPlayerList().size() + " "
				+ Internals.get(player(server).playerNetServerHandler, NetHandlerPlayServer.class, "floatingTickCount"));
		context.runOnServer(server -> server.setAllowFlight(true));
		LOGGER.info("In 26.4.1, after {} ticks in the air, there are the players and ticks until a kick: {}", TICKS_TO_KICK, floating);
		check(floating.equals("1 0"), "levitating should not count as flying, was: " + floating);
		give(context, null, 0);
		context.runCommand("tp @a 0.5 " + GROUND + " 0.5");
	}

	/** A connection that remembers what it is to send, of a client without Forge. */
	private static final class PlainConnection extends NetworkManager {
		private final Channel channel = new EmbeddedChannel(new ChannelInboundHandlerAdapter());
		private final List<Packet<?>> sent = new ArrayList<>();

		private PlainConnection() {
			super(EnumPacketDirection.SERVERBOUND);
		}

		@Override
		public Channel channel() {
			return this.channel;
		}

		@Override
		public boolean isLocalChannel() {
			return false;
		}

		@Override
		public void sendPacket(final Packet packet) {
			this.sent.add(packet);
		}
	}

	private static void checkClientsWithoutTheMod(final ClientGameTestContext context) {
		String sent = context.computeOnServer(server -> {
			GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes("plain".getBytes(StandardCharsets.UTF_8)), "plain");
			EntityPlayerMP other = FakePlayerFactory.get(world(server), profile);
			NetHandlerPlayServer before = other.playerNetServerHandler;
			PlainConnection connection = new PlainConnection();
			new NetHandlerPlayServer(server, connection, other);
			for (Potion effect : new Potion[] {Potion.moveSpeed, NewerEffect.GLOWING, NewerEffect.LEVITATION, NewerEffect.SLOW_FALLING}) {
				other.playerNetServerHandler.sendPacket(new S1DPacketEntityEffect(1, new PotionEffect(effect.id, 10)));
				other.playerNetServerHandler.sendPacket(new S1EPacketRemoveEntityEffect(1, new PotionEffect(effect.id, 10)));
			}
			other.playerNetServerHandler = before;
			return Integer.toString(connection.sent.size());
		});
		check(sent.equals("2"), "a client without the mod should only be told of Speed, was told " + sent + " times");
	}

	private static void checkIcons(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			player(server).addPotionEffect(new PotionEffect(NewerEffect.GLOWING.id, 10_000));
			player(server).addPotionEffect(new PotionEffect(NewerEffect.LEVITATION.id, 10_000, 1));
			player(server).addPotionEffect(new PotionEffect(NewerEffect.SLOW_FALLING.id, 10_000));
		});
		context.waitFor("the effects", client -> client.thePlayer.getActivePotionEffects().size() == 3);
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.HUD_EFFECTS, version);
			Settings.choose(context, Features.INVENTORY_EFFECTS, version);
			context.setScreen(() -> new GuiInventory(Minecraft.getMinecraft().thePlayer));
			context.waitForFrames(3);
			String texts = context.computeOnClient(client -> DrawnTexts.of(() -> client.currentScreen.drawScreen(0, 0, 1.0F)).toString());
			check(texts.contains("Levitation II") && texts.contains("Slow Falling") && texts.contains("Glowing"),
					"the inventory should list the effects, was: " + texts);
			String icons = icons(context, "inventory-" + version.id());
			context.setScreen(() -> null);
			context.waitForFrames(3);
			icons += ", " + icons(context, "hud-" + version.id());
			LOGGER.info("In {}, the icons of Glowing, Levitation, and Slow Falling are visible in the inventory and without it: {}", version.id(),
					icons);
			String expected = "true true true, " + (version == GameVersion.VANILLA ? "false false false" : "true true true");
			check(icons.equals(expected), "in " + version.id() + ", which icons are visible should be " + expected + ", was " + icons);
		}
		Settings.choose(context, Features.HUD_EFFECTS, GameVersion.VANILLA);
		Settings.choose(context, Features.INVENTORY_EFFECTS, GameVersion.VANILLA);
		give(context, null, 0);
	}

	/** Whether a screenshot shows each of the effects' pictures, whose pixels are two wide. */
	private static String icons(final ClientGameTestContext context, final String name) {
		context.waitForFrames(2);
		BufferedImage screen = read(context, "version-effects-" + name);
		List<String> visible = new ArrayList<>();
		for (NewerEffect effect : new NewerEffect[] {NewerEffect.GLOWING, NewerEffect.LEVITATION, NewerEffect.SLOW_FALLING}) {
			BufferedImage icon = context.computeOnClient(client -> {
				try {
					return ImageIO.read(client.getResourceManager().getResource(effect.icon()).getInputStream());
				} catch (IOException e) {
					throw new UncheckedIOException(e);
				}
			});
			visible.add(Boolean.toString(contains(screen, icon)));
		}
		return String.join(" ", visible);
	}

	private static boolean contains(final BufferedImage screen, final BufferedImage icon) {
		for (int y = 0; y + 2 * icon.getHeight() <= screen.getHeight(); y++) {
			for (int x = 0; x + 2 * icon.getWidth() <= screen.getWidth(); x++) {
				if (isAt(screen, icon, x, y)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean isAt(final BufferedImage screen, final BufferedImage icon, final int left, final int top) {
		for (int y = 0; y < icon.getHeight(); y++) {
			for (int x = 0; x < icon.getWidth(); x++) {
				int rgb = icon.getRGB(x, y);
				if (rgb >>> 24 == 0xFF && (screen.getRGB(left + 2 * x, top + 2 * y) & 0xFFFFFF) != (rgb & 0xFFFFFF)) {
					return false;
				}
			}
		}
		return true;
	}

	/** Which of a pig with the effect, one with the tag, and one with neither the client is told to outline. */
	private static void checkMarks(final ClientGameTestContext context) {
		context.runCommand("tp @a 0.5 " + GROUND + " 0.5");
		context.waitFor("the player on the ground", client -> client.thePlayer.onGround);
		int[] ids = context.computeOnServer(server -> {
			int[] pigs = new int[3];
			for (int i = 0; i < pigs.length; i++) {
				EntityPig pig = new EntityPig(world(server));
				pig.setPosition(2.5 + 2 * i, GROUND, 6.5);
				world(server).spawnEntityInWorld(pig);
				pigs[i] = pig.getEntityId();
			}
			((EntityPig) world(server).getEntityByID(pigs[0])).addPotionEffect(new PotionEffect(NewerEffect.GLOWING.id, 10_000));
			return pigs;
		});
		String tag = context.computeOnServer(server -> Integer.toString(server.getCommandManager().executeCommand(server,
				"entitydata " + world(server).getEntityByID(ids[1]).getUniqueID() + " {Glowing:1b}")));
		check(tag.equals("1"), "/entitydata should know the tag");
		expectMarks(context, ids, "true true false");
		choose(context, GameVersion.VANILLA);
		expectMarks(context, ids, "false false false");
		choose(context, GameVersion.V26_4_1);
		expectMarks(context, ids, "true true false");
		context.runOnServer(server -> {
			((EntityPig) world(server).getEntityByID(ids[0])).clearActivePotions();
			server.getCommandManager().executeCommand(server, "entitydata " + world(server).getEntityByID(ids[1]).getUniqueID() + " {Glowing:0b}");
		});
		expectMarks(context, ids, "false false false");
		context.runCommand("kill @e[type=Pig]");
	}

	private static void expectMarks(final ClientGameTestContext context, final int[] ids, final String expected) {
		waitForAnswer(context, 6);
		String marked = context.computeOnClient(client -> {
			List<String> marks = new ArrayList<>();
			for (int id : ids) {
				Entity entity = client.theWorld.getEntityByID(id);
				marks.add(entity == null ? "gone" : Boolean.toString(((Glowing) entity).version$isMarked()));
			}
			return String.join(" ", marks);
		});
		check(marked.equals(expected), "the glowing pigs should be " + expected + ", was " + marked);
	}

	private static void checkOutlines(final ClientGameTestContext context, final Course course) {
		choose(context, GameVersion.V26_4_1);
		context.runCommand("time set 18000");
		course.fill(new BlockPos(-6, GROUND, WALL), new BlockPos(6, GROUND + 7, WALL), Blocks.stone.getDefaultState());
		context.runCommand("tp @a 0.5 " + GROUND + " 0.5 0 0");
		context.runOnClient(client -> client.gameSettings.hideGUI = true);
		context.waitTicks(10);
		int none = pixels(context, "none", VersionEffectsGameTest::isWhite);
		int zombie = context.computeOnServer(server -> {
			EntityZombie mob = new EntityZombie(world(server));
			mob.setPosition(0.5, GROUND, WALL + 3.5);
			mob.setCurrentItemOrArmor(0, new ItemStack(Items.iron_sword));
			mob.setCurrentItemOrArmor(4, new ItemStack(Blocks.glass));
			mob.setNoAI(true);
			// OptiFine lets even mobs without AI despawn.
			mob.enablePersistence();
			world(server).spawnEntityInWorld(mob);
			mob.addPotionEffect(new PotionEffect(NewerEffect.GLOWING.id, 10_000, 0, false, false));
			return mob.getEntityId();
		});
		context.waitTicks(20);
		int white = pixels(context, "white", VersionEffectsGameTest::isWhite);
		Settings.choose(context, Features.GLOWING, GameVersion.VANILLA);
		context.waitTicks(10);
		int off = pixels(context, "off", VersionEffectsGameTest::isWhite);
		Settings.choose(context, Features.GLOWING, GameVersion.V26_4_1);
		context.runCommand("scoreboard teams add version");
		context.runCommand("scoreboard teams option version color red");
		context.runOnServer(server -> world(server).getScoreboard().addPlayerToTeam(
				world(server).getEntityByID(zombie).getUniqueID().toString(), "version"));
		context.waitTicks(20);
		int red = pixels(context, "red", VersionEffectsGameTest::isRed);
		int stillWhite = pixels(context, "red-only", VersionEffectsGameTest::isWhite);
		// Far enough away for the client to forget the zombie, and back.
		context.runCommand("tp @a 0.5 " + GROUND + " 150.5");
		context.waitFor("no zombie", client -> client.theWorld.getEntityByID(zombie) == null);
		context.runCommand("tp @a 0.5 " + GROUND + " 0.5 0 0");
		context.waitFor("the zombie", client -> client.theWorld.getEntityByID(zombie) != null);
		context.waitTicks(20);
		int again = pixels(context, "red-again", VersionEffectsGameTest::isRed);
		context.runOnServer(server -> ((EntityZombie) world(server).getEntityByID(zombie))
				.addPotionEffect(new PotionEffect(Potion.invisibility.id, 10_000)));
		context.waitTicks(20);
		int invisible = pixels(context, "invisible", VersionEffectsGameTest::isRed);
		context.runOnServer(server -> {
			world(server).removeEntity(world(server).getEntityByID(zombie));
			EntityItem item = new EntityItem(world(server), 0.5, GROUND + 1.0, WALL + 3.5, new ItemStack(Items.diamond));
			item.motionX = 0.0;
			item.motionZ = 0.0;
			world(server).spawnEntityInWorld(item);
			server.getCommandManager().executeCommand(server, "entitydata " + item.getUniqueID() + " {Glowing:1b}");
		});
		context.waitTicks(20);
		int item = pixelsOfItem(context, "item", VersionEffectsGameTest::isWhite, 1.0);
		context.runOnServer(server -> {
			Entity named = world(server).getEntities(EntityItem.class, other -> other.getEntityItem().getItem() == Items.diamond).get(0);
			named.setCustomNameTag("Somebody");
			named.setAlwaysRenderNameTag(true);
			world(server).getScoreboard().addPlayerToTeam(named.getUniqueID().toString(), "version");
		});
		context.waitTicks(20);
		// The game only shows names together with the rest of the interface.
		int nameless = pixelsOfItem(context, "nameless", VersionEffectsGameTest::isRed, ABOVE_HOTBAR);
		context.runOnClient(client -> client.gameSettings.hideGUI = false);
		int named = pixels(context, "named", VersionEffectsGameTest::isRed, ABOVE_HOTBAR);
		context.runOnClient(client -> client.gameSettings.hideGUI = true);
		context.runOnServer(server -> player(server).addPotionEffect(new PotionEffect(NewerEffect.GLOWING.id, 10_000, 0, false, false)));
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 1);
		context.waitTicks(20);
		int own = pixels(context, "own", VersionEffectsGameTest::isWhite);
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
		context.waitTicks(5);
		int firstPerson = pixels(context, "first-person", VersionEffectsGameTest::isWhite);
		LOGGER.info("In 26.4.1, pixels of outlines behind a wall: {} without anything, {} of a zombie, {} with 1.8.9's version, {} red and {} "
				+ "white with a team, {} red after coming back, {} red of an invisible one, {} of an item, {} red with a team and {} with a name, "
				+ "{} with the own player, {} in first person", none, white, off, red, stillWhite, again, invisible, item, nameless, named, own,
				firstPerson);
		check(none == 0 && off == 0, "without glowing entities, there should be no outlines");
		check(white > 200, "the zombie should have an outline");
		check(red > white * 3 / 4 && stillWhite == 0, "the outline should have the color of the team");
		check(nameless > 10 && named < nameless + 60, "the item's name should have no outline");
		check(again > red / 2 && again < 2 * red, "a client that sees the zombie again should know its color, too");
		check(Math.abs(invisible - red) < red / 5, "an invisible zombie should have the same outline");
		check(item > 10 && item < white, "the item should have an outline from at least one side");
		check(own > item + 300 && firstPerson < own / 3, "the own player should have an outline in third person only");
		give(context, null, 0);
		context.runOnClient(client -> client.gameSettings.hideGUI = false);
	}

	private static boolean isWhite(final int rgb) {
		return (rgb >> 16 & 0xFF) > BRIGHT && (rgb >> 8 & 0xFF) > BRIGHT && (rgb & 0xFF) > BRIGHT;
	}

	private static boolean isRed(final int rgb) {
		return (rgb >> 16 & 0xFF) > BRIGHT && (rgb >> 8 & 0xFF) < 130 && (rgb & 0xFF) < 130;
	}

	private static int pixels(final ClientGameTestContext context, final String name, final IntPredicate isWanted) {
		return pixels(context, name, isWanted, 1.0);
	}

	/** Counts until the turning item has shown a side that is not thin, whose outline would be dark. */
	private static int pixelsOfItem(final ClientGameTestContext context, final String name, final IntPredicate isWanted, final double part) {
		int count = pixels(context, name, isWanted, part);
		for (int turn = 0; turn < 4 && count <= 10; turn++) {
			context.waitTicks(10);
			count = pixels(context, name, isWanted, part);
		}
		return count;
	}

	/** Counts in the upper {@code part} of the picture. */
	private static int pixels(final ClientGameTestContext context, final String name, final IntPredicate isWanted, final double part) {
		context.waitForFrames(2);
		BufferedImage image = read(context, "version-glowing-" + name);
		int count = 0;
		for (int y = 0; y < image.getHeight() * part; y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				count += isWanted.test(image.getRGB(x, y)) ? 1 : 0;
			}
		}
		return count;
	}

	private static BufferedImage read(final ClientGameTestContext context, final String screenshot) {
		try {
			return ImageIO.read(context.takeScreenshot(screenshot));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
