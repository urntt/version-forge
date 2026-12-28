package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.Course.GROUND;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.DrawnItems.DrawnItem;
import com.urntt.version.hand.Offhand;
import com.urntt.version.hand.TwoHandedPlayer;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.gui.inventory.GuiCrafting;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S04PacketEntityEquipment;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import org.lwjgl.input.Keyboard;
import org.lwjgl.util.vector.Matrix4f;

/** Uses, moves, and draws what is in the offhand, and looks at the hands of another player. */
final class VersionHandsGameTest implements ClientGameTest {
	private static final int NOTICE_TICKS = 3;
	private static final int EAT_TICKS = 40;
	private static final int DRAW_TICKS = 25;
	private static final int HUNGRY = 10;
	private static final int SKY = -90;
	private static final int DOWN = 90;
	private static final int AHEAD = 30;
	private static final float SCALE = 0.0625F;
	private static final double PRECISION = 5.0E-4;
	private static final BlockPos FEET = new BlockPos(0, GROUND, 0);
	private static final int OTHER_SLOT = 9;
	/** Where the slot of the offhand is in the windows of the inventory and of creative mode. */
	private static final int SLOT_X = 80;
	private static final int SLOT_Y = 62;
	private static final int CREATIVE_SLOT_X = 82;
	private static final int CREATIVE_SLOT_Y = 20;
	private static final int HALF_SLOT = 8;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		course.stand(0.5, GROUND, 0.5, 0.0F);
		checkWithoutOffhand(context);
		Settings.choose(context, Features.OFFHAND, GameVersion.V26_4_1);
		checkClicks(context, course);
		checkWindows(context);
		checkCreativeWindow(context);
		checkInventory(context);
		checkFirstPerson(context);
		checkThirdPerson(context);
		checkArms(context);
		checkHotbar(context);
		checkOtherPlayer(context);
		checkNewerServer(context);
		takeScreenshots(context);
		checkSaving(context);
		context.leaveWorld();
	}

	/** The server keeps nothing in a hand that does not exist. */
	private static void checkWithoutOffhand(final ClientGameTestContext context) {
		hold(context, new ItemStack(Items.stick), null);
		tapSwapKey(context);
		expect(context, "1 stick | null", "the swap key should do nothing in 1.8.9");
		context.runOnServer(server -> Offhand.set(player(server), new ItemStack(Items.apple)));
		GameRuleValues.waitForServer(context, NOTICE_TICKS);
		context.waitFor("the client to hear that 1.8.9 has no offhand", client -> hands(client.thePlayer).equals("1 stick | null"));
		expect(context, "1 stick | null", "1.8.9 should have no offhand");
		check(context.computeOnServer(server -> player(server).inventory.hasItem(Items.apple)), "the item should be given back");
	}

	private static void checkClicks(final ClientGameTestContext context, final Course course) {
		hold(context, new ItemStack(Items.stick), new ItemStack(Blocks.torch, 8));
		tapSwapKey(context);
		expect(context, "8 torch | 1 stick", "the swap key should let the hands change their items");
		tapSwapKey(context);
		expect(context, "1 stick | 8 torch", "the swap key should change them back");

		// The offhand only gets its turn if the main hand did nothing.
		click(context, "a sword and a torch at the ground", new ItemStack(Items.diamond_sword), new ItemStack(Blocks.torch, 8), DOWN,
				"1 diamond_sword | 7 torch");
		check(context.computeOnClient(client -> client.theWorld.getBlockState(FEET).getBlock()) == Blocks.torch
				&& context.computeOnServer(server -> world(server).getBlockState(FEET).getBlock()) == Blocks.torch, "the torch should be placed");
		check(context.computeOnClient(client -> swingsOffhand(client.thePlayer) && !client.thePlayer.isBlocking())
				&& context.computeOnServer(server -> swingsOffhand(player(server))), "the offhand should swing, and the sword not block");
		course.clear(FEET, FEET);
		click(context, "a stone that has no room, and a torch", new ItemStack(Blocks.stone, 8), new ItemStack(Blocks.torch, 8), DOWN,
				"8 stone | 8 torch");
		check(context.computeOnServer(server -> world(server).isAirBlock(FEET)), "a block that cannot be placed should end the click");
		click(context, "two snowballs", new ItemStack(Items.snowball, 8), new ItemStack(Items.snowball, 8), SKY, "7 snowball | 8 snowball");
		click(context, "a stick and a snowball", new ItemStack(Items.stick), new ItemStack(Items.snowball, 8), SKY, "1 stick | 7 snowball");
		check(context.computeOnServer(server -> count(server, EntitySnowball.class)) > 0, "the snowball should fly");
		checkCrafting(context, course);
		checkCow(context);
		checkItemsInUse(context);
		checkFishing(context);
		checkBook(context);
	}

	/** Whoever sneaks uses the item in the offhand, not the block. */
	private static void checkCrafting(final ClientGameTestContext context, final Course course) {
		course.place(FEET.down(), Blocks.crafting_table.getDefaultState());
		click(context, "a torch at a crafting table", null, new ItemStack(Blocks.torch, 8), DOWN, "null | 8 torch");
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiCrafting), "the crafting table should open");
		context.runOnClient(client -> client.thePlayer.closeScreen());
		context.holdKey(settings -> settings.keyBindSneak);
		context.waitTicks(NOTICE_TICKS);
		click(context, "a torch at a crafting table while sneaking", null, new ItemStack(Blocks.torch, 8), DOWN, "null | 7 torch");
		check(context.computeOnClient(client -> client.currentScreen == null)
				&& context.computeOnServer(server -> world(server).getBlockState(FEET).getBlock()) == Blocks.torch, "the torch should be placed");
		context.releaseKey(settings -> settings.keyBindSneak);
		course.clear(FEET, FEET);
	}

	private static void checkCow(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityCow cow = new EntityCow(world(server));
			cow.setPosition(0.5, GROUND, 2.5);
			cow.setNoAI(true);
			world(server).spawnEntityInWorld(cow);
		});
		context.waitTicks(NOTICE_TICKS);
		click(context, "a bucket at a cow", new ItemStack(Items.stick), new ItemStack(Items.bucket), AHEAD, "1 stick | 1 milk_bucket");
		context.runOnServer(server -> world(server).getEntities(EntityCow.class, cow -> true).forEach(Entity::setDead));
	}

	private static void checkItemsInUse(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			player(server).getFoodStats().setFoodLevel(HUNGRY);
			player(server).inventory.setInventorySlotContents(OTHER_SLOT, new ItemStack(Items.arrow, 5));
		});
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		hold(context, new ItemStack(Items.stick), new ItemStack(Items.apple, 3));
		look(context, SKY);
		use(context, HUNGRY);
		checkUsesOffhand(context, "an apple", true);
		context.waitTicks(EAT_TICKS - HUNGRY);
		context.releaseKey(settings -> settings.keyBindUseItem);
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		expect(context, "1 stick | 2 apple", "the apple in the offhand should be eaten");
		check(context.computeOnServer(server -> player(server).getFoodStats().getFoodLevel()) > HUNGRY, "the player should be less hungry");

		hold(context, new ItemStack(Items.stick), new ItemStack(Items.bow));
		use(context, DRAW_TICKS);
		checkUsesOffhand(context, "a bow", true);
		context.releaseKey(settings -> settings.keyBindUseItem);
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		expect(context, "1 stick | 1 bow@1", "the bow in the offhand should wear down");
		check(context.computeOnServer(server -> count(server, EntityArrow.class) == 1
				&& player(server).inventory.getStackInSlot(OTHER_SLOT).stackSize == 4), "an arrow should fly");
		checkUsesOffhand(context, "nothing", false);

		// A sword blocks after the offhand did nothing.
		hold(context, new ItemStack(Items.diamond_sword), new ItemStack(Blocks.torch));
		use(context, NOTICE_TICKS);
		check(context.computeOnClient(client -> client.thePlayer.isBlocking()), "the sword should block if the torch does nothing");
		checkUsesOffhand(context, "a sword", false);
		context.releaseKey(settings -> settings.keyBindUseItem);
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		hold(context, new ItemStack(Items.diamond_sword), new ItemStack(Items.bow));
		use(context, NOTICE_TICKS);
		checkUsesOffhand(context, "a bow next to a sword", true);
		context.releaseKey(settings -> settings.keyBindUseItem);
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
	}

	private static void checkUsesOffhand(final ClientGameTestContext context, final String what, final boolean uses) {
		Predicate<EntityPlayer> usesOffhand = player -> player.isUsingItem() && ((TwoHandedPlayer) player).version$usesOffhand()
				&& player.getItemInUse() == Offhand.get(player);
		boolean onClient = context.computeOnClient(client -> usesOffhand.test(client.thePlayer));
		boolean onServer = context.computeOnServer(server -> usesOffhand.test(player(server)));
		check(onClient == uses && onServer == uses, "with " + what + ", the offhand should " + (uses ? "" : "not ") + "be in use, but for the client: "
				+ onClient + ", for the server: " + onServer);
	}

	private static void checkFishing(final ClientGameTestContext context) {
		click(context, "a fishing rod", new ItemStack(Items.stick), new ItemStack(Items.fishing_rod), SKY, "1 stick | 1 fishing_rod");
		context.waitTicks(HUNGRY);
		check(context.computeOnServer(server -> player(server).fishEntity != null), "a rod in the offhand should hold its bobber");
		rightClick(context);
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		check(context.computeOnServer(server -> player(server).fishEntity == null), "another click should reel it in");
	}

	private static void checkBook(final ClientGameTestContext context) {
		click(context, "a book", new ItemStack(Items.stick), new ItemStack(Items.writable_book), SKY, "1 stick | 1 writable_book");
		check(context.computeOnClient(client -> client.currentScreen instanceof GuiScreenBook), "the book should open");
		context.runOnClient(client -> {
			NBTTagList pages = new NBTTagList();
			pages.appendTag(new NBTTagString("Left"));
			Internals.set(client.currentScreen, GuiScreenBook.class, "bookPages", pages);
			Internals.set(client.currentScreen, GuiScreenBook.class, "bookIsModified", true);
			Internals.call(Internals.method(GuiScreenBook.class, "sendBookToServer", boolean.class), client.currentScreen, false);
			client.displayGuiScreen(null);
		});
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		check(context.computeOnServer(server -> Offhand.get(player(server)).getTagCompound() != null
				&& Offhand.get(player(server)).getTagCompound().getTagList("pages", 8).getStringTagAt(0).equals("Left")
				&& !player(server).getHeldItem().hasTagCompound()), "the book in the offhand should be written");
	}

	/** Moves items with the slot of the offhand and with the key. */
	private static void checkWindows(final ClientGameTestContext context) {
		hold(context, new ItemStack(Items.stick), new ItemStack(Items.apple, 3));
		context.runOnServer(server -> {
			// The arrows that the bow shot come down again.
			world(server).loadedEntityList.stream().filter(entity -> entity instanceof EntityArrow).forEach(Entity::setDead);
			player(server).inventory.setInventorySlotContents(OTHER_SLOT, new ItemStack(Items.arrow, 5));
		});
		GameRuleValues.waitForServer(context, NOTICE_TICKS);
		context.setScreen(() -> new GuiInventory(Minecraft.getMinecraft().thePlayer));
		int left = context.computeOnClient(client -> (int) Internals.get(client.currentScreen, GuiContainer.class, "guiLeft"));
		int top = context.computeOnClient(client -> (int) Internals.get(client.currentScreen, GuiContainer.class, "guiTop"));
		context.waitForFrames(2);
		context.tryTakeScreenshot("version-offhand-inventory");
		pressSwapKeyAt(context, left + 8, top + 84);
		expect(context, "1 stick | 5 arrow", "the key should swap the slot at the cursor with the offhand");
		check(context.computeOnServer(server -> describe(player(server).inventory.getStackInSlot(OTHER_SLOT))).equals("3 apple"),
				"the apples should be in the slot");
		FakeMouse.click(context, left + SLOT_X + HALF_SLOT, top + SLOT_Y + HALF_SLOT);
		FakeMouse.click(context, left + 8 + HALF_SLOT, top + 84 + HALF_SLOT);
		FakeMouse.click(context, left + SLOT_X + HALF_SLOT, top + SLOT_Y + HALF_SLOT);
		GameRuleValues.waitForServer(context, NOTICE_TICKS);
		expect(context, "1 stick | 3 apple", "clicks should swap them back");
		FakeMouse.click(context, left + SLOT_X + HALF_SLOT, top + SLOT_Y + HALF_SLOT);
		FakeMouse.click(context, left + SLOT_X + HALF_SLOT, top + SLOT_Y + HALF_SLOT);
		context.runOnClient(client -> client.thePlayer.closeScreen());
		Settings.choose(context, Features.OFFHAND, GameVersion.VANILLA);
		GameRuleValues.waitForServer(context, NOTICE_TICKS);
		expect(context, "1 stick | null", "without an offhand, its items should be in the inventory");
		context.setScreen(() -> new GuiInventory(Minecraft.getMinecraft().thePlayer));
		context.waitForFrames(2);
		check(context.computeOnClient(client -> client.thePlayer.inventoryContainer.getSlot(Offhand.WINDOW_SLOT).xDisplayPosition) < 0,
				"the slot should not be there");
		context.runOnClient(client -> client.thePlayer.closeScreen());
		Settings.choose(context, Features.OFFHAND, GameVersion.V26_4_1);
	}

	private static void checkCreativeWindow(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			player(server).inventory.clear();
			// Two quick clicks are a double click, after which the closed window drops the apples.
			world(server).getEntities(EntityItem.class, item -> true).forEach(Entity::setDead);
		});
		// The creative inventory tells the server of everything the client still has.
		context.waitFor("an empty inventory", client -> Arrays.stream(client.thePlayer.inventory.mainInventory).allMatch(Objects::isNull));
		// It may also be empty because the client has yet to learn what was there.
		GameRuleValues.waitForAnswer(context, 2);
		context.runCommand("gamemode 1 @p");
		context.waitFor("creative mode", client -> client.playerController.isInCreativeMode());
		context.setScreen(() -> new GuiContainerCreative(Minecraft.getMinecraft().thePlayer));
		chooseTab(context, CreativeTabs.tabBlock);
		int left = context.computeOnClient(client -> (int) Internals.get(client.currentScreen, GuiContainer.class, "guiLeft"));
		int top = context.computeOnClient(client -> (int) Internals.get(client.currentScreen, GuiContainer.class, "guiTop"));
		pressSwapKeyAt(context, left + 9, top + 18);
		expect(context, "null | 64 stone", "the key should put many of an item into the offhand");
		pressSwapKeyAt(context, left + 9, top + 112);
		expect(context, "64 stone | null", "the key should swap a slot of the hotbar with the offhand");
		pressSwapKeyAt(context, left + 9, top + 112);
		chooseTab(context, CreativeTabs.tabInventory);
		context.waitForFrames(2);
		context.tryTakeScreenshot("version-offhand-creative");
		FakeMouse.click(context, left + CREATIVE_SLOT_X + HALF_SLOT, top + CREATIVE_SLOT_Y + HALF_SLOT);
		FakeMouse.click(context, left + 9 + HALF_SLOT, top + 112 + HALF_SLOT);
		GameRuleValues.waitForServer(context, NOTICE_TICKS);
		expect(context, "64 stone | null", "clicks should take the item out of the offhand");
		context.runOnClient(client -> client.thePlayer.closeScreen());
		context.runCommand("gamemode 0 @p");
		context.waitFor("survival mode", client -> !client.playerController.isInCreativeMode());
		String rest = "0: 64 stone";
		check(context.computeOnServer(server -> slots(player(server))).equals(rest) && context.computeOnClient(client -> slots(client.thePlayer)).equals(rest),
				"only the stone should be left, not " + context.computeOnServer(server -> slots(player(server))) + " on the server and "
						+ context.computeOnClient(client -> slots(client.thePlayer)) + " on the client");
	}

	private static void chooseTab(final ClientGameTestContext context, final CreativeTabs tab) {
		context.runOnClient(client -> Internals.call(Internals.method(GuiContainerCreative.class, "setCurrentCreativeTab", CreativeTabs.class),
				client.currentScreen, tab));
	}

	private static void pressSwapKeyAt(final ClientGameTestContext context, final int x, final int y) {
		context.moveCursor(x + HALF_SLOT, y + HALF_SLOT);
		context.waitForFrames(2);
		tapSwapKey(context);
	}

	/** The slots of {@code player} that hold something. */
	private static String slots(final EntityPlayer player) {
		return IntStream.range(0, player.inventory.getSizeInventory()).filter(slot -> player.inventory.getStackInSlot(slot) != null)
				.mapToObj(slot -> slot + ": " + describe(player.inventory.getStackInSlot(slot))).collect(Collectors.joining(", "));
	}

	/** What other parts of the game do with a player's items. */
	private static void checkInventory(final ClientGameTestContext context) {
		hold(context, new ItemStack(Items.stick), new ItemStack(Items.apple, 60));
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.inventory.addItemStackToInventory(new ItemStack(Items.apple, 3));
			check(describe(Offhand.get(player)).equals("63 apple"), "items like those in the offhand should go there");
			int cleared = player.inventory.clearMatchingItems(Items.apple, -1, 13, null);
			check(cleared == 13 && describe(Offhand.get(player)).equals("50 apple"),
					"/clear should find the offhand, but took " + cleared + " and left " + describe(Offhand.get(player)));
			check(player.replaceItemInInventory(0, player.getHeldItem()) && player.inventory.getStackInSlot(Offhand.SLOT) == Offhand.get(player),
					"the offhand should have its slot");
			player.inventory.dropAllItems();
			check(Offhand.get(player) == null && world(server).getEntities(EntityItem.class,
					item -> describe(item.getEntityItem()).equals("50 apple")).size() == 1, "whoever dies should drop it");
			world(server).getEntities(EntityItem.class, item -> true).forEach(Entity::setDead);
		});
		GameRuleValues.waitForServer(context, NOTICE_TICKS);
		expect(context, "null | null", "nothing should be left");
	}

	/** The offhand's item is that of the main hand in a mirror, and some items are turned around. */
	private static void checkFirstPerson(final ClientGameTestContext context) {
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.FIRST_PERSON_ITEMS, version);
			checkFirstPerson(context, version, new ItemStack(Items.diamond_sword), 180);
			checkFirstPerson(context, version, new ItemStack(Items.apple), 0);
			checkFirstPerson(context, version, new ItemStack(Blocks.torch), 0);
			checkFirstPerson(context, version, new ItemStack(Blocks.stone), 180);
			checkFirstPerson(context, version, new ItemStack(Blocks.oak_fence_gate), 180);
			checkFirstPerson(context, version, new ItemStack(Blocks.oak_stairs), 180);
			checkFirstPerson(context, version, new ItemStack(Blocks.furnace), version == GameVersion.V26_4_1 ? 270 : 180);
			checkFirstPerson(context, version, new ItemStack(Blocks.chest), 0);
			checkFirstPerson(context, version, new ItemStack(Items.fishing_rod), 180);
			checkFirstPerson(context, version, new ItemStack(Items.bow), 180);
		}
		Settings.choose(context, Features.FIRST_PERSON_ITEMS, GameVersion.VANILLA);
		context.runOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			ItemStack bow = new ItemStack(Items.bow);
			show(client, new ItemStack(Items.apple), bow);
			Offhand.act(player, () -> player.setItemInUse(bow, bow.getMaxItemUseDuration()));
			List<DrawnItem> drawn = firstPerson(client);
			check(drawn.size() == 1 && drawn.get(0).stack == bow, "a drawn bow should hide the other hand, but there were " + drawn.size());
			player.clearItemInUse();

			// Only the hand that swings moves.
			show(client, new ItemStack(Items.apple), new ItemStack(Items.apple));
			List<DrawnItem> still = firstPerson(client);
			player.swingProgress = 0.4F;
			player.prevSwingProgress = 0.4F;
			((TwoHandedPlayer) player).version$setSwingsOffhand(true);
			List<DrawnItem> swung = firstPerson(client);
			((TwoHandedPlayer) player).version$setSwingsOffhand(false);
			check(ModelView.difference(still.get(0).place, swung.get(0).place) < PRECISION
					&& ModelView.difference(still.get(1).place, swung.get(1).place) > 0.1, "only the offhand should swing");
			player.swingProgress = 0.0F;
			player.prevSwingProgress = 0.0F;

			// A map leaves the other hand alone if that holds something.
			show(client, new ItemStack(Items.filled_map), null);
			check(firstPerson(client).size() == 1, "a map in both hands should be drawn as in 1.8.9");
			show(client, new ItemStack(Items.filled_map), new ItemStack(Items.apple));
			check(firstPerson(client).size() == 1, "a map in one hand should not be drawn as an item");
			show(client, null, null);
		});
	}

	private static void checkFirstPerson(final ClientGameTestContext context, final GameVersion version, final ItemStack stack, final int turn) {
		for (boolean isLeftHanded : new boolean[] {false, true}) {
			context.runOnClient(client -> {
				setLeftHanded(false);
				show(client, stack, null);
				List<DrawnItem> main = firstPerson(client);
				setLeftHanded(isLeftHanded);
				show(client, isLeftHanded ? stack : new ItemStack(Items.stick), isLeftHanded ? null : stack);
				List<DrawnItem> drawn = firstPerson(client);
				setLeftHanded(false);
				check(main.size() == 1 && drawn.size() == (isLeftHanded ? 1 : 2), "each hand should be drawn once, but there were " + drawn.size());
				checkMirrored("in first person in " + version.id(), stack, main.get(0).place, drawn.get(drawn.size() - 1).place, turn);
			});
		}
	}

	static void setLeftHanded(final boolean isLeftHanded) {
		Settings.configureNow(config -> config.setOption(NewerOption.MAIN_HAND, isLeftHanded ? 1 : 0));
	}

	/** Lets the client believe that the player holds these items and has done so for long. */
	private static void show(final Minecraft client, final ItemStack main, final ItemStack offhand) {
		EntityPlayerSP player = client.thePlayer;
		player.inventory.setInventorySlotContents(player.inventory.currentItem, main);
		Offhand.set(player, offhand);
		player.rotationPitch = 0.0F;
		player.prevRotationPitch = 0.0F;
		player.renderArmPitch = 0.0F;
		player.prevRenderArmPitch = 0.0F;
		player.renderArmYaw = player.rotationYaw;
		player.prevRenderArmYaw = player.rotationYaw;
		player.prevRotationYaw = player.rotationYaw;
		for (int tick = 0; tick < 10; tick++) {
			client.getItemRenderer().updateEquippedItem();
		}
	}

	private static List<DrawnItem> firstPerson(final Minecraft client) {
		return DrawnItems.of(() -> client.getItemRenderer().renderItemInFirstPerson(1.0F));
	}

	private static void checkMirrored(final String where, final ItemStack stack, final Matrix4f right, final Matrix4f left, final int turn) {
		Matrix4f mirror = ModelView.of(() -> GlStateManager.scale(-1.0F, 1.0F, 1.0F));
		Matrix4f expected = ModelView.multiply(mirror, right, mirror, ModelView.of(() -> GlStateManager.rotate(turn, 0.0F, 1.0F, 0.0F)));
		double difference = ModelView.difference(left, expected);
		check(difference < PRECISION, where + ", the left hand should hold " + describe(stack) + " turned by " + turn + ", but it is off by " + difference);
	}

	private static void checkThirdPerson(final ClientGameTestContext context) {
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.THIRD_PERSON_ITEMS, version);
			checkThirdPerson(context, version, new ItemStack(Items.diamond_sword), 180);
			checkThirdPerson(context, version, new ItemStack(Items.apple), 0);
			checkThirdPerson(context, version, new ItemStack(Blocks.stone), 0);
			checkThirdPerson(context, version, new ItemStack(Blocks.furnace), 0);
			checkThirdPerson(context, version, new ItemStack(Blocks.oak_stairs), 180);
			checkThirdPerson(context, version, new ItemStack(Blocks.chest), 0);
			checkThirdPerson(context, version, new ItemStack(Items.fishing_rod), 180);
			checkThirdPerson(context, version, new ItemStack(Items.bow), 180);
		}
		Settings.choose(context, Features.THIRD_PERSON_ITEMS, GameVersion.VANILLA);
	}

	private static void checkThirdPerson(final ClientGameTestContext context, final GameVersion version, final ItemStack stack, final int turn) {
		context.runOnClient(client -> {
			show(client, stack, stack);
			RenderPlayer renderer = (RenderPlayer) (Render<?>) client.getRenderManager().getEntityRenderObject(client.thePlayer);
			ModelPlayer model = renderer.getMainModel();
			model.isChild = false;
			model.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, SCALE, client.thePlayer);
			model.bipedRightArm.rotateAngleX = 0.4F;
			model.bipedRightArm.rotateAngleY = -0.2F;
			model.bipedRightArm.rotateAngleZ = 0.1F;
			model.bipedLeftArm.rotateAngleX = 0.4F;
			model.bipedLeftArm.rotateAngleY = 0.2F;
			model.bipedLeftArm.rotateAngleZ = -0.1F;
			List<DrawnItem> drawn = DrawnItems.of(() -> new LayerHeldItem(renderer).doRenderLayer(client.thePlayer, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, SCALE));
			check(drawn.size() == 2, "both hands should be drawn, not " + drawn.size());
			checkMirrored("in third person in " + version.id(), stack, drawn.get(0).place, drawn.get(1).place, turn);
			check(model.bipedRightArm.rotateAngleY == -0.2F && model.bipedLeftArm.rotateAngleZ == -0.1F && model.bipedLeftArm.rotationPointX > 0.0F,
					"the arms should be back in their places");
			show(client, null, null);
		});
	}

	/** The left arm swings like the right one in a mirror, except that both roll to the same side ({@code setupAttackAnimation}). */
	private static void checkArms(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			ModelPlayer right = pose(client, false, 0.3F, 0);
			ModelPlayer left = pose(client, true, 0.3F, 0);
			check(near(left.bipedBody.rotateAngleY, -right.bipedBody.rotateAngleY)
					&& near(left.bipedLeftArm.rotateAngleX, right.bipedRightArm.rotateAngleX - right.bipedBody.rotateAngleY)
					&& near(left.bipedLeftArm.rotateAngleY, -right.bipedRightArm.rotateAngleY)
					&& near(left.bipedLeftArm.rotateAngleZ + 0.1F, right.bipedRightArm.rotateAngleZ - 0.1F)
					&& near(left.bipedLeftArm.rotationPointZ, right.bipedRightArm.rotationPointZ), "the left arm should swing, but was at "
							+ left.bipedLeftArm.rotateAngleX + " " + left.bipedLeftArm.rotateAngleY + " " + left.bipedLeftArm.rotateAngleZ);
			check(near(left.swingProgress, 0.3F), "the armor should learn of the swing");
			ModelPlayer blocking = pose(client, false, 0.0F, 3);
			check(near(blocking.bipedLeftArm.rotateAngleX, -0.9424779F) && near(blocking.bipedLeftArm.rotateAngleY, 0.5235988F),
					"the left arm should block, but was at " + blocking.bipedLeftArm.rotateAngleX + " " + blocking.bipedLeftArm.rotateAngleY);
		});
		Settings.choose(context, Features.THIRD_PERSON_ITEMS, GameVersion.V26_4_1);
		context.runOnClient(client -> {
			ModelPlayer raised = pose(client, false, 0.0F, 3, 10.0F, 20.0F);
			check(near(raised.bipedLeftArm.rotateAngleX, -0.5934121F) && near(raised.bipedLeftArm.rotateAngleY, 0.6981317F),
					"the left arm should follow the head, but was at " + raised.bipedLeftArm.rotateAngleX + " "
							+ raised.bipedLeftArm.rotateAngleY);
		});
		Settings.choose(context, Features.THIRD_PERSON_ITEMS, GameVersion.VANILLA);
	}

	private static ModelPlayer pose(final Minecraft client, final boolean swingsOffhand, final float swing, final int heldItemLeft) {
		return pose(client, swingsOffhand, swing, heldItemLeft, 0.0F, 0.0F);
	}

	private static ModelPlayer pose(final Minecraft client, final boolean swingsOffhand, final float swing, final int heldItemLeft,
			final float headYaw, final float headPitch) {
		ModelPlayer model = new ModelPlayer(0.0F, false);
		((TwoHandedPlayer) client.thePlayer).version$setSwingsOffhand(swingsOffhand);
		model.heldItemLeft = heldItemLeft;
		model.swingProgress = swing;
		model.setRotationAngles(0.0F, 0.0F, 0.0F, headYaw, headPitch, SCALE, client.thePlayer);
		((TwoHandedPlayer) client.thePlayer).version$setSwingsOffhand(false);
		return model;
	}

	private static boolean near(final float first, final float second) {
		return Math.abs(first - second) < PRECISION;
	}

	private static void checkHotbar(final ClientGameTestContext context) {
		hold(context, new ItemStack(Items.stick), new ItemStack(Items.apple, 3));
		context.runOnClient(client -> {
			ScaledResolution window = new ScaledResolution(client);
			int middle = window.getScaledWidth() / 2;
			int height = window.getScaledHeight() - 11;
			checkHotbar(client, middle - 109, height, "to the left of the hotbar");
			setLeftHanded(true);
			checkHotbar(client, middle + 109, height, "to the right of the hotbar for a left-handed player");
			setLeftHanded(false);
		});
	}

	private static void checkHotbar(final Minecraft client, final int x, final int y, final String where) {
		List<DrawnItem> drawn = DrawnItems.of(() -> client.ingameGUI.renderGameOverlay(1.0F));
		List<String> places = drawn.stream().filter(item -> item.stack.getItem() == Items.apple)
				.map(item -> Math.round(ModelView.transform(item.place, 0.0, 0.0, 0.0).xCoord) + " "
						+ Math.round(ModelView.transform(item.place, 0.0, 0.0, 0.0).yCoord)).collect(Collectors.toList());
		check(places.size() == 1 && places.get(0).equals(x + " " + y), "the offhand's item should be " + where + " at " + x + " " + y + ", but was at " + places);
	}

	/** Another player, as their client and the server would tell of them. */
	private static void checkOtherPlayer(final ClientGameTestContext context) {
		int id = SecondPlayer.join(context, other -> {
			other.setPositionAndRotation(0.5, GROUND, 4.5, 180.0F, 0.0F);
			other.rotationYawHead = 180.0F;
			((TwoHandedPlayer) other).version$setLeftHanded(true);
			other.inventory.setInventorySlotContents(0, new ItemStack(Items.stick));
		});
		context.waitTicks(NOTICE_TICKS);
		checkOther(context, id, "a new player", other -> ((TwoHandedPlayer) other).version$isLeftHanded() && Offhand.get(other) == null);
		ItemStack apple = new ItemStack(Items.apple, 2);
		onOther(context, id, other -> {
			Offhand.set(other, apple);
			Offhand.act(other, other::swingItem);
		});
		checkOther(context, id, "a swing of the offhand", other -> describe(Offhand.get(other)).equals("2 apple") && swingsOffhand(other)
				&& describe(other.getHeldItem()).equals("1 stick"));
		onOther(context, id, other -> Offhand.act(other, () -> other.setItemInUse(apple, 1000)));
		context.waitTicks(HUNGRY);
		checkOther(context, id, "an apple being eaten", other -> other.getItemInUse() == Offhand.get(other) && other.getItemInUse() != null);
		context.runOnClient(client -> {
			client.thePlayer.rotationPitch = 0.0F;
			client.thePlayer.rotationYaw = 0.0F;
		});
		context.waitForFrames(2);
		context.tryTakeScreenshot("version-offhand-other");
		onOther(context, id, EntityPlayer::clearItemInUse);
		checkOther(context, id, "nothing being eaten", other -> !other.isUsingItem());
		onOther(context, id, EntityPlayer::swingItem);
		checkOther(context, id, "a swing of the main hand", other -> !swingsOffhand(other));

		// Whoever comes into view later is told as well.
		context.runOnServer(server -> {
			EntityPlayerMP other = SecondPlayer.get(server, id);
			world(server).getEntityTracker().removePlayerFromTrackers(player(server));
			world(server).getEntityTracker().func_85172_a(player(server), world(server).getChunkFromBlockCoords(other.getPosition()));
		});
		context.waitTicks(NOTICE_TICKS);
		checkOther(context, id, "someone who came into view", other -> ((TwoHandedPlayer) other).version$isLeftHanded()
				&& describe(Offhand.get(other)).equals("2 apple"));
		SecondPlayer.leave(context, id);
	}

	/**
	 * A newer server with urntt/version tells of the arms in a message of its own, and of the item as if an entity that
	 * does not exist held it, so that ViaVersion translates it.
	 */
	private static void checkNewerServer(final ClientGameTestContext context) {
		int id = SecondPlayer.join(context, other -> other.setPositionAndRotation(0.5, GROUND, 4.5, 180.0F, 0.0F));
		context.waitTicks(NOTICE_TICKS);
		int self = context.computeOnClient(client -> client.thePlayer.getEntityId());
		context.runOnClient(client -> {
			Offhand.set(client.thePlayer, null);
			((TwoHandedPlayer) client.thePlayer).version$setLeftHanded(false);
		});
		tellNewer(context, id, 1 + 2, new ItemStack(Items.apple, 2));
		checkOther(context, id, "what a newer server tells", other -> ((TwoHandedPlayer) other).version$isLeftHanded() && swingsOffhand(other)
				&& !((TwoHandedPlayer) other).version$usesOffhand() && describe(Offhand.get(other)).equals("2 apple") && other.getHeldItem() == null);
		tellNewer(context, id, 4, null);
		checkOther(context, id, "the next that a newer server tells", other -> !((TwoHandedPlayer) other).version$isLeftHanded() && !swingsOffhand(other)
				&& ((TwoHandedPlayer) other).version$usesOffhand() && Offhand.get(other) == null);
		tellNewer(context, self, 1, new ItemStack(Items.apple, 2));
		check(context.computeOnClient(client -> !((TwoHandedPlayer) client.thePlayer).version$isLeftHanded() && Offhand.get(client.thePlayer) == null),
				"the player's own hands should stay the client's");
		SecondPlayer.leave(context, id);
	}

	private static void tellNewer(final ClientGameTestContext context, final int id, final int flags, final ItemStack offhand) {
		context.runOnServer(server -> {
			PacketBuffer arms = new PacketBuffer(Unpooled.buffer());
			arms.writeVarIntToBuffer(id);
			arms.writeByte(flags);
			player(server).playerNetServerHandler.sendPacket(new S3FPacketCustomPayload("version:arms", arms));
			player(server).playerNetServerHandler.sendPacket(new S04PacketEntityEquipment(-1 - id, 0, offhand));
		});
		context.waitTicks(NOTICE_TICKS);
	}

	private static void onOther(final ClientGameTestContext context, final int id, final Consumer<EntityPlayerMP> action) {
		context.runOnServer(server -> action.accept((EntityPlayerMP) world(server).getEntityByID(id)));
		context.waitTicks(NOTICE_TICKS * 2);
	}

	private static void checkOther(final ClientGameTestContext context, final int id, final String what, final Predicate<EntityPlayer> expected) {
		String found = context.computeOnClient(client -> {
			EntityPlayer other = (EntityPlayer) client.theWorld.getEntityByID(id);
			return expected.test(other) ? "" : hands(other) + ", left-handed: " + ((TwoHandedPlayer) other).version$isLeftHanded() + ", swings the offhand: "
					+ swingsOffhand(other) + ", uses " + describe(other.getItemInUse());
		});
		check(found.isEmpty(), "the client should see " + what + ", but sees " + found);
	}

	private static void takeScreenshots(final ClientGameTestContext context) {
		look(context, 0);
		takeScreenshot(context, "version-offhand", new ItemStack(Items.diamond_sword), new ItemStack(Blocks.torch, 8), false, 0);
		takeScreenshot(context, "version-offhand-left", null, new ItemStack(Items.diamond_sword), true, 0);
		takeScreenshot(context, "version-offhand-outside", new ItemStack(Items.diamond_sword), new ItemStack(Blocks.furnace), false, 2);
		takeScreenshot(context, "version-offhand-outside-left", new ItemStack(Items.diamond_sword), new ItemStack(Items.bow), true, 2);
		context.runOnServer(server -> {
			ItemStack map = new ItemStack(Items.filled_map, 1, 0);
			player(server).inventory.setInventorySlotContents(0, map);
			player(server).inventory.setInventorySlotContents(OTHER_SLOT, null);
		});
		takeScreenshot(context, "version-offhand-map", new ItemStack(Items.filled_map), new ItemStack(Items.filled_map), false, 0);
	}

	private static void takeScreenshot(final ClientGameTestContext context, final String name, final ItemStack main, final ItemStack offhand,
			final boolean isLeftHanded, final int view) {
		hold(context, main, offhand);
		context.runOnClient(client -> {
			setLeftHanded(isLeftHanded);
			client.gameSettings.thirdPersonView = view;
		});
		context.waitTicks(HUNGRY);
		context.tryTakeScreenshot(name);
		context.runOnClient(client -> {
			setLeftHanded(false);
			client.gameSettings.thirdPersonView = 0;
		});
	}

	private static void checkSaving(final ClientGameTestContext context) {
		hold(context, new ItemStack(Items.stick), new ItemStack(Items.apple, 3));
		context.runOnServer(server -> {
			NBTTagCompound saved = new NBTTagCompound();
			player(server).writeToNBT(saved);
			NBTTagList slots = saved.getTagList("Inventory", 10);
			boolean isThere = false;
			for (int i = 0; i < slots.tagCount(); i++) {
				isThere |= slots.getCompoundTagAt(i).getByte("Slot") == -106 && slots.getCompoundTagAt(i).getString("id").equals("minecraft:apple");
			}
			check(isThere, "the offhand should be saved like in the newer game, but there is " + slots);
		});
		context.reopenWorld();
		GameRuleValues.waitForServer(context, NOTICE_TICKS);
		expect(context, "1 stick | 3 apple", "the offhand should be there again");
	}

	/** Gives the player these items on the server and waits until the client has them. */
	static void hold(final ClientGameTestContext context, final ItemStack main, final ItemStack offhand) {
		context.runOnClient(client -> client.thePlayer.inventory.currentItem = 0);
		context.waitTick();
		context.runOnServer(server -> {
			player(server).inventory.setInventorySlotContents(0, ItemStack.copyItemStack(main));
			Offhand.set(player(server), ItemStack.copyItemStack(offhand));
			player(server).sendContainerToPlayer(player(server).inventoryContainer);
		});
		GameRuleValues.waitForServer(context, NOTICE_TICKS);
		context.waitForScheduledTasks();
		expect(context, describe(main) + " | " + describe(offhand), "both sides should know the items");
	}

	static void look(final ClientGameTestContext context, final int pitch) {
		context.runOnClient(client -> {
			client.thePlayer.rotationPitch = pitch;
			client.thePlayer.prevRotationPitch = pitch;
			client.thePlayer.rotationYaw = 0.0F;
			client.thePlayer.prevRotationYaw = 0.0F;
		});
		context.waitTicks(NOTICE_TICKS);
	}

	/** Right-clicks once with these items and checks what the hands hold afterwards. */
	static void click(final ClientGameTestContext context, final String what, final ItemStack main, final ItemStack offhand, final int pitch,
			final String expected) {
		hold(context, main, offhand);
		look(context, pitch);
		rightClick(context);
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		LOGGER.info("After a click with {}, the hands hold {}", what, context.<String>computeOnClient(client -> hands(client.thePlayer)));
		expect(context, expected, "after a click with " + what);
	}

	private static void rightClick(final ClientGameTestContext context) {
		context.pressKey(context.keyBinding("key.use"));
		context.waitTicks(NOTICE_TICKS);
	}

	/** Holds the key for this long, until {@code releaseKey}. */
	static void use(final ClientGameTestContext context, final int ticks) {
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitTicks(ticks);
	}

	private static void tapSwapKey(final ClientGameTestContext context) {
		FakeKeyboard.tap(context, Keyboard.KEY_F);
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
	}

	static void expect(final ClientGameTestContext context, final String expected, final String message) {
		String onClient = context.computeOnClient(client -> hands(client.thePlayer));
		String onServer = context.computeOnServer(server -> hands(player(server)));
		check(onClient.equals(expected) && onServer.equals(expected), message + ", which means " + expected + ", but the client has " + onClient
				+ ", and the server has " + onServer);
	}

	private static String hands(final EntityPlayer player) {
		return describe(player.getHeldItem()) + " | " + describe(Offhand.get(player));
	}

	static String describe(final ItemStack stack) {
		return stack == null ? "null" : stack.stackSize + " " + Item.itemRegistry.getNameForObject(stack.getItem()).getResourcePath()
				+ (stack.getMetadata() == 0 ? "" : "@" + stack.getMetadata());
	}

	private static boolean swingsOffhand(final EntityPlayer player) {
		return ((TwoHandedPlayer) player).version$swingsOffhand();
	}

	private static int count(final MinecraftServer server, final Class<? extends Entity> type) {
		return world(server).getEntities(type, entity -> true).size();
	}
}
