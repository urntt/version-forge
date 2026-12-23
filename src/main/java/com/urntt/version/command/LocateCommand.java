package com.urntt.version.command;

import com.urntt.version.feature.Features;
import com.urntt.version.text.ServerTexts;
import java.util.List;
import java.util.Optional;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** {@link Features#LOCATE_COMMAND}: {@code /locate structure <structure>} for the structures of 1.8.9. */
public final class LocateCommand extends NewerCommand {
	private static final String STRUCTURE = "structure";
	private static final String KEY_PREFIX = "commands.version.locate.";
	private static final String NAMESPACE = "minecraft:";
	/** What 26.4.1 writes before a group of structures, such as the villages of all biomes. */
	private static final String TAG = "#";
	private static final int OPERATOR = 2;

	public LocateCommand() {
		super(Features.LOCATE_COMMAND, "locate", OPERATOR);
	}

	@Override
	public void processCommand(final ICommandSender sender, final String[] args) throws CommandException {
		if (args.length != 2 || !args[0].equals(STRUCTURE)) {
			throw Replies.wrongUsage(sender, this.getCommandUsage(sender));
		}
		String name = args[1].startsWith(TAG) ? args[1].substring(TAG.length()) : args[1];
		Optional<Structure> structure = Structure.byId(name.startsWith(NAMESPACE) ? name.substring(NAMESPACE.length()) : name);
		if (!structure.isPresent()) {
			throw Replies.failure(sender, KEY_PREFIX + "invalid", args[1]);
		}
		World world = sender.getEntityWorld();
		BlockPos from = sender.getPosition();
		Optional<BlockPos> nearest = world instanceof WorldServer ? structure.get().findNearest((WorldServer) world, from) : Optional.empty();
		if (!nearest.isPresent()) {
			throw Replies.failure(sender, KEY_PREFIX + "not_found", args[1]);
		}
		int x = nearest.get().getX() - from.getX();
		int z = nearest.get().getZ() - from.getZ();
		Replies.tell(sender, KEY_PREFIX + "success", args[1], coordinates(sender, nearest.get()),
				MathHelper.floor_double(Math.sqrt((double) x * x + (double) z * z)));
	}

	/** They suggest a command that brings the player there. The height is up to them, as in 26.4.1. */
	private static IChatComponent coordinates(final ICommandSender sender, final BlockPos pos) {
		String text = pos.getX() + " ~ " + pos.getZ();
		IChatComponent coordinates = new ChatComponentText("[" + pos.getX() + ", ~, " + pos.getZ() + "]");
		coordinates.getChatStyle().setColor(EnumChatFormatting.GREEN)
				.setChatClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/tp " + text))
				.setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, ServerTexts.translatable(sender, KEY_PREFIX + "teleport")));
		return coordinates;
	}

	@Override
	public List<String> addTabCompletionOptions(final ICommandSender sender, final String[] args, final BlockPos pos) {
		return args.length == 1 ? getListOfStringsMatchingLastWord(args, STRUCTURE)
				: args.length == 2 && args[0].equals(STRUCTURE) ? getListOfStringsMatchingLastWord(args, Structure.ids()) : null;
	}
}
