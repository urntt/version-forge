package com.urntt.version.command.entity;

import com.urntt.version.combat.Knockback;
import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Coordinates;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.feature.Features;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;

/** {@link Features#ENTITY_COMMANDS}: {@code /damage <entity> <amount> [<kind> [at <place>|by <entity> [from <cause>]]]}. */
public final class DamageCommand extends ReadCommand {
	private static final int OPERATOR = 2;
	private static final double PUSH = 0.4;

	public DamageCommand() {
		super(Features.ENTITY_COMMANDS, "damage", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		Selector target = Selector.readOne(reader);
		reader.nextPart();
		float amount = (float) reader.decimal(0.0, Float.MAX_VALUE);
		CommandDamage.Kind kind = CommandDamage.generic();
		Coordinates place = null;
		Selector direct = null;
		Selector cause = null;
		if (reader.hasNextPart()) {
			kind = CommandDamage.read(reader);
			if (reader.hasNextPart()) {
				if (reader.choice("at", "by").equals("at")) {
					reader.nextPart();
					place = Coordinates.read(reader);
				} else {
					reader.nextPart();
					direct = Selector.readOne(reader);
					if (reader.hasNextPart()) {
						reader.choice("from");
						reader.nextPart();
						cause = Selector.readOne(reader);
					}
				}
			}
		}
		reader.end();
		Entity victim = target.needOne(source);
		Entity by = direct == null ? null : direct.needOne(source);
		Entity from = cause == null ? by : cause.needOne(source);
		if (!victim.attackEntityFrom(new CommandDamage(kind, by, from).simplest(), amount)) {
			throw Replies.failure(source, "commands.version.damage.invulnerable");
		}
		if (place != null && victim instanceof EntityLivingBase) {
			push((EntityLivingBase) victim, place.at(source));
		}
		Replies.announce(source, "commands.version.damage.success", amount, victim.getDisplayName());
		return 1;
	}

	/** Damage from somewhere pushes the victim away; 1.8.9 only knows that of damage from someone. */
	private static void push(final EntityLivingBase victim, final Vec3 place) {
		double x = place.xCoord - victim.posX;
		double z = place.zCoord - victim.posZ;
		if (Knockback.isNewer()) {
			Knockback.push(victim, PUSH, x, z);
		} else if (x != 0.0 || z != 0.0) {
			victim.knockBack(victim, 0.0F, x, z);
			victim.velocityChanged = true;
		}
	}
}
