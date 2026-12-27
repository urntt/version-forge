package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.field;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForServer;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.mojang.authlib.GameProfile;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.FoodStats;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

/** Measures how much hits hurt and cost, what armor leaves of them, and what a bobber does to those it hits. */
final class VersionDamageGameTest implements ClientGameTest {
	/** Enough for the server to notice what someone holds, wears, or has drunk. */
	private static final int NOTICE_TICKS = 3;
	private static final float HEALTH = 100.0F;
	private static final int ROLLS = 300;
	private static final int BOBBER_TICKS = 10;
	private static final int STRENGTH_II = 8233;
	private static final int WEAKNESS = 8200;
	/** From the feet to the head, as the slots of an entity. */
	private static final Item[] IRON = {Items.iron_boots, Items.iron_leggings, Items.iron_chestplate, Items.iron_helmet};
	private static final Item[] DIAMOND = {Items.diamond_boots, Items.diamond_leggings, Items.diamond_chestplate, Items.diamond_helmet};
	private static final Field EXHAUSTION = field(FoodStats.class, "foodExhaustionLevel");

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		GameRuleValues.moveToOrigin(context);
		// So long nothing hurts a player who has just appeared.
		waitForServer(context, 60);
		compare(context, Features.WEAPONS, "what each weapon adds, in wood, stone, iron, diamond, and gold", VersionDamageGameTest::weapons,
				"4 5 6 7 4, 3 4 5 6 3, 2 3 4 5 2, 1 2 3 4 1, own 20, zombie 9", "3 4 5 6 3, 6 8 8 8 6, 1 2 3 4 1, 1.5 2.5 3.5 4.5 1.5, own 20, zombie 8");
		compare(context, Features.WEAPONS, "the axe's tooltip", test -> tooltip(test, new ItemStack(Items.iron_axe)), "+5 Attack Damage",
				"+8 Attack Damage");
		ItemStack sharp = enchanted(Items.iron_sword, Enchantment.sharpness, 5);
		compare(context, Features.SHARPNESS, "the damage of an iron sword with Sharpness V, and its tooltip",
				test -> damage(test, sharp, false, false) + ", " + tooltip(test, sharp), "13.25, +12.25 Attack Damage", "10, +9 Attack Damage");
		compare(context, Features.SHARPNESS, "what Smite V adds against zombies", test -> test.computeOnServer(server -> format(
				EnchantmentHelper.getModifierForCreature(enchanted(Items.iron_sword, Enchantment.smite, 5), EnumCreatureAttribute.UNDEAD))),
				"12.5", "12.5");
		compare(context, Features.STRENGTH, "the damage under Strength I, II, Weakness I, and none", VersionDamageGameTest::strength,
				"16.1 25.2 6.5 7", "10 13 3 7");
		compare(context, Features.STRENGTH, "the tooltips of potions of Strength II and Weakness",
				test -> tooltip(test, new ItemStack(Items.potionitem, 1, STRENGTH_II)) + ", "
						+ tooltip(test, new ItemStack(Items.potionitem, 1, WEAKNESS)), "+260% Attack Damage, -0.5 Attack Damage",
				"+6 Attack Damage, -4 Attack Damage");
		compare(context, Features.CRITS, "a falling hit while walking and while sprinting", test -> damage(test, new ItemStack(Items.iron_sword),
				true, false) + " " + damage(test, new ItemStack(Items.iron_sword), true, true), "10.5 10.5", "10.5 7");
		compare(context, Features.ATTACK_EXHAUSTION, "what a hit costs", VersionDamageGameTest::exhaustion, "0.3", "0.1");
		compare(context, Features.ARMOR, "what armor leaves of 10 and 2 damage: a player's of iron and of diamond, and a skeleton's of iron",
				VersionDamageGameTest::armor, "4 0.8, 2 0.4, 4 0.8", "6 0.88, 3 0.44, 6 0.88");
		compare(context, Features.ARMOR, "what armor leaves of 10 damage that it does not protect from, and how much a hit wears it",
				VersionDamageGameTest::armorWear, "10, 2", "10, 2");
		compare(context, Features.PROTECTION, "how much enchantments protect", VersionDamageGameTest::protection,
				"3 4 5, 5 6 7 8 9, 9 10 11 12 13 14 15 16 17 18, 10 11 12 13 14 15 16 17 18 19 20, 0", "4, 8, 12, 16, 0");
		compare(context, Features.SWORD_BLOCK, "whether the player blocks and what is left of 10 damage", VersionDamageGameTest::block,
				"true true 5.5", "false false 10");
		compare(context, Features.ROD_HIT, "what a bobber does to a zombie and to a player", VersionDamageGameTest::bobber,
				"hooked hurt pushed, passed", "hooked, hooked");
		compare(context, Features.HOOK_ITEMS, "what a bobber does to a dropped item, and what reeling in does", VersionDamageGameTest::bobberOnItem,
				"passed", "hooked, pulled straight, for 3");
		compare(context, Features.PUNCH_RESISTANCE, "the push of Punch II for those who resist none, half, and all of it", VersionDamageGameTest::punch,
				"1.2 0.1, 1.2 0.1, 1.2 0.1", "1.2 0.1, 0.6 0.1, 0 0");
		context.leaveWorld();
	}

	/** Checks what {@code measure} measures with each version of {@code feature}. */
	static void compare(final ClientGameTestContext context, final Feature feature, final String what,
			final Function<ClientGameTestContext, String> measure, final String in189, final String in26) {
		compare(context, feature, what, measure, version -> version == GameVersion.VANILLA ? in189 : in26);
	}

	static void compare(final ClientGameTestContext context, final Feature feature, final String what,
			final Function<ClientGameTestContext, String> measure, final Function<GameVersion, String> expectedIn) {
		for (GameVersion version : feature.versions()) {
			Settings.choose(context, feature, version);
			String expected = expectedIn.apply(version);
			String measured = measure.apply(context);
			LOGGER.info("In {}, {}: {}", version.id(), what, measured);
			check(measured.equals(expected), "in " + version.id() + ", " + what + " should be: " + expected + ", was: " + measured);
		}
		Settings.choose(context, feature, GameVersion.VANILLA);
	}

	private static String weapons(final ClientGameTestContext context) {
		Item[][] weapons = {
				{Items.wooden_sword, Items.stone_sword, Items.iron_sword, Items.diamond_sword, Items.golden_sword},
				{Items.wooden_axe, Items.stone_axe, Items.iron_axe, Items.diamond_axe, Items.golden_axe},
				{Items.wooden_pickaxe, Items.stone_pickaxe, Items.iron_pickaxe, Items.diamond_pickaxe, Items.golden_pickaxe},
				{Items.wooden_shovel, Items.stone_shovel, Items.iron_shovel, Items.diamond_shovel, Items.golden_shovel}};
		List<String> kinds = new ArrayList<>();
		for (Item[] kind : weapons) {
			List<String> damages = new ArrayList<>();
			for (Item item : kind) {
				damages.add(format(ownDamage(context, new ItemStack(item)) - 1.0));
			}
			kinds.add(String.join(" ", damages));
		}
		ItemStack chosen = new ItemStack(Items.iron_axe);
		chosen.setTagCompound(chosenDamage());
		return String.join(", ", kinds) + ", own " + format(ownDamage(context, chosen) - 1.0) + ", zombie " + zombieDamage(context);
	}

	/** The damage of an item that a command gave a damage of its own. */
	private static NBTTagCompound chosenDamage() {
		try {
			return JsonToNBT.getTagFromJson("{AttributeModifiers:[{AttributeName:\"generic.attackDamage\",Name:\"a\","
					+ "Amount:20.0d,Operation:0,UUIDMost:1L,UUIDLeast:2L}]}");
		} catch (NBTException e) {
			throw new AssertionError(e);
		}
	}

	/** The player's damage attribute with {@code held}, also after saving them. */
	private static double ownDamage(final ClientGameTestContext context, final ItemStack held) {
		hold(context, held);
		return context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			double before = attackDamage(player);
			player.writeEntityToNBT(new NBTTagCompound());
			check(attackDamage(player) == before, "saving the player should not change their damage of " + before + ", was " + attackDamage(player));
			return before;
		});
	}

	private static String zombieDamage(final ClientGameTestContext context) {
		EntityZombie zombie = context.computeOnServer(server -> {
			EntityZombie spawned = spawn(server, new EntityZombie(world(server)));
			spawned.setCurrentItemOrArmor(0, new ItemStack(Items.iron_sword));
			spawned.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.0);
			return spawned;
		});
		waitForServer(context, NOTICE_TICKS);
		return context.computeOnServer(server -> {
			world(server).removeEntity(zombie);
			return format(attackDamage(zombie));
		});
	}

	private static double attackDamage(final EntityLivingBase entity) {
		return entity.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
	}

	static void hold(final ClientGameTestContext context, final ItemStack held) {
		context.runOnServer(server -> player(server).inventory.mainInventory[player(server).inventory.currentItem] = held);
		waitForServer(context, NOTICE_TICKS);
	}

	/** The line about the attack damage in the tooltip of {@code stack}. */
	private static String tooltip(final ClientGameTestContext context, final ItemStack stack) {
		return context.computeOnClient(client -> {
			for (String line : stack.getTooltip(client.thePlayer, false)) {
				if (line.contains("Attack Damage")) {
					return EnumChatFormatting.getTextWithoutFormattingCodes(line);
				}
			}
			return "nothing";
		});
	}

	private static String damage(final ClientGameTestContext context, final ItemStack held, final boolean falling, final boolean sprinting) {
		hold(context, held);
		return context.computeOnServer(server -> hit(player(server), spawn(server, new EntityCow(world(server))), falling, sprinting));
	}

	/** Lets the player hit {@code target}, which vanishes, and returns how much it was hurt. */
	private static String hit(final EntityPlayerMP player, final EntityLivingBase target, final boolean falling, final boolean sprinting) {
		target.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
		target.setHealth(HEALTH);
		player.onGround = !falling;
		player.fallDistance = falling ? 1.0F : 0.0F;
		player.setSprinting(sprinting);
		player.attackTargetEntityWithCurrentItem(target);
		player.setSprinting(false);
		player.onGround = true;
		player.fallDistance = 0.0F;
		player.worldObj.removeEntity(target);
		return format(HEALTH - target.getHealth());
	}

	private static String strength(final ClientGameTestContext context) {
		hold(context, new ItemStack(Items.iron_sword));
		List<String> damages = new ArrayList<>();
		for (PotionEffect effect : new PotionEffect[] {new PotionEffect(Potion.damageBoost.id, 200, 0),
				new PotionEffect(Potion.damageBoost.id, 200, 1), new PotionEffect(Potion.weakness.id, 200, 0), null}) {
			damages.add(context.computeOnServer(server -> {
				EntityPlayerMP player = player(server);
				player.clearActivePotions();
				if (effect != null) {
					player.addPotionEffect(effect);
				}
				return format(attackDamage(player));
			}));
		}
		return String.join(" ", damages);
	}

	private static String exhaustion(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			try {
				FoodStats food = player(server).getFoodStats();
				EXHAUSTION.setFloat(food, 0.0F);
				hit(player(server), spawn(server, new EntityCow(world(server))), false, false);
				return format(EXHAUSTION.getFloat(food));
			} catch (IllegalAccessException e) {
				throw new AssertionError(e);
			}
		});
	}

	private static String armor(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			String iron = armored(player, IRON);
			String diamond = armored(player, DIAMOND);
			wear(player, new Item[4]);
			EntitySkeleton skeleton = spawn(server, new EntitySkeleton(world(server)));
			skeleton.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(HEALTH);
			String mob = armored(skeleton, IRON);
			world(server).removeEntity(skeleton);
			return iron + ", " + diamond + ", " + mob;
		});
	}

	private static String armored(final EntityLivingBase entity, final Item[] armor) {
		wear(entity, armor);
		return taken(entity, DamageSource.cactus, 10.0F) + " " + taken(entity, DamageSource.cactus, 2.0F);
	}

	private static void wear(final EntityLivingBase entity, final Item[] armor) {
		for (int slot = 0; slot < armor.length; slot++) {
			ItemStack stack = armor[slot] == null ? null : new ItemStack(armor[slot]);
			if (entity instanceof EntityPlayerMP) {
				((EntityPlayerMP) entity).inventory.armorInventory[slot] = stack;
			} else {
				entity.setCurrentItemOrArmor(slot + 1, stack);
			}
		}
	}

	private static String taken(final EntityLivingBase entity, final DamageSource source, final float damage) {
		entity.setHealth(entity.getMaxHealth());
		entity.hurtResistantTime = 0;
		entity.attackEntityFrom(source, damage);
		String taken = format(entity.getMaxHealth() - entity.getHealth());
		entity.setHealth(entity.getMaxHealth());
		return taken;
	}

	private static String armorWear(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			EntityPlayerMP player = player(server);
			wear(player, IRON);
			String taken = taken(player, DamageSource.magic, 10.0F);
			check(player.inventory.armorInventory[2].getItemDamage() == 0, "magic should not wear armor");
			taken(player, DamageSource.cactus, 10.0F);
			int worn = player.inventory.armorInventory[2].getItemDamage();
			wear(player, new Item[4]);
			return taken + ", " + worn;
		});
	}

	/**
	 * Every result of many rolls: Protection IV, Fire Protection IV and Feather Falling IV for their damage, four times
	 * Protection IV, and Fire Protection for a fall.
	 */
	private static String protection(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			ItemStack protection = enchanted(Items.iron_chestplate, Enchantment.protection, 4);
			ItemStack fire = enchanted(Items.iron_chestplate, Enchantment.fireProtection, 4);
			return rolls(DamageSource.cactus, protection) + ", " + rolls(DamageSource.onFire, fire) + ", "
					+ rolls(DamageSource.fall, enchanted(Items.iron_boots, Enchantment.featherFalling, 4)) + ", "
					+ rolls(DamageSource.cactus, protection, protection, protection, protection) + ", " + rolls(DamageSource.fall, fire);
		});
	}

	private static String rolls(final DamageSource source, final ItemStack... armor) {
		TreeSet<Integer> seen = new TreeSet<>();
		for (int roll = 0; roll < ROLLS; roll++) {
			seen.add(EnchantmentHelper.getEnchantmentModifierDamage(armor, source));
		}
		return seen.toString().replaceAll("[\\[\\],]", "");
	}

	/** Holds the use key with a sword in hand. */
	private static String block(final ClientGameTestContext context) {
		hold(context, new ItemStack(Items.iron_sword));
		context.waitFor("the sword", client -> client.thePlayer.getHeldItem() != null);
		context.holdKey(settings -> settings.keyBindUseItem);
		context.pressKey(context.computeOnClient(client -> client.gameSettings.keyBindUseItem));
		context.waitTicks(NOTICE_TICKS);
		waitForServer(context, NOTICE_TICKS);
		boolean onClient = context.computeOnClient(client -> client.thePlayer.isBlocking());
		String onServer = context.computeOnServer(server -> player(server).isBlocking() + " " + taken(player(server), DamageSource.cactus, 10.0F));
		context.releaseKey(settings -> settings.keyBindUseItem);
		context.waitTicks(NOTICE_TICKS);
		return onClient + " " + onServer;
	}

	/** Lets a bobber fly into a zombie and into the player. */
	private static String bobber(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			WorldServer world = world(server);
			EntityZombie zombie = spawn(server, new EntityZombie(world));
			// Out of the player's way, whom the bobber would hit first.
			zombie.setPosition(zombie.posX + 5.0, zombie.posY, zombie.posZ);
			String mob = bobberHits(world, zombie);
			world.removeEntity(zombie);
			return mob + ", " + bobberHits(world, player(server));
		});
	}

	private static String bobberOnItem(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			WorldServer world = world(server);
			EntityItem item = new EntityItem(world, player(server).posX + 5.0, player(server).posY, player(server).posZ, new ItemStack(Items.apple));
			world.spawnEntityInWorld(item);
			EntityFishHook bobber = cast(world, item);
			// Its box is a quarter of a block high.
			bobber.setPosition(bobber.posX, item.posY + 0.1, bobber.posZ);
			fly(bobber);
			String result = "passed";
			if (bobber.caughtEntity == item) {
				item.motionX = 0.0;
				item.motionY = 0.0;
				item.motionZ = 0.0;
				double x = (bobber.angler.posX - bobber.posX) * 0.1;
				double y = (bobber.angler.posY - bobber.posY) * 0.1;
				int cost = bobber.handleHookRetraction();
				check(x < 0.0, "the angler should be to the west");
				result = "hooked, pulled " + (item.motionX == x && item.motionY == y ? "straight" : item.motionX + " " + item.motionY) + ", for " + cost;
			}
			bobber.setDead();
			world.removeEntity(item);
			return result;
		});
	}

	/** Lets an arrow hit zombies that have just been hurt, which only leaves what the enchantment does. */
	private static String punch(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			List<String> pushes = new ArrayList<>();
			for (double resistance : new double[] {0.0, 0.5, 1.0}) {
				WorldServer world = world(server);
				EntityZombie zombie = spawn(server, new EntityZombie(world));
				zombie.setPosition(zombie.posX + 5.0, zombie.posY, zombie.posZ);
				zombie.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(resistance);
				zombie.hurtResistantTime = zombie.maxHurtResistantTime;
				EntityArrow arrow = new EntityArrow(world, zombie.posX - 1.0, zombie.posY + 1.0, zombie.posZ);
				arrow.motionX = 1.0;
				arrow.setKnockbackStrength(2);
				float health = zombie.getHealth();
				arrow.onUpdate();
				check(zombie.getHealth() < health, "the arrow should hit");
				pushes.add(format(zombie.motionX) + " " + format(zombie.motionY));
				world.removeEntity(zombie);
			}
			return String.join(", ", pushes);
		});
	}

	private static EntityFishHook cast(final WorldServer world, final Entity target) {
		FakePlayer angler = new FakePlayer(world, new GameProfile(new UUID(0L, 2L), "Angler"));
		angler.setPosition(target.posX - 2.0, target.posY, target.posZ);
		angler.inventory.mainInventory[angler.inventory.currentItem] = new ItemStack(Items.fishing_rod);
		EntityFishHook bobber = new EntityFishHook(world, angler);
		bobber.setPosition(target.posX - 1.0, target.posY + 1.0, target.posZ);
		return bobber;
	}

	private static void fly(final EntityFishHook bobber) {
		bobber.motionX = 0.5;
		bobber.motionY = 0.0;
		bobber.motionZ = 0.0;
		for (int tick = 0; tick < BOBBER_TICKS && bobber.caughtEntity == null; tick++) {
			bobber.onUpdate();
		}
	}

	private static String bobberHits(final WorldServer world, final EntityLivingBase target) {
		EntityFishHook bobber = cast(world, target);
		target.motionX = 0.0;
		target.hurtTime = 0;
		target.hurtResistantTime = 0;
		fly(bobber);
		String result = bobber.caughtEntity == target ? "hooked" : "passed";
		return result + (target.hurtTime > 0 ? " hurt" : "") + (target.motionX > 0.0 ? " pushed" : "");
	}

	static <T extends EntityLivingBase> T spawn(final MinecraftServer server, final T entity) {
		EntityPlayerMP player = player(server);
		return spawn(server, entity, player.posX + 1.5, player.posY, player.posZ);
	}

	/** Clients do not see an entity move in its first tick, so it has to appear where it is to stay. */
	static <T extends EntityLivingBase> T spawn(final MinecraftServer server, final T entity, final double x, final double y, final double z) {
		entity.setPosition(x, y, z);
		world(server).spawnEntityInWorld(entity);
		return entity;
	}

	private static ItemStack enchanted(final Item item, final Enchantment enchantment, final int level) {
		ItemStack stack = new ItemStack(item);
		stack.addEnchantment(enchantment, level);
		return stack;
	}

	/** Without zeros at the end, and without the errors of floating-point numbers. */
	static String format(final double value) {
		String text = String.format(Locale.ROOT, "%.3f", value);
		return text.replaceAll("\\.?0+$", "");
	}
}
