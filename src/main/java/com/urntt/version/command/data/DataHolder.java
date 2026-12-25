package com.urntt.version.command.data;

import com.urntt.version.command.CommandSource;
import com.urntt.version.command.Replies;
import com.urntt.version.command.parse.BlockText;
import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.command.parse.Coordinates;
import com.urntt.version.command.parse.EntityData;
import com.urntt.version.command.parse.Selector;
import com.urntt.version.data.Fields;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;

/** What commands read and change data of: a block, an entity, or a named storage. */
public abstract class DataHolder {
	private final String modifiedKey;
	private final String queryKey;
	private final String getKey;
	private final Object[] names;

	private DataHolder(final String modifiedKey, final String queryKey, final String getKey, final Object... names) {
		this.modifiedKey = modifiedKey;
		this.queryKey = queryKey;
		this.getKey = getKey;
		this.names = names;
	}

	/** A copy of the data. */
	public abstract NBTTagCompound get();

	public abstract void set(CommandSource source, NBTTagCompound data) throws CommandException;

	public void tellModified(final CommandSource source) {
		Replies.announce(source, this.modifiedKey, this.names);
	}

	public void tellData(final CommandSource source, final Object data) {
		Replies.tell(source, this.queryKey, this.with(data));
	}

	public void tellNumber(final CommandSource source, final Object path, final String scale, final int number) {
		Object[] args = new Object[this.names.length + 3];
		args[0] = path;
		System.arraycopy(this.names, 0, args, 1, this.names.length);
		args[args.length - 2] = scale;
		args[args.length - 1] = number;
		Replies.tell(source, this.getKey, args);
	}

	private Object[] with(final Object last) {
		Object[] args = new Object[this.names.length + 1];
		System.arraycopy(this.names, 0, args, 0, this.names.length);
		args[args.length - 1] = last;
		return args;
	}

	/** Reads which one is meant. */
	public static Reference read(final CommandReader reader) throws CommandException {
		String kind = reader.choice("block", "entity", "storage");
		reader.nextPart();
		switch (kind) {
		case "block":
			Coordinates pos = Coordinates.read(reader);
			return source -> new BlockHolder(source, pos.loadedAt(source));
		case "entity":
			Selector selector = Selector.readOne(reader);
			return source -> new EntityHolder(selector.needOne(source));
		default:
			ResourceLocation id = new ResourceLocation(reader.name(() -> Storages.get().names()));
			return source -> new StorageHolder(id);
		}
	}

	/** Which one is meant, wherever the command runs. */
	@FunctionalInterface
	public interface Reference {
		DataHolder in(CommandSource source) throws CommandException;
	}

	private static final class BlockHolder extends DataHolder {
		private final TileEntity block;

		private BlockHolder(final CommandSource source, final BlockPos pos) throws CommandException {
			super("commands.version.data.block.modified", "commands.version.data.block.query", "commands.version.data.block.get", pos.getX(),
					pos.getY(), pos.getZ());
			this.block = source.getEntityWorld().getTileEntity(pos);
			if (this.block == null) {
				throw Replies.failure(source, "commands.version.data.block.invalid");
			}
		}

		@Override
		public NBTTagCompound get() {
			return BlockText.dataOf(this.block);
		}

		@Override
		public void set(final CommandSource source, final NBTTagCompound data) {
			BlockText.change(this.block.getWorld(), this.block, data);
		}
	}

	private static final class EntityHolder extends DataHolder {
		private final Entity entity;

		private EntityHolder(final Entity entity) {
			super("commands.version.data.entity.modified", "commands.version.data.entity.query", "commands.version.data.entity.get",
					entity.getDisplayName());
			this.entity = entity;
		}

		@Override
		public NBTTagCompound get() {
			return EntityData.of(this.entity);
		}

		@Override
		public void set(final CommandSource source, final NBTTagCompound data) throws CommandException {
			if (this.entity instanceof EntityPlayer) {
				throw Replies.failure(source, "commands.version.data.entity.invalid");
			}
			EntityData.change(this.entity, data);
		}
	}

	private static final class StorageHolder extends DataHolder {
		private final ResourceLocation id;

		private StorageHolder(final ResourceLocation id) {
			super("commands.version.data.storage.modified", "commands.version.data.storage.query", "commands.version.data.storage.get",
					Fields.plain(id.toString()));
			this.id = id;
		}

		@Override
		public NBTTagCompound get() {
			return Storages.get().of(this.id);
		}

		@Override
		public void set(final CommandSource source, final NBTTagCompound data) {
			Storages.get().put(this.id, data);
		}
	}
}
