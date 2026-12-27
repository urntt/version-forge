package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.waitForServer;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.VersionDamageGameTest.compare;

import com.google.common.base.Strings;
import com.mojang.authlib.GameProfile;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.DrawnVertices.Batch;
import com.urntt.version.mixin.client.item.TimerAccessor;
import com.urntt.version.survival.MergedOrb;
import com.urntt.version.survival.PearlCooldown;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiEditSign;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.event.ClickEvent;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C01PacketChatMessage;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C12PacketUpdateSign;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Timer;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

/** Measures the rules of newer versions for blocks, items, and spawning that 1.8.9 lacks. */
final class VersionNewerRulesGameTest implements ClientGameTest {
	/** The block layer the player of a superflat world stands in. */
	private static final int GROUND = 4;
	/** Where nothing is around, far enough from the player and close enough to stay loaded. */
	private static final BlockPos SITE = new BlockPos(40, 60, 40);
	private static final BlockPos BED = new BlockPos(2, GROUND, 0);
	private static final double BED_TOP = GROUND + 0.5625;
	private static final double SLIME_TOP = GROUND + 1.0;
	private static final BlockPos SIGN = new BlockPos(0, GROUND, 3);

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		context.runCommand("gamerule fallDamage false");
		GameRuleValues.moveToOrigin(context);
		checkPearls(context);
		checkOrbs(context);
		checkBedSpawn(context);
		checkSigns(context);
		checkTrapdoors(context);
		checkTrapdoorLadder(context);
		checkBedBounce(context);
		checkSlimeBounce(context);
		checkPicking(context);
		checkArmorSwap(context);
		checkChatLength(context);
		context.runCommand("gamerule fallDamage true");
		checkSoftLanding(context);
		checkSpawnLight(context);
		checkReinforcements(context);
		context.leaveWorld();
	}

	private static void setHeld(final ClientGameTestContext context, final ItemStack stack) {
		context.runOnServer(server -> {
			player(server).inventory.clear();
			player(server).inventory.mainInventory[0] = stack;
		});
		context.runOnClient(client -> client.thePlayer.inventory.currentItem = 0);
		context.waitFor("the player to hold " + stack, client -> ItemStack.areItemStacksEqual(client.thePlayer.getHeldItem(), stack));
		waitForAnswer(context, 1);
	}

	/** Uses the held item on a side of a block as a right click does. */
	private static void click(final ClientGameTestContext context, final BlockPos pos, final EnumFacing side, final double up) {
		context.runOnClient(client -> client.playerController.onPlayerRightClick(client.thePlayer, client.theWorld, client.thePlayer.getHeldItem(),
				pos, side, new Vec3(pos).addVector(0.5, up, 0.5)));
		waitForAnswer(context, 2);
	}

	// Ender pearls

	private static void checkPearls(final ClientGameTestContext context) {
		context.runOnClient(client -> client.thePlayer.rotationPitch = -90.0F);
		context.waitTicks(2);
		compare(context, Features.PEARL_COOLDOWN, "the thrown pearls of 10 clicks within 45 ticks, and those left on either side",
				test -> throwPearls(test, 10, 5), "10 6 6", "3 13 13");
		context.runCommand("gamemode 1 @p");
		context.waitFor("creative mode", client -> client.thePlayer.capabilities.isCreativeMode);
		compare(context, Features.PEARL_COOLDOWN, "the same for 2 clicks within 25 ticks in creative mode",
				test -> throwPearls(test, 2, 25), "0 16 16", "2 16 16");
		context.runCommand("gamemode 0 @p");
		context.waitFor("survival mode", client -> !client.thePlayer.capabilities.isCreativeMode);
		compare(context, Features.PEARL_COOLDOWN, "a pearl's overlay 0, 5, 10, and 20 ticks after a throw", VersionNewerRulesGameTest::overlays,
				"none none none none", "20-36 24-36 28-36 none");
		Settings.choose(context, Features.PEARL_COOLDOWN, GameVersion.V26_4_1);
		checkRefusedPearl(context);
		Settings.choose(context, Features.PEARL_COOLDOWN, GameVersion.VANILLA);
	}

	private static String throwPearls(final ClientGameTestContext context, final int clicks, final int distance) {
		setHeld(context, new ItemStack(Items.ender_pearl, 16));
		context.waitTicks(PearlCooldown.TICKS + 5);
		int thrown = 0;
		for (int i = 0; i < clicks; i++) {
			context.runOnClient(client -> client.playerController.sendUseItem(client.thePlayer, client.theWorld, client.thePlayer.getHeldItem()));
			for (int tick = 0; tick < distance; tick++) {
				context.waitTick();
				thrown += catchPearls(context);
			}
		}
		waitForAnswer(context, 2);
		thrown += catchPearls(context);
		return thrown + " " + context.computeOnServer(server -> player(server).getHeldItem().stackSize) + " "
				+ context.computeOnClient(client -> client.thePlayer.getHeldItem().stackSize);
	}

	/** Takes the pearls out of the world before they take the player with them. */
	private static int catchPearls(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			List<Entity> pearls = world(server).getEntities(EntityEnderPearl.class, entity -> !entity.isDead).stream().collect(Collectors.toList());
			pearls.forEach(Entity::setDead);
			return pearls.size();
		});
	}

	private static String overlays(final ClientGameTestContext context) {
		setHeld(context, new ItemStack(Items.ender_pearl, 16));
		context.waitTicks(PearlCooldown.TICKS + 5);
		context.runOnClient(client -> client.playerController.sendUseItem(client.thePlayer, client.theWorld, client.thePlayer.getHeldItem()));
		List<String> overlays = new ArrayList<>();
		for (int ticks : new int[] {0, 5, 5, 10}) {
			// The overlay also counts the part of the tick, so that is left out.
			overlays.add(context.computeOnClient(client -> {
				client.thePlayer.ticksExisted += ticks;
				return overlay(client);
			}));
		}
		context.runOnClient(client -> client.thePlayer.ticksExisted -= 20);
		context.takeScreenshot("version-pearl-cooldown-" + context.computeOnClient(client -> overlay(client).equals("none") ? "1.8.9" : "26.4.1"));
		waitForAnswer(context, 2);
		catchPearls(context);
		return String.join(" ", overlays);
	}

	/** From where to where the overlay of a pearl drawn at a height of 20 goes. */
	private static String overlay(final Minecraft client) {
		Timer timer = ((TimerAccessor) client).version$timer();
		float part = timer.renderPartialTicks;
		timer.renderPartialTicks = 0.0F;
		try {
			List<Batch> batches = DrawnVertices.batches(() -> client.getRenderItem().renderItemOverlayIntoGUI(client.fontRendererObj,
					new ItemStack(Items.ender_pearl), 10, 20, null));
			return batches.isEmpty() ? "none" : batches.stream().map(batch -> {
				check(Math.abs(batch.state.alpha - 127.0F / 255.0F) < 0.002F && batch.state.color[0] == 1.0F, "the overlay should be white");
				return Math.round(batch.vertices.stream().mapToDouble(vertex -> vertex.y).min().getAsDouble()) + "-"
						+ Math.round(batch.vertices.stream().mapToDouble(vertex -> vertex.y).max().getAsDouble());
			}).collect(Collectors.joining(" "));
		} finally {
			timer.renderPartialTicks = part;
		}
	}

	/** A client without the mod throws whenever its player clicks; the server has to give the pearl back. */
	private static void checkRefusedPearl(final ClientGameTestContext context) {
		setHeld(context, new ItemStack(Items.ender_pearl, 16));
		context.waitTicks(PearlCooldown.TICKS + 5);
		context.runOnClient(client -> client.playerController.sendUseItem(client.thePlayer, client.theWorld, client.thePlayer.getHeldItem()));
		waitForAnswer(context, 3);
		int thrown = catchPearls(context);
		context.runOnClient(client -> {
			client.getNetHandler().addToSendQueue(new C08PacketPlayerBlockPlacement(client.thePlayer.getHeldItem()));
			client.thePlayer.getHeldItem().stackSize--;
		});
		waitForAnswer(context, 3);
		thrown += catchPearls(context);
		int left = context.computeOnClient(client -> client.thePlayer.getHeldItem().stackSize);
		LOGGER.info("After a throw that the server refuses, {} pearl flew and the client has {}", thrown, left);
		check(thrown == 1 && left == 15, "the server should give a refused pearl back, but " + thrown + " flew and " + left + " are left");
	}

	// Experience orbs

	private static void checkOrbs(final ClientGameTestContext context) {
		Settings.choose(context, Features.ORB_MERGE, GameVersion.V1_8_9);
		int[] older = context.computeOnServer(VersionNewerRulesGameTest::spawnOrbs);
		waitForServer(context, 45);
		int[] olderLater = context.computeOnServer(server -> countOrbs(world(server)));
		Settings.choose(context, Features.ORB_MERGE, GameVersion.V26_4_1);
		waitForServer(context, 45);
		int[] merged = context.computeOnServer(server -> {
			int[] orbs = countOrbs(world(server));
			killOrbs(world(server));
			return orbs;
		});
		int[] newer = context.computeOnServer(VersionNewerRulesGameTest::spawnOrbs);
		LOGGER.info("200 orbs of 3 and of 7 experience are {} entities in 1.8.9, {} after a while, {} once they merge, and {} in 26.4.1",
				older[0], olderLater[0], merged[0], newer[0]);
		check(older[0] == 200 && olderLater[0] == 200 && older[1] == 1000 && olderLater[1] == 1000, "1.8.9 should merge no orbs");
		check(merged[0] == 40 && merged[1] == 1000, "orbs should merge, but there are " + Arrays.toString(merged));
		check(newer[0] < 150 && newer[0] >= 40 && newer[1] == 1000, "new orbs should merge, but there are " + Arrays.toString(newer));

		String saved = context.computeOnServer(server -> {
			killOrbs(world(server));
			EntityXPOrb orb = orb(world(server), SITE, 3);
			((MergedOrb) orb).version$setCount(5);
			NBTTagCompound nbt = new NBTTagCompound();
			orb.writeToNBT(nbt);
			EntityXPOrb loaded = orb(world(server), SITE, 1);
			loaded.readFromNBT(nbt);
			return ((MergedOrb) loaded).version$count() + " of " + loaded.getXpValue();
		});
		check(saved.equals("5 of 3"), "an orb should remember how many it is, but was " + saved);
		checkCollecting(context);
		Settings.choose(context, Features.ORB_MERGE, GameVersion.VANILLA);
	}

	/**
	 * The number of entities and their experience in total. Only orbs with the same experience and the same rest of their id
	 * divided by 40 merge.
	 */
	private static int[] spawnOrbs(final MinecraftServer server) {
		for (int i = 0; i < 200; i++) {
			EntityXPOrb orb = orb(world(server), SITE, i % 2 == 0 ? 3 : 7);
			orb.motionX = 0.0;
			orb.motionY = 0.0;
			orb.motionZ = 0.0;
			world(server).spawnEntityInWorld(orb);
		}
		return countOrbs(world(server));
	}

	private static EntityXPOrb orb(final World world, final BlockPos pos, final int value) {
		return new EntityXPOrb(world, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, value);
	}

	private static int[] countOrbs(final World world) {
		List<EntityXPOrb> orbs = world.getEntities(EntityXPOrb.class, orb -> !orb.isDead);
		return new int[] {orbs.size(), orbs.stream().mapToInt(orb -> orb.getXpValue() * ((MergedOrb) orb).version$count()).sum()};
	}

	private static void killOrbs(final World world) {
		world.getEntities(EntityXPOrb.class, orb -> true).forEach(Entity::setDead);
	}

	/** Each player who touches an orb of three gets one of them, and every client goes on showing the rest. */
	private static void checkCollecting(final ClientGameTestContext context) {
		int id = context.computeOnServer(server -> {
			EntityXPOrb orb = orb(world(server), new BlockPos(0, GROUND + 3, 6), 3);
			((MergedOrb) orb).version$setCount(3);
			world(server).spawnEntityInWorld(orb);
			player(server).experienceTotal = 0;
			return orb.getEntityId();
		});
		context.waitFor("the orb", client -> client.theWorld.getEntityByID(id) != null);
		List<String> steps = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			Entity shown = context.computeOnClient(client -> client.theWorld.getEntityByID(id));
			context.runOnServer(server -> {
				player(server).xpCooldown = 0;
				((EntityXPOrb) world(server).getEntityByID(id)).onCollideWithPlayer(player(server));
				// Until the next step it only lies there.
				player(server).xpCooldown = 1000;
			});
			waitForAnswer(context, 3);
			String client = context.computeOnClient(game -> {
				Entity orb = game.theWorld.getEntityByID(id);
				return orb == null || orb.isDead ? "gone" : orb == shown ? "kept" : "shown";
			});
			steps.add(context.computeOnServer(server -> player(server).experienceTotal) + " " + client);
		}
		context.runOnServer(server -> player(server).xpCooldown = 0);
		LOGGER.info("Collecting three merged orbs: {}", steps);
		check(steps.equals(Arrays.asList("3 shown", "6 shown", "9 gone")), "merged orbs should be collected one by one, but were " + steps);
	}

	// Beds

	private static void checkBedSpawn(final ClientGameTestContext context) {
		setHeld(context, null);
		placeBed(context, BED);
		compare(context, Features.BED_SPAWN, "the place to respawn after clicking a bed by day from 2 and from 8 blocks, and with a block above it", test -> {
			List<String> spawns = new ArrayList<>();
			for (int i = 0; i < 3; i++) {
				int step = i;
				spawns.add(test.computeOnServer(server -> {
					EntityPlayerMP player = player(server);
					player.setSpawnPoint(null, false);
					world(server).setBlockState(BED.up(), (step == 2 ? Blocks.stone : Blocks.air).getDefaultState());
					double before = player.posX;
					player.posX = step == 1 ? BED.getX() + 8.5 : before;
					clickBed(server);
					player.posX = before;
					world(server).setBlockToAir(BED.up());
					return player.getBedLocation(0) == null ? "none" : player.getBedLocation(0).equals(BED.south()) ? "head" : "elsewhere";
				}));
			}
			return String.join(" ", spawns);
		}, "none none none", "head none none");
		waitForAnswer(context, 2);
		try (ChatRecorder chat = new ChatRecorder()) {
			Settings.choose(context, Features.BED_SPAWN, GameVersion.V26_4_1);
			context.runOnServer(server -> {
				player(server).setSpawnPoint(null, false);
				clickBed(server);
				clickBed(server);
			});
			waitForAnswer(context, 2);
			String text = chat.toString();
			LOGGER.info("Clicking a bed twice says {}", text);
			check(text.indexOf("Respawn point set") > 0 && text.indexOf("Respawn point set") == text.lastIndexOf("Respawn point set"),
					"the chat should tell of the new place to respawn once, but says " + text);
		}
		Settings.choose(context, Features.BED_SPAWN, GameVersion.VANILLA);
		context.runOnServer(server -> player(server).setSpawnPoint(null, false));
	}

	/** A bed whose head is south of its foot. */
	private static void placeBed(final ClientGameTestContext context, final BlockPos foot) {
		context.runOnServer(server -> {
			world(server).setBlockState(foot, Blocks.bed.getStateFromMeta(0), 2);
			world(server).setBlockState(foot.south(), Blocks.bed.getStateFromMeta(8), 2);
		});
		context.waitFor("the bed", client -> client.theWorld.getBlockState(foot.south()).getBlock() == Blocks.bed);
	}

	private static void clickBed(final MinecraftServer server) {
		Blocks.bed.onBlockActivated(world(server), BED, world(server).getBlockState(BED), player(server), EnumFacing.UP, 0.5F, 0.5F, 0.5F);
	}

	private static void checkBedBounce(final ClientGameTestContext context) {
		// What Entity.collideWithNormalFace of 26.4.1 makes of the speed after 5 blocks, moved tick by tick.
		compare(context, Features.BED_BOUNCE, "how high a player bounces who falls 5 blocks onto a bed", test -> bounce(test, BED_TOP, false), "0", "2.036");
		compare(context, Features.BED_BOUNCE, "the same while sneaking", test -> bounce(test, BED_TOP, true), "0", "0");
		compare(context, Features.BED_BOUNCE, "how high a pig bounces", test -> bouncePig(test, BED_TOP), "0", "2.036");
		replaceBed(context, Blocks.air);
	}

	/** Puts {@code block} where the bed was, and the player beside it. */
	private static void replaceBed(final ClientGameTestContext context, final Block block) {
		context.runCommand("tp @a 0.5 " + GROUND + " 0.5");
		context.runOnServer(server -> {
			world(server).setBlockState(BED.south(), block.getDefaultState(), 2);
			world(server).setBlockState(BED, block.getDefaultState(), 2);
		});
		context.waitFor("the player on the ground, and the blocks", client -> client.thePlayer.onGround
				&& client.theWorld.getBlockState(BED).getBlock() == block);
	}

	private static void checkSlimeBounce(final ClientGameTestContext context) {
		replaceBed(context, Blocks.slime_block);
		// What the bounces of both versions make of the speed after 5 blocks, calculated tick by tick.
		compare(context, Features.SLIME_BOUNCE, "how high a player bounces who falls 5 blocks onto slime", test -> bounce(test, SLIME_TOP, false),
				"3.529", "3.623");
		compare(context, Features.SLIME_BOUNCE, "the same while sneaking", test -> bounce(test, SLIME_TOP, true), "0", "0");
		compare(context, Features.SLIME_BOUNCE, "how high a pig bounces", test -> bouncePig(test, SLIME_TOP), "3.529", "3.623");
		compare(context, Features.SLIME_BOUNCE, "how high a dropped item bounces that falls 5 blocks, 0.1, and 0.02",
				test -> bounceItem(test, 5.0) + " " + bounceItem(test, 0.1) + " " + bounceItem(test, 0.02), "0 0 0", "2.119 0.048 0");
		replaceBed(context, Blocks.air);
	}

	private static String bounceItem(final ClientGameTestContext context, final double height) {
		return context.computeOnServer(server -> {
			EntityItem item = new EntityItem(world(server), BED.getX() + 0.5, SLIME_TOP + height, 1.0, new ItemStack(Items.apple));
			item.motionX = 0.0;
			item.motionY = 0.0;
			item.motionZ = 0.0;
			boolean landed = false;
			double highest = 0.0;
			for (int tick = 0; tick < 60; tick++) {
				item.onUpdate();
				landed |= item.onGround;
				highest = landed ? Math.max(highest, item.posY - SLIME_TOP) : 0.0;
			}
			check(landed, "the item should land on the slime");
			return format(highest);
		});
	}

	private static String bounce(final ClientGameTestContext context, final double top, final boolean sneaks) {
		if (sneaks) {
			context.holdKey(settings -> settings.keyBindSneak);
		}
		context.runCommand("tp @a " + (BED.getX() + 0.5) + " " + (top + 5.0) + " 1 0 0");
		context.waitFor("the player above the bed", client -> client.thePlayer.posX == BED.getX() + 0.5 && client.thePlayer.posY > top + 4.0);
		boolean landed = false;
		double highest = 0.0;
		for (int tick = 0; tick < 40; tick++) {
			double height = context.computeOnClient(client -> client.thePlayer.posY) - top;
			landed |= height < 1.0E-6;
			highest = landed ? Math.max(highest, height) : 0.0;
			context.waitTick();
		}
		if (sneaks) {
			context.releaseKey(settings -> settings.keyBindSneak);
		}
		check(landed, "the player should land there");
		return format(highest);
	}

	/** Moved at once by the server, so that its ticks are not missed. */
	private static String bouncePig(final ClientGameTestContext context, final double top) {
		return context.computeOnServer(server -> {
			EntityPig pig = pig(world(server), BED.getX() + 0.5, top + 5.0, 1.0);
			boolean landed = false;
			double highest = 0.0;
			for (int tick = 0; tick < 60; tick++) {
				pig.moveEntityWithHeading(0.0F, 0.0F);
				landed |= pig.onGround;
				highest = landed ? Math.max(highest, pig.posY - top) : 0.0;
			}
			check(landed, "the pig should land there");
			return format(highest);
		});
	}

	private static EntityPig pig(final World world, final double x, final double y, final double z) {
		EntityPig pig = new EntityPig(world);
		pig.setPosition(x, y, z);
		return pig;
	}

	private static void checkSoftLanding(final ClientGameTestContext context) {
		compare(context, Features.SOFT_LANDING, "the damage of a fall of 13.5 blocks onto stone, hay, and a bed", test -> test.computeOnServer(server -> {
			WorldServer world = world(server);
			List<String> damages = new ArrayList<>();
			for (IBlockState floor : new IBlockState[] {Blocks.stone.getDefaultState(), Blocks.hay_block.getDefaultState(),
					Blocks.bed.getStateFromMeta(0)}) {
				world.setBlockState(SITE, floor, 2);
				double top = SITE.getY() + (floor.getBlock() == Blocks.bed ? 0.5625 : 1.0);
				EntityPig pig = pig(world, SITE.getX() + 0.5, top + 13.5, SITE.getZ() + 0.5);
				pig.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(100.0);
				pig.setHealth(100.0F);
				for (int tick = 0; tick < 60; tick++) {
					pig.moveEntityWithHeading(0.0F, 0.0F);
				}
				check(pig.onGround, "the pig should land");
				damages.add(Integer.toString(Math.round(pig.getMaxHealth() - pig.getHealth())));
			}
			world.setBlockToAir(SITE);
			return String.join(" ", damages);
		}), "11 11 11", "11 3 4");
	}

	// Signs

	private static void checkSigns(final ClientGameTestContext context) {
		compare(context, Features.SIGN_EDIT, "whether a click opens a sign, one with a command, one with a name, one in adventure mode, one with a writer, and one whose writer left",
				test -> {
					List<String> opened = new ArrayList<>();
					IChatComponent command = new ChatComponentText("Click").setChatStyle(new ChatStyle().setChatClickEvent(
							new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/time query day")));
					opened.add(opens(test, new ChatComponentText("One"), server -> { }));
					opened.add(opens(test, command, server -> { }));
					opened.add(opens(test, new ChatComponentTranslation("tile.stone.name"), server -> { }));
					test.runOnServer(server -> player(server).capabilities.allowEdit = false);
					opened.add(opens(test, new ChatComponentText("One"), server -> { }));
					test.runOnServer(server -> player(server).capabilities.allowEdit = true);
					FakePlayer writer = test.computeOnServer(server -> new FakePlayer(world(server), new GameProfile(new UUID(0L, 1L), "Writer")));
					opened.add(opens(test, new ChatComponentText("One"), server -> {
						writer.setPosition(SIGN.getX(), SIGN.getY(), SIGN.getZ());
						world(server).playerEntities.add(writer);
						sign(world(server)).setPlayer(writer);
					}));
					test.runOnServer(server -> world(server).playerEntities.remove(writer));
					opened.add(opens(test, new ChatComponentText("One"), server -> sign(world(server)).setPlayer(writer)));
					return String.join(" ", opened);
				}, "no no no no no no", "yes no no no no yes");

		Settings.choose(context, Features.SIGN_EDIT, GameVersion.V26_4_1);
		placeSign(context, new ChatComponentText("One"), server -> { });
		clickSign(context);
		context.runOnClient(client -> {
			Internals.call(Internals.method(GuiEditSign.class, "keyTyped", char.class, int.class), client.currentScreen, '!', 0);
			client.displayGuiScreen(null);
		});
		waitForAnswer(context, 2);
		String written = signText(context);
		// Without another click, the server takes no more.
		context.runOnClient(client -> client.getNetHandler().addToSendQueue(new C12PacketUpdateSign(SIGN, new IChatComponent[] {
				new ChatComponentText("Fake"), new ChatComponentText(""), new ChatComponentText(""), new ChatComponentText("")})));
		waitForAnswer(context, 2);
		String later = signText(context);
		clickSign(context);
		context.runOnClient(client -> {
			Internals.call(Internals.method(GuiEditSign.class, "keyTyped", char.class, int.class), client.currentScreen, '?', 0);
			client.displayGuiScreen(null);
		});
		waitForAnswer(context, 2);
		String again = signText(context);
		LOGGER.info("A sign that says One is changed to {}, to {} without a click, and to {} with another one", written, later, again);
		check(written.equals("One! One!") && later.equals("One! One!") && again.equals("One!? One!?"), "the sign should be One!, One!, and One!?, but was "
				+ written + ", " + later + ", " + again);
		Settings.choose(context, Features.SIGN_EDIT, GameVersion.VANILLA);
		context.runOnServer(server -> world(server).setBlockToAir(SIGN));
	}

	private static TileEntitySign sign(final World world) {
		return (TileEntitySign) world.getTileEntity(SIGN);
	}

	private static void placeSign(final ClientGameTestContext context, final IChatComponent text,
			final Consumer<MinecraftServer> prepare) {
		context.runOnServer(server -> {
			world(server).setBlockToAir(SIGN);
			world(server).setBlockState(SIGN, Blocks.standing_sign.getDefaultState());
			sign(world(server)).signText[0] = text;
			world(server).markBlockForUpdate(SIGN);
			prepare.accept(server);
		});
		String shown = context.computeOnClient(client -> text.getUnformattedText());
		context.waitFor("the sign", client -> client.theWorld.getTileEntity(SIGN) instanceof TileEntitySign
				&& sign(client.theWorld).signText[0].getUnformattedText().equals(shown));
	}

	private static String opens(final ClientGameTestContext context, final IChatComponent text,
			final Consumer<MinecraftServer> prepare) {
		placeSign(context, text, prepare);
		clickSign(context);
		boolean isOpen = context.computeOnClient(client -> client.currentScreen instanceof GuiEditSign);
		// Its text stays as it is.
		context.setScreen(() -> null);
		waitForAnswer(context, 2);
		return isOpen ? "yes" : "no";
	}

	private static void clickSign(final ClientGameTestContext context) {
		click(context, SIGN, EnumFacing.NORTH, 0.5);
	}

	private static String signText(final ClientGameTestContext context) {
		return context.computeOnServer(server -> sign(world(server)).signText[0].getUnformattedText()) + " "
				+ context.computeOnClient(client -> sign(client.theWorld).signText[0].getUnformattedText());
	}

	// Trapdoors

	private static void checkTrapdoors(final ClientGameTestContext context) {
		BlockPos wall = new BlockPos(0, GROUND + 1, 3);
		BlockPos ground = new BlockPos(2, GROUND - 1, 2);
		compare(context, Features.FREE_TRAPDOOR, "trapdoors at a wall, without it, on the ground, below a ceiling, and next to a redstone block", test -> {
			List<String> states = new ArrayList<>();
			test.runOnServer(server -> world(server).setBlockState(wall, Blocks.stone.getDefaultState()));
			test.waitFor("the wall", client -> client.theWorld.getBlockState(wall).getBlock() == Blocks.stone);
			setHeld(test, new ItemStack(Blocks.trapdoor, 16));
			click(test, wall, EnumFacing.NORTH, 0.25);
			states.add(trapdoor(test, wall.north()));
			test.runOnServer(server -> world(server).setBlockToAir(wall));
			states.add(trapdoor(test, wall.north()));
			test.runOnServer(server -> world(server).setBlockToAir(wall.north()));
			click(test, ground, EnumFacing.UP, 1.0);
			states.add(trapdoor(test, ground.up()));
			test.runOnServer(server -> {
				world(server).setBlockToAir(ground.up());
				world(server).setBlockState(wall.up(), Blocks.stone.getDefaultState());
			});
			test.waitFor("the ceiling", client -> client.theWorld.getBlockState(wall.up()).getBlock() == Blocks.stone);
			click(test, wall.up(), EnumFacing.DOWN, 0.0);
			states.add(trapdoor(test, wall));
			test.runOnServer(server -> {
				world(server).setBlockToAir(wall);
				world(server).setBlockToAir(wall.up());
				world(server).setBlockState(ground.up().east(), Blocks.redstone_block.getDefaultState());
			});
			test.waitFor("the redstone block", client -> client.theWorld.getBlockState(ground.up().east()).getBlock() == Blocks.redstone_block);
			click(test, ground, EnumFacing.UP, 1.0);
			states.add(trapdoor(test, ground.up()));
			test.runOnServer(server -> {
				world(server).setBlockToAir(ground.up());
				world(server).setBlockToAir(ground.up().east());
			});
			test.runCommand("tp @a 0.5 " + GROUND + " 0.5 0 0");
			return String.join(", ", states);
		}, "north bottom closed, none, none, none, none",
				"north bottom closed, north bottom closed, north bottom closed, north top closed, north bottom open");
	}

	/** The same on both sides, or both. */
	private static String trapdoor(final ClientGameTestContext context, final BlockPos pos) {
		waitForAnswer(context, 2);
		String onServer = context.computeOnServer(server -> trapdoor(world(server).getBlockState(pos)));
		String onClient = context.computeOnClient(client -> trapdoor(client.theWorld.getBlockState(pos)));
		return onServer.equals(onClient) ? onServer : onServer + " / " + onClient;
	}

	private static String trapdoor(final IBlockState state) {
		return state.getBlock() != Blocks.trapdoor ? "none" : state.getValue(BlockTrapDoor.FACING) + " " + state.getValue(BlockTrapDoor.HALF)
				+ (state.getValue(BlockTrapDoor.OPEN) ? " open" : " closed");
	}

	/**
	 * Climbs a ladder of 3 blocks along a wall of 4, whose top is behind an open trapdoor. That is thicker than 1.8.9's ladder,
	 * so there the player would bump into it from below.
	 */
	private static void checkTrapdoorLadder(final ClientGameTestContext context) {
		Settings.choose(context, Features.LADDER_SHAPE, GameVersion.V26_4_1);
		compare(context, Features.TRAPDOOR_LADDER, "whether a player gets past a trapdoor above a ladder, and past one that opens to the other side",
				test -> climb(test, EnumFacing.NORTH) + " " + climb(test, EnumFacing.EAST), "no no", "yes no");
		Settings.choose(context, Features.LADDER_SHAPE, GameVersion.VANILLA);
		context.runOnServer(server -> {
			for (int height = 0; height < 4; height++) {
				world(server).setBlockToAir(new BlockPos(0, GROUND + height, 3));
				world(server).setBlockToAir(new BlockPos(0, GROUND + height, 4));
			}
		});
	}

	private static String climb(final ClientGameTestContext context, final EnumFacing facing) {
		BlockPos top = new BlockPos(0, GROUND + 3, 3);
		context.runCommand("tp @a 0.5 " + GROUND + " 0.5 0 0");
		context.runOnServer(server -> {
			for (int height = 0; height < 4; height++) {
				world(server).setBlockState(new BlockPos(0, GROUND + height, 4), Blocks.stone.getDefaultState());
				if (height < 3) {
					world(server).setBlockState(new BlockPos(0, GROUND + height, 3),
							Blocks.ladder.getDefaultState().withProperty(BlockLadder.FACING, EnumFacing.NORTH));
				}
			}
			world(server).setBlockState(top, Blocks.trapdoor.getDefaultState().withProperty(BlockTrapDoor.FACING, facing)
					.withProperty(BlockTrapDoor.OPEN, true), 2);
		});
		context.waitFor("the trapdoor", client -> client.theWorld.getBlockState(top).getBlock() == Blocks.trapdoor
				&& client.theWorld.getBlockState(top).getValue(BlockTrapDoor.FACING) == facing && client.thePlayer.posZ < 1.0);
		context.holdKey(settings -> settings.keyBindForward);
		double highest = 0.0;
		for (int tick = 0; tick < 70; tick++) {
			context.waitTick();
			highest = Math.max(highest, context.computeOnClient(client -> client.thePlayer.posY));
		}
		context.releaseKey(settings -> settings.keyBindForward);
		LOGGER.info("Climbing towards a trapdoor that faces {} gets to {}", facing, highest);
		check(highest > GROUND + 2.5, "the player should climb the ladder, but got to " + highest);
		return highest >= GROUND + 4 ? "yes" : "no";
	}

	// The inventory

	private static void checkPicking(final ClientGameTestContext context) {
		BlockPos stone = new BlockPos(0, GROUND + 1, 3);
		context.runCommand("tp @a 0.5 " + GROUND + " 0.5 0 0");
		context.runOnServer(server -> world(server).setBlockState(stone, Blocks.stone.getDefaultState()));
		context.waitFor("the stone under the crosshair", client -> client.objectMouseOver != null && stone.equals(client.objectMouseOver.getBlockPos()));
		ItemStack enchanted = new ItemStack(Items.iron_sword);
		enchanted.addEnchantment(Enchantment.sharpness, 1);
		compare(context, Features.PICK_INVENTORY, "the selected slot, its item, and the item in slot 20 after picking stone", test -> {
			List<String> picked = new ArrayList<>();
			picked.add(pick(test, 5, null, 4));
			picked.add(pick(test, 20, null, 4));
			picked.add(pick(test, 20, enchanted, 4));
			picked.add(pick(test, -1, null, 4));
			return String.join(", ", picked);
		}, "5 stone none, 4 dirt stone, 4 sword stone, 4 none none", "5 stone none, 6 stone none, 5 stone dirt, 4 none none");
		context.runOnServer(server -> world(server).setBlockToAir(stone));
	}

	/** With a sword in slot 4, the hotbar is full, else slot 6 is the first empty one after the selected one. */
	private static String pick(final ClientGameTestContext context, final int stoneSlot, final ItemStack sword, final int selected) {
		context.runOnServer(server -> {
			InventoryPlayer inventory = player(server).inventory;
			inventory.clear();
			for (int slot = 0; slot < 9; slot++) {
				inventory.mainInventory[slot] = sword == null && slot > 5 ? null : new ItemStack(Blocks.dirt);
			}
			inventory.mainInventory[4] = sword == null ? null : sword.copy();
			if (stoneSlot >= 0) {
				inventory.mainInventory[stoneSlot] = new ItemStack(Blocks.stone, 7);
			}
			if (sword == null && stoneSlot == 20) {
				inventory.mainInventory[4] = new ItemStack(Blocks.dirt);
			}
		});
		waitForAnswer(context, 2);
		context.runOnClient(client -> {
			client.thePlayer.inventory.currentItem = selected;
			Internals.call(Internals.method(Minecraft.class, "middleClickMouse"), client);
		});
		waitForAnswer(context, 3);
		String onClient = context.computeOnClient(client -> picked(client.thePlayer.inventory));
		String onServer = context.computeOnServer(server -> picked(player(server).inventory));
		return onClient.equals(onServer) ? onClient : onClient + " / " + onServer;
	}

	private static String picked(final InventoryPlayer inventory) {
		return inventory.currentItem + " " + name(inventory.getCurrentItem()) + " " + name(inventory.mainInventory[20]);
	}

	private static String name(final ItemStack stack) {
		return stack == null ? "none" : stack.getItem() == Items.iron_sword ? "sword" : Item.itemRegistry.getNameForObject(stack.getItem()).getResourcePath();
	}

	private static void checkArmorSwap(final ClientGameTestContext context) {
		context.runOnClient(client -> client.thePlayer.rotationPitch = -90.0F);
		context.waitFor("nothing under the crosshair", client -> client.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.MISS);
		compare(context, Features.ARMOR_SWAP, "the held and the worn armor after using it with nothing, with other, and with the same armor", test ->
				String.join(", ", putOn(test, Items.diamond_chestplate, null), putOn(test, Items.diamond_chestplate, Items.iron_chestplate),
						putOn(test, Items.golden_boots, Items.iron_boots), putOn(test, Items.iron_helmet, Items.iron_helmet)),
				"none diamond_chestplate, diamond_chestplate iron_chestplate, golden_boots iron_boots, iron_helmet iron_helmet",
				"none diamond_chestplate, iron_chestplate diamond_chestplate, iron_boots golden_boots, iron_helmet iron_helmet");
		context.runOnServer(server -> player(server).inventory.clear());
	}

	private static String putOn(final ClientGameTestContext context, final Item held, final Item worn) {
		setHeld(context, new ItemStack(held));
		int position = EntityLiving.getArmorPosition(new ItemStack(held));
		context.runOnServer(server -> player(server).setCurrentItemOrArmor(position, worn == null ? null : new ItemStack(worn)));
		waitForAnswer(context, 2);
		context.runOnClient(client -> Internals.call(Internals.method(Minecraft.class, "rightClickMouse"), client));
		waitForAnswer(context, 3);
		String onClient = context.computeOnClient(client -> armor(client.thePlayer, position));
		String onServer = context.computeOnServer(server -> armor(player(server), position));
		return onClient.equals(onServer) ? onClient : onClient + " / " + onServer;
	}

	private static String armor(final EntityPlayer player, final int position) {
		return name(player.getHeldItem()) + " " + name(player.getEquipmentInSlot(position));
	}

	// The chat

	private static void checkChatLength(final ClientGameTestContext context) {
		compare(context, Features.CHAT_LENGTH, "how much of 300 letters the chat field takes, and arrives", test -> {
			String letters = Strings.repeat("a", 300);
			test.setScreen(GuiChat::new);
			int typed = test.computeOnClient(client -> {
				GuiTextField field = (GuiTextField) Internals.get(client.currentScreen, GuiChat.class, "inputField");
				field.setText(letters);
				return field.getText().length();
			});
			test.setScreen(() -> null);
			try (ChatRecorder chat = new ChatRecorder()) {
				test.sendChat(letters);
				test.waitFor("the message", client -> chat.contains("aaa"));
				int arrived = (int) chat.toString().chars().filter(letter -> letter == 'a').count();
				int inName = (int) test.computeOnClient(client -> client.thePlayer.getName()).chars().filter(letter -> letter == 'a').count();
				return typed + " " + (arrived - inName);
			}
		}, "100 100", "256 256");
		// In one's own world, messages are not written into packets.
		compare(context, Features.CHAT_LENGTH, "whether a server reads messages of 100, 101, 256, and 257 letters", test -> test.computeOnServer(server -> {
			List<String> read = new ArrayList<>();
			for (int length : new int[] {100, 101, 256, 257}) {
				PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
				buffer.writeString(Strings.repeat("a", length));
				C01PacketChatMessage message = new C01PacketChatMessage();
				try {
					message.readPacketData(buffer);
					read.add(Boolean.toString(message.getMessage().length() == length));
				} catch (IOException | DecoderException e) {
					read.add("refused");
				}
			}
			return String.join(" ", read);
		}), "true refused refused refused", "true true true refused");
	}

	// Spawning

	/** Tries to spawn zombies along a dark tunnel with a torch at its end. */
	private static void checkSpawnLight(final ClientGameTestContext context) {
		compare(context, Features.SPAWN_DARK, "the light of blocks in which zombies spawn", test -> test.computeOnServer(server -> {
			WorldServer world = world(server);
			for (BlockPos.MutableBlockPos pos : BlockPos.getAllInBoxMutable(SITE.add(-1, -1, -1), SITE.add(17, 3, 1))) {
				boolean isInside = pos.getZ() == SITE.getZ() && pos.getY() >= SITE.getY() && pos.getY() < SITE.getY() + 2 && pos.getX() >= SITE.getX()
						&& pos.getX() < SITE.getX() + 17;
				world.setBlockState(pos.getImmutable(), (isInside ? Blocks.air : Blocks.stone).getDefaultState(), 2);
			}
			world.setBlockState(SITE, Blocks.torch.getDefaultState(), 2);
			EntityZombie zombie = new EntityZombie(world);
			List<String> lights = new ArrayList<>();
			for (int distance = 16; distance > 0; distance--) {
				BlockPos pos = SITE.east(distance);
				check(world.getLightFor(EnumSkyBlock.SKY, pos) == 0, "the tunnel should be dark");
				zombie.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
				int spawned = 0;
				for (int i = 0; i < 300; i++) {
					spawned += (Boolean) Internals.call(Internals.method(EntityMob.class, "isValidLightLevel"), zombie) ? 1 : 0;
				}
				String light = Integer.toString(world.getLightFor(EnumSkyBlock.BLOCK, pos));
				if (spawned > 0 && !lights.contains(light)) {
					lights.add(light);
				}
			}
			for (BlockPos.MutableBlockPos pos : BlockPos.getAllInBoxMutable(SITE.add(-1, -1, -1), SITE.add(17, 3, 1))) {
				world.setBlockState(pos.getImmutable(), Blocks.air.getDefaultState(), 2);
			}
			return String.join(" ", lights);
		}), "0 1 2 3 4 5 6 7", "0");
	}

	/** A zombie that always calls others is hurt at night, where nothing lights the ground, and where light 5 does. */
	private static void checkReinforcements(final ClientGameTestContext context) {
		context.runCommand("time set 18000");
		context.runCommand("difficulty 3");
		compare(context, Features.SPAWN_DARK, "the zombies that come without light and with light 5", test -> test.computeOnServer(server ->
				callZombies(world(server), player(server), 0) + " " + callZombies(world(server), player(server), 5)), "1 1", "1 0");
		context.runCommand("difficulty 0");
		context.runCommand("time set 1000");
	}

	private static int callZombies(final WorldServer world, final EntityPlayerMP player, final int light) {
		world.setSkylightSubtracted(world.calculateSkylightSubtracted(1.0F));
		check(world.getDifficulty() == EnumDifficulty.HARD, "the world should be hard");
		BlockPos center = new BlockPos(0, GROUND, 0);
		setLight(world, center, light);
		EntityZombie zombie = new EntityZombie(world);
		zombie.setPosition(0.5, GROUND, 0.5);
		zombie.getEntityAttribute((IAttribute) Internals.get(null, EntityZombie.class, "reinforcementChance")).setBaseValue(1.0);
		zombie.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(100.0);
		zombie.setHealth(100.0F);
		zombie.attackEntityFrom(DamageSource.causePlayerDamage(player), 1.0F);
		setLight(world, center, 0);
		List<EntityZombie> called = world.getEntities(EntityZombie.class, other -> !other.isDead);
		called.forEach(Entity::setDead);
		return called.size();
	}

	private static void setLight(final World world, final BlockPos center, final int light) {
		for (BlockPos pos : BlockPos.getAllInBox(center.add(-41, 0, -41), center.add(41, 0, 41))) {
			world.setLightFor(EnumSkyBlock.BLOCK, pos, light);
		}
	}

	private static String format(final double number) {
		return number == 0.0 ? "0" : Double.toString(Math.round(number * 1000.0) / 1000.0);
	}
}
