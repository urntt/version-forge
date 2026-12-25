package com.urntt.version.command.entity;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.feature.Features;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;

/** {@link Features#ENTITY_COMMANDS}: {@code /attribute <entity> <attribute> base|get|modifier}. */
public final class AttributeCommand extends ReadCommand {
	private static final int OPERATOR = 2;
	private static final String[] OPERATIONS = {"add_value", "add_multiplied_base", "add_multiplied_total"};
	/** What newer versions called them for a while. */
	private static final String[] OLDER_STARTS = {"generic.", "horse.", "zombie."};
	private static final double PLAYER_SPEED = 0.1F;
	private static final double PLAYER_DAMAGE = 1.0;
	private static final Map<String, String> NAMES = new TreeMap<>();

	static {
		NAMES.put("attack_damage", "generic.attackDamage");
		NAMES.put("follow_range", "generic.followRange");
		NAMES.put("jump_strength", "horse.jumpStrength");
		NAMES.put("knockback_resistance", "generic.knockbackResistance");
		NAMES.put("max_health", "generic.maxHealth");
		NAMES.put("movement_speed", "generic.movementSpeed");
		NAMES.put("spawn_reinforcements", "zombie.spawnReinforcements");
	}

	public AttributeCommand() {
		super(Features.ENTITY_COMMANDS, "attribute", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		Selector selector = Selector.readOne(reader);
		reader.nextPart();
		String attribute = readAttribute(reader);
		reader.nextPart();
		switch (reader.choice("base", "get", "modifier")) {
		case "get":
			double scale = reader.hasNextPart() ? reader.decimal() : 1.0;
			reader.end();
			Found found = find(source, selector, attribute);
			double value = found.attribute.getAttributeValue();
			Replies.tell(source, "commands.version.attribute.value.get.success", found.name, found.owner, value);
			return (int) (value * scale);
		case "base":
			reader.nextPart();
			return changeBase(source, reader, selector, attribute);
		default:
			reader.nextPart();
			return changeModifiers(source, reader, selector, attribute);
		}
	}

	/** Reads a newer name or one of 1.8.9, and answers with the latter. */
	private static String readAttribute(final CommandReader reader) throws CommandException {
		int start = reader.place();
		String name = reader.name(NAMES::keySet);
		String plain = name;
		for (String older : OLDER_STARTS) {
			plain = plain.startsWith(older) ? plain.substring(older.length()) : plain;
		}
		String found = NAMES.containsValue(name) ? name : NAMES.get(plain);
		if (found == null) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.attribute", name);
		}
		return found;
	}

	private static Found find(final CommandSource source, final Selector selector, final String attribute) throws CommandException {
		Entity entity = selector.needOne(source);
		if (!(entity instanceof EntityLivingBase)) {
			throw Replies.failure(source, "commands.version.attribute.failed.entity", entity.getDisplayName());
		}
		IChatComponent name = new ChatComponentTranslation("attribute.name." + attribute);
		IAttributeInstance found = ((EntityLivingBase) entity).getAttributeMap().getAttributeInstanceByName(attribute);
		if (found == null) {
			throw Replies.failure(source, "commands.version.attribute.failed.no_attribute", entity.getDisplayName(), name);
		}
		return new Found((EntityLivingBase) entity, found, name);
	}

	private static int changeBase(final CommandSource source, final CommandReader reader, final Selector selector, final String attribute)
			throws CommandException {
		String action = reader.choice("get", "reset", "set");
		if (action.equals("get")) {
			double scale = reader.hasNextPart() ? reader.decimal() : 1.0;
			reader.end();
			Found found = find(source, selector, attribute);
			double value = found.attribute.getBaseValue();
			Replies.tell(source, "commands.version.attribute.base_value.get.success", found.name, found.owner, value);
			return (int) (value * scale);
		}
		if (action.equals("reset")) {
			reader.end();
			Found found = find(source, selector, attribute);
			double value = usual(found);
			found.attribute.setBaseValue(value);
			Replies.tell(source, "commands.version.attribute.base_value.reset.success", found.name, found.owner, value);
			return 1;
		}
		reader.nextPart();
		double value = reader.decimal();
		reader.end();
		Found found = find(source, selector, attribute);
		found.attribute.setBaseValue(value);
		Replies.tell(source, "commands.version.attribute.base_value.set.success", found.name, found.owner, value);
		return 1;
	}

	/** What a new entity of the same kind starts with. */
	private static double usual(final Found found) {
		if (found.entity instanceof EntityPlayer) {
			return found.attribute.getAttribute() == SharedMonsterAttributes.movementSpeed ? PLAYER_SPEED
					: found.attribute.getAttribute() == SharedMonsterAttributes.attackDamage ? PLAYER_DAMAGE
							: found.attribute.getAttribute().getDefaultValue();
		}
		Entity other = EntityList.createEntityByName(EntityList.getEntityString(found.entity), found.entity.worldObj);
		IAttributeInstance same = other instanceof EntityLivingBase ? ((EntityLivingBase) other).getAttributeMap()
				.getAttributeInstanceByName(found.attribute.getAttribute().getAttributeUnlocalizedName()) : null;
		return same == null ? found.attribute.getAttribute().getDefaultValue() : same.getBaseValue();
	}

	private static int changeModifiers(final CommandSource source, final CommandReader reader, final Selector selector, final String attribute)
			throws CommandException {
		String action = reader.choice("add", "remove", "value");
		reader.nextPart();
		if (action.equals("add")) {
			String id = reader.name();
			reader.nextPart();
			double amount = reader.decimal();
			reader.nextPart();
			String operation = reader.choice(OPERATIONS);
			reader.end();
			return add(source, find(source, selector, attribute), id, amount, operation);
		}
		if (action.equals("value")) {
			reader.choice("get");
			reader.nextPart();
		}
		String id = reader.name();
		double scale = action.equals("value") && reader.hasNextPart() ? reader.decimal() : 1.0;
		reader.end();
		Found found = find(source, selector, attribute);
		AttributeModifier modifier = found.modifier(id);
		if (modifier == null) {
			throw Replies.failure(source, "commands.version.attribute.failed.no_modifier", found.name, found.owner, id);
		}
		if (action.equals("value")) {
			Replies.tell(source, "commands.version.attribute.modifier.value.get.success", id, found.name, found.owner, modifier.getAmount());
			return (int) (modifier.getAmount() * scale);
		}
		found.attribute.removeModifier(modifier);
		Replies.tell(source, "commands.version.attribute.modifier.remove.success", id, found.name, found.owner);
		return 1;
	}

	private static int add(final CommandSource source, final Found found, final String id, final double amount, final String operation)
			throws CommandException {
		if (found.modifier(id) != null) {
			throw Replies.failure(source, "commands.version.attribute.failed.modifier_already_present", id, found.name, found.owner);
		}
		int number = Arrays.asList(OPERATIONS).indexOf(operation);
		found.attribute.applyModifier(new AttributeModifier(uuid(id), id, amount, number));
		Replies.tell(source, "commands.version.attribute.modifier.add.success", id, found.name, found.owner);
		return 1;
	}

	/** 1.8.9 tells modifiers apart by UUIDs instead of names. */
	private static UUID uuid(final String id) {
		return UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8));
	}

	/** An attribute of someone. */
	private static final class Found {
		private final EntityLivingBase entity;
		private final IChatComponent owner;
		private final IAttributeInstance attribute;
		private final IChatComponent name;

		private Found(final EntityLivingBase entity, final IAttributeInstance attribute, final IChatComponent name) {
			this.entity = entity;
			this.owner = entity.getDisplayName();
			this.attribute = attribute;
			this.name = name;
		}

		/** The modifier with this name or UUID, null if there is none. */
		private AttributeModifier modifier(final String id) {
			for (AttributeModifier modifier : this.attribute.func_111122_c()) {
				if (modifier.getName().equals(id) || modifier.getID().equals(uuid(id)) || modifier.getID().toString().equals(id)) {
					return modifier;
				}
			}
			return null;
		}
	}
}
