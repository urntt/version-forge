package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.Course.GROUND;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.VersionRowingGameTest.board;
import static com.urntt.version.gametest.VersionRowingGameTest.boats;
import static com.urntt.version.gametest.VersionRowingGameTest.clean;
import static com.urntt.version.gametest.VersionRowingGameTest.move;
import static com.urntt.version.gametest.VersionRowingGameTest.spawn;

import com.urntt.version.boat.Boats;
import com.urntt.version.boat.RowedBoat;
import com.urntt.version.client.boat.BoatPictures;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import javax.imageio.ImageIO;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Puts newer boats down, gets in and out of them, and shares them. The expected places are those of 26.4.1's boats, measured in
 * its own server, and of its model.
 */
final class VersionBoatsGameTest implements ClientGameTest {
	private static final double PRECISION = 1.0E-3;
	/** Where a boat floats in still water. */
	private static final double AFLOAT = GROUND - 1 + 0.52326;
	private static final double NEXT = 30.5;
	private static final int NOTICE_TICKS = 3;
	private static final int NORTH = 9;
	private static final int SOUTH = 50;
	private static final int EAST = 8;
	private static final float WIDEST_LOOK = 105.0F;

	private Course course;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		this.course = new Course(context);
		context.runCommand("gamemode 1 @p");
		Settings.choose(context, Features.BOATS, GameVersion.V26_4_1);
		checkModel(context);
		this.checkPlacement(context);
		this.checkDispenser(context);
		checkSeats(context);
		this.checkExits(context);
		this.checkLook(context);
		this.checkHandsAndSounds(context);
		this.checkSharing(context);
		this.checkCorrections(context);
		this.checkOldClients(context);
		this.checkDryInside(context);
		clean(context);
		context.leaveWorld();
	}

	private void floor(final IBlockState state) {
		this.course.fill(new BlockPos(-EAST, GROUND - 1, NORTH), new BlockPos(EAST, GROUND - 1, SOUTH), state);
	}

	/**
	 * Compares what is drawn with 26.4.1's own model and renderer, for a boat that points to 30 degrees, was hit 2.5 ticks ago, and is
	 * rowed. Each row is a part of the boat and has the smallest and the largest x, y, and z, and then the same of the texture.
	 */
	private static void checkModel(final ClientGameTestContext context) {
		float[][] expected = {
				{-0.9030F, -0.2015F, -0.9456F, 0.8346F, 0.4058F, 1.0640F, 0.0F, 0.0F, 0.4844F, 0.2969F},
				{-0.0856F, -0.0500F, -1.1608F, 0.9949F, 0.3442F, -0.4143F, 0.0F, 0.2969F, 0.3125F, 0.4219F},
				{-0.9408F, 0.4058F, 0.4456F, 0.0314F, 0.8000F, 1.1295F, 0.0F, 0.4219F, 0.2813F, 0.5469F},
				{-0.9884F, -0.0196F, -1.0870F, 0.0142F, 0.7696F, 0.5245F, 0.0F, 0.5469F, 0.4688F, 0.6719F},
				{-0.0142F, -0.0196F, -0.5245F, 0.9884F, 0.7696F, 1.0870F, 0.0F, 0.6719F, 0.4688F, 0.7969F},
				{0.1678F, -0.0246F, 0.1723F, 0.8378F, 0.9869F, 0.6805F, 0.4844F, 0.0F, 0.7969F, 0.3125F},
				{0.5255F, -0.1631F, 0.4011F, 1.0330F, 0.4111F, 0.7391F, 0.4844F, 0.0F, 0.6094F, 0.2031F},
				{-0.7496F, -0.0019F, -0.6725F, -0.3990F, 0.9752F, 0.1032F, 0.4844F, 0.3125F, 0.7969F, 0.6250F},
				{-0.7473F, -0.1392F, -0.8899F, -0.5364F, 0.4377F, -0.3312F, 0.4844F, 0.3125F, 0.6094F, 0.5156F}};
		float[] water = {-0.8574F, 0.1623F, -1.0245F, 0.8802F, 0.7696F, 0.9850F};
		context.runOnClient(client -> {
			EntityBoat boat = new EntityBoat(client.theWorld);
			Boats.head(boat, 30.0F);
			boat.setTimeSinceHit(8);
			boat.setDamageTaken(20.5F);
			boat.setForwardDirection(1);
			boat.riddenByEntity = client.thePlayer;
			boat.getDataWatcher().updateObject(RowedBoat.OARS_DATA, (byte) 3);
			float half = (float) (Math.PI / 16.0);
			Internals.set(RowedBoat.of(boat), RowedBoat.class, "oars", new float[] {1.0F + half, 2.5F + half});
			BoatPictures.startFrame();
			List<float[][]> parts = DrawnShape.boxes(() -> BoatPictures.draw(boat, 0.0, 0.0, 0.0, boat.rotationYaw, 0.5F));
			check(parts.size() == expected.length, "the boat should have " + expected.length + " parts, not " + parts.size());
			for (int part = 0; part < expected.length; part++) {
				float[] low = parts.get(part)[0];
				float[] high = parts.get(part)[1];
				float[] is = {low[0], low[1], low[2], high[0], high[1], high[2], low[3], low[4], high[3], high[4]};
				check(near(is, expected[part]), "part " + part + " of the boat should be at " + Arrays.toString(expected[part]) + ", not at "
						+ Arrays.toString(is));
			}
			List<float[][]> dry = DrawnShape.boxes(BoatPictures::keepWaterOut);
			check(dry.size() == 1 && near(Arrays.copyOf(dry.get(0)[0], 3), Arrays.copyOf(water, 3))
					&& near(Arrays.copyOf(dry.get(0)[1], 3), Arrays.copyOfRange(water, 3, 6)), "the water should stay out of the boat");
			check(DrawnShape.boxes(BoatPictures::keepWaterOut).isEmpty(), "the boat should keep the water out only in its frame");
		});
	}

	private static boolean near(final float[] values, final float[] expected) {
		boolean isNear = values.length == expected.length;
		for (int i = 0; isNear && i < values.length; i++) {
			isNear = Math.abs(values[i] - expected[i]) < PRECISION;
		}
		return isNear;
	}

	/** Boats appear right where the player looks, and face away from them. */
	private void checkPlacement(final ClientGameTestContext context) {
		context.runCommand("gamemode 0 @p");
		this.useBoat(context, 0.5, 30.0F, 45.0F);
		context.runOnServer(server -> {
			List<EntityBoat> boats = boats(world(server));
			check(boats.size() == 1 && player(server).getHeldItem() == null, "there should be one boat and none in the hand, but there are " + boats.size());
			EntityBoat boat = boats.get(0);
			LOGGER.info("The boat was put at {} with the heading {}", boat.getPositionVector(), Boats.heading(boat));
			check(near(boat, 0.5 - 0.81, GROUND, 0.5 + 1.62 * Math.cos(Math.PI / 6.0)) && Math.abs(Boats.heading(boat) - 30.0F) < PRECISION,
					"the boat should be where the player looks, not at " + boat.getPositionVector());
		});
		clean(context);
		// Too near to the player.
		this.useBoat(context, 0.5, 0.0F, 70.0F);
		context.runOnServer(server -> check(boats(world(server)).isEmpty() && player(server).getHeldItem() != null, "no boat should fit on the player"));
		this.course.fill(new BlockPos(-1, GROUND - 1, 1), new BlockPos(1, GROUND - 1, 5), Blocks.water.getDefaultState());
		this.useBoat(context, 0.5, 0.0F, 45.0F);
		context.waitTicks(40);
		context.runOnServer(server -> {
			List<EntityBoat> boats = boats(world(server));
			check(boats.size() == 1 && near(boats.get(0), 0.5, AFLOAT, 0.5 + 1.62 + 1.0 / 9.0),
					"the boat should be on the water, but there are " + boats);
		});
		clean(context);
		this.course.clear(new BlockPos(-1, GROUND, 1), new BlockPos(1, GROUND, 5));
		context.runCommand("gamemode 1 @p");
	}

	/** Lets the player use a boat while they stand at the origin. */
	private void useBoat(final ClientGameTestContext context, final double x, final float yaw, final float pitch) {
		this.course.stand(x, GROUND, 0.5, yaw);
		context.runOnServer(server -> player(server).inventory.setInventorySlotContents(player(server).inventory.currentItem, new ItemStack(Items.boat)));
		context.waitFor("the boat in the hand", client -> client.thePlayer.getHeldItem() != null && client.thePlayer.getHeldItem().getItem() == Items.boat);
		context.runOnClient(client -> {
			client.thePlayer.rotationYaw = yaw;
			client.thePlayer.rotationPitch = pitch;
		});
		context.waitTicks(2);
		context.pressKey(Minecraft.getMinecraft().gameSettings.keyBindUseItem);
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
	}

	private void checkDispenser(final ClientGameTestContext context) {
		this.floor(Blocks.water.getDefaultState());
		context.runOnServer(server -> {
			WorldServer world = world(server);
			BlockPos pos = new BlockPos(0, GROUND, 20);
			world.setBlockState(pos, Blocks.dispenser.getDefaultState().withProperty(BlockDispenser.FACING, EnumFacing.SOUTH));
			((TileEntityDispenser) world.getTileEntity(pos)).setInventorySlotContents(0, new ItemStack(Items.boat));
			Blocks.dispenser.updateTick(world, pos, world.getBlockState(pos), world.rand);
			List<EntityBoat> boats = boats(world);
			check(boats.size() == 1 && ((TileEntityDispenser) world.getTileEntity(pos)).getStackInSlot(0) == null, "the dispenser should put down a boat");
			EntityBoat boat = boats.get(0);
			check(near(boat, 0.5, GROUND + 0.5, 21.75) && Boats.heading(boat) == 0.0F,
					"the boat should be in front of the dispenser, not at " + boat.getPositionVector() + " with " + Boats.heading(boat));
			world.setBlockToAir(pos);
		});
		clean(context);
	}

	/** Where mobs sit alone and behind a player, for a boat that points to the west, and where they look. Some have no room. */
	private static void checkSeats(final ClientGameTestContext context) {
		checkSeat(context, EntityPig::new, 0.1875, -0.4, true);
		checkSeat(context, EntityZombie::new, -0.5125, -0.6, true);
		checkSeat(context, EntitySkeleton::new, -0.5125, -0.6, true);
		checkSeat(context, world -> {
			EntitySkeleton skeleton = new EntitySkeleton(world);
			skeleton.setSkeletonType(1);
			return skeleton;
		}, -0.6875, -0.6, true);
		checkSeat(context, EntityPigZombie::new, -0.5125, -0.6, true);
		checkSeat(context, EntityCreeper::new, 0.1875, -0.6, true);
		checkSeat(context, EntityVillager::new, 0.1875, -0.6, true);
		checkSeat(context, EntityChicken::new, 0.1875, -0.4, true);
		checkSeat(context, EntityEnderman::new, 0.1875, -0.6, true);
		checkSeat(context, EntityWitch::new, 0.1875, -0.6, true);
		checkSeat(context, EntityCow::new, 0.1875, -0.4, true);
		checkSeat(context, EntitySpider::new, 0.0, 0.0, false);
		checkSeat(context, EntitySquid::new, 0.0, 0.0, false);
		checkSeat(context, EntityIronGolem::new, 0.0, 0.0, false);
	}

	private static void checkSeat(final ClientGameTestContext context, final Function<World, EntityLiving> create, final double height,
			final double back, final boolean fits) {
		context.runOnServer(server -> {
			WorldServer world = world(server);
			EntityBoat boat = spawn(world, 0.5, GROUND, 5.5, 90.0F);
			EntityLiving mob = create.apply(world);
			mob.setPosition(0.5, GROUND, 5.5 + (Boats.WIDTH + mob.width) / 2.0 + 0.1);
			world.spawnEntityInWorld(mob);
			move(boat, 1);
			String name = mob.getName();
			check(boat.riddenByEntity == (fits ? mob : null), name + (fits ? " should get into the boat" : " should have no room in the boat"));
			if (fits) {
				boat.setPosition(0.5, GROUND, 5.5);
				move(boat, 1);
				Vec3 seat = mob.getPositionVector().subtract(boat.getPositionVector());
				check(near(seat, 0.0, height, 0.0) && mob.renderYawOffset == 90.0F, name + " should sit in the middle, not at " + seat);
				check(Boats.enter(player(server), boat), "the player should get in too");
				check(boat.riddenByEntity == player(server) && player(server).riddenByEntity == mob, "the player should take the first seat from " + name);
				mob.setRotationYawHead(180.0F);
				move(boat, 1);
				seat = mob.getPositionVector().subtract(boat.getPositionVector());
				Vec3 first = player(server).getPositionVector().subtract(boat.getPositionVector());
				boolean isAnimal = back == -0.4;
				float body = !isAnimal ? 90.0F : mob.getEntityId() % 2 == 0 ? 180.0F : 360.0F;
				LOGGER.info("{} sat at {} behind {} and faced {} {}", name, seat, first, mob.renderYawOffset, mob.getRotationYawHead());
				check(near(first, -0.2, -0.4125, 0.0), "the player should sit in front of " + name + ", not at " + first);
				check(near(seat, -back, height, 0.0) && mob.renderYawOffset == body, name + " should sit behind the player, not at " + seat + " facing "
						+ mob.renderYawOffset);
				check(isAnimal || mob.getRotationYawHead() == 165.0F, name + " should not turn its head by more than 75 degrees, but has "
						+ mob.getRotationYawHead());
				EntityZombie third = new EntityZombie(world);
				world.spawnEntityInWorld(third);
				check(!Boats.enter(third, boat), "a boat should not carry three");
				third.setDead();
				player(server).mountEntity(null);
				check(boat.riddenByEntity == mob && mob.ridingEntity == boat, name + " should keep the boat");
			}
			mob.setDead();
			boat.setDead();
		});
		clean(context);
	}

	/** Each wall is where the player, who sits in a boat that points to the west, would get out. */
	private void checkExits(final ClientGameTestContext context) {
		double side = 1.27231;
		double[] beside = {-side, 0.0, 0.0};
		double[] onTop = {0.0, 0.5625, 0.0};
		this.checkExit(context, "nothing", null, 0, 90.0F, beside);
		this.checkExit(context, "nothing", null, 0, 60.0F, -side, 0.0, 0.73457);
		this.checkExit(context, "nothing", null, 0, 0.0F, 0.0, 0.0, side);
		this.checkExit(context, "nothing", null, 0, -15.0F, 0.34091, 0.0, side);
		this.checkExit(context, "stone", Blocks.stone.getDefaultState(), 1, 90.0F, onTop);
		this.checkExit(context, "a wall", Blocks.stone.getDefaultState(), 2, 90.0F, onTop);
		this.checkExit(context, "a wall", Blocks.stone.getDefaultState(), 2, 0.0F, 0.0, 0.0, side);
		this.checkExit(context, "a slab", Blocks.stone_slab.getDefaultState(), 1, 90.0F, -side, 0.5, 0.0);
		this.checkExit(context, "a slab", Blocks.stone_slab.getDefaultState(), 1, 60.0F, -side, 0.5, 0.73457);
		this.checkExit(context, "a fence", Blocks.oak_fence.getDefaultState(), 1, 90.0F, onTop);
		// The player would stand on the free block behind the end of the wall, and half in the wall.
		this.checkExit(context, "the end of a wall", Blocks.stone.getDefaultState(), 2, 4, 60.0F, onTop);
	}

	private void checkExit(final ClientGameTestContext context, final String wall, final IBlockState state, final int height, final float yaw,
			final double... expected) {
		this.checkExit(context, wall, state, height, 8, yaw, expected);
	}

	private void checkExit(final ClientGameTestContext context, final String wall, final IBlockState state, final int height, final int end,
			final float yaw, final double... expected) {
		context.runOnServer(server -> {
			WorldServer world = world(server);
			Iterable<BlockPos> cells = BlockPos.getAllInBox(new BlockPos(-3, GROUND, 0), new BlockPos(-1, GROUND + 1, 8));
			cells.forEach(pos -> world.setBlockState(pos,
					state != null && pos.getY() < GROUND + height && pos.getZ() <= end ? state : Blocks.air.getDefaultState(), 2));
			EntityBoat boat = spawn(world, 0.7, GROUND, 4.5, 90.0F);
			EntityPlayerMP player = player(server);
			check(Boats.enter(player, boat), "the player should get in");
			player.rotationYaw = yaw;
			player.mountEntity(null);
			Vec3 way = player.getPositionVector().subtract(boat.getPositionVector());
			LOGGER.info("Beside {}, the player with the yaw {} got out to {}", wall, yaw, way);
			check(near(way, expected[0], expected[1], expected[2]), "beside " + wall + " with the yaw " + yaw + ", the player should get out to "
					+ Arrays.toString(expected) + ", not to " + way);
			boat.setDead();
			cells.forEach(world::setBlockToAir);
		});
		clean(context);
	}

	/** The body stays, and the head turns by 105 degrees at most. */
	private void checkLook(final ClientGameTestContext context) {
		board(context, 0.5, GROUND, 5.5, 0.0F);
		context.runOnClient(client -> {
			EntityPlayerSP player = client.thePlayer;
			player.setAngles(900.0F, 0.0F);
			check(player.rotationYaw == WIDEST_LOOK && player.renderYawOffset == 0.0F, "the player should look 105 degrees to the right at most, not "
					+ player.rotationYaw);
			player.setAngles(-1600.0F, 0.0F);
			check(player.rotationYaw == -WIDEST_LOOK, "the player should look 105 degrees to the left at most, not " + player.rotationYaw);
		});
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 1);
		context.takeScreenshot("version-boat-player");
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);
	}

	private void checkHandsAndSounds(final ClientGameTestContext context) {
		PlayedSounds.take(context);
		context.holdKey(settings -> settings.keyBindForward);
		context.waitTicks(20);
		String onLand = PlayedSounds.takeNames(context, "");
		context.runOnClient(client -> {
			float hand = (float) Internals.get(client.getItemRenderer(), ItemRenderer.class, "equippedProgress");
			check(hand == 0.0F, "the hand should be at the oars, not at " + hand);
			client.thePlayer.isSwingInProgress = false;
		});
		context.pressKey(Minecraft.getMinecraft().gameSettings.keyBindAttack);
		check(!context.computeOnClient(client -> client.thePlayer.isSwingInProgress), "whoever rows should not swing");
		context.releaseKey(settings -> settings.keyBindForward);
		context.waitTicks(10);
		float hand = context.computeOnClient(client -> (float) Internals.get(client.getItemRenderer(), ItemRenderer.class, "equippedProgress"));
		check(hand == 1.0F, "the hand should come back, but is at " + hand);
		context.pressKey(Minecraft.getMinecraft().gameSettings.keyBindAttack);
		check(context.computeOnClient(client -> client.thePlayer.isSwingInProgress), "whoever does not row should swing");
		board(context, 0.5, AFLOAT, NEXT, 0.0F);
		PlayedSounds.take(context);
		context.holdKey(settings -> settings.keyBindRight);
		context.waitTicks(20);
		context.releaseKey(settings -> settings.keyBindRight);
		String onWater = PlayedSounds.takeNames(context, "");
		LOGGER.info("The oars sounded like {} and {}", onLand, onWater);
		// As in 26.4.1, whose condition holds twice in a row, each oar is heard in the ticks 1, 2, and about 17 of 20.
		check(onLand.matches("(\\S*paddle_land\\S*( |$)){6}") && onWater.matches("(\\S*paddle_water\\S*( |$)){3}"),
				"each oar should be heard again after 16 ticks, but were " + onLand + " and " + onWater);
	}

	/** Two players in one boat; the second one rides on the first in 1.8.9's eyes. */
	private void checkSharing(final ClientGameTestContext context) {
		board(context, 0.5, AFLOAT, NEXT, 90.0F);
		int id = SecondPlayer.join(context, other -> other.setPosition(0.5, GROUND + 1, NEXT + 2.0));
		context.runOnServer(server -> check(Boats.enter(SecondPlayer.get(server, id), (EntityBoat) player(server).ridingEntity),
				"the other player should get in"));
		context.waitFor("the other player in the boat", client -> client.theWorld.getEntityByID(id).ridingEntity == client.thePlayer);
		context.waitTicks(NOTICE_TICKS);
		context.runOnClient(client -> {
			Entity other = client.theWorld.getEntityByID(id);
			Vec3 boat = client.thePlayer.ridingEntity.getPositionVector();
			check(near(client.thePlayer.getPositionVector().subtract(boat), -0.2, -0.4125, 0.0)
					&& near(other.getPositionVector().subtract(boat), 0.6, -0.4125, 0.0), "the players should sit behind each other, not at "
							+ client.thePlayer.getPositionVector() + " and " + other.getPositionVector() + " in " + boat);
			check(!other.isInWater() && !client.thePlayer.isInWater(), "nobody in a boat should be in the water");
			check(((EntityLivingBase) other).renderYawOffset == 90.0F, "the other player should face the front");
		});
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 1);
		context.takeScreenshot("version-boat-two");
		context.runOnClient(client -> client.gameSettings.thirdPersonView = 0);

		// The player gets out, and the other one moves to the front.
		context.pressKey(Minecraft.getMinecraft().gameSettings.keyBindSneak);
		context.holdKey(settings -> settings.keyBindSneak);
		context.waitFor("the player out of the boat", client -> client.thePlayer.ridingEntity == null
				&& client.theWorld.getEntityByID(id).ridingEntity instanceof EntityBoat);
		context.releaseKey(settings -> settings.keyBindSneak);
		context.waitTicks(NOTICE_TICKS);
		context.runOnServer(server -> {
			EntityBoat boat = boats(world(server)).get(0);
			check(boat.riddenByEntity == SecondPlayer.get(server, id), "the other player should keep the boat");
			check(Boats.enter(player(server), boat) && player(server).ridingEntity == boat.riddenByEntity, "the player should sit behind");
		});
		context.waitFor("the player on the second seat", client -> client.thePlayer.ridingEntity == client.theWorld.getEntityByID(id));
		context.waitTicks(NOTICE_TICKS);
		this.checkSecondSeat(context, id);

		// Whoever leaves the game leaves the boat to the others.
		context.runOnServer(server -> server.getConfigurationManager().playerLoggedOut(SecondPlayer.get(server, id)));
		context.waitFor("the boat for the player alone", client -> client.thePlayer.ridingEntity instanceof EntityBoat);
		context.waitTicks(NOTICE_TICKS);
		context.runOnServer(server -> check(player(server).ridingEntity instanceof EntityBoat && !player(server).ridingEntity.isDead,
				"the player should keep the boat"));
		context.runOnServer(server -> {
			WorldServer world = world(server);
			EntityBoat boat = spawn(world, 5.5, GROUND, 3.5, 0.0F);
			EntityPig pig = new EntityPig(world);
			EntityZombie zombie = new EntityZombie(world);
			for (EntityLiving mob : new EntityLiving[] {pig, zombie}) {
				mob.setPosition(5.5, GROUND, 3.5);
				world.spawnEntityInWorld(mob);
				check(Boats.enter(mob, boat), mob.getName() + " should get in");
			}
			pig.setDead();
			check(boat.riddenByEntity == zombie && zombie.ridingEntity == boat, "the zombie should keep the boat of a dead pig");
			boat.setDead();
			check(zombie.ridingEntity == null && !zombie.isDead, "the zombie should stay without the boat");
			zombie.setDead();
		});
	}

	/** Called while the player sits behind the other one: they neither row, nor hit whoever is in front, nor see their health. */
	private void checkSecondSeat(final ClientGameTestContext context, final int id) {
		double[] before = context.computeOnClient(client -> {
			Entity boat = client.thePlayer.ridingEntity.ridingEntity;
			return new double[] {boat.posX, boat.posZ};
		});
		context.runOnClient(client -> {
			client.thePlayer.rotationYaw = 90.0F;
			client.thePlayer.rotationPitch = 20.0F;
		});
		MountHealth health = new MountHealth();
		MinecraftForge.EVENT_BUS.register(health);
		context.runCommand("gamemode 0 @a[name=!Other]");
		context.holdKey(settings -> settings.keyBindForward);
		context.waitTicks(10);
		context.waitForFrames(3);
		context.releaseKey(settings -> settings.keyBindForward);
		MinecraftForge.EVENT_BUS.unregister(health);
		context.runOnClient(client -> {
			Entity boat = client.thePlayer.ridingEntity.ridingEntity;
			check(boat.posX == before[0] && boat.posZ == before[1], "the second passenger should not row");
			for (float pitch : new float[] {20.0F, 70.0F}) {
				client.thePlayer.rotationPitch = client.thePlayer.prevRotationPitch = pitch;
				client.entityRenderer.getMouseOver(1.0F);
				MovingObjectPosition target = client.objectMouseOver;
				check(target == null || target.entityHit == null, "the player should not aim at " + (target == null ? null : target.entityHit)
						+ " in the same boat with the pitch " + pitch);
			}
		});
		check(!health.isDrawn, "the health of the other player should not be drawn");
		context.runOnServer(server -> {
			// Arrows ignore creative players, and turn back from those who have just joined.
			SecondPlayer.get(server, id).capabilities.disableDamage = false;
			EntityArrow arrow = new EntityArrow(world(server), player(server), 1.0F);
			world(server).spawnEntityInWorld(arrow);
			Vec3 way = new Vec3(arrow.motionX, 0.0, arrow.motionZ);
			arrow.onUpdate();
			arrow.onUpdate();
			check(!arrow.isDead && way.dotProduct(new Vec3(arrow.motionX, 0.0, arrow.motionZ)) > 0.0, "an arrow should pass the other passenger");
			arrow.setDead();
			SecondPlayer.get(server, id).capabilities.disableDamage = true;
		});
		context.runCommand("gamemode 1 @a[name=!Other]");
	}

	/** A client that says that its boat is in a wall, too far away, or in the air. */
	private void checkCorrections(final ClientGameTestContext context) {
		LogWatch.expect("^The boat of .* moved wrongly!");
		LogWatch.expect("^The boat of .* moved too quickly!");
		this.floor(Blocks.stone.getDefaultState());
		this.course.fill(new BlockPos(-3, GROUND, 34), new BlockPos(3, GROUND + 1, 36), Blocks.stone.getDefaultState());
		board(context, 0.5, GROUND, NEXT, 0.0F);
		this.pretend(context, 0.0, 4.0);
		check(near(place(context), 0.5, GROUND, NEXT), "the server should put a boat back that is in a wall, but it is at " + place(context));
		this.pretend(context, 0.0, -5.0);
		check(near(place(context), 0.5, GROUND, NEXT - 5.0), "the server should let the boat go, but it is at " + place(context));
		this.pretend(context, 0.0, -12.0);
		check(near(place(context), 0.5, GROUND, NEXT - 17.0), "the server should trust the owner of the world, but the boat is at " + place(context));
		context.runOnServer(server -> server.setServerOwner(SecondPlayer.NAME));
		this.pretend(context, 0.0, 12.0);
		check(near(place(context), 0.5, GROUND, NEXT - 17.0), "the server should put a boat back that is too fast, but it is at " + place(context));
		context.runOnServer(server -> server.setServerOwner(player(server).getName()));
		context.runOnServer(server -> server.setAllowFlight(false));
		int flight = 0;
		for (int tick = 0; tick < 10; tick++) {
			context.runOnClient(client -> {
				Entity boat = client.thePlayer.ridingEntity;
				boat.setPosition(boat.posX, GROUND + 5.0, boat.posZ);
				boat.motionY = 0.04;
			});
			context.waitTick();
			flight = Math.max(flight, context.computeOnServer(server -> (int) Internals.get(
					RowedBoat.of((EntityBoat) player(server).ridingEntity), RowedBoat.class, "flightTicks")));
		}
		context.runOnServer(server -> server.setAllowFlight(true));
		check(flight > 3 && flight < 20, "the server should count the ticks in the air, but counted " + flight);
		this.course.fill(new BlockPos(-3, GROUND, 34), new BlockPos(3, GROUND + 1, 36), Blocks.air.getDefaultState());
	}

	/** Lets the client say that its boat has moved by as much. */
	private void pretend(final ClientGameTestContext context, final double y, final double z) {
		context.runOnClient(client -> {
			Entity boat = client.thePlayer.ridingEntity;
			boat.setPosition(boat.posX, boat.posY + y, boat.posZ + z);
		});
		GameRuleValues.waitForAnswer(context, 5);
	}

	private static Vec3 place(final ClientGameTestContext context) {
		return context.computeOnClient(client -> client.thePlayer.ridingEntity.getPositionVector());
	}

	/** Players without the mod send 1.8.9's packets, so that the server moves their boats as 1.8.9 does, but no crash breaks them. */
	private void checkOldClients(final ClientGameTestContext context) {
		clean(context);
		this.floor(Blocks.water.getDefaultState());
		int id = SecondPlayer.join(context, other -> other.setPosition(0.5, GROUND + 1, NEXT));
		context.runOnServer(server -> {
			WorldServer world = world(server);
			EntityPlayerMP other = SecondPlayer.get(server, id);
			EntityBoat boat = spawn(world, 0.5, AFLOAT, NEXT, 0.0F);
			check(Boats.enter(other, boat), "the other player should get in");
			other.rotationYaw = 0.0F;
			for (int tick = 0; tick < 20; tick++) {
				other.moveForward = 1.0F;
				move(boat, 1);
			}
			LOGGER.info("The boat of a player without the mod went to {}", boat.getPositionVector());
			check(boat.posZ > NEXT + 1.0 && boat.width == 1.5F, "the boat should go as in 1.8.9, but is at " + boat.getPositionVector());
			BlockPos wall = new BlockPos(0, GROUND, boat.posZ + 2.0);
			world.setBlockState(wall, Blocks.stone.getDefaultState());
			boat.motionZ = 0.5;
			move(boat, 5);
			check(!boat.isDead, "the boat should not break at a wall");
			world.setBlockToAir(wall);
		});
		SecondPlayer.leave(context, id);
	}

	/** Looks down into a boat on water: the floor inside is lower than the water around the boat. */
	private void checkDryInside(final ClientGameTestContext context) {
		clean(context);
		this.course.place(new BlockPos(0, GROUND + 2, 20), Blocks.glass.getDefaultState());
		this.course.put(0.5, GROUND + 3, 20.95, 0.0F);
		context.runOnServer(server -> spawn(world(server), 0.5, AFLOAT, 22.0, 90.0F));
		context.waitFor("the boat", client -> boats(client.theWorld).size() == 1);
		context.runOnClient(client -> {
			client.thePlayer.rotationPitch = 76.0F;
			client.gameSettings.hideGUI = true;
		});
		context.waitTicks(NOTICE_TICKS);
		int inside = this.middle(context, "version-boat-inside");
		context.runOnServer(server -> boats(world(server)).forEach(Entity::setDead));
		context.waitFor("no boat", client -> boats(client.theWorld).isEmpty());
		int water = this.middle(context, "version-boat-water");
		context.runOnClient(client -> client.gameSettings.hideGUI = false);
		LOGGER.info("The color in the boat is {}, and the water's is {}", String.format(Locale.ROOT, "%06x", inside), String.format(Locale.ROOT, "%06x", water));
		check((inside >> 16 & 0xFF) > (inside & 0xFF) && (water >> 16 & 0xFF) < (water & 0xFF), "the water should stay out of the boat");
		this.course.place(new BlockPos(0, GROUND + 2, 20), Blocks.air.getDefaultState());
	}

	/** The color in the middle of the picture. */
	private int middle(final ClientGameTestContext context, final String name) {
		try {
			BufferedImage image = ImageIO.read(context.takeScreenshot(name));
			return image.getRGB(image.getWidth() / 2, image.getHeight() / 2) & 0xFFFFFF;
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	private static boolean near(final Entity entity, final double x, final double y, final double z) {
		return near(entity.getPositionVector(), x, y, z);
	}

	private static boolean near(final Vec3 place, final double x, final double y, final double z) {
		return Math.abs(place.xCoord - x) < PRECISION && Math.abs(place.yCoord - y) < PRECISION && Math.abs(place.zCoord - z) < PRECISION;
	}

	/** Notices when the health of what the player rides is drawn. */
	public static final class MountHealth {
		private boolean isDrawn;

		@SubscribeEvent
		public void onDraw(final RenderGameOverlayEvent.Pre event) {
			this.isDrawn |= event.type == RenderGameOverlayEvent.ElementType.HEALTHMOUNT;
		}
	}
}
