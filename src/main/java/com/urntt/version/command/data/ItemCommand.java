package com.urntt.version.command.data;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.Tally;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.feature.Features;
import com.urntt.version.text.ServerTexts;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.command.CommandException;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;

/**
 * {@link Features#DATA_COMMANDS}: {@code /item replace|fill|override <holder> <slots>} puts given items, or those from other
 * places, into any places of blocks and entities.
 */
public final class ItemCommand extends ReadCommand {
	private static final int OPERATOR = 2;

	public ItemCommand() {
		super(Features.DATA_COMMANDS, "item", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		Mode mode = Mode.valueOf(reader.choice("fill", "override", "replace").toUpperCase(Locale.ROOT));
		reader.nextPart();
		ItemHolder.Reference target = ItemHolder.read(reader);
		reader.nextPart();
		ItemSlots.Named slots = ItemSlots.read(reader);
		reader.nextPart();
		if (reader.choice("from", "with").equals("with")) {
			reader.nextPart();
			ItemStack stack = ItemText.read(reader);
			reader.end();
			return place(source, mode, target.in(source, "commands.version.item.target.not_a_container"), slots, Collections.singletonList(stack),
					name(source, stack));
		}
		reader.nextPart();
		ItemHolder.Reference from = ItemHolder.read(reader);
		reader.nextPart();
		ItemSlots.Named fromSlots = ItemSlots.read(reader);
		reader.end();
		List<ItemHolder> givers = from.in(source, "commands.version.item.source.not_a_container");
		List<ItemStack> items = ItemHolder.copies(givers, fromSlots.slots);
		if (items.isEmpty() && mode != Mode.OVERRIDE) {
			throw Replies.failure(source, "commands.version.item.source.no_such_slot", fromSlots.name);
		}
		return place(source, mode, target.in(source, "commands.version.item.target.not_a_container"), slots, items, null);
	}

	private static Object name(final CommandSource source, final ItemStack stack) {
		return stack == null ? ServerTexts.translatable(source, "commands.version.item.nothing") : stack.getChatComponent();
	}

	/** @param name what the only item is called, null if the items come from somewhere else */
	private static int place(final CommandSource source, final Mode mode, final List<ItemHolder> targets, final ItemSlots.Named slots,
			final List<ItemStack> items, final Object name) throws CommandException {
		Tally tally = new Tally();
		boolean hasSlots = false;
		for (ItemHolder target : targets) {
			int next = 0;
			int placed = 0;
			for (int slot : slots.slots) {
				if (!target.has(slot)) {
					continue;
				}
				hasSlots = true;
				if (!mode.hasNext(next, items.size())) {
					break;
				}
				if (target.set(slot, mode.item(items, next++))) {
					placed++;
				}
			}
			tally.add(target.entity() == null ? target : target.entity().getDisplayName(), placed);
		}
		if (!hasSlots) {
			throw Replies.failure(source, "commands.version.item.target.no_such_slot", slots.name);
		}
		if (tally.isEmpty()) {
			throw name == null ? Replies.failure(source, "commands.version.item.target.failed")
					: Replies.failure(source, "commands.version.item.target.failed.known_item", name);
		}
		tell(source, targets.get(0), tally, name);
		return tally.total();
	}

	private static void tell(final CommandSource source, final ItemHolder first, final Tally tally, final Object name) {
		if (first instanceof ItemHolder.BlockHolder) {
			BlockPos pos = ((ItemHolder.BlockHolder) first).pos;
			if (name == null) {
				Replies.announce(source, "commands.version.item.block.replace.success", tally.total(), pos.getX(), pos.getY(), pos.getZ());
			} else {
				Replies.announce(source, "commands.version.item.block.replace.success.known_item", tally.total(), pos.getX(), pos.getY(), pos.getZ(),
						name);
			}
		} else if (tally.isOne()) {
			if (name == null) {
				Replies.announce(source, "commands.version.item.entity.replace.success.single", tally.total(), tally.subject());
			} else {
				Replies.announce(source, "commands.version.item.entity.replace.success.single.known_item", tally.total(), tally.subject(), name);
			}
		} else if (name == null) {
			Replies.announce(source, "commands.version.item.entity.replace.success.multiple", tally.subject());
		} else {
			Replies.announce(source, "commands.version.item.entity.replace.success.multiple.known_item", tally.subject(), name);
		}
	}

	/** What happens if there are fewer items than places. */
	private enum Mode {
		/** The other places keep what they have. */
		REPLACE,
		/** The items start again. */
		FILL,
		/** The other places become empty. */
		OVERRIDE;

		private boolean hasNext(final int index, final int count) {
			return this != REPLACE || index < count;
		}

		private ItemStack item(final List<ItemStack> items, final int index) {
			return this == FILL ? items.get(index % items.size()) : index < items.size() ? items.get(index) : null;
		}
	}
}
