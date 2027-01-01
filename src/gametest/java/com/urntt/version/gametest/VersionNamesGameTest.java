package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;

import com.urntt.version.client.assets.NewerAssetsAccess;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityGuardian;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

/** {@link Features#NAMES}: what things are called in both versions and two languages. */
final class VersionNamesGameTest implements ClientGameTest {
	private static final String ENGLISH = "en_US";
	private static final String CHINESE = "zh_CN";
	/** An item with its metadata, and its names in 1.8.9's English and Chinese, and then in the newer release's. */
	private static final String[][] ITEMS = {
			{"stained_hardened_clay 14", "Red Stained Clay", "红色染色粘土", "Red Terracotta", "红色陶瓦"},
			{"netherrack 0", "Netherrack", "地狱岩", "Netherrack", "下界岩"},
			{"log 0", "Oak Wood", "橡木", "Oak Log", "橡木原木"},
			{"dye 1", "Rose Red", "玫瑰红", "Red Dye", "红色染料"},
			{"fish 2", "Clownfish", "小丑鱼", "Tropical Fish", "热带鱼"},
			{"stone 0", "Stone", "石头", "Stone", "石头"},
			// 1.8.9 has one name for both of these.
			{"brown_mushroom 0", "Mushroom", "蘑菇", "Brown Mushroom", "棕色蘑菇"},
			{"red_mushroom 0", "Mushroom", "蘑菇", "Red Mushroom", "红色蘑菇"},
			{"stone_button 0", "Button", "按钮", "Stone Button", "石头按钮"},
			{"wooden_button 0", "Button", "按钮", "Oak Button", "橡木按钮"},
			{"golden_apple 0", "Golden Apple", "金苹果", "Golden Apple", "金苹果"},
			{"golden_apple 1", "Golden Apple", "金苹果", "Enchanted Golden Apple", "附魔金苹果"},
			{"snow 0", "Snow", "雪", "Snow Block", "雪块"},
			{"snow_layer 0", "Snow", "雪", "Snow", "雪"},
			{"spawn_egg 50", "Spawn Creeper", "生成 爬行者", "Creeper Spawn Egg", "苦力怕刷怪蛋"},
			{"spawn_egg 57", "Spawn Zombie Pigman", "生成 僵尸猪人", "Zombified Piglin Spawn Egg", "僵尸猪灵刷怪蛋"},
	};
	private static final int ALL_ITEMS_AT_LEAST = 500;

	@Override
	public void run(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			NewerAssetsAccess.allowDownloads(false);
			// Another test may have got it.
			NewerAssetsAccess.forgetLanguage(ENGLISH);
		});
		context.switchLanguage(ENGLISH);
		context.createWorld();
		checkNames(context, false, ENGLISH);
		List<String> older = allNames(context);
		Settings.choose(context, Features.NAMES, GameVersion.V26_4_1);
		context.waitTicks(20);
		checkNames(context, false, ENGLISH);

		context.runOnClient(client -> NewerAssetsAccess.allowDownloads(true));
		waitForNames(context, "Red Terracotta");
		checkNames(context, true, ENGLISH);
		checkAll(older, allNames(context));
		checkOwnPack(context);
		context.switchLanguage(CHINESE);
		waitForNames(context, "红色陶瓦");
		checkNames(context, true, CHINESE);
		context.setScreen(() -> new GuiInventory(Minecraft.getMinecraft().thePlayer));
		context.takeScreenshot("version-names");
		context.setScreen(() -> null);

		Settings.choose(context, Features.NAMES, GameVersion.V1_8_9);
		waitForNames(context, "红色染色粘土");
		checkNames(context, false, CHINESE);
		Settings.choose(context, Features.NAMES, GameVersion.VANILLA);
		context.switchLanguage(ENGLISH);
		context.leaveWorld();
	}

	private static ItemStack stack(final String item) {
		String[] words = item.split(" ");
		return new ItemStack(Item.getByNameOrId(words[0]), 1, Integer.parseInt(words[1]));
	}

	/** Downloading them can take a moment. */
	private static void waitForNames(final ClientGameTestContext context, final String expected) {
		context.waitFor("the name " + expected, client -> stack(ITEMS[0][0]).getDisplayName().equals(expected));
	}

	private static void checkNames(final ClientGameTestContext context, final boolean isNewer, final String language) {
		int column = 1 + (isNewer ? 2 : 0) + (language.equals(CHINESE) ? 1 : 0);
		Map<String, String> expected = new LinkedHashMap<>();
		Map<String, String> actual = context.computeOnClient(client -> {
			Map<String, String> names = new LinkedHashMap<>();
			for (String[] item : ITEMS) {
				names.put(item[0], stack(item[0]).getDisplayName());
			}
			ItemStack renamed = stack(ITEMS[6][0]);
			renamed.setStackDisplayName("Lunch");
			names.put("a renamed item", renamed.getDisplayName());
			World world = client.theWorld;
			names.put("creeper", new EntityCreeper(world).getName());
			names.put("zombie pigman", new EntityPigZombie(world).getName());
			names.put("skeleton", new EntitySkeleton(world).getName());
			names.put("wither skeleton", name(world, EntitySkeleton::new, skeleton -> skeleton.setSkeletonType(1)));
			names.put("zombie", new EntityZombie(world).getName());
			names.put("zombie villager", name(world, EntityZombie::new, zombie -> zombie.setVillager(true)));
			names.put("guardian", new EntityGuardian(world).getName());
			names.put("elder guardian", name(world, EntityGuardian::new, EntityGuardian::setElder));
			names.put("renamed wither skeleton", name(world, EntitySkeleton::new, skeleton -> {
				skeleton.setSkeletonType(1);
				skeleton.setCustomNameTag("Bob");
			}));
			names.put("toolsmith", name(world, EntityVillager::new, villager -> {
				villager.setProfession(3);
				Internals.set(villager, EntityVillager.class, "careerId", 3);
				// Otherwise it chooses a career.
				Internals.set(villager, EntityVillager.class, "careerLevel", 1);
			}));
			names.put("speed", StatCollector.translateToLocal(Potion.moveSpeed.getName()));
			names.put("banner pattern", StatCollector.translateToLocal("item.banner.creeper.silver"));
			names.put("feather falling", Enchantment.featherFalling.getTranslatedName(2));
			return names;
		});
		for (String[] item : ITEMS) {
			expected.put(item[0], item[column]);
		}
		expected.put("a renamed item", "Lunch");
		String[][] others = {
				{"creeper", "Creeper", "爬行者", "Creeper", "苦力怕"},
				{"zombie pigman", "Zombie Pigman", "僵尸猪人", "Zombified Piglin", "僵尸猪灵"},
				{"skeleton", "Skeleton", "骷髅", "Skeleton", "骷髅"},
				{"wither skeleton", "Skeleton", "骷髅", "Wither Skeleton", "凋灵骷髅"},
				{"zombie", "Zombie", "僵尸", "Zombie", "僵尸"},
				{"zombie villager", "Zombie", "僵尸", "Zombie Villager", "僵尸村民"},
				{"guardian", "Guardian", "守卫者", "Guardian", "守卫者"},
				{"elder guardian", "Guardian", "守卫者", "Elder Guardian", "远古守卫者"},
				{"renamed wither skeleton", "Bob", "Bob", "Bob", "Bob"},
				{"toolsmith", "Tool Smith", "工具商", "Toolsmith", "工具匠"},
				{"speed", "Speed", "速度", "Speed", "迅捷"},
				{"banner pattern", "Light Gray Creeper Charge", "淡灰色爬行者头像", "Light Gray Creeper Charge", "淡灰色苦力怕盾徽"},
				{"feather falling", "Feather Falling II", "摔落保护 II", "Feather Falling II", "摔落缓冲 II"},
		};
		for (String[] other : others) {
			expected.put(other[0], other[column]);
		}
		LOGGER.info("The {} names in {} are {}", isNewer ? "newer" : "older", language, actual);
		check(actual.equals(expected), "the names in " + language + " should be " + expected + ", was " + actual);
	}

	private static <T extends Entity> String name(final World world, final Function<World, T> kind, final Consumer<T> prepare) {
		T entity = kind.apply(world);
		prepare.accept(entity);
		// Villagers only tell their profession here.
		return entity.getDisplayName().getUnformattedText();
	}

	/** The names of everything in the creative inventory. */
	private static List<String> allNames(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			List<ItemStack> stacks = new ArrayList<>();
			for (Item item : Item.itemRegistry) {
				if (item.getRegistryName().startsWith("minecraft:")) {
					item.getSubItems(item, null, stacks);
				}
			}
			List<String> names = new ArrayList<>();
			stacks.forEach(stack -> names.add(stack.getItem().getRegistryName() + " " + stack.getMetadata() + "=" + stack.getDisplayName()));
			return names;
		});
	}

	/** No item may lose its name, and most of them keep theirs. */
	private static void checkAll(final List<String> older, final List<String> newer) {
		check(older.size() == newer.size() && older.size() > ALL_ITEMS_AT_LEAST, "all items should be there, but there are " + newer.size());
		List<String> changed = new ArrayList<>(newer);
		changed.removeAll(older);
		LOGGER.info("{} of {} items have other names: {}", changed.size(), newer.size(), changed);
		check(newer.stream().noneMatch(name -> name.endsWith("=") || name.endsWith(".name") || name.contains("minecraft.")),
				"every item should have a name, but these are " + newer);
		check(changed.size() > 100 && changed.size() < 160, "some items should have other names, but it was " + changed.size());
	}

	/** What the player's resource pack calls something stays. */
	private static void checkOwnPack(final ClientGameTestContext context) {
		String texts = "tile.clayHardenedStained.red.name=My Clay\ntile.mushroom.name=My Mushroom\nentity.Skeleton.name=My Skeleton\n";
		TestPack.choose(context, Collections.singletonMap("assets/minecraft/lang/" + ENGLISH + ".lang", texts.getBytes(StandardCharsets.UTF_8)));
		List<String> names = context.computeOnClient(client -> Arrays.asList(stack(ITEMS[0][0]).getDisplayName(), stack("brown_mushroom 0").getDisplayName(),
				name(client.theWorld, EntitySkeleton::new, skeleton -> skeleton.setSkeletonType(1)), stack("log 0").getDisplayName()));
		LOGGER.info("With a resource pack, the names are {}", names);
		check(names.equals(Arrays.asList("My Clay", "My Mushroom", "My Skeleton", "Oak Log")), "the names of the resource pack should stay, was " + names);
		TestPack.removeAll(context);
	}
}
