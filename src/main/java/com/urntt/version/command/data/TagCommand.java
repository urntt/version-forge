package com.urntt.version.command.data;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.Tags;
import com.urntt.version.command.Tally;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.feature.Features;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;

/** {@link Features#DATA_COMMANDS}: {@code /tag <entities> add|remove|list} for words that entities carry. */
public final class TagCommand extends ReadCommand {
	private static final int OPERATOR = 2;

	public TagCommand() {
		super(Features.DATA_COMMANDS, "tag", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		Selector selector = Selector.read(reader);
		reader.nextPart();
		String action = reader.choice("add", "list", "remove");
		if (action.equals("list")) {
			reader.end();
			return list(source, selector.need(source));
		}
		boolean isAdded = action.equals("add");
		reader.nextPart();
		String tag = reader.word();
		if (tag.isEmpty()) {
			throw reader.error("commands.version.parse.incomplete");
		}
		reader.end();
		Tally tally = new Tally();
		for (Entity entity : selector.need(source)) {
			tally.add(entity.getDisplayName(), isAdded ? Tags.add(entity, tag) : Tags.of(entity).remove(tag));
		}
		if (tally.isEmpty()) {
			throw Replies.failure(source, isAdded ? "commands.version.tag.add.failed" : "commands.version.tag.remove.failed");
		}
		if (isAdded) {
			Replies.announce(source, tally.isOne() ? "commands.version.tag.add.success.single" : "commands.version.tag.add.success.multiple", tag,
					tally.subject());
		} else {
			Replies.announce(source, tally.isOne() ? "commands.version.tag.remove.success.single" : "commands.version.tag.remove.success.multiple", tag,
					tally.subject());
		}
		return tally.total();
	}

	private static int list(final CommandSource source, final List<Entity> entities) {
		Set<String> tags = new TreeSet<>();
		int count = 0;
		for (Entity entity : entities) {
			tags.addAll(Tags.of(entity));
			count += Tags.of(entity).size();
		}
		boolean isOne = entities.size() == 1;
		Object subject = isOne ? entities.get(0).getDisplayName() : entities.size();
		if (tags.isEmpty()) {
			Replies.tell(source, isOne ? "commands.version.tag.list.single.empty" : "commands.version.tag.list.multiple.empty", subject);
		} else {
			Replies.tell(source, isOne ? "commands.version.tag.list.single.success" : "commands.version.tag.list.multiple.success", subject, count,
					String.join(", ", tags));
		}
		return tags.size();
	}
}
