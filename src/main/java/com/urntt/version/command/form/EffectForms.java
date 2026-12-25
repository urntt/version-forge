package com.urntt.version.command.form;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import com.urntt.version.command.Tally;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.data.EffectNames;
import com.urntt.version.feature.Features;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;

/**
 * {@link Features#COMMAND_FORMS}: {@code /effect give <entities> <effect> [<seconds>|infinite] [<level>] [<without particles>]}
 * and {@code /effect clear [<entities>] [<effect>]}.
 */
final class EffectForms {
	static final String[] WORDS = {"clear", "give"};
	private static final int MOST_SECONDS = 1000000;
	private static final int HIGHEST_LEVEL = 255;
	private static final int TICKS = 20;
	private static final int USUAL_TICKS = 600;

	private EffectForms() {
	}

	static int run(final CommandSource source, final CommandReader reader) throws CommandException {
		if (reader.choice(WORDS).equals("give")) {
			return give(source, reader);
		}
		Selector selector = reader.hasNextPart() ? Selector.read(reader) : null;
		Potion effect = selector != null && reader.hasNextPart() ? readEffect(reader) : null;
		reader.end();
		List<Entity> entities = selector == null ? Collections.singletonList(source.needEntity()) : selector.need(source);
		return clear(source, entities, effect);
	}

	private static Potion readEffect(final CommandReader reader) throws CommandException {
		int start = reader.place();
		String name = reader.name(EffectNames::all);
		Potion effect = EffectNames.find(name);
		if (effect == null) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.effect", name);
		}
		return effect;
	}

	private static int give(final CommandSource source, final CommandReader reader) throws CommandException {
		reader.nextPart();
		Selector selector = Selector.read(reader);
		reader.nextPart();
		Potion effect = readEffect(reader);
		int duration = effect.isInstant() ? 1 : USUAL_TICKS;
		int level = 0;
		boolean hasParticles = true;
		if (reader.hasNextPart()) {
			reader.suggest("infinite");
			if (reader.isNext("infinite")) {
				// 1.8.9 has no end that never comes, but this is more than three years.
				duration = Integer.MAX_VALUE;
			} else {
				int seconds = reader.whole(1, MOST_SECONDS);
				duration = effect.isInstant() ? seconds : seconds * TICKS;
			}
			if (reader.hasNextPart()) {
				level = reader.whole(0, HIGHEST_LEVEL);
				hasParticles = !reader.hasNextPart() || !reader.flag();
			}
		}
		reader.end();
		Tally tally = new Tally();
		for (Entity entity : selector.need(source)) {
			tally.add(entity.getDisplayName(), entity instanceof EntityLivingBase
					&& give((EntityLivingBase) entity, new PotionEffect(effect.id, duration, level, false, hasParticles)));
		}
		if (tally.isEmpty()) {
			throw Replies.failure(source, "commands.version.effect.give.failed");
		}
		Replies.announce(source, tally.isOne() ? "commands.version.effect.give.success.single" : "commands.version.effect.give.success.multiple",
				new ChatComponentTranslation(effect.getName()), tally.subject());
		return tally.total();
	}

	/** Answers with whether the entity did not have it already, or something stronger. */
	private static boolean give(final EntityLivingBase entity, final PotionEffect effect) {
		if (!entity.isPotionApplicable(effect)) {
			return false;
		}
		PotionEffect old = entity.getActivePotionEffect(Potion.potionTypes[effect.getPotionID()]);
		// The game changes the effect that is already there.
		PotionEffect before = old == null ? null : new PotionEffect(old);
		entity.addPotionEffect(effect);
		return before == null || !before.equals(entity.getActivePotionEffect(Potion.potionTypes[effect.getPotionID()]));
	}

	private static int clear(final CommandSource source, final List<Entity> entities, final Potion effect) throws CommandException {
		Tally tally = new Tally();
		for (Entity entity : entities) {
			boolean isCleared = false;
			if (entity instanceof EntityLivingBase) {
				EntityLivingBase living = (EntityLivingBase) entity;
				List<PotionEffect> active = new ArrayList<>(living.getActivePotionEffects());
				for (PotionEffect one : active) {
					if (effect == null || one.getPotionID() == effect.id) {
						living.removePotionEffect(one.getPotionID());
						isCleared = true;
					}
				}
			}
			tally.add(entity.getDisplayName(), isCleared);
		}
		if (tally.isEmpty()) {
			throw Replies.failure(source, effect == null ? "commands.version.effect.clear.everything.failed"
					: "commands.version.effect.clear.specific.failed");
		}
		if (effect == null) {
			Replies.announce(source, tally.isOne() ? "commands.version.effect.clear.everything.success.single"
					: "commands.version.effect.clear.everything.success.multiple", tally.subject());
		} else {
			Replies.announce(source, tally.isOne() ? "commands.version.effect.clear.specific.success.single"
					: "commands.version.effect.clear.specific.success.multiple", new ChatComponentTranslation(effect.getName()), tally.subject());
		}
		return tally.total();
	}
}
