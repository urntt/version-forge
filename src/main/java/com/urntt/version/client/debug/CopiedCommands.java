package com.urntt.version.client.debug;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

/** The commands that F3 copies to the clipboard, in 1.8.9's language. */
final class CopiedCommands {
	private static final String PLAYER = "Player";

	private CopiedCommands() {
	}

	/** The command that brings a player to where this one is, and lets them look the same way. */
	static void copyLocation(final Entity player) {
		GuiScreen.setClipboardString(String.format(Locale.ROOT, "/tp %.2f %.2f %.2f %.2f %.2f", player.posX, player.posY, player.posZ,
				player.rotationYaw, player.rotationPitch));
	}

	/**
	 * The command that makes another of the block or the entity under the crosshair. The integrated server knows all of its
	 * data; what the client knows is used on other servers, and while the player holds shift.
	 */
	static void copyTarget(final Minecraft minecraft, final Consumer<String> tell) {
		MovingObjectPosition target = minecraft.objectMouseOver;
		IntegratedServer server = GuiScreen.isShiftKeyDown() ? null : minecraft.getIntegratedServer();
		int dimension = minecraft.theWorld.provider.getDimensionId();
		if (target == null) {
			return;
		}
		if (target.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
			BlockPos pos = target.getBlockPos();
			String command = setBlock(pos, minecraft.theWorld.getBlockState(pos));
			if (server == null) {
				copy(command, data(minecraft.theWorld, pos), tell, DebugTexts.CLIENT_BLOCK_COPIED);
			} else {
				ask(minecraft, server, () -> data(server.worldServerForDimension(dimension), pos),
						tag -> copy(command, tag, tell, DebugTexts.SERVER_BLOCK_COPIED));
			}
		} else if (target.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
			Entity entity = target.entityHit;
			String command = summon(entity);
			if (server == null) {
				copy(command, data(entity), tell, DebugTexts.CLIENT_ENTITY_COPIED);
			} else {
				ask(minecraft, server, () -> data(server.worldServerForDimension(dimension).getEntityByID(entity.getEntityId())),
						tag -> copy(command, tag, tell, DebugTexts.SERVER_ENTITY_COPIED));
			}
		}
	}

	private static void ask(final Minecraft minecraft, final IntegratedServer server, final Supplier<NBTTagCompound> question,
			final Consumer<NBTTagCompound> onAnswer) {
		server.addScheduledTask(() -> {
			NBTTagCompound answer = question.get();
			minecraft.addScheduledTask(() -> onAnswer.accept(answer));
		});
	}

	private static void copy(final String command, final NBTTagCompound data, final Consumer<String> tell, final String message) {
		GuiScreen.setClipboardString(data == null ? command : command + " " + data);
		tell.accept(message);
	}

	/** Without what the command says itself. The data only comes after how to replace the old block. */
	private static String setBlock(final BlockPos pos, final IBlockState state) {
		return String.format(Locale.ROOT, "/setblock %d %d %d %s %d replace", pos.getX(), pos.getY(), pos.getZ(),
				Block.blockRegistry.getNameForObject(state.getBlock()), state.getBlock().getMetaFromState(state));
	}

	private static NBTTagCompound data(final World world, final BlockPos pos) {
		TileEntity tileEntity = world.getTileEntity(pos);
		if (tileEntity == null) {
			return null;
		}
		NBTTagCompound tag = new NBTTagCompound();
		tileEntity.writeToNBT(tag);
		for (String key : new String[] {"id", "x", "y", "z"}) {
			tag.removeTag(key);
		}
		return tag;
	}

	private static String summon(final Entity entity) {
		String name = EntityList.getEntityString(entity);
		return String.format(Locale.ROOT, "/summon %s %.2f %.2f %.2f", name == null ? PLAYER : name, entity.posX, entity.posY, entity.posZ);
	}

	/** {@code null} for an entity that is gone. */
	private static NBTTagCompound data(final Entity entity) {
		if (entity == null) {
			return null;
		}
		NBTTagCompound tag = new NBTTagCompound();
		entity.writeToNBT(tag);
		for (String key : new String[] {"UUIDMost", "UUIDLeast", "Pos"}) {
			tag.removeTag(key);
		}
		return tag;
	}
}
