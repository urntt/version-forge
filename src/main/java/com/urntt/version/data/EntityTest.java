package com.urntt.version.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.urntt.version.hand.Offhand;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** What a data pack says about an entity ({@code EntityPredicate}), as far as 1.8.9 has it. */
@FunctionalInterface
public interface EntityTest {
	/** Asks about {@code entity}, which may be null, with distances from {@code origin}. */
	boolean test(World world, Vec3 origin, Entity entity);

	static EntityTest parse(final JsonElement json) {
		if (json == null) {
			return (world, origin, entity) -> true;
		}
		Fields fields = Fields.of(json);
		List<EntityTest> all = new ArrayList<>();
		String type = fields.has("entity_type") ? "entity_type" : "type";
		if (fields.has(type)) {
			Predicate<Entity> kind = EntityNames.parse(Fields.names(fields.take(type)));
			all.add((world, origin, entity) -> kind.test(entity));
		}
		if (fields.has("distance")) {
			DistanceTest distance = DistanceTest.parse(fields.take("distance"));
			all.add((world, origin, entity) -> distance.test(origin, entity.getPositionVector()));
		}
		if (fields.has("location")) {
			LocationTest location = LocationTest.parse(fields.take("location"));
			all.add((world, origin, entity) -> location.test(entity.worldObj, entity.getPositionVector()));
		}
		if (fields.has("stepping_on")) {
			LocationTest location = LocationTest.parse(fields.take("stepping_on"));
			all.add((world, origin, entity) -> entity.onGround && location.test(entity.worldObj, entity.getPositionVector().addVector(0.0, -1.0E-5, 0.0)));
		}
		all.add(withEffects(fields.take("effects")));
		if (fields.has("flags")) {
			parseFlags(Fields.of(fields.take("flags")), all);
		}
		if (fields.has("equipment")) {
			parseEquipment(Fields.of(fields.take("equipment")), all);
		}
		addOther(fields, "vehicle", entity -> entity.ridingEntity, all);
		addOther(fields, "passenger", entity -> entity.riddenByEntity, all);
		addOther(fields, "targeted_entity", entity -> entity instanceof EntityLiving ? ((EntityLiving) entity).getAttackTarget() : null, all);
		if (fields.has("team")) {
			String team = fields.text("team", null);
			all.add((world, origin, entity) -> entity instanceof EntityLivingBase && ((EntityLivingBase) entity).getTeam() != null
					&& ((EntityLivingBase) entity).getTeam().getRegisteredName().equals(team));
		}
		if (fields.has("periodic_tick")) {
			int period = Math.max(fields.number("periodic_tick", 1), 1);
			all.add((world, origin, entity) -> entity.ticksExisted % period == 0);
		}
		if (fields.has("nbt")) {
			NBTTagCompound data = data(fields.text("nbt", null));
			all.add((world, origin, entity) -> {
				NBTTagCompound found = new NBTTagCompound();
				entity.writeToNBT(found);
				return NBTUtil.func_181123_a(data, found, true);
			});
		}
		if (fields.has("player")) {
			Fields player = Fields.of(fields.take("player"));
			Range level = Range.parse(player.take("level"));
			List<String> modes = Fields.names(player.take("gamemode"));
			player.end();
			all.add((world, origin, entity) -> entity instanceof EntityPlayerMP && level.contains(((EntityPlayer) entity).experienceLevel)
					&& (modes.isEmpty() || modes.contains(((EntityPlayerMP) entity).theItemInWorldManager.getGameType().getName())));
		}
		fields.end();
		return (world, origin, entity) -> entity != null && all.stream().allMatch(test -> test.test(world, origin, entity));
	}

	/** An entity with all of the effects. */
	static EntityTest withEffects(final JsonElement json) {
		if (json == null) {
			return (world, origin, entity) -> true;
		}
		Predicate<EntityLivingBase> effects = effects(json);
		return (world, origin, entity) -> entity instanceof EntityLivingBase && effects.test((EntityLivingBase) entity);
	}

	static NBTTagCompound data(final String text) {
		try {
			return JsonToNBT.getTagFromJson(text);
		} catch (NBTException e) {
			throw new JsonParseException("Not the data of an entity: " + text, e);
		}
	}

	/** Each of the effects, with a level and the ticks that are left. */
	static Predicate<EntityLivingBase> effects(final JsonElement json) {
		Fields effects = Fields.of(json);
		Predicate<EntityLivingBase> test = entity -> true;
		for (String name : effects.names()) {
			Potion potion = EffectNames.find(name);
			if (potion == null) {
				throw new JsonParseException("1.8.9 has no effect " + name);
			}
			Fields effect = Fields.of(effects.take(name));
			Range level = Range.parse(effect.take("amplifier"));
			Range duration = Range.parse(effect.take("duration"));
			effect.end();
			test = test.and(entity -> {
				PotionEffect found = entity.getActivePotionEffect(potion);
				return found != null && level.contains(found.getAmplifier()) && duration.contains(found.getDuration());
			});
		}
		return test;
	}

	static void parseFlags(final Fields flags, final List<EntityTest> all) {
		addFlag(flags, "is_on_fire", Entity::isBurning, all);
		addFlag(flags, "is_sneaking", Entity::isSneaking, all);
		addFlag(flags, "is_sprinting", Entity::isSprinting, all);
		addFlag(flags, "is_on_ground", entity -> entity.onGround, all);
		addFlag(flags, "is_in_water", Entity::isInWater, all);
		addFlag(flags, "is_baby", entity -> entity instanceof EntityLivingBase && ((EntityLivingBase) entity).isChild(), all);
		addFlag(flags, "is_flying", entity -> entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isFlying, all);
		flags.end();
	}

	static void addFlag(final Fields flags, final String name, final Predicate<Entity> flag, final List<EntityTest> all) {
		if (flags.has(name)) {
			boolean wanted = flags.flag(name, false);
			all.add((world, origin, entity) -> flag.test(entity) == wanted);
		}
	}

	static void parseEquipment(final Fields equipment, final List<EntityTest> all) {
		String[] slots = {"mainhand", "feet", "legs", "chest", "head"};
		for (int slot = 0; slot < slots.length; slot++) {
			int index = slot;
			addItem(equipment, slots[slot], entity -> entity.getEquipmentInSlot(index), all);
		}
		addItem(equipment, "offhand", entity -> entity instanceof EntityPlayer ? Offhand.get((EntityPlayer) entity) : null, all);
		equipment.end();
	}

	static void addItem(final Fields equipment, final String name, final Function<EntityLivingBase, ItemStack> slot, final List<EntityTest> all) {
		if (equipment.has(name)) {
			Predicate<ItemStack> item = ItemTests.parse(equipment.take(name));
			all.add((world, origin, entity) -> {
				ItemStack found = entity instanceof EntityLivingBase ? slot.apply((EntityLivingBase) entity) : null;
				return found != null && item.test(found);
			});
		}
	}

	static void addOther(final Fields fields, final String name, final Function<Entity, Entity> other, final List<EntityTest> all) {
		if (fields.has(name)) {
			EntityTest test = parse(fields.take(name));
			all.add((world, origin, entity) -> test.test(world, origin, other.apply(entity)));
		}
	}
}
