package com.urntt.version.command.show;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.command.parse.TextReader;
import com.urntt.version.feature.Features;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;

/** {@link Features#DISPLAY_COMMANDS}: {@code /bossbar} makes bars at the top of the screen that belong to no boss. */
public final class BossBarCommand extends ReadCommand {
	private static final int OPERATOR = 2;

	public BossBarCommand() {
		super(Features.DISPLAY_COMMANDS, "bossbar", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		String action = reader.choice("add", "get", "list", "remove", "set");
		if (action.equals("list")) {
			reader.end();
			return list(source);
		}
		reader.nextPart();
		if (action.equals("add")) {
			ResourceLocation id = new ResourceLocation(reader.name());
			reader.nextPart();
			IChatComponent name = TextReader.read(reader);
			reader.end();
			return add(source, id, name);
		}
		ResourceLocation id = new ResourceLocation(reader.name(() -> BossBars.get().names()));
		if (action.equals("remove")) {
			reader.end();
			BossBar bar = BossBars.get().need(source, id);
			BossBars.get().remove(bar);
			Replies.announce(source, "commands.version.bossbar.remove.success", bar.title());
			return BossBars.get().all().size();
		}
		reader.nextPart();
		if (action.equals("get")) {
			String what = reader.choice("max", "players", "value", "visible");
			reader.end();
			return tell(source, BossBars.get().need(source, id), what);
		}
		return set(source, id, reader);
	}

	private static int list(final CommandSource source) {
		Collection<BossBar> bars = BossBars.get().all();
		if (bars.isEmpty()) {
			Replies.tell(source, "commands.version.bossbar.list.bars.none");
		} else {
			Replies.tell(source, "commands.version.bossbar.list.bars.some", bars.size(),
					Replies.list(bars.stream().map(BossBar::title).collect(Collectors.toList())));
		}
		return bars.size();
	}

	private static int add(final CommandSource source, final ResourceLocation id, final IChatComponent name) throws CommandException {
		BossBar bar = BossBars.get().add(id, TextReader.resolve(source, name));
		if (bar == null) {
			throw Replies.failure(source, "commands.version.bossbar.create.failed", id.toString());
		}
		Replies.announce(source, "commands.version.bossbar.create.success", bar.title());
		return BossBars.get().all().size();
	}

	private static IChatComponent names(final Collection<EntityPlayerMP> players) {
		return Replies.list(players.stream().map(Entity::getDisplayName).collect(Collectors.toList()));
	}

	private static int tell(final CommandSource source, final BossBar bar, final String what) {
		switch (what) {
		case "max":
			Replies.announce(source, "commands.version.bossbar.get.max", bar.title(), bar.max());
			return bar.max();
		case "value":
			Replies.announce(source, "commands.version.bossbar.get.value", bar.title(), bar.value());
			return bar.value();
		case "visible":
			Replies.announce(source, bar.isVisible() ? "commands.version.bossbar.get.visible.visible" : "commands.version.bossbar.get.visible.hidden",
					bar.title());
			return bar.isVisible() ? 1 : 0;
		default:
			List<EntityPlayerMP> players = bar.players();
			if (players.isEmpty()) {
				Replies.announce(source, "commands.version.bossbar.get.players.none", bar.title());
			} else {
				Replies.announce(source, "commands.version.bossbar.get.players.some", bar.title(), players.size(), names(players));
			}
			return players.size();
		}
	}

	private static void check(final CommandSource source, final boolean isChange, final String key) throws CommandException {
		if (!isChange) {
			throw Replies.failure(source, key);
		}
	}

	private static int set(final CommandSource source, final ResourceLocation id, final CommandReader reader) throws CommandException {
		String what = reader.choice("color", "max", "name", "players", "style", "value", "visible");
		if (what.equals("players")) {
			Selector selector = reader.hasNextPart() ? Selector.readPlayers(reader) : null;
			reader.end();
			return setPlayers(source, BossBars.get().need(source, id), selector == null ? Collections.emptyList() : selector.findPlayers(source));
		}
		reader.nextPart();
		switch (what) {
		case "max":
		case "value":
			boolean isMax = what.equals("max");
			int number = reader.whole(isMax ? 1 : 0, Integer.MAX_VALUE);
			reader.end();
			return setNumber(source, BossBars.get().need(source, id), number, isMax);
		case "name":
			IChatComponent name = TextReader.read(reader);
			reader.end();
			BossBar named = BossBars.get().need(source, id);
			IChatComponent resolved = TextReader.resolve(source, name);
			check(source, !named.name().equals(resolved), "commands.version.bossbar.set.name.unchanged");
			named.setName(resolved);
			Replies.announce(source, "commands.version.bossbar.set.name.success", named.title());
			return 0;
		case "color":
			BossBar.Color color = BossBar.Color.find(reader.choice(
					Arrays.stream(BossBar.Color.values()).map(BossBar.Color::id).toArray(String[]::new)));
			reader.end();
			BossBar colored = BossBars.get().need(source, id);
			check(source, colored.color() != color, "commands.version.bossbar.set.color.unchanged");
			colored.setColor(color);
			Replies.announce(source, "commands.version.bossbar.set.color.success", colored.title());
			return 0;
		case "style":
			BossBar.Style style = BossBar.Style.find(reader.choice(
					Arrays.stream(BossBar.Style.values()).map(BossBar.Style::id).toArray(String[]::new)));
			reader.end();
			BossBar styled = BossBars.get().need(source, id);
			check(source, styled.style() != style, "commands.version.bossbar.set.style.unchanged");
			styled.setStyle(style);
			Replies.announce(source, "commands.version.bossbar.set.style.success", styled.title());
			return 0;
		default:
			boolean isVisible = reader.flag();
			reader.end();
			BossBar bar = BossBars.get().need(source, id);
			check(source, bar.isVisible() != isVisible, isVisible ? "commands.version.bossbar.set.visibility.unchanged.visible"
					: "commands.version.bossbar.set.visibility.unchanged.hidden");
			bar.setVisible(isVisible);
			Replies.announce(source, isVisible ? "commands.version.bossbar.set.visible.success.visible"
					: "commands.version.bossbar.set.visible.success.hidden", bar.title());
			return 0;
		}
	}

	private static int setNumber(final CommandSource source, final BossBar bar, final int number, final boolean isMax) throws CommandException {
		check(source, (isMax ? bar.max() : bar.value()) != number,
				isMax ? "commands.version.bossbar.set.max.unchanged" : "commands.version.bossbar.set.value.unchanged");
		if (isMax) {
			bar.setMax(number);
		} else {
			bar.setValue(number);
		}
		Replies.announce(source, isMax ? "commands.version.bossbar.set.max.success" : "commands.version.bossbar.set.value.success", bar.title(), number);
		return number;
	}

	private static int setPlayers(final CommandSource source, final BossBar bar, final List<EntityPlayerMP> players) throws CommandException {
		check(source, bar.setPlayers(players), "commands.version.bossbar.set.players.unchanged");
		if (players.isEmpty()) {
			Replies.announce(source, "commands.version.bossbar.set.players.success.none", bar.title());
		} else {
			Replies.announce(source, "commands.version.bossbar.set.players.success.some", bar.title(), players.size(), names(players));
		}
		return bar.players().size();
	}
}
