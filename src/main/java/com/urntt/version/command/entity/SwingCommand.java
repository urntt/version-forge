package com.urntt.version.command.entity;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.ReadCommand;
import com.urntt.version.command.Replies;
import com.urntt.version.command.Tally;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.feature.Features;
import com.urntt.version.hand.Offhand;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S0BPacketAnimation;

/** {@link Features#ENTITY_COMMANDS}: {@code /swing [<entities> [mainhand|offhand]]} lets them swing an arm. */
public final class SwingCommand extends ReadCommand {
	private static final int OPERATOR = 2;
	private static final int SWING = 0;

	public SwingCommand() {
		super(Features.ENTITY_COMMANDS, "swing", OPERATOR);
	}

	@Override
	protected int run(final CommandSource source, final CommandReader reader) throws CommandException {
		Selector selector = reader.hasNextPart() ? Selector.read(reader) : null;
		boolean isOffhand = selector != null && reader.hasNextPart() && reader.choice("mainhand", "offhand").equals("offhand");
		reader.end();
		List<Entity> entities = selector == null ? Collections.singletonList(source.needEntity()) : selector.need(source);
		Tally tally = new Tally();
		for (Entity entity : entities) {
			if (entity instanceof EntityLivingBase) {
				swing((EntityLivingBase) entity, isOffhand);
				tally.add(entity.getDisplayName(), true);
			}
		}
		if (tally.isEmpty()) {
			throw Replies.failure(source, "commands.version.swing.failed.notliving");
		}
		Replies.announce(source, tally.isOne() ? "commands.version.swing.success.single" : "commands.version.swing.success.multiple", tally.subject());
		return tally.total();
	}

	private static void swing(final EntityLivingBase entity, final boolean isOffhand) {
		if (!(entity instanceof EntityPlayerMP)) {
			entity.swingItem();
			return;
		}
		EntityPlayerMP player = (EntityPlayerMP) entity;
		if (isOffhand && Offhand.applies(player)) {
			Offhand.act(player, player::swingItem);
		} else {
			player.swingItem();
		}
		// The game only tells the others.
		player.playerNetServerHandler.sendPacket(new S0BPacketAnimation(player, SWING));
	}
}
