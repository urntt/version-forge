package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Checks after which uses of an item the hand dips or swings, and that dropping one swings the arm. */
final class VersionItemUsesGameTest implements ClientGameTest {
	private static final int BOOTS = 0;
	private static final int SKY = -90;
	private static final int GROUND = 90;
	private static final int HUNGRY = 10;
	private static final int FULL = 20;
	private static final String NOTHING = "-";
	private static final String DIP = "dip";
	private static final String SWING = "swing";
	private static final String BOTH = "dip swing";

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		checkUses(context);
		checkEntities(context);
		checkDrops(context);
		checkClicks(context);
		context.leaveWorld();
	}

	private static void checkUses(final ClientGameTestContext context) {
		checkUse(context, "throwing a snowball", Items.snowball, false, SKY, DIP, BOTH);
		checkUse(context, "throwing a snowball in creative mode", Items.snowball, true, SKY, NOTHING, BOTH);
		checkUse(context, "throwing an ender pearl", Items.ender_pearl, false, SKY, DIP, BOTH);
		checkUse(context, "throwing an ender eye", Items.ender_eye, false, SKY, NOTHING, BOTH);
		checkUse(context, "casting a fishing rod", Items.fishing_rod, false, SKY, SWING, BOTH);
		checkUse(context, "reeling in a fishing rod", SWING, BOTH, () -> use(context, Items.fishing_rod, false, SKY,
				player -> player.fishEntity = new EntityFishHook(player.worldObj, player)));
		checkUse(context, "drawing a bow", Items.bow, true, SKY, NOTHING, DIP);
		checkUse(context, "drawing a bow without arrows", Items.bow, false, SKY, NOTHING, NOTHING);
		checkUse(context, "blocking", Items.diamond_sword, false, SKY, NOTHING, DIP);
		checkUse(context, "drinking milk", Items.milk_bucket, false, SKY, NOTHING, DIP);
		checkUse(context, "eating while full", Items.apple, false, SKY, NOTHING, NOTHING);
		context.runOnClient(client -> client.thePlayer.getFoodStats().setFoodLevel(HUNGRY));
		checkUse(context, "eating while hungry", Items.apple, false, SKY, NOTHING, DIP);
		context.runOnClient(client -> client.thePlayer.getFoodStats().setFoodLevel(FULL));
		checkUse(context, "putting on boots", Items.iron_boots, false, SKY, DIP, BOTH);
		checkUse(context, "starting a map", Items.map, false, SKY, DIP, BOTH);
		checkUse(context, "emptying a bucket", Items.water_bucket, false, GROUND, DIP, BOTH);
		checkUse(context, "emptying a bucket in creative mode", Items.water_bucket, true, GROUND, NOTHING, BOTH);
		checkUse(context, "emptying a bucket into the sky", Items.water_bucket, false, SKY, NOTHING, NOTHING);
		checkUse(context, "using a stick", Items.stick, false, SKY, NOTHING, NOTHING);
		checkUse(context, "using a carrot on a stick", Items.carrot_on_a_stick, false, SKY, NOTHING, NOTHING);
		checkUse(context, "using a glass bottle in the air", Items.glass_bottle, false, SKY, NOTHING, NOTHING);
	}

	private static void checkUse(final ClientGameTestContext context, final String description, final Item item, final boolean creative,
			final int pitch, final String older, final String newer) {
		checkUse(context, description, older, newer, () -> use(context, item, creative, pitch, player -> { }));
	}

	private static void checkUse(final ClientGameTestContext context, final String description, final String older, final String newer,
			final Supplier<String> use) {
		String vanilla = use.get();
		Settings.choose(context, Features.USE_DIP, GameVersion.V26_4_1);
		String dips = use.get();
		Settings.choose(context, Features.USE_SWING, GameVersion.V26_4_1);
		String both = use.get();
		Settings.choose(context, Features.USE_DIP, GameVersion.VANILLA);
		String swings = use.get();
		Settings.choose(context, Features.USE_SWING, GameVersion.VANILLA);
		LOGGER.info("The hand after {}: {} in 1.8.9, {} in 26.4.1, {} with its dip, {} with its swing", description, vanilla, both, dips,
				swings);
		check(vanilla.equals(older), "in 1.8.9, the hand should show \"" + older + "\" after " + description + ", but was " + vanilla);
		check(both.equals(newer), "in 26.4.1, the hand should show \"" + newer + "\" after " + description + ", but was " + both);
		check(dips.equals(join(newer.contains(DIP), older.contains(SWING))), "only the dip should change after " + description);
		check(swings.equals(join(older.contains(DIP), newer.contains(SWING))), "only the swing should change after " + description);
	}

	private static String join(final boolean dips, final boolean swings) {
		return dips && swings ? BOTH : dips ? DIP : swings ? SWING : NOTHING;
	}

	/** What the hand does after the player uses {@code item}, which the server does not know they hold. */
	private static String use(final ClientGameTestContext context, final Item item, final boolean creative, final int pitch,
			final Consumer<EntityPlayerSP> prepare) {
		return context.computeOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			ItemStack stack = new ItemStack(item);
			rest(player, stack);
			prepare.accept(player);
			player.rotationPitch = pitch;
			player.prevRotationPitch = pitch;
			boolean wasCreative = player.capabilities.isCreativeMode;
			player.capabilities.isCreativeMode = creative;
			BlockPos feet = new BlockPos(player);
			boolean dips = client.playerController.sendUseItem(player, client.theWorld, stack);
			client.theWorld.setBlockState(feet, Blocks.air.getDefaultState());
			player.capabilities.isCreativeMode = wasCreative;
			String result = join(dips, player.isSwingInProgress);
			rest(player, null);
			return result;
		});
	}

	private static void rest(final EntityPlayerSP player, final ItemStack held) {
		player.clearItemInUse();
		player.isSwingInProgress = false;
		player.swingProgressInt = 0;
		player.fishEntity = null;
		player.inventory.setInventorySlotContents(player.inventory.currentItem, held);
		player.inventory.armorInventory[BOOTS] = null;
	}

	private static void checkEntities(final ClientGameTestContext context) {
		checkEntity(context, "milking a cow", Items.bucket, client -> new EntityCow(client.theWorld), true);
		checkEntity(context, "touching a cow", null, client -> new EntityCow(client.theWorld), false);
		checkEntity(context, "shearing a sheep", Items.shears, client -> new EntitySheep(client.theWorld), true);
		checkEntity(context, "shearing a shorn sheep", Items.shears, client -> {
			EntitySheep sheep = new EntitySheep(client.theWorld);
			sheep.setSheared(true);
			return sheep;
		}, false);
		checkEntity(context, "mounting a pig", null, client -> {
			EntityPig pig = new EntityPig(client.theWorld);
			pig.setSaddled(true);
			return pig;
		}, true);
		checkEntity(context, "touching a pig", null, client -> new EntityPig(client.theWorld), false);
		checkEntity(context, "telling a wolf to sit", null, client -> wolf(client, client.thePlayer.getUniqueID().toString()), true);
		checkEntity(context, "touching the wolf of someone else", null, client -> wolf(client, "00000000-0000-0000-0000-000000000001"),
				false);
		checkEntity(context, "filling an item frame", Items.stick, client -> frame(client.theWorld), true);
		checkEntity(context, "touching an empty item frame", null, client -> frame(client.theWorld), false);
		checkEntity(context, "dressing an armor stand", Items.iron_boots, client -> new EntityArmorStand(client.theWorld), true);
	}

	private static EntityWolf wolf(final Minecraft client, final String owner) {
		EntityWolf wolf = new EntityWolf(client.theWorld);
		wolf.setTamed(true);
		wolf.setOwnerId(owner);
		return wolf;
	}

	private static EntityItemFrame frame(final World world) {
		return new EntityItemFrame(world, new BlockPos(0, 100, 0), EnumFacing.NORTH);
	}

	private static void checkEntity(final ClientGameTestContext context, final String description, final Item item,
			final Function<Minecraft, Entity> target, final boolean swings) {
		boolean older = useOn(context, item, target);
		Settings.choose(context, Features.USE_SWING, GameVersion.V26_4_1);
		boolean newer = useOn(context, item, target);
		Settings.choose(context, Features.USE_SWING, GameVersion.VANILLA);
		LOGGER.info("The arm swings after {}: {} in 1.8.9, {} in 26.4.1", description, older, newer);
		check(!older, "in 1.8.9, the arm should not swing after " + description);
		check(newer == swings, "in 26.4.1, the arm should " + (swings ? "" : "not ") + "swing after " + description);
	}

	/** Uses {@code item} on an entity that only the client knows, as a right click does. */
	private static boolean useOn(final ClientGameTestContext context, final Item item, final Function<Minecraft, Entity> target) {
		return swingsAfter(context, item, client -> {
			Entity entity = target.apply(client);
			MovingObjectPosition point = new MovingObjectPosition(entity, new Vec3(entity.posX, entity.posY + 0.1, entity.posZ));
			if (!client.playerController.isPlayerRightClickingOnEntity(client.thePlayer, entity, point)) {
				client.playerController.interactWithEntitySendPacket(client.thePlayer, entity);
			}
		});
	}

	private static boolean swingsAfter(final ClientGameTestContext context, final Item item, final Consumer<Minecraft> action) {
		return context.computeOnClient(client -> {
			rest(client.thePlayer, item == null ? null : new ItemStack(item));
			action.accept(client);
			boolean swings = client.thePlayer.isSwingInProgress;
			rest(client.thePlayer, null);
			return swings;
		});
	}

	/** Clicks while the player blocks, which only the option makes visible, and only with 1.7.10's swing. */
	private static void checkClicks(final ClientGameTestContext context) {
		StringBuilder swings = new StringBuilder();
		for (int isOn = 0; isOn <= 1; isOn++) {
			int value = isOn;
			Settings.configure(context, config -> config.setOption(NewerOption.SWING_ON_CLICKS, value));
			for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V1_7_10}) {
				Settings.choose(context, Features.SWING_WHILE_USING, version);
				swings.append(isOn == 1 ? "on " : "off ").append(version.id()).append(clicks(context) ? " swings, " : " rests, ");
			}
		}
		Settings.choose(context, Features.SWING_WHILE_USING, GameVersion.VANILLA);
		Settings.configure(context, config -> config.setOption(NewerOption.SWING_ON_CLICKS, 0));
		LOGGER.info("Clicks while blocking: {}", swings);
		check(swings.toString().equals("off 1.8.9 rests, off 1.7.10 rests, on 1.8.9 rests, on 1.7.10 swings, "),
				"clicks while blocking should only swing the arm with the option and 1.7.10's swing, but: " + swings);
	}

	/** Whether the arm swings after a click while a sword blocks. The server must neither hear of a swing nor of a hit. */
	private static boolean clicks(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			EntityPlayer player = GameRuleValues.player(server);
			player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(Items.diamond_sword));
		});
		context.waitFor("the sword", client -> client.thePlayer.getHeldItem() != null);
		context.runOnClient(client -> client.thePlayer.rotationPitch = SKY);
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitFor("blocking", client -> client.thePlayer.isUsingItem());
		boolean rests = context.computeOnClient(client -> !client.thePlayer.isSwingInProgress);
		check(rests, "blocking itself should not swing the arm");
		context.runOnClient(client -> KeyBinding.onTick(client.gameSettings.keyBindAttack.getKeyCode()));
		context.waitTick();
		boolean swings = context.computeOnClient(client -> client.thePlayer.isSwingInProgress);
		check(context.computeOnClient(client -> client.thePlayer.isUsingItem() && !client.gameSettings.keyBindAttack.isPressed()),
				"the player should go on blocking, and the click should be gone");
		GameRuleValues.waitForAnswer(context, 2);
		check(!context.computeOnServer(server -> GameRuleValues.player(server).isSwingInProgress), "the server should not hear of the swing");
		context.releaseKey(settings -> settings.keyBindUseItem);
		context.waitFor("the end of blocking", client -> !client.thePlayer.isUsingItem() && !client.thePlayer.isSwingInProgress);
		context.runOnServer(server -> GameRuleValues.player(server).inventory.clear());
		context.waitFor("the empty hand", client -> client.thePlayer.getHeldItem() == null);
		return swings;
	}

	private static void checkDrops(final ClientGameTestContext context) {
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.DROP_SWING, version);
			boolean key = swingsAfter(context, Items.stick, client -> client.thePlayer.dropOneItem(false));
			boolean empty = swingsAfter(context, null, client -> client.thePlayer.dropOneItem(false));
			boolean screen = swingsAfter(context, null, client -> client.thePlayer.dropPlayerItemWithRandomChoice(new ItemStack(Items.stick), true));
			LOGGER.info("In {}, the arm swings after dropping an item with the key: {}, without one: {}, from a screen: {}", version.id(), key,
					empty, screen);
			boolean swings = version == GameVersion.V26_4_1;
			check(key == swings && screen == swings, "in " + version.id() + ", the arm should " + (swings ? "" : "not ")
					+ "swing when the player drops an item");
			check(!empty, "the arm should not swing when there is nothing to drop");
		}
		Settings.choose(context, Features.DROP_SWING, GameVersion.VANILLA);
	}
}
