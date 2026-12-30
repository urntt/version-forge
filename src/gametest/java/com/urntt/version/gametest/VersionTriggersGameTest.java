package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.urntt.version.advancement.Advancement;
import com.urntt.version.advancement.AdvancementEvents;
import com.urntt.version.advancement.Advancements;
import com.urntt.version.advancement.PlayerAdvancements;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.effect.NewerEffect;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityLargeFireball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerBrewingStand;
import net.minecraft.inventory.ContainerEnchantment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Tests what counts for advancements: those that come with the mod, and those of a data pack for everything else. */
final class VersionTriggersGameTest implements ClientGameTest {
	private static final int GROUND = 4;
	private static final BlockPos PLACE = new BlockPos(4, GROUND, 4);
	private static final int NOTICE_TICKS = 3;
	private static final int BEACON_TICKS = 90;
	private static final int EATING_TICKS = 40;
	private static final int LEVITATION_TICKS = 25;
	/** The names of the pack's advancements with a trigger and its conditions. */
	private static final String[][] PACK = {
			{"tick", "tick", ""},
			{"location", "location", "'player': {'location': {'position': {'x': {'min': 100}}}}"},
			{"enter_block", "enter_block", "'block': 'web'"},
			{"filled_bucket", "filled_bucket", "'item': {'items': 'water_bucket'}"},
			{"wrong_bucket", "filled_bucket", "'item': {'items': 'lava_bucket'}"},
			{"started_riding", "started_riding", "'player': {'vehicle': {'type': 'pig'}}"},
			{"wrong_riding", "started_riding", "'player': {'vehicle': {'type': 'boat'}}"},
			{"entity_use", "player_interacted_with_entity", "'item': {'items': 'shears'}, 'entity': {'type': 'sheep'}"},
			{"using_item", "using_item", "'item': {'items': 'golden_apple'}"},
			{"item_on_block", "item_used_on_block", "'location': [{'condition': 'match_block', 'blocks': 'cauldron'}, "
					+ "{'condition': 'match_tool', 'predicate': {'items': 'water_bucket'}}]"},
			{"wrong_item_on_block", "item_used_on_block", "'location': [{'condition': 'match_block', 'blocks': 'lever'}]"},
			{"block_use", "default_block_use", "'location': [{'condition': 'block_state_property', 'block': 'lever', "
					+ "'properties': {'powered': 'true'}}]"},
			{"any_block_use", "any_block_use", "'location': [{'condition': 'location_check', 'predicate': {'block': {'blocks': 'lever'}}}]"},
			{"hurt", "entity_hurt_player", "'damage': {'type': {'source_entity': {'type': 'zombie'}}, 'dealt': {'min': 1}}"},
			{"hooked", "fishing_rod_hooked", "'entity': {'type': 'pig'}"},
			{"wrong_hurt", "entity_hurt_player", "'damage': {'type': {'source_entity': {'type': 'skeleton'}}}"},
			{"killed_by", "entity_killed_player", "'entity': {'type': 'zombie'}"},
			{"levitation", "levitation", "'distance': {'y': {'min': 0.5}}, 'duration': {'min': 20}"},
			{"ender_eye", "used_ender_eye", "'distance': {'max': 100000}"},
			{"wrong_ender_eye", "used_ender_eye", "'distance': {'max': 1}"},
			{"slots", "inventory_changed", "'slots': {'occupied': 2, 'full': 2}, 'items': [{'items': 'dirt', 'count': 64}, "
					+ "{'items': 'diamond_sword', 'predicates': {'enchantments': [{'enchantments': 'sharpness', 'levels': {'min': 3}}], "
					+ "'damage': {'damage': 5}}}]"},
	};

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		course.stand(0.5, GROUND, 0.5, 0.0F);
		Settings.choose(context, Features.ADVANCEMENTS, GameVersion.V26_4_1);
		context.waitFor("the advancements", client -> ClientProxy.advancements().isOn());
		context.runCommand("gamerule doMobSpawning false");
		this.checkItems(context);
		this.checkFights(context);
		this.checkAnimals(context);
		this.checkBuildings(context);
		this.checkWork(context);
		this.checkEffects(context);
		this.checkPack(context);
		this.checkTravel(context);
		context.leaveWorld();
	}

	static PlayerAdvancements own(final MinecraftServer server) {
		return Advancements.of(player(server)).get();
	}

	static Advancement get(final String name) {
		Advancement advancement = Advancements.tree().get(new ResourceLocation(name));
		check(advancement != null, "there should be the advancement " + name);
		return advancement;
	}

	/** Does something on the server's thread, which has to complete the advancements and none of the others. */
	private static void expect(final ClientGameTestContext context, final String names, final String others, final Consumer<MinecraftServer> action) {
		context.runOnServer(server -> {
			for (String name : names.split(" ")) {
				check(!own(server).isDone(get(name)), name + " should not be done before");
			}
			action.accept(server);
		});
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		context.runOnServer(server -> {
			List<String> missing = Arrays.stream(names.split(" ")).filter(name -> !own(server).isDone(get(name))).collect(Collectors.toList());
			check(missing.isEmpty(), "this should be done: " + missing);
			for (String name : others.isEmpty() ? new String[0] : others.split(" ")) {
				check(!own(server).isDone(get(name)), name + " should not be done yet");
			}
		});
	}

	private static void give(final MinecraftServer server, final ItemStack... stacks) {
		player(server).inventory.clear();
		player(server).inventoryContainer.detectAndSendChanges();
		for (ItemStack stack : stacks) {
			player(server).inventory.addItemStackToInventory(stack);
		}
	}

	private static <T extends EntityLivingBase> T spawn(final MinecraftServer server, final T entity, final double x, final double z) {
		entity.setLocationAndAngles(x, GROUND, z, 0.0F, 0.0F);
		if (entity instanceof EntityLiving) {
			((EntityLiving) entity).setNoAI(true);
		}
		world(server).spawnEntityInWorld(entity);
		return entity;
	}

	private static void kill(final EntityLivingBase victim, final DamageSource source) {
		victim.hurtResistantTime = 0;
		check(victim.attackEntityFrom(source, 1000.0F) && victim.getHealth() <= 0.0F, victim + " should die");
	}

	private void checkItems(final ClientGameTestContext context) {
		this.expectItem(context, "story/root", "story/mine_stone", new ItemStack(Blocks.crafting_table));
		this.expectItem(context, "story/mine_stone", "story/upgrade_tools", new ItemStack(Blocks.cobblestone));
		this.expectItem(context, "story/upgrade_tools", "story/iron_tools", new ItemStack(Items.stone_pickaxe));
		this.expectItem(context, "story/smelt_iron", "", new ItemStack(Items.iron_ingot));
		this.expectItem(context, "story/obtain_armor", "story/shiny_gear", new ItemStack(Items.iron_leggings));
		this.expectItem(context, "story/lava_bucket", "", new ItemStack(Items.lava_bucket));
		this.expectItem(context, "story/iron_tools", "", new ItemStack(Items.iron_pickaxe));
		this.expectItem(context, "story/form_obsidian", "", new ItemStack(Blocks.obsidian));
		this.expectItem(context, "story/mine_diamond", "", new ItemStack(Items.diamond));
		this.expectItem(context, "story/shiny_gear", "", new ItemStack(Items.diamond_helmet));
		this.expectItem(context, "nether/obtain_blaze_rod", "", new ItemStack(Items.blaze_rod));
		context.runOnServer(server -> give(server, new ItemStack(Items.skull, 1, 0)));
		this.expectItem(context, "nether/get_wither_skull", "", new ItemStack(Items.skull, 1, 1));
		this.expectItem(context, "end/dragon_egg", "", new ItemStack(Blocks.dragon_egg));
	}

	private void expectItem(final ClientGameTestContext context, final String name, final String other, final ItemStack stack) {
		expect(context, name, other, server -> give(server, stack));
	}

	private void checkFights(final ClientGameTestContext context) {
		expect(context, "adventure/root adventure/kill_a_mob", "adventure/kill_all_mobs adventure/sniper_duel", server ->
				kill(spawn(server, new EntityZombie(world(server)), 3.5, 3.5), DamageSource.causePlayerDamage(player(server))));
		expect(context, "adventure/shoot_arrow", "adventure/sniper_duel", server -> {
			WorldServer world = world(server);
			EntityArrow arrow = new EntityArrow(world, player(server), 1.0F);
			kill(spawn(server, new EntitySkeleton(world), 40.5, 0.5), DamageSource.causeArrowDamage(arrow, player(server)));
		});
		expect(context, "adventure/sniper_duel", "adventure/kill_all_mobs", server -> {
			WorldServer world = world(server);
			EntityArrow arrow = new EntityArrow(world, player(server), 1.0F);
			kill(spawn(server, new EntitySkeleton(world), 51.5, 0.5), DamageSource.causeArrowDamage(arrow, player(server)));
		});
		expect(context, "nether/uneasy_alliance", "nether/return_to_sender", server ->
				kill(spawn(server, new EntityGhast(world(server)), 10.5, 10.5), DamageSource.causePlayerDamage(player(server))));
		expect(context, "nether/return_to_sender", "", server -> {
			EntityGhast ghast = spawn(server, new EntityGhast(world(server)), 10.5, 10.5);
			kill(ghast, DamageSource.causeFireballDamage(new EntityLargeFireball(world(server), ghast, 1.0, 0.0, 0.0), player(server)));
		});
		expect(context, "end/kill_dragon", "", server -> {
			EntityDragon dragon = new EntityDragon(world(server));
			dragon.setLocationAndAngles(0.5, 60.0, 40.5, 0.0F, 0.0F);
			world(server).spawnEntityInWorld(dragon);
			dragon.setHealth(1.0F);
			dragon.attackEntityFromPart(dragon.dragonPartHead, DamageSource.causePlayerDamage(player(server)), 1000.0F);
			check(dragon.getHealth() <= 0.0F, "the dragon should die");
			dragon.setDead();
		});
		String[] left = {"Blaze", "CaveSpider", "Creeper", "Enderman", "Endermite", "Guardian", "LavaSlime", "Silverfish", "Slime", "Spider", "Witch",
				"WitherBoss"};
		expect(context, "adventure/kill_all_mobs", "", server -> {
			List<EntityLivingBase> mobs = new ArrayList<>();
			for (String name : left) {
				mobs.add((EntityLivingBase) EntityList.createEntityByName(name, world(server)));
			}
			EntitySkeleton wither = new EntitySkeleton(world(server));
			wither.setSkeletonType(1);
			EntityGuardian elder = new EntityGuardian(world(server));
			elder.setElder();
			EntityZombie villager = new EntityZombie(world(server));
			villager.setVillager(true);
			mobs.addAll(Arrays.asList(wither, elder, villager, new EntityPigZombie(world(server))));
			for (EntityLivingBase mob : mobs) {
				check(!own(server).isDone(get("adventure/kill_all_mobs")), "each kind of monster should be needed, before " + mob);
				kill(spawn(server, mob, 20.5, 20.5), DamageSource.causePlayerDamage(player(server)));
			}
		});
		context.runOnServer(VersionTriggersGameTest::removeAll);
	}

	/** Leaves only the player. */
	private static void removeAll(final MinecraftServer server) {
		world(server).loadedEntityList.stream().filter(entity -> !(entity instanceof EntityPlayer)).forEach(Entity::setDead);
	}

	private void checkAnimals(final ClientGameTestContext context) {
		expect(context, "husbandry/breed_an_animal", "husbandry/bred_all_animals", server -> {
			EntityCow one = spawn(server, new EntityCow(world(server)), 5.5, 5.5);
			EntityCow other = spawn(server, new EntityCow(world(server)), 6.5, 5.5);
			breed(one, other, player(server));
		});
		expect(context, "husbandry/bred_all_animals", "", server -> {
			WorldServer world = world(server);
			for (String name : new String[] {"Chicken", "MushroomCow", "Ozelot", "Pig", "Rabbit", "Sheep", "Wolf"}) {
				breed(spawn(server, (EntityAnimal) EntityList.createEntityByName(name, world), 5.5, 5.5),
						spawn(server, (EntityAnimal) EntityList.createEntityByName(name, world), 6.5, 5.5),
						player(server));
			}
			int[][] horses = {{0, 0}, {1, 1}, {0, 1}};
			for (int[] kinds : horses) {
				check(!own(server).isDone(get("husbandry/bred_all_animals")), "each kind of animal should be needed");
				EntityHorse one = spawn(server, new EntityHorse(world), 5.5, 5.5);
				one.setHorseType(kinds[0]);
				EntityHorse other = spawn(server, new EntityHorse(world), 6.5, 5.5);
				other.setHorseType(kinds[1]);
				breed(one, other, player(server));
			}
		});
		context.runOnServer(VersionTriggersGameTest::removeAll);
		expect(context, "husbandry/tame_an_animal", "", server -> {
			EntityWolf wolf = spawn(server, new EntityWolf(world(server)), 3.5, 3.5);
			this.tame(server, () -> {
				give(server, new ItemStack(Items.bone, 64));
				player(server).interactWith(wolf);
				return wolf.isTamed();
			});
		});
		for (int kind = 0; kind < 2; kind++) {
			int animal = kind;
			context.runCommand("advancement revoke @p only husbandry/tame_an_animal");
			expect(context, "husbandry/tame_an_animal", "", server -> {
				if (animal == 0) {
					EntityOcelot ocelot = spawn(server, new EntityOcelot(world(server)), player(server).posX + 1.0, player(server).posZ);
					this.tame(server, () -> {
						give(server, new ItemStack(Items.fish, 64));
						// It has to come closer by itself.
						Internals.set(Internals.get(ocelot, EntityOcelot.class, "aiTempt"), EntityAITempt.class, "isRunning", true);
						player(server).interactWith(ocelot);
						return ocelot.isTamed();
					});
				} else {
					spawn(server, new EntityHorse(world(server)), 2.5, 2.5).setTamedBy(player(server));
				}
			});
		}
		expect(context, "story/cure_zombie_villager", "", server -> {
			EntityZombie zombie = spawn(server, new EntityZombie(world(server)), 3.5, 3.5);
			zombie.setVillager(true);
			zombie.addPotionEffect(new PotionEffect(Potion.weakness.id, 200));
			give(server, new ItemStack(Items.golden_apple));
			player(server).interactWith(zombie);
			check(zombie.isConverting(), "the zombie should get better");
			Internals.set(zombie, EntityZombie.class, "conversionTime", 1);
			zombie.setNoAI(false);
		});
		expect(context, "adventure/trade", "adventure/trade_at_world_height", server -> trade(server, player(server)));
		context.runOnServer(VersionTriggersGameTest::removeAll);
		expect(context, "husbandry/fishy_business", "", server -> {
			EntityFishHook hook = new EntityFishHook(world(server), player(server));
			world(server).spawnEntityInWorld(hook);
			give(server, new ItemStack(Items.fishing_rod));
			for (int tries = 0; tries < 100 && !own(server).isDone(get("husbandry/fishy_business")); tries++) {
				Internals.set(hook, EntityFishHook.class, "ticksCatchable", 10);
				player(server).fishEntity = hook;
				hook.handleHookRetraction();
				hook.isDead = false;
			}
			hook.setDead();
		});
		context.runOnServer(VersionTriggersGameTest::removeAll);
	}

	private void tame(final MinecraftServer server, final BooleanSupplier feed) {
		boolean isTame = feed.getAsBoolean();
		for (int tries = 0; tries < 200 && !isTame; tries++) {
			check(!own(server).isDone(get("husbandry/tame_an_animal")), "feeding alone should not count");
			isTame = feed.getAsBoolean();
		}
		check(isTame, "the animal should become tame");
	}

	private static void breed(final EntityAnimal one, final EntityAnimal other,
			final EntityPlayer player) {
		one.setInLove(player);
		other.setInLove(player);
		EntityAIMate mate = new EntityAIMate(one, 1.0);
		Internals.set(mate, EntityAIMate.class, "targetMate", other);
		Internals.call(Internals.method(EntityAIMate.class, "spawnBaby"), mate);
	}

	private static void trade(final MinecraftServer server, final EntityPlayerMP player) {
		EntityVillager villager = new EntityVillager(world(server));
		villager.setLocationAndAngles(player.posX + 1.0, player.posY, player.posZ, 0.0F, 0.0F);
		world(server).spawnEntityInWorld(villager);
		villager.setCustomer(player);
		villager.useRecipe(new MerchantRecipe(new ItemStack(Items.emerald), new ItemStack(Items.bread)));
		villager.setDead();
	}

	private void checkBuildings(final ClientGameTestContext context) {
		expect(context, "adventure/summon_iron_golem", "nether/summon_wither", server -> {
			WorldServer world = world(server);
			for (BlockPos pos : new BlockPos[] {PLACE, PLACE.up(), PLACE.up().east(), PLACE.up().west()}) {
				world.setBlockState(pos, Blocks.iron_block.getDefaultState());
			}
			world.setBlockState(PLACE.up(2), Blocks.pumpkin.getDefaultState());
		});
		context.runOnServer(VersionTriggersGameTest::removeAll);
		expect(context, "nether/summon_wither", "nether/create_beacon", server -> {
			WorldServer world = world(server);
			for (BlockPos pos : new BlockPos[] {PLACE, PLACE.up(), PLACE.up().east(), PLACE.up().west()}) {
				world.setBlockState(pos, Blocks.soul_sand.getDefaultState());
			}
			give(server, new ItemStack(Items.skull, 3, 1));
			for (BlockPos pos : new BlockPos[] {PLACE.up().east(), PLACE.up().west(), PLACE.up()}) {
				use(server, pos, EnumFacing.UP);
			}
		});
		context.runOnServer(VersionTriggersGameTest::removeAll);
		context.runOnServer(server -> pyramid(server, 1));
		GameRuleValues.waitForServer(context, BEACON_TICKS);
		context.runOnServer(server -> {
			check(own(server).isDone(get("nether/create_beacon")) && !own(server).isDone(get("nether/create_full_beacon")),
					"a small pyramid should make a beacon, but not a full one");
			pyramid(server, 0);
		});
		GameRuleValues.waitForServer(context, BEACON_TICKS);
		context.runOnServer(server -> pyramid(server, 4));
		GameRuleValues.waitForServer(context, BEACON_TICKS);
		context.runOnServer(server -> {
			check(own(server).isDone(get("nether/create_full_beacon")), "a large pyramid should make a full beacon");
			pyramid(server, -1);
			for (BlockPos pos : BlockPos.getAllInBox(PLACE.add(-2, 0, -2), PLACE.add(2, 4, 2))) {
				world(server).setBlockToAir(pos);
			}
		});
	}

	/** A beacon in the air with so many levels below it; with -1 not even that. */
	private static void pyramid(final MinecraftServer server, final int levels) {
		BlockPos top = PLACE.up(10);
		for (int level = 1; level <= 4; level++) {
			for (BlockPos pos : BlockPos.getAllInBox(top.add(-level, -level, -level), top.add(level, -level, level))) {
				world(server).setBlockState(pos, level <= levels ? Blocks.iron_block.getDefaultState() : Blocks.air.getDefaultState(), 2);
			}
		}
		world(server).setBlockState(top, levels < 0 ? Blocks.air.getDefaultState() : Blocks.beacon.getDefaultState());
	}

	private static boolean use(final MinecraftServer server, final BlockPos pos, final EnumFacing side) {
		EntityPlayerMP player = player(server);
		return player.theItemInWorldManager.activateBlockOrUseItem(player, world(server), player.getHeldItem(), pos, side, 0.5F, 0.5F, 0.5F);
	}

	private void checkWork(final ClientGameTestContext context) {
		expect(context, "story/enchant_item", "", server -> {
			ContainerEnchantment table = new ContainerEnchantment(player(server).inventory, world(server), PLACE);
			table.tableInventory.setInventorySlotContents(0, new ItemStack(Items.book));
			table.tableInventory.setInventorySlotContents(1, new ItemStack(Items.dye, 3, 4));
			player(server).experienceLevel = 30;
			table.enchantLevels[0] = 5;
			check(table.enchantItem(player(server), 0), "the book should be enchanted");
		});
		expect(context, "nether/brew_potion", "", server -> {
			TileEntityBrewingStand stand = new TileEntityBrewingStand();
			stand.setWorldObj(world(server));
			stand.setInventorySlotContents(0, new ItemStack(Items.potionitem, 1, 8193));
			ContainerBrewingStand window = new ContainerBrewingStand(player(server).inventory, stand);
			window.slotClick(0, 0, 0, player(server));
			check(player(server).inventory.getItemStack() != null, "the player should have the potion");
			player(server).inventory.setItemStack(null);
		});
		context.runOnServer(server -> {
			world(server).setBlockState(PLACE.down(), Blocks.farmland.getDefaultState());
			give(server, new ItemStack(Items.wheat_seeds));
		});
		expect(context, "husbandry/plant_seed", "husbandry/balanced_diet", server -> {
			check(use(server, PLACE.down(), EnumFacing.UP), "the seeds should be planted");
			world(server).setBlockToAir(PLACE);
			world(server).setBlockState(PLACE.down(), Blocks.grass.getDefaultState());
		});
		// The player really eats for the first, and the rest goes faster.
		context.runOnServer(server -> give(server, new ItemStack(Items.golden_apple, 2)));
		context.waitFor("the apple", client -> client.thePlayer.getHeldItem() != null && client.thePlayer.getHeldItem().stackSize == 2);
		context.runOnClient(client -> client.thePlayer.rotationPitch = -90.0F);
		context.runOnServer(server -> check(!own(server).isDone(get("husbandry/root")), "nothing should be eaten yet"));
		context.holdKey(settings -> settings.keyBindUseItem);
		context.waitTicks(EATING_TICKS);
		context.releaseKey(settings -> settings.keyBindUseItem);
		context.runOnServer(server -> check(own(server).isDone(get("husbandry/root")), "eating should count"));
		expect(context, "husbandry/balanced_diet", "", server -> {
			List<ItemStack> food = new ArrayList<>();
			for (Item item : new Item[] {Items.apple, Items.baked_potato, Items.beef, Items.bread, Items.carrot, Items.chicken, Items.cooked_beef,
					Items.cooked_chicken, Items.cooked_mutton, Items.cooked_porkchop, Items.cooked_rabbit, Items.cookie, Items.golden_carrot,
					Items.mushroom_stew, Items.mutton, Items.poisonous_potato, Items.porkchop, Items.potato, Items.pumpkin_pie, Items.rabbit,
					Items.rabbit_stew, Items.rotten_flesh, Items.spider_eye, Items.melon, Items.fish, Items.cooked_fish}) {
				food.add(new ItemStack(item));
			}
			for (int kind = 1; kind <= 3; kind++) {
				food.add(new ItemStack(Items.fish, 1, kind));
			}
			food.add(new ItemStack(Items.cooked_fish, 1, 1));
			food.add(new ItemStack(Items.golden_apple, 1, 1));
			for (ItemStack stack : food) {
				check(!own(server).isDone(get("husbandry/balanced_diet")), "each food should be needed, before " + stack);
				give(server, stack);
				player(server).setItemInUse(player(server).getHeldItem(), 1);
				Internals.call(Internals.method(EntityPlayer.class, "onItemUseFinish"), player(server));
			}
			player(server).clearActivePotions();
		});
		context.runOnServer(server -> {
			give(server);
			world(server).setWorldTime(15000);
			IBlockState bed = Blocks.bed.getDefaultState().withProperty(BlockBed.FACING, EnumFacing.EAST);
			world(server).setBlockState(PLACE.west(3), bed.withProperty(BlockBed.PART, BlockBed.EnumPartType.FOOT), 2);
			world(server).setBlockState(PLACE.west(2), bed.withProperty(BlockBed.PART, BlockBed.EnumPartType.HEAD), 2);
			player(server).setPositionAndUpdate(1.5, GROUND, 2.5);
		});
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS * 2);
		expect(context, "adventure/sleep_in_bed", "", server ->
				check(player(server).trySleep(PLACE.west(2)) == EntityPlayer.EnumStatus.OK, "the player should sleep"));
		context.runOnServer(server -> {
			player(server).wakeUpPlayer(true, true, false);
			world(server).setWorldTime(1000);
			world(server).setBlockState(PLACE.west(2), Blocks.air.getDefaultState(), 2);
			world(server).setBlockState(PLACE.west(3), Blocks.air.getDefaultState(), 2);
		});
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
	}

	private void checkEffects(final ClientGameTestContext context) {
		Potion[] potions = {Potion.fireResistance, Potion.invisibility, Potion.jump, Potion.nightVision, Potion.poison, Potion.regeneration,
				Potion.moveSlowdown, Potion.moveSpeed, Potion.damageBoost, Potion.waterBreathing, Potion.weakness};
		expect(context, "nether/all_potions", "nether/all_effects", server -> {
			for (Potion potion : potions) {
				check(!own(server).isDone(get("nether/all_potions")), "each effect should be needed, before " + potion.getName());
				player(server).addPotionEffect(new PotionEffect(potion.id, 2000));
			}
		});
		Potion[] others = {Potion.absorption, Potion.digSpeed, Potion.hunger, Potion.digSlowdown, Potion.confusion, Potion.resistance, Potion.wither};
		expect(context, "nether/all_effects", "", server -> {
			for (Potion potion : others) {
				check(!own(server).isDone(get("nether/all_effects")), "each effect should be needed, before " + potion.getName());
				player(server).addPotionEffect(new PotionEffect(potion.id, 2000));
			}
			player(server).clearActivePotions();
		});
	}

	static File inWorld(final MinecraftServer server, final String folder) {
		return new File(server.getEntityWorld().getSaveHandler().getWorldDirectory(), folder);
	}

	/** Puts a file into a data pack of the world. */
	static void write(final MinecraftServer server, final String name, final String text) {
		try {
			Path file = new File(inWorld(server, "datapacks/test"), name).toPath();
			Files.createDirectories(file.getParent());
			Files.write(file, text.replace('\'', '"').getBytes(StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private void checkPack(final ClientGameTestContext context) {
		context.runOnServer(server -> {
			write(server, "pack.mcmeta", "{'pack': {'pack_format': 1, 'description': ''}}");
			for (String[] own : PACK) {
				write(server, "data/test/advancement/" + own[0] + ".json",
						"{'criteria': {'done': {'trigger': 'minecraft:" + own[1] + "', 'conditions': {" + own[2] + "}}}}");
			}
		});
		context.runCommand("reload");
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		context.runOnServer(server -> {
			check(own(server).isDone(get("story/root")), "what is done should stay");
			check(own(server).isDone(get("test:tick")), "each tick should count");
			for (String[] own : PACK) {
				check(own[0].equals("tick") || !own(server).isDone(get("test:" + own[0])), own[0] + " should not be done yet");
			}
		});
		expect(context, "test:enter_block", "", server -> world(server).setBlockState(new BlockPos(player(server)), Blocks.web.getDefaultState()));
		context.runOnServer(server -> world(server).setBlockToAir(new BlockPos(player(server))));
		expect(context, "test:filled_bucket", "test:wrong_bucket", server -> {
			world(server).setBlockState(PLACE.down(), Blocks.water.getDefaultState(), 2);
			player(server).setPositionAndRotation(PLACE.getX() + 0.5, GROUND, PLACE.getZ() + 0.5, 0.0F, 90.0F);
			give(server, new ItemStack(Items.bucket));
			ItemStack full = Items.bucket.onItemRightClick(player(server).getHeldItem(), world(server), player(server));
			check(full.getItem() == Items.water_bucket, "the bucket should be full");
			world(server).setBlockState(PLACE.down(), Blocks.grass.getDefaultState());
		});
		expect(context, "test:started_riding", "test:wrong_riding", server -> {
			EntityPig pig = spawn(server, new EntityPig(world(server)), PLACE.getX() + 0.5, PLACE.getZ() + 0.5);
			player(server).mountEntity(pig);
			player(server).mountEntity(null);
			pig.setDead();
		});
		expect(context, "test:wrong_riding", "", server -> {
			EntityBoat boat = new EntityBoat(world(server), PLACE.getX(), GROUND, PLACE.getZ());
			world(server).spawnEntityInWorld(boat);
			player(server).mountEntity(boat);
			player(server).mountEntity(null);
			boat.setDead();
		});
		expect(context, "test:entity_use", "", server -> {
			EntitySheep sheep = spawn(server, new EntitySheep(world(server)), 3.5, 3.5);
			give(server, new ItemStack(Items.stick));
			player(server).interactWith(sheep);
			check(!own(server).isDone(get("test:entity_use")), "the item should matter");
			give(server, new ItemStack(Items.shears));
			player(server).interactWith(sheep);
			sheep.setDead();
		});
		expect(context, "test:item_on_block test:slots", "test:block_use test:any_block_use", server -> {
			world(server).setBlockState(PLACE, Blocks.cauldron.getDefaultState());
			give(server, new ItemStack(Items.water_bucket));
			check(use(server, PLACE, EnumFacing.UP), "the cauldron should be filled");
			check(own(server).isDone(get("test:item_on_block")), "a bucket in a cauldron should count at once");
			world(server).setBlockToAir(PLACE);
			ItemStack sword = new ItemStack(Items.diamond_sword, 1, 5);
			sword.addEnchantment(Enchantment.sharpness, 3);
			give(server, new ItemStack(Blocks.dirt, 64), sword);
		});
		expect(context, "test:block_use test:any_block_use", "test:wrong_item_on_block", server -> {
			world(server).setBlockState(PLACE, Blocks.lever.getStateFromMeta(5));
			give(server);
			check(use(server, PLACE, EnumFacing.UP), "the lever should move");
			world(server).setBlockToAir(PLACE);
		});
		expect(context, "test:hurt", "test:wrong_hurt test:killed_by", server -> {
			EntityZombie zombie = spawn(server, new EntityZombie(world(server)), 30.5, 30.5);
			player(server).hurtResistantTime = 0;
			Internals.set(player(server), EntityPlayerMP.class, "respawnInvulnerabilityTicks", 0);
			check(player(server).attackEntityFrom(DamageSource.causeMobDamage(zombie), 2.0F), "the player should be hurt");
			zombie.setDead();
		});
		expect(context, "test:hooked", "", server -> {
			give(server, new ItemStack(Items.fishing_rod));
			EntityFishHook hook = new EntityFishHook(world(server), player(server));
			world(server).spawnEntityInWorld(hook);
			hook.caughtEntity = spawn(server, new EntityPig(world(server)), 3.5, 3.5);
			player(server).fishEntity = hook;
			hook.handleHookRetraction();
			hook.caughtEntity.setDead();
		});
		expect(context, "test:using_item", "", server -> {
			ItemStack apple = new ItemStack(Items.golden_apple);
			give(server, apple);
			player(server).setItemInUse(player(server).getHeldItem(), apple.getMaxItemUseDuration());
		});
		context.runOnServer(server -> player(server).clearItemInUse());
		expect(context, "test:ender_eye", "test:wrong_ender_eye", server ->
				AdvancementEvents.throwEye(player(server), new BlockPos(300, 0, 400)));
		context.runOnServer(server -> player(server).addPotionEffect(new PotionEffect(NewerEffect.LEVITATION.id, 200)));
		Settings.choose(context, Features.LEVITATION, GameVersion.V26_4_1);
		context.runOnServer(server -> player(server).addPotionEffect(new PotionEffect(NewerEffect.LEVITATION.id, 200)));
		context.waitTicks(LEVITATION_TICKS / 2);
		context.runOnServer(server -> check(!own(server).isDone(get("test:levitation")), "levitating should take its time"));
		context.waitTicks(LEVITATION_TICKS);
		context.runOnServer(server -> {
			check(own(server).isDone(get("test:levitation")), "levitating should count, from " + player(server).posY);
			player(server).clearActivePotions();
		});
		checkDeath(context);
	}

	private static void checkDeath(final ClientGameTestContext context) {
		expect(context, "test:killed_by", "", server -> {
			EntityZombie zombie = spawn(server, new EntityZombie(world(server)), 30.5, 30.5);
			player(server).inventory.clear();
			player(server).hurtResistantTime = 0;
			player(server).attackEntityFrom(DamageSource.causeMobDamage(zombie), 1000.0F);
			zombie.setDead();
		});
		context.runOnClient(client -> client.thePlayer.respawnPlayer());
		context.waitFor("the player to be back", client -> client.currentScreen == null && client.thePlayer.getHealth() > 0.0F);
		context.runCommand("tp @p 0.5 " + GROUND + " 0.5");
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
	}

	/** Lets the place of the player count, which otherwise happens once per second, whether or not their client sends anything. */
	private static void look(final EntityPlayerMP player) {
		int age = player.ticksExisted;
		player.ticksExisted = 20;
		new AdvancementEvents().onServerTick(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
		player.ticksExisted = age;
	}

	/** Goes to every biome that the newer game asks for, as far as 1.8.9 has it, by turning the chunk of the player into them. */
	private static void checkBiomes(final ClientGameTestContext context) {
		expect(context, "adventure/adventuring_time", "", server -> {
			byte[] biomes = world(server).getChunkFromBlockCoords(player(server).getPosition()).getBiomeArray();
			byte[] before = biomes.clone();
			// The list has another order each time. The player has been in the plains of this world already.
			List<BiomeGenBase> places = new ArrayList<>(BiomeGenBase.explorationBiomesList);
			Collections.swap(places, 0, places.indexOf(BiomeGenBase.plains));
			for (BiomeGenBase biome : places) {
				check(!own(server).isDone(get("adventure/adventuring_time")), "each biome should be needed, before " + biome.biomeName);
				Arrays.fill(biomes, (byte) biome.biomeID);
				look(player(server));
			}
			System.arraycopy(before, 0, biomes, 0, before.length);
		});
	}

	/** Goes into a stronghold and a fortress, in a world that has them. */
	static void checkStructures(final ClientGameTestContext context) {
		Settings.choose(context, Features.ADVANCEMENTS, GameVersion.V26_4_1);
		context.waitFor("the advancements", client -> ClientProxy.advancements().isOn());
		context.runOnServer(server -> enter(server, world(server), "stronghold", "story/follow_ender_eye"));
		context.runOnServer(server -> travel(player(server), -1));
		waitForWorld(context, -1);
		context.runOnServer(server -> enter(server, server.worldServerForDimension(-1), "fortress", "nether/find_fortress"));
		Settings.choose(context, Features.ADVANCEMENTS, GameVersion.VANILLA);
	}

	private static void enter(final MinecraftServer server, final WorldServer world, final String structure, final String name) {
		EntityPlayerMP player = player(server);
		Vec3 before = player.getPositionVector();
		BlockPos inside = VersionCommandsGameTest.inside(world, structure,
				VersionCommandsGameTest.locate(server, world, player.getPosition(), structure));
		player.setPosition(inside.getX() + 0.5, 255.0, inside.getZ() + 0.5);
		look(player);
		check(!own(server).isDone(get(name)), "being above a " + structure + " should not be enough");
		player.setPosition(inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5);
		look(player);
		check(own(server).isDone(get(name)), "being in a " + structure + " should be noticed");
		player.setPosition(before.xCoord, before.yCoord, before.zCoord);
	}

	private void checkTravel(final ClientGameTestContext context) {
		checkBiomes(context);
		context.runCommand("gamemode 1 @p");
		expect(context, "adventure/trade_at_world_height", "", server -> {
			player(server).setPosition(0.5, 254.0, 0.5);
			trade(server, player(server));
			check(!own(server).isDone(get("adventure/trade_at_world_height")), "the player should have to be higher");
			player(server).setPosition(0.5, 255.0, 0.5);
			trade(server, player(server));
			player(server).setPositionAndUpdate(0.5, GROUND, 0.5);
		});
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.setPosition(200.5, GROUND, 0.5);
			look(player);
			check(own(server).isDone(get("test:location")), "the place should count each second, whether or not the client has just sent something");
		});
		context.runCommand("tp @p 200 " + GROUND + " 0");
		GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
		context.runOnServer(server -> LOGGER.info("The player is at {}", player(server).getPositionVector()));
		this.checkFall(context);
		this.checkDimensions(context);
	}

	/** Falls from the top of the world in Survival, onto something soft. */
	private void checkFall(final ClientGameTestContext context) {
		context.runCommand("gamemode 0 @p");
		context.runOnServer(server -> {
			for (BlockPos pos : BlockPos.getAllInBox(new BlockPos(198, GROUND - 1, -2), new BlockPos(202, GROUND - 1, 2))) {
				world(server).setBlockState(pos, Blocks.slime_block.getDefaultState(), 2);
			}
			player(server).addPotionEffect(new PotionEffect(Potion.resistance.id, 2000, 4));
		});
		for (int height : new int[] {240, 256}) {
			context.runCommand("tp @p 200.5 " + height + " 0.5");
			context.waitFor("the player in the air", client -> client.thePlayer.posY > height - 5);
			context.holdKey(settings -> settings.keyBindSneak);
			context.waitFor("the player on the ground", client -> client.thePlayer.onGround && client.thePlayer.posY < GROUND + 1);
			context.releaseKey(settings -> settings.keyBindSneak);
			GameRuleValues.waitForAnswer(context, NOTICE_TICKS);
			context.runOnServer(server -> check(own(server).isDone(get("adventure/fall_from_world_height")) == (height > 255),
					"only a fall from the top of the world should count, but it was from " + height));
		}
		context.runOnServer(server -> player(server).clearActivePotions());
		context.runCommand("gamemode 1 @p");
	}

	private static void travel(final EntityPlayerMP player, final int dimension) {
		player.timeUntilPortal = 0;
		// What standing in a portal would do.
		Internals.set(player, Entity.class, "lastPortalVec", new Vec3(0.5, 0.0, 0.0));
		Internals.set(player, Entity.class, "teleportDirection", EnumFacing.NORTH);
		player.travelToDimension(dimension);
		if (dimension != 1) {
			// Out of the portal, which would take a creative player back while the client still waits for the chunks.
			player.setPositionAndUpdate(player.posX, player.posY + 8.0, player.posZ);
		}
	}

	private static void waitForWorld(final ClientGameTestContext context, final int dimension) {
		for (int second = 0; second < 60 && !context.computeOnClient(client -> isIn(client, dimension)); second++) {
			LOGGER.info("Waiting for the dimension {}: {}", dimension, context.computeOnClient(client -> client.theWorld == null ? "no world"
					: client.theWorld.provider.getDimensionId() + " " + client.thePlayer.dimension + " " + client.thePlayer.getPositionVector() + " "
							+ client.thePlayer.ticksExisted + " " + client.currentScreen));
			context.waitTicks(20);
		}
		check(context.computeOnClient(client -> isIn(client, dimension)), "the player should be in the dimension " + dimension);
	}

	private static boolean isIn(final Minecraft client, final int dimension) {
		return client.theWorld != null && client.theWorld.provider.getDimensionId() == dimension && client.thePlayer.ticksExisted > 5;
	}

	private void checkDimensions(final ClientGameTestContext context) {
		expect(context, "story/enter_the_nether nether/root", "nether/fast_travel story/enter_the_end", server -> travel(player(server), -1));
		waitForWorld(context, -1);
		context.runOnServer(server -> {
			travel(player(server), 0);
			check(!own(server).isDone(get("nether/fast_travel")), "coming back should not be enough");
		});
		waitForWorld(context, 0);
		context.runOnServer(server -> travel(player(server), -1));
		waitForWorld(context, -1);
		expect(context, "nether/fast_travel", "", server -> {
			player(server).setPosition(player(server).posX + 900.0, 70.0, player(server).posZ);
			travel(player(server), 0);
		});
		waitForWorld(context, 0);
		expect(context, "story/enter_the_end end/root", "", server -> travel(player(server), 1));
		waitForWorld(context, 1);
	}
}
