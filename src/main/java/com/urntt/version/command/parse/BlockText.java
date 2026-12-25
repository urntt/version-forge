package com.urntt.version.command.parse;

import com.urntt.version.data.Fields;
import com.urntt.version.water.Waterlogging;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandException;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/** A block as newer commands name it, with 1.8.9's names: {@code wool[color=red]} or {@code chest[facing=north]{Items:[]}}. */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class BlockText {
	private static final String WATERLOGGED = "waterlogged";
	private static final int UPDATE_CLIENTS = 2;
	private static final int WITHOUT_RENDER = 4;

	private final Block block;
	private final Map<IProperty, Comparable> properties = new LinkedHashMap<>();
	private final Boolean isWaterlogged;
	private final NBTTagCompound data;

	private BlockText(final Block block, final Map<IProperty, Comparable> properties, final Boolean isWaterlogged, final NBTTagCompound data) {
		this.block = block;
		this.properties.putAll(properties);
		this.isWaterlogged = isWaterlogged;
		this.data = data;
	}

	/** Whether {@code text} says more than a name. */
	public static boolean isNewer(final String text) {
		return text.matches("[\\w:.-]+[\\[{].*");
	}

	public static BlockText read(final CommandReader reader) throws CommandException {
		int start = reader.place();
		String name = reader.name(BlockText::names);
		ResourceLocation id = new ResourceLocation(name);
		if (name.isEmpty() || !Block.blockRegistry.containsKey(id)) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.block", name);
		}
		Block block = Block.blockRegistry.getObject(id);
		Map<IProperty, Comparable> properties = new LinkedHashMap<>();
		Boolean isWaterlogged = null;
		if (reader.skip('[')) {
			reader.skipSpaces();
			while (reader.hasNext() && reader.peek() != ']') {
				int place = reader.place();
				reader.suggest(() -> propertyNames(block));
				String key = reader.string();
				IProperty property = property(block, key);
				if (property == null && !isWaterProperty(block, key)) {
					reader.goTo(place);
					throw reader.error("commands.version.parse.block_property", name, key);
				}
				if (property == null ? isWaterlogged != null : properties.containsKey(property)) {
					reader.goTo(place);
					throw reader.error("commands.version.parse.block_twice", key, name);
				}
				reader.skipSpaces();
				reader.expect('=');
				reader.skipSpaces();
				if (property == null) {
					isWaterlogged = reader.flag();
				} else {
					reader.suggest(() -> valueNames(property));
					String text = reader.string();
					Comparable value = value(property, text);
					if (value == null) {
						throw reader.error("commands.version.parse.block_value", name, text, key);
					}
					properties.put(property, value);
				}
				reader.skipSpaces();
				if (!reader.skip(',')) {
					break;
				}
				reader.skipSpaces();
			}
			if (!reader.skip(']')) {
				throw reader.error("commands.version.parse.block_end");
			}
		}
		return new BlockText(block, properties, isWaterlogged, reader.peek() == '{' ? Snbt.readCompound(reader) : null);
	}

	private static List<String> names() {
		return Block.blockRegistry.getKeys().stream().map(id -> Fields.plain(id.toString())).collect(Collectors.toList());
	}

	private static List<String> propertyNames(final Block block) {
		List<String> names = new ArrayList<>();
		for (IProperty property : (Collection<IProperty>) (Collection) block.getBlockState().getProperties()) {
			names.add(property.getName());
		}
		if (isWaterProperty(block, WATERLOGGED)) {
			names.add(WATERLOGGED);
		}
		return names;
	}

	private static List<String> valueNames(final IProperty property) {
		List<String> names = new ArrayList<>();
		for (Comparable value : (Collection<Comparable>) property.getAllowedValues()) {
			names.add(property.getName(value).toLowerCase(Locale.ROOT));
		}
		return names;
	}

	private static boolean isWaterProperty(final Block block, final String key) {
		return key.equals(WATERLOGGED) && Waterlogging.canHold(block.getDefaultState());
	}

	private static IProperty property(final Block block, final String name) {
		for (IProperty property : (Collection<IProperty>) (Collection) block.getBlockState().getProperties()) {
			if (property.getName().equals(name)) {
				return property;
			}
		}
		return null;
	}

	private static Comparable value(final IProperty property, final String text) {
		for (Comparable value : (Collection<Comparable>) property.getAllowedValues()) {
			if (property.getName(value).toLowerCase(Locale.ROOT).equals(text)) {
				return value;
			}
		}
		return null;
	}

	public Block block() {
		return this.block;
	}

	public NBTTagCompound data() {
		return this.data;
	}

	/** The state to place, which has the usual values for what is not said. */
	public IBlockState state() {
		IBlockState state = this.block.getDefaultState();
		for (Map.Entry<IProperty, Comparable> property : this.properties.entrySet()) {
			state = state.withProperty(property.getKey(), property.getValue());
		}
		return state;
	}

	/** Whether there is a block like this; only what is said counts. */
	public boolean isAt(final World world, final BlockPos pos) {
		IBlockState state = world.getBlockState(pos);
		if (state.getBlock() != this.block) {
			return false;
		}
		IBlockState actual = this.properties.isEmpty() ? state : this.block.getActualState(state, world, pos);
		for (Map.Entry<IProperty, Comparable> property : this.properties.entrySet()) {
			if (!actual.getValue(property.getKey()).equals(property.getValue())) {
				return false;
			}
		}
		if (this.isWaterlogged != null && Waterlogging.isIn(world, pos) != this.isWaterlogged) {
			return false;
		}
		if (this.data == null) {
			return true;
		}
		TileEntity entity = world.getTileEntity(pos);
		return entity != null && NBTUtil.func_181123_a(this.data, dataOf(entity), true);
	}

	public static NBTTagCompound dataOf(final TileEntity entity) {
		NBTTagCompound data = new NBTTagCompound();
		entity.writeToNBT(data);
		return data;
	}

	/** Gives a block entity other data, but leaves it where it is. */
	public static void change(final World world, final TileEntity entity, final NBTTagCompound data) {
		data.setInteger("x", entity.getPos().getX());
		data.setInteger("y", entity.getPos().getY());
		data.setInteger("z", entity.getPos().getZ());
		entity.readFromNBT(data);
		entity.markDirty();
		world.markBlockForUpdate(entity.getPos());
	}

	/** Puts the block there without telling its neighbors, and answers with whether that changed something. */
	public boolean place(final World world, final BlockPos pos) {
		TileEntity old = world.getTileEntity(pos);
		if (old != null) {
			if (old instanceof IInventory) {
				((IInventory) old).clear();
			}
			world.setBlockState(pos, Blocks.barrier.getDefaultState(), this.block == Blocks.barrier ? UPDATE_CLIENTS : WITHOUT_RENDER);
		}
		boolean isChanged = world.setBlockState(pos, this.state(), UPDATE_CLIENTS);
		if (this.isWaterlogged != null && Waterlogging.isIn(world, pos) != this.isWaterlogged) {
			if (this.isWaterlogged) {
				Waterlogging.add(world, pos);
			} else {
				Waterlogging.remove(world, pos);
			}
			isChanged = true;
		}
		TileEntity entity = this.data == null ? null : world.getTileEntity(pos);
		if (entity != null) {
			NBTTagCompound changed = dataOf(entity);
			NBTTagCompound before = (NBTTagCompound) changed.copy();
			changed.merge((NBTTagCompound) this.data.copy());
			if (!changed.equals(before)) {
				change(world, entity, changed);
				isChanged = true;
			}
		}
		return isChanged || old != null;
	}

	/** The block's metadata, which 1.8.9's commands take. */
	public int metadata() {
		return this.block.getMetaFromState(this.state());
	}

	@Override
	public String toString() {
		return Block.blockRegistry.getNameForObject(this.block).toString();
	}
}
