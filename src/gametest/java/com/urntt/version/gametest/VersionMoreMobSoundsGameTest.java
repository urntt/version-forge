package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.SoundChecks.FLOOR;
import static com.urntt.version.gametest.SoundChecks.GROUND;
import static com.urntt.version.gametest.SoundChecks.PLACE;
import static com.urntt.version.gametest.SoundChecks.middle;
import static com.urntt.version.gametest.SoundChecks.stack;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLeashKnot;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIHarvestFarmland;
import net.minecraft.entity.ai.EntityAIMoveToBlock;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityEnderEye;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** {@link Features#MORE_SOUNDS}: mobs and what hangs on walls. */
final class VersionMoreMobSoundsGameTest implements ClientGameTest {
	private static final int SEND = 2;
	private static final Vec3 PLAYER = new Vec3(0.5, GROUND, 0.5);
	/** Where mobs stand. */
	private static final Vec3 FEET = new Vec3(PLACE.getX() + 0.5, PLACE.getY(), PLACE.getZ() + 0.5);
	private static final int NEVER = -1_000_000;
	/** When a thrown eye of ender ends. */
	private static final int LAST_TICK = 80;
	private static final int PLANTING = 1;
	private static final int POTION_TICKS = 200;
	private static final Consumer<WorldServer> WALL = world -> {
		for (BlockPos pos : BlockPos.getAllInBox(PLACE.add(-1, 0, 1), PLACE.add(1, 2, 1))) {
			world.setBlockState(pos, Blocks.stone.getDefaultState(), SEND);
		}
	};

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		SoundChecks.goThere(context);
		context.runOnServer(server -> server.setDifficultyForAllWorlds(EnumDifficulty.EASY));
		NewerAssetsDownload.run(context);
		// The game reads the lists of sounds again when the player leaves the settings.
		context.runOnClient(client -> client.refreshResources());
		for (GameVersion version : new GameVersion[] {GameVersion.V1_8_9, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.MORE_SOUNDS, version);
			SoundChecks checks = new SoundChecks(context, version == GameVersion.V26_4_1);
			checkUse(checks);
			checkLeads(context, checks);
			checkHanging(checks);
			checkArmorStands(checks);
			checkMobs(context, checks);
			checkWitch(context, checks);
			checkVillager(checks);
			checkEnder(context, checks);
			checks.clear();
		}
		Settings.choose(context, Features.MORE_SOUNDS, GameVersion.VANILLA);
		context.leaveWorld();
	}

	/** Makes {@code mob} stand still and say nothing by itself. */
	private static <T extends EntityLiving> T calm(final T mob) {
		mob.setNoAI(true);
		mob.livingSoundTime = NEVER;
		return mob;
	}

	private static <T extends EntityLiving> Function<EntityPlayer, Entity> mob(final Function<World, T> kind, final Consumer<T> change) {
		return player -> {
			T mob = calm(kind.apply(player.worldObj));
			mob.setPosition(FEET.xCoord, FEET.yCoord, FEET.zCoord);
			if (mob instanceof EntityWolf) {
				((EntityWolf) (Object) mob).setTamed(true);
				((EntityWolf) (Object) mob).setOwnerId(player.getUniqueID().toString());
			}
			change.accept(mob);
			player.worldObj.spawnEntityInWorld(mob);
			return mob;
		};
	}

	private static void checkUse(final SoundChecks checks) {
		checks.interact("milking a cow", stack(Items.bucket), mob(EntityCow::new, cow -> { }), PLAYER, "entity.cow.milk 1 1");
		checks.interact("a calf", stack(Items.bucket), mob(EntityCow::new, cow -> cow.setGrowingAge(-24000)), PLAYER);
		for (int bowls = 1; bowls <= 2; bowls++) {
			checks.interact("stew for " + bowls + " bowls", new ItemStack(Items.bowl, bowls), mob(EntityMooshroom::new, cow -> { }), FEET,
					"entity.mooshroom.milk 1 1");
		}
		checks.interact("dyeing a sheep", new ItemStack(Items.dye, 1, 1), mob(EntitySheep::new, sheep -> { }), FEET, "item.dye.use 1 1");
		checks.interact("dyeing a collar", new ItemStack(Items.dye, 1, 4), mob(EntityWolf::new, wolf -> { }), FEET, "item.dye.use 1 1");
	}

	private static void checkLeads(final ClientGameTestContext context, final SoundChecks checks) {
		checks.interact("a lead", stack(Items.lead), mob(EntityPig::new, pig -> { }), FEET, "item.lead.tied 1 1");
		checks.interact("taking a lead off", null, player -> {
			EntityPig pig = (EntityPig) mob(EntityPig::new, created -> { }).apply(player);
			pig.setLeashedToEntity(player, true);
			return pig;
		}, FEET, "item.lead.untied 1 1");

		checks.clear();
		checks.prepare(world -> world.setBlockState(PLACE.west(2), Blocks.oak_fence.getDefaultState(), SEND));
		EntityPig pig = checks.spawn(EntityPig::new, VersionMoreMobSoundsGameTest::calm);
		BlockPos fence = PLACE.west(2);
		checks.onServer("a fence without leads", null, world -> Items.lead.onItemUse(stack(Items.lead), player(world.getMinecraftServer()), world, fence,
				EnumFacing.UP, 0.5F, 0.5F, 0.5F));
		context.runOnServer(server -> pig.setLeashedToEntity(player(server), true));
		checks.onServer("a fence", middle(fence), world -> Items.lead.onItemUse(stack(Items.lead), player(world.getMinecraftServer()), world, fence,
				EnumFacing.UP, 0.5F, 0.5F, 0.5F), "item.lead.tied 1 1");
		EntityPig second = checks.spawn(EntityPig::new, VersionMoreMobSoundsGameTest::calm);
		context.runOnServer(server -> second.setLeashedToEntity(player(server), true));
		EntityPig third = checks.spawn(EntityPig::new, VersionMoreMobSoundsGameTest::calm);
		context.runOnServer(server -> third.setLeashedToEntity(player(server), true));
		checks.hold(stack(Items.lead));
		checks.onServer("two more mobs at the knot", null, world -> knot(world, fence).interactFirst(player(world.getMinecraftServer())), "item.lead.tied 1 1");
		checks.hold(null);
		check(context.computeOnServer(server -> second.getLeashedToEntity() == knot(world(server), fence) && third.getLeashedToEntity() == knot(world(server), fence)),
				"all should be tied to the fence");
		checks.onServer("taking the knot off", null, world -> knot(world, fence).interactFirst(player(world.getMinecraftServer())), "item.lead.untied 1 1");

		checks.clear();
		EntityPig far = checks.spawn(EntityPig::new, VersionMoreMobSoundsGameTest::calm, new Vec3(0.5, GROUND, 12.5));
		checks.onServer("a lead that tears", PLAYER, world -> {
			far.setLeashedToEntity(player(world.getMinecraftServer()), true);
			GameRuleValues.call(far, EntityCreature.class, "updateLeashedState");
			check(!far.getLeashed(), "the lead should tear");
		}, "item.lead.break 1 1");
	}

	private static EntityLeashKnot knot(final World world, final BlockPos fence) {
		EntityLeashKnot knot = EntityLeashKnot.getKnotForPosition(world, fence);
		check(knot != null, "there should be a knot at the fence");
		return knot;
	}

	private static void checkHanging(final SoundChecks checks) {
		BlockPos wall = PLACE.add(0, 1, 1);
		Vec3 front = new Vec3(wall.getX() + 0.5, wall.getY() + 0.5, wall.getZ() - 0.03125);
		checks.click("hanging an item frame", WALL, stack(Items.item_frame), wall, EnumFacing.NORTH, front, "entity.item_frame.place 1 1");
		// Its size is up to chance.
		checks.click("hanging a painting", WALL, stack(Items.painting), wall, EnumFacing.NORTH, null, "entity.painting.place 1 1");
		checks.click("a painting where a frame is", world -> {
			WALL.accept(world);
			for (BlockPos pos : BlockPos.getAllInBox(PLACE.add(-1, 0, 0), PLACE.add(1, 2, 0))) {
				world.spawnEntityInWorld(new EntityItemFrame(world, pos, EnumFacing.NORTH));
			}
		}, stack(Items.painting), wall, EnumFacing.NORTH, null);

		checks.clear();
		checks.prepare(WALL);
		EntityItemFrame frame = checks.spawn(world -> new EntityItemFrame(world, wall.north(), EnumFacing.NORTH), created -> { }, front);
		checks.onServer("an empty item frame", front, world -> frame.interactFirst(player(world.getMinecraftServer())));
		checks.hold(stack(Items.apple));
		checks.onServer("an item for an item frame", front, world -> frame.interactFirst(player(world.getMinecraftServer())), "entity.item_frame.add_item 1 1");
		checks.hold(null);
		checks.onServer("turning an item", front, world -> frame.interactFirst(player(world.getMinecraftServer())), "entity.item_frame.rotate_item 1 1");
		checks.onServer("taking an item out", front, world -> hit(world, frame), "entity.item_frame.remove_item 1 1");
		checks.onServer("taking an item frame down", front, world -> hit(world, frame), "entity.item_frame.break 1 1");

		for (boolean hasDrops : new boolean[] {true, false}) {
			EntityHanging painting = checks.spawn(world -> new EntityPainting(world, wall.north(), EnumFacing.NORTH), created -> { }, front);
			checks.prepare(world -> world.getGameRules().setOrCreateGameRule("doEntityDrops", String.valueOf(hasDrops)));
			checks.onServer("taking a painting down", null, world -> hit(world, painting),
					hasDrops ? new String[] {"entity.painting.break 1 1"} : new String[0]);
		}
		checks.prepare(world -> world.getGameRules().setOrCreateGameRule("doEntityDrops", "true"));
	}

	private static void hit(final WorldServer world, final Entity target) {
		target.attackEntityFrom(DamageSource.causePlayerDamage(player(world.getMinecraftServer())), 1.0F);
	}

	private static void checkArmorStands(final SoundChecks checks) {
		checks.click("an armor stand", world -> { }, stack(Items.armor_stand), FLOOR, EnumFacing.UP, FEET, "entity.armor_stand.place 0.75 0.8");
		checks.click("an armor stand in tall grass", world -> world.setBlockState(PLACE, Blocks.tallgrass.getStateFromMeta(1), SEND), stack(Items.armor_stand),
				PLACE, EnumFacing.UP, null, "entity.armor_stand.place 0.75 0.8");
		checks.clear();
		EntityArmorStand stand = checks.spawn(EntityArmorStand::new, created -> { });
		checks.onServer("hitting an armor stand", FEET, world -> hit(world, stand), "entity.armor_stand.hit 0.3 1");
		checks.waitForClient();
		checks.onServer("hitting it twice at once", FEET, world -> {
			hit(world, stand);
			hit(world, stand);
		}, "entity.armor_stand.hit 0.3 1", "entity.armor_stand.break 1 1");
		EntityArmorStand creative = checks.spawn(EntityArmorStand::new, created -> { });
		checks.onServer("breaking an armor stand in creative mode", FEET, world -> {
			EntityPlayer player = player(world.getMinecraftServer());
			player.capabilities.isCreativeMode = true;
			hit(world, creative);
			player.capabilities.isCreativeMode = false;
		}, "entity.armor_stand.break 1 1");
		EntityArmorStand blown = checks.spawn(EntityArmorStand::new, created -> { });
		checks.onServer("an armor stand in an explosion", FEET, world -> blown.attackEntityFrom(DamageSource.setExplosionSource(null), 1.0F),
				"entity.armor_stand.break 1 1");

		EntityArmorStand falling = checks.spawn(EntityArmorStand::new, created -> { });
		checks.onServer("an armor stand that falls", FEET, world -> falling.fall(5.0F, 1.0F), "entity.armor_stand.fall 1 1", "minecraft:step.grass 0.5 0.75");
	}

	private static void checkMobs(final ClientGameTestContext context, final SoundChecks checks) {
		checkMob(context, checks, EntitySquid::new, "entity.squid.", "0.4", "entity.squid.ambient");
		checkMob(context, checks, EntityWitch::new, "entity.witch.", "1", "entity.witch.ambient");
		checkMob(context, checks, EntitySnowman::new, "entity.snow_golem.", "1", null);
	}

	private static <T extends EntityLiving> void checkMob(final ClientGameTestContext context, final SoundChecks checks, final Function<World, T> kind,
			final String prefix, final String volume, final String ambient) {
		checks.clear();
		T mob = checks.spawn(kind, created -> {
			calm(created);
			if (created instanceof EntityWitch) {
				// It already drinks, so it does not start to.
				((EntityWitch) (Object) created).setAggressive(true);
				Internals.set(created, EntityWitch.class, "witchAttackTimer", -NEVER);
			}
		});
		context.runOnClient(client -> ((EntityLiving) client.theWorld.getEntityByID(mob.getEntityId())).livingSoundTime = NEVER);
		String how = " " + volume + " 0.8 1.2";
		checks.onServer(prefix + " living", FEET, world -> mob.playLivingSound(), ambient == null ? new String[0] : new String[] {ambient + how});
		mob.setSilent(true);
		checks.onServer(prefix + " being silent", FEET, world -> mob.playLivingSound());
		mob.setSilent(false);
		checks.onServer(prefix + " hurt", FEET, world -> mob.attackEntityFrom(DamageSource.generic, 1.0F), prefix + "hurt" + how);
		checks.onServer(prefix + " hit again at once", FEET, world -> mob.attackEntityFrom(DamageSource.generic, 2.0F));
		checks.onServer(prefix + " dying", FEET, world -> {
			mob.hurtResistantTime = 0;
			mob.attackEntityFrom(DamageSource.generic, 1000.0F);
		}, prefix + "death" + how);
	}

	private static void checkWitch(final ClientGameTestContext context, final SoundChecks checks) {
		checks.clear();
		EntityWitch witch = checks.spawn(EntityWitch::new, VersionMoreMobSoundsGameTest::calm);
		context.runOnClient(client -> ((EntityLiving) client.theWorld.getEntityByID(witch.getEntityId())).livingSoundTime = NEVER);
		EntityLivingBase target = checks.spawn(EntityPig::new, VersionMoreMobSoundsGameTest::calm, new Vec3(-3.5, GROUND, 2.5));
		checks.onServer("a witch that throws", FEET, world -> {
			witch.attackEntityWithRangedAttack(target, 1.0F);
			// It would also poison the witch, which is heard.
			world.getEntities(EntityPotion.class, potion -> true).forEach(Entity::setDead);
		}, "entity.witch.throw 1 0.8 1.2");
		checks.onServer("a witch that drinks", FEET, world -> {
			witch.setHealth(witch.getMaxHealth() - 1.0F);
			for (int tick = 0; tick < POTION_TICKS && !witch.getAggressive(); tick++) {
				witch.onLivingUpdate();
			}
			check(witch.getAggressive(), "the witch should drink");
		}, "entity.witch.drink 1 0.8 1.2");
	}

	private static void checkVillager(final SoundChecks checks) {
		for (Item seeds : new Item[] {Items.wheat_seeds, Items.potato, Items.carrot}) {
			checks.clear();
			checks.prepare(world -> world.setBlockState(FLOOR, Blocks.farmland.getDefaultState(), SEND));
			EntityVillager villager = checks.spawn(EntityVillager::new, VersionMoreMobSoundsGameTest::calm);
			checks.onServer("a villager that plants", new Vec3(PLACE.getX(), PLACE.getY(), PLACE.getZ()), world -> {
				villager.getVillagerInventory().clear();
				villager.getVillagerInventory().setInventorySlotContents(0, stack(seeds));
				EntityAIHarvestFarmland planting = new EntityAIHarvestFarmland(villager, 0.6);
				Internals.set(planting, EntityAIHarvestFarmland.class, "field_179501_f", PLANTING);
				Internals.set(planting, EntityAIMoveToBlock.class, "destinationBlock", FLOOR);
				planting.updateTask();
				check(!world.isAirBlock(PLACE), "the villager should plant");
			}, "item.crop.plant 1 1");
		}
	}

	private static void checkEnder(final ClientGameTestContext context, final SoundChecks checks) {
		for (boolean isShattering : new boolean[] {false, true}) {
			checks.clear();
			EntityEnderEye eye = checks.spawn(EntityEnderEye::new, created -> { }, middle(PLACE));
			Vec3 place = middle(PLACE);
			checks.onServer("an eye of ender that " + (isShattering ? "shatters" : "falls"), place, world -> {
				// It has moved since.
				eye.setPosition(place.xCoord, place.yCoord, place.zCoord);
				eye.setVelocity(0.0, 0.0, 0.0);
				Internals.set(eye, EntityEnderEye.class, "despawnTimer", LAST_TICK);
				Internals.set(eye, EntityEnderEye.class, "shatterOrDrop", !isShattering);
				eye.onUpdate();
				check(eye.isDead, "the eye should be gone");
			}, "entity.ender_eye.death 1 1");
		}

		checks.clear();
		HeardSounds.take(context);
		context.runOnServer(server -> {
			EntityEnderPearl pearl = new EntityEnderPearl(world(server), player(server));
			pearl.setPosition(FEET.xCoord, FEET.yCoord + 1.0, FEET.zCoord);
			pearl.motionX = 0.0;
			pearl.motionY = -1.5;
			pearl.motionZ = 0.0;
			world(server).spawnEntityInWorld(pearl);
		});
		context.waitFor("the player to be elsewhere", client -> client.thePlayer.posZ > 2.0);
		checks.waitForClient();
		checks.expect("an ender pearl", null, "entity.player.teleport 1 1");
		SoundChecks.lookAt(context, 0.0F, 39.0F);
	}
}
