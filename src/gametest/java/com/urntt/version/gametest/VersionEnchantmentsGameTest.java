package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.Course.GROUND;
import static com.urntt.version.gametest.GameRuleValues.field;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.VersionDamageGameTest.compare;

import com.urntt.version.client.enchantment.SoulParticle;
import com.urntt.version.enchantment.FrostedIce;
import com.urntt.version.enchantment.NewerEnchantment;
import com.urntt.version.enchantment.SoulSpeed;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerRepair;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.BlockPos;
import net.minecraft.util.WeightedRandomFishable;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.WorldServer;

/** The enchantments that 1.8.9 lacks: where they come from and what they do. */
final class VersionEnchantmentsGameTest implements ClientGameTest {
	private static final Feature[] FEATURES = {Features.MENDING, Features.SWEEPING_EDGE, Features.WALKER_ENCHANTS};
	private static final int TRIES = 4_000;
	private static final int HIGHEST_COST = 100;
	private static final int BOOTS = 0;
	private static final int LEGGINGS = 1;
	private static final int POOL = 6;
	private static final int MOST_MELTING_TICKS = 3_000;
	private static final int RUN_UP_TICKS = 20;
	private static final int MEASURED_TICKS = 20;
	private static final int LANE_LENGTH = 24;
	private static final int WEAR_BLOCKS = 5_000;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		Course course = new Course(context);
		checkSources(context);
		compare(context, Features.MENDING, "the durability of a sword, boots, and a sword in the inventory, and the experience, after orbs",
				VersionEnchantmentsGameTest::mend, "50 98 50 +17, 5 98 50 +17, 5 4 50 +17, 5 4 50 +1", "16 98 50 +0, 0 98 50 +15, 0 0 50 +13, 3 4 50 +0");
		compare(context, Features.MENDING, "whether an anvil puts Mending on a sword and on a bow with Infinity", VersionEnchantmentsGameTest::combine,
				"true false", "true false");
		Settings.choose(context, Features.SWEEP, GameVersion.V26_4_1);
		compare(context, Features.SWEEPING_EDGE, "the damage of a diamond sword to the target and next to it, without the enchantment and with each level",
				VersionEnchantmentsGameTest::sweep, "8 1, 8 1, 8 1, 8 1", "8 1, 8 5, 8 6.33, 8 7");
		Settings.choose(context, Features.SWEEP, GameVersion.VANILLA);
		checkFrostWalker(context, course);
		checkSoulSpeed(context, course);
		checkSwiftSneak(context, course);
		context.leaveWorld();
	}

	private static void checkSources(final ClientGameTestContext context) {
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			boolean newer = version == GameVersion.V26_4_1;
			for (Feature feature : FEATURES) {
				Settings.choose(context, feature, version);
			}
			expect(version, "an enchanting table offers for books", newer ? "sweeping_edge" : "",
					context.computeOnServer(server -> tableOffers(new ItemStack(Items.book))));
			expect(version, "an enchanting table offers for a sword and for boots", newer ? "sweeping_edge, " : ", ",
					context.computeOnServer(server -> tableOffers(new ItemStack(Items.diamond_sword)) + ", "
							+ tableOffers(new ItemStack(Items.diamond_boots))));
			expect(version, "books are fished with", newer ? "frost_walker mending sweeping_edge" : "",
					context.computeOnServer(server -> found(random -> new WeightedRandomFishable(new ItemStack(Items.book), 1).setEnchantable()
							.getItemStack(random))));
			expect(version, "books in chests have", "",
					context.computeOnServer(server -> found(random -> Items.enchanted_book.getRandom(random).theItemId)));
			expect(version, "librarians sell", newer ? "frost_walker mending sweeping_edge" : "",
					context.computeOnServer(server -> found(random -> trade(random).getItemToSell())));
			expect(version, "the creative inventory's tabs and its search have", newer ? "frost_walker mending soul_speed sweeping_edge swift_sneak" : "",
					context.computeOnClient(client -> inCreativeTabs()));
			expect(version, "the creative inventory finds books for \"Swift\"", newer ? "3" : "0", searchCreative(context));
			expect(version, "/enchant knows", newer ? "true true, completes minecraft:mending" : "false false, completes ",
					context.computeOnServer(server -> {
						EntityPlayerMP player = player(server);
						player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(Items.diamond_sword);
						String self = player.getName();
						boolean byName = server.getCommandManager().executeCommand(server, "enchant " + self + " mending") > 0;
						player.inventory.mainInventory[player.inventory.currentItem] = new ItemStack(Items.diamond_sword);
						boolean byNumber = server.getCommandManager().executeCommand(server, "enchant " + self + " 70 1") > 0;
						return byName + " " + byNumber + ", completes " + String.join(" ",
								server.getCommandManager().getTabCompletionOptions(server, "enchant " + self + " minecraft:mend", BlockPos.ORIGIN));
					}));
		}
		String prices = context.computeOnServer(server -> prices());
		LOGGER.info("In 26.4.1, librarians want for treasures of level I and for Sweeping Edge I: {}", prices);
		check(prices.equals("10-38 even, 5-19"), "treasures should cost twice as much, was: " + prices);
		String name = context.computeOnClient(client -> NewerEnchantment.MENDING.getTranslatedName(1) + ", "
				+ NewerEnchantment.FROST_WALKER.getTranslatedName(2));
		check(name.equals("Mending, Frost Walker II"), "the names were: " + name);
		for (Feature feature : FEATURES) {
			Settings.choose(context, feature, GameVersion.VANILLA);
		}
	}

	private static void expect(final GameVersion version, final String what, final String expected, final String measured) {
		LOGGER.info("In {}, {}: {}", version.id(), what, measured);
		check(measured.equals(expected), "in " + version.id() + ", " + what + " should be: " + expected + ", was: " + measured);
	}

	private static String names(final Collection<Integer> ids) {
		return ids.stream().map(Enchantment::getEnchantmentById).filter(NewerEnchantment.class::isInstance)
				.map(enchantment -> enchantment.getName().substring("enchantment.version.".length())).sorted().distinct()
				.collect(Collectors.joining(" "));
	}

	private static String tableOffers(final ItemStack stack) {
		TreeSet<Integer> ids = new TreeSet<>();
		for (int cost = 1; cost <= HIGHEST_COST; cost++) {
			if (EnchantmentHelper.mapEnchantmentData(cost, stack) != null) {
				ids.addAll(EnchantmentHelper.mapEnchantmentData(cost, stack).keySet());
			}
		}
		return names(ids);
	}

	private static String found(final Function<Random, ItemStack> source) {
		Random random = new Random(1L);
		TreeSet<Integer> ids = new TreeSet<>();
		for (int i = 0; i < TRIES; i++) {
			ids.addAll(EnchantmentHelper.getEnchantments(source.apply(random)).keySet());
		}
		return names(ids);
	}

	private static MerchantRecipe trade(final Random random) {
		MerchantRecipeList trades = new MerchantRecipeList();
		new EntityVillager.ListEnchantedBookForEmeralds().modifyMerchantRecipeList(trades, random);
		return trades.get(0);
	}

	private static String prices() {
		Random random = new Random(2L);
		IntSummaryStatistics treasure = new IntSummaryStatistics();
		IntSummaryStatistics usual = new IntSummaryStatistics();
		boolean even = true;
		for (int i = 0; i < 4 * TRIES; i++) {
			MerchantRecipe trade = trade(random);
			ItemStack book = trade.getItemToSell();
			int price = trade.getSecondItemToBuy().stackSize;
			if (storedLevel(NewerEnchantment.MENDING, book) == 1 || storedLevel(NewerEnchantment.FROST_WALKER, book) == 1) {
				treasure.accept(price);
				even &= price % 2 == 0;
			} else if (storedLevel(NewerEnchantment.SWEEPING_EDGE, book) == 1) {
				usual.accept(price);
			}
		}
		return treasure.getMin() + "-" + treasure.getMax() + (even ? " even, " : " uneven, ") + usual.getMin() + "-" + usual.getMax();
	}

	private static int storedLevel(final Enchantment enchantment, final ItemStack book) {
		return EnchantmentHelper.getEnchantments(book).getOrDefault(enchantment.effectId, 0);
	}

	private static String inCreativeTabs() {
		TreeSet<Integer> ids = new TreeSet<>();
		for (CreativeTabs tab : CreativeTabs.creativeTabArray) {
			if (tab != null) {
				List<ItemStack> stacks = new ArrayList<>();
				tab.displayAllReleventItems(stacks);
				stacks.forEach(stack -> ids.addAll(EnchantmentHelper.getEnchantments(stack).keySet()));
			}
		}
		return names(ids);
	}

	/** How many books the search of the creative inventory finds. */
	private static String searchCreative(final ClientGameTestContext context) {
		context.runCommand("gamemode 1 @a");
		context.waitFor("creative mode", client -> client.playerController.isInCreativeMode());
		context.setScreen(() -> new GuiContainerCreative(Minecraft.getMinecraft().thePlayer));
		String found = context.computeOnClient(client -> {
			GuiContainerCreative screen = (GuiContainerCreative) client.currentScreen;
			Method openTab = Internals.method(GuiContainerCreative.class, "setCurrentCreativeTab", CreativeTabs.class);
			Internals.call(openTab, screen, CreativeTabs.tabAllSearch);
			((GuiTextField) Internals.get(screen, GuiContainerCreative.class, "searchField")).setText("Swift");
			Internals.call(Internals.method(GuiContainerCreative.class, "updateCreativeSearch"), screen);
			long books = ((List<?>) Internals.get(screen.inventorySlots, screen.inventorySlots.getClass(), "itemList")).stream()
					.map(ItemStack.class::cast).filter(stack -> stack.getItem() == Items.enchanted_book).count();
			Internals.call(openTab, screen, CreativeTabs.tabBlock);
			client.thePlayer.closeScreen();
			return Long.toString(books);
		});
		context.runCommand("gamemode 0 @a");
		context.waitFor("survival mode", client -> !client.playerController.isInCreativeMode());
		return found;
	}

	private static ItemStack enchanted(final Item item, final Enchantment enchantment, final int level) {
		ItemStack stack = new ItemStack(item);
		if (level > 0) {
			stack.addEnchantment(enchantment, level);
		}
		return stack;
	}

	private static String mend(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			ItemStack sword = enchanted(Items.iron_sword, NewerEnchantment.MENDING, 1);
			ItemStack boots = new ItemStack(Items.iron_boots);
			ItemStack stored = enchanted(Items.iron_sword, NewerEnchantment.MENDING, 1);
			player.inventory.mainInventory[player.inventory.currentItem] = sword;
			player.inventory.armorInventory[BOOTS] = boots;
			player.inventory.mainInventory[20] = stored;
			sword.setItemDamage(50);
			boots.setItemDamage(98);
			stored.setItemDamage(50);
			List<String> results = new ArrayList<>();
			results.add(collect(player, 17));
			sword.setItemDamage(5);
			results.add(collect(player, 17));
			sword.setItemDamage(5);
			boots.setItemDamage(4);
			boots.addEnchantment(NewerEnchantment.MENDING, 1);
			results.add(collect(player, 17));
			// Only enough for the one or the other.
			sword.setItemDamage(5);
			boots.setItemDamage(0);
			boots.setTagCompound(null);
			boots.setItemDamage(4);
			results.add(collect(player, 1));
			player.inventory.clear();
			return String.join(", ", results);
		});
	}

	private static String collect(final EntityPlayerMP player, final int value) {
		int before = player.experienceTotal;
		player.xpCooldown = 0;
		new EntityXPOrb(player.worldObj, player.posX, player.posY, player.posZ, value).onCollideWithPlayer(player);
		return player.getHeldItem().getItemDamage() + " " + player.inventory.armorInventory[BOOTS].getItemDamage() + " "
				+ player.inventory.mainInventory[20].getItemDamage() + " +" + (player.experienceTotal - before);
	}

	/** An item keeps an enchantment whose feature follows 1.8.9, which then only does nothing. */
	private static String combine(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			player.experienceLevel = 30;
			List<String> results = new ArrayList<>();
			for (ItemStack stack : new ItemStack[] {new ItemStack(Items.iron_sword), enchanted(Items.bow, Enchantment.infinity, 1)}) {
				ContainerRepair anvil = new ContainerRepair(player.inventory, player.worldObj, player);
				anvil.getSlot(0).putStack(stack);
				anvil.getSlot(1).putStack(Items.enchanted_book.getEnchantedItemStack(new EnchantmentData(NewerEnchantment.MENDING, 1)));
				ItemStack result = anvil.getSlot(2).getStack();
				results.add(Boolean.toString(result != null
						&& EnchantmentHelper.getEnchantmentLevel(NewerEnchantment.MENDING.effectId, result) == 1));
			}
			player.experienceLevel = 0;
			return String.join(" ", results);
		});
	}

	private static String sweep(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			List<String> damages = new ArrayList<>();
			for (int level = 0; level <= 3; level++) {
				player.inventory.mainInventory[player.inventory.currentItem] = enchanted(Items.diamond_sword, NewerEnchantment.SWEEPING_EDGE, level);
				// The player's attributes only follow the held item in the next tick.
				player.getAttributeMap().applyAttributeModifiers(player.getHeldItem().getAttributeModifiers());
				EntityCow target = cow(player, 1.5);
				EntityCow next = cow(player, 2.5);
				player.onGround = true;
				player.fallDistance = 0.0F;
				player.attackTargetEntityWithCurrentItem(target);
				damages.add(damage(target) + " " + damage(next));
				player.getAttributeMap().removeAttributeModifiers(player.getHeldItem().getAttributeModifiers());
				world(server).removeEntity(target);
				world(server).removeEntity(next);
			}
			player.inventory.clear();
			return String.join(", ", damages);
		});
	}

	private static EntityCow cow(final EntityPlayerMP player, final double distance) {
		EntityCow cow = new EntityCow(player.worldObj);
		cow.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(100.0);
		cow.setHealth(100.0F);
		cow.setPosition(player.posX, player.posY, player.posZ + distance);
		player.worldObj.spawnEntityInWorld(cow);
		return cow;
	}

	private static String damage(final EntityCow cow) {
		return String.format(Locale.ROOT, "%.2f", 100.0F - cow.getHealth()).replaceAll("\\.?0+$", "");
	}

	private static void checkFrostWalker(final ClientGameTestContext context, final Course course) {
		context.runCommand("gamerule doDaylightCycle false");
		context.runCommand("time set 6000");
		course.fill(new BlockPos(-POOL, GROUND - 2, -POOL), new BlockPos(POOL, GROUND - 2, POOL), Blocks.stone.getDefaultState());
		compare(context, Features.WALKER_ENCHANTS, "the ice around a player with Frost Walker I and II, and with II in the air", test -> {
			List<String> counts = new ArrayList<>();
			for (int level = 1; level <= 2; level++) {
				fillPool(context, course);
				wear(context, BOOTS, enchanted(Items.diamond_boots, NewerEnchantment.FROST_WALKER, level));
				stepOnIsland(context);
				counts.add(Integer.toString(ice(context)));
			}
			// In the air above the pool.
			fillPool(context, course);
			context.runCommand("gamemode 3 @a");
			context.runCommand("tp @a 1.5 " + GROUND + " 1.5");
			waitForAnswer(context, 5);
			counts.add(Integer.toString(ice(context)));
			context.runCommand("gamemode 0 @a");
			context.runCommand("tp @a 0.5 " + GROUND + " 0.5");
			return String.join(" ", counts);
		}, "0 0 0", "24 44 0");

		Settings.choose(context, Features.WALKER_ENCHANTS, GameVersion.V26_4_1);
		fillPool(context, course);
		stepOnIsland(context);
		String stored = context.computeOnServer(server -> {
			FrostedIce ice = FrostedIce.of(world(server));
			NBTTagCompound nbt = new NBTTagCompound();
			ice.writeToNBT(nbt);
			NBTTagList blocks = nbt.getTagList("Ice", 10);
			for (int i = 0; i < blocks.tagCount(); i++) {
				blocks.getCompoundTagAt(i).setByte("Age", (byte) (i % 4));
			}
			FrostedIce loaded = new FrostedIce("loaded");
			loaded.readFromNBT(nbt);
			NBTTagCompound again = new NBTTagCompound();
			loaded.writeToNBT(again);
			int known = 0;
			for (BlockPos pos : BlockPos.getAllInBox(new BlockPos(-POOL, GROUND - 1, -POOL), new BlockPos(POOL, GROUND - 1, POOL))) {
				known += loaded.contains(pos) ? 1 : 0;
			}
			return known + " " + nbt.equals(again);
		});
		check(stored.equals("44 true"), "a world should remember its ice, was: " + stored);
		course.fill(new BlockPos(2, GROUND - 1, 1 - POOL), new BlockPos(POOL - 1, GROUND - 1, POOL - 1), Blocks.planks.getDefaultState());
		waitForAnswer(context, 5);
		int planks = context.computeOnServer(server -> {
			int count = 0;
			for (BlockPos pos : BlockPos.getAllInBox(new BlockPos(2, GROUND - 1, 1 - POOL), new BlockPos(POOL - 1, GROUND - 1, POOL - 1))) {
				count += world(server).getBlockState(pos).getBlock() == Blocks.planks ? 1 : 0;
			}
			return count;
		});
		check(planks == 44, "other blocks in the place of ice should stay, but only " + planks + " did");
		int left = ice(context);
		String drops = context.computeOnServer(server -> silkTouch(player(server), new BlockPos(1, GROUND - 1, 0)));
		check(drops.equals("0 1"), "Silk Touch should collect 1 normal ice and none of this one, was: " + drops);

		wear(context, BOOTS, null);
		context.runCommand("time set 18000");
		waitForAnswer(context, 3);
		String atNight = melt(context);
		context.runCommand("time set 6000");
		waitForAnswer(context, 3);
		String atNoon = melt(context);
		LOGGER.info("In 26.4.1, after {} ticks at midnight and at noon, this ice is left: {}, {}", MOST_MELTING_TICKS, atNight, atNoon);
		check(atNight.startsWith(left - 1 + " "), "without light, the ice should stay, was: " + atNight);
		check(atNoon.startsWith("0 "), "in the light, all ice should melt, was: " + atNoon);
		int ticks = Integer.parseInt(atNoon.substring(2));
		// The first step can come at once, the others after 20 to 40 ticks each.
		check(ticks > 60 && ticks < 1200, "the ice should melt in 4 steps, took " + ticks + " ticks");

		fillPool(context, course);
		wear(context, BOOTS, enchanted(Items.diamond_boots, NewerEnchantment.FROST_WALKER, 2));
		stepOnIsland(context);
		check(ice(context) == 44, "there should be ice again");
		Settings.choose(context, Features.WALKER_ENCHANTS, GameVersion.VANILLA);
		waitForAnswer(context, 3);
		check(ice(context) == 0, "the ice should not outlast the feature");
		wear(context, BOOTS, null);
		course.fill(new BlockPos(-POOL, GROUND - 1, -POOL), new BlockPos(POOL, GROUND - 1, POOL), Blocks.grass.getDefaultState());
	}

	/** Water around one block at the origin. */
	private static void fillPool(final ClientGameTestContext context, final Course course) {
		context.runCommand("tp @a 0.5 " + GROUND + " 40.5");
		course.fill(new BlockPos(-POOL, GROUND - 1, -POOL), new BlockPos(POOL, GROUND - 1, POOL), Blocks.stone.getDefaultState());
		course.fill(new BlockPos(1 - POOL, GROUND - 1, 1 - POOL), new BlockPos(POOL - 1, GROUND - 1, POOL - 1), Blocks.water.getDefaultState());
		course.fill(new BlockPos(0, GROUND - 1, 0), new BlockPos(0, GROUND - 1, 0), Blocks.stone.getDefaultState());
	}

	private static void stepOnIsland(final ClientGameTestContext context) {
		context.runCommand("tp @a 0.5 " + GROUND + " 0.5");
		context.waitFor("the player on the island", client -> client.thePlayer.onGround && Math.abs(client.thePlayer.posZ) < 1.0);
		waitForAnswer(context, 5);
	}

	private static int ice(final ClientGameTestContext context) {
		return context.computeOnServer(server -> ice(world(server)));
	}

	private static int ice(final WorldServer world) {
		int count = 0;
		for (BlockPos pos : BlockPos.getAllInBox(new BlockPos(-POOL, GROUND - 1, -POOL), new BlockPos(POOL, GROUND - 1, POOL))) {
			count += world.getBlockState(pos).getBlock() == Blocks.ice ? 1 : 0;
		}
		return count;
	}

	/** Lets time pass for the ice only. Answers with how much is left and when the last of it was gone. */
	private static String melt(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			WorldServer world = world(server);
			long start = world.getTotalWorldTime();
			int ticks = 0;
			while (ticks < MOST_MELTING_TICKS && ice(world) > 0) {
				ticks++;
				world.setTotalWorldTime(start + ticks);
				FrostedIce.of(world).tick();
			}
			return ice(world) + " " + ticks;
		});
	}

	/** How many items this ice and normal ice drop when they are broken with Silk Touch. */
	private static String silkTouch(final EntityPlayerMP player, final BlockPos frosted) {
		player.inventory.mainInventory[player.inventory.currentItem] = enchanted(Items.diamond_pickaxe, Enchantment.silkTouch, 1);
		WorldServer world = (WorldServer) player.worldObj;
		BlockPos normal = new BlockPos(0, GROUND + 3, 0);
		world.setBlockState(normal, Blocks.ice.getDefaultState());
		List<String> drops = new ArrayList<>();
		for (BlockPos pos : new BlockPos[] {frosted, normal}) {
			player.theItemInWorldManager.tryHarvestBlock(pos);
			List<EntityItem> items = world.getEntities(EntityItem.class, item -> !item.isDead);
			drops.add(Integer.toString(items.size()));
			items.forEach(EntityItem::setDead);
		}
		player.inventory.mainInventory[player.inventory.currentItem] = null;
		return String.join(" ", drops);
	}

	private static void wear(final ClientGameTestContext context, final int slot, final ItemStack stack) {
		context.runOnServer(server -> player(server).inventory.armorInventory[slot] = stack);
		context.waitFor("the armor", client -> ItemStack.areItemStacksEqual(client.thePlayer.inventory.armorInventory[slot], stack));
	}

	private static void checkSoulSpeed(final ClientGameTestContext context, final Course course) {
		double walking = walk(context);
		for (GameVersion ground : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			course.fill(new BlockPos(-1, GROUND - 1, -2), new BlockPos(1, GROUND - 1, LANE_LENGTH), Blocks.soul_sand.getDefaultState());
			Settings.choose(context, Features.SOUL_SAND, ground);
			for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
				Settings.choose(context, Features.WALKER_ENCHANTS, version);
				for (int level = 0; level <= 3; level++) {
					wear(context, BOOTS, enchanted(Items.diamond_boots, NewerEnchantment.SOUL_SPEED, level));
					double speed = walk(context) / walking;
					LOGGER.info("In {}, with soul sand of {}, Soul Speed {} lets a player walk at {} of the usual speed", version.id(), ground.id(),
							level, speed);
					if (version == GameVersion.VANILLA || level == 0) {
						check(speed < 0.7, "soul sand should slow the player, the speed was " + speed);
					} else {
						double expected = 1.0 + (0.0405 + 0.0105 * (level - 1)) / 0.1;
						check(Math.abs(speed - expected) < 0.01, "the speed with Soul Speed " + level + " should be " + expected + ", was " + speed);
					}
				}
			}
		}
		checkSouls(context);
		String wear = context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			ItemStack boots = player.inventory.armorInventory[BOOTS];
			player.onGround = true;
			int before = boots.getItemDamage();
			for (int i = 0; i < WEAR_BLOCKS; i++) {
				SoulSpeed.tick(player, false);
			}
			int standing = boots.getItemDamage();
			for (int i = 0; i < WEAR_BLOCKS; i++) {
				SoulSpeed.tick(player, true);
			}
			boolean wornOut = boots.getItemDamage() - standing > WEAR_BLOCKS / 40 && boots.getItemDamage() - standing < WEAR_BLOCKS / 16;
			LOGGER.info("In 26.4.1, {} blocks of soul sand wear boots by {}", WEAR_BLOCKS, boots.getItemDamage() - standing);
			return standing - before + " " + wornOut;
		});
		check(wear.equals("0 true"), "only new blocks should wear the boots out, was: " + wear);

		course.fill(new BlockPos(-1, GROUND - 1, -2), new BlockPos(1, GROUND - 1, LANE_LENGTH), Blocks.grass.getDefaultState());
		waitForAnswer(context, 5);
		double afterwards = walk(context) / walking;
		check(Math.abs(afterwards - 1.0) < 0.01, "on other ground, the boots should not matter, the speed was " + afterwards);
		wear(context, BOOTS, null);
		Settings.choose(context, Features.WALKER_ENCHANTS, GameVersion.VANILLA);
		Settings.choose(context, Features.SOUL_SAND, GameVersion.VANILLA);
	}

	/** How far the player walks along the lane once they are at full speed. */
	private static double walk(final ClientGameTestContext context) {
		context.runCommand("tp @a 0.5 " + GROUND + " 0.5 0 0");
		context.waitFor("the player at the start", client -> client.thePlayer.onGround && Math.abs(client.thePlayer.posZ - 0.5) < 0.01
				&& client.thePlayer.rotationYaw == 0.0F);
		waitForAnswer(context, 3);
		context.holdKey(settings -> settings.keyBindForward);
		context.waitTicks(RUN_UP_TICKS);
		double start = context.computeOnClient(client -> client.thePlayer.posZ);
		context.waitTicks(MEASURED_TICKS);
		double end = context.computeOnClient(client -> client.thePlayer.posZ);
		context.releaseKey(settings -> settings.keyBindForward);
		context.waitTicks(5);
		return end - start;
	}

	private static void checkSouls(final ClientGameTestContext context) {
		PlayedSounds.take(context);
		int walking = 0;
		String sounds = "";
		for (int i = 0; i < 3; i++) {
			walk(context);
			walking += souls(context);
			sounds += PlayedSounds.takeNames(context, "") + " ";
		}
		context.tryTakeScreenshot("version-soul-speed");
		context.waitTicks(60);
		int standing = souls(context);
		LOGGER.info("In 26.4.1, {} souls rise from under a player who runs over soul sand, {} when they stand, with the sounds {}", walking,
				standing, sounds);
		check(walking >= 6 && standing == 0, "souls should rise from soul sand, but only from under those who move");
		check(sounds.contains("particle.soul_escape"), "souls should be heard");
	}

	private static int souls(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			try {
				int count = 0;
				for (List<?>[] layer : (List<?>[][]) field(EffectRenderer.class, "fxLayers").get(client.effectRenderer)) {
					for (List<?> particles : layer) {
						count += (int) particles.stream().filter(SoulParticle.class::isInstance).count();
					}
				}
				return count;
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
		});
	}

	private static void checkSwiftSneak(final ClientGameTestContext context, final Course course) {
		double walking = walk(context);
		for (GameVersion version : new GameVersion[] {GameVersion.VANILLA, GameVersion.V26_4_1}) {
			Settings.choose(context, Features.WALKER_ENCHANTS, version);
			for (int level = 0; level <= 3; level++) {
				wear(context, LEGGINGS, enchanted(Items.diamond_leggings, NewerEnchantment.SWIFT_SNEAK, level));
				context.holdKey(settings -> settings.keyBindSneak);
				double speed = walk(context) / walking;
				context.releaseKey(settings -> settings.keyBindSneak);
				double expected = version == GameVersion.VANILLA ? 0.3 : 0.3 + 0.15 * level;
				LOGGER.info("In {}, Swift Sneak {} lets a player sneak at {} of the usual speed", version.id(), level, speed);
				check(Math.abs(speed - expected) < 0.01, "in " + version.id() + ", the speed with Swift Sneak " + level + " should be "
						+ expected + ", was " + speed);
			}
		}
		wear(context, LEGGINGS, null);
		Settings.choose(context, Features.WALKER_ENCHANTS, GameVersion.VANILLA);
	}
}
