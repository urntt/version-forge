package com.urntt.version.command.show;

import com.urntt.version.text.ServerTexts;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.event.HoverEvent;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants;

/** A bar that commands have made. */
public final class BossBar {
	public final ResourceLocation id;
	private final Set<UUID> players = new LinkedHashSet<>();
	private IChatComponent name;
	private Color color = Color.WHITE;
	private Style style = Style.PROGRESS;
	private int value;
	private int max = 100;
	private boolean isVisible = true;

	BossBar(final ResourceLocation id, final IChatComponent name) {
		this.id = id;
		this.name = name;
	}

	public IChatComponent name() {
		return this.name;
	}

	/** How messages call it: its name in its color, with its id for those who point at it. */
	public IChatComponent title() {
		IChatComponent title = ServerTexts.inBrackets(this.name);
		title.getChatStyle().setColor(this.color.text).setChatHoverEvent(
				new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ChatComponentText(this.id.toString()))).setInsertion(this.id.toString());
		return title;
	}

	public Color color() {
		return this.color;
	}

	public Style style() {
		return this.style;
	}

	public int value() {
		return this.value;
	}

	public int max() {
		return this.max;
	}

	public boolean isVisible() {
		return this.isVisible;
	}

	/** Which part of it is full. */
	public float progress() {
		return Math.min(Math.max((float) this.value / this.max, 0.0F), 1.0F);
	}

	public boolean isSeenBy(final EntityPlayerMP player) {
		return this.isVisible && this.players.contains(player.getUniqueID());
	}

	/** Its players who are there. */
	public List<EntityPlayerMP> players() {
		return MinecraftServer.getServer().getConfigurationManager().getPlayerList().stream()
				.filter(player -> this.players.contains(player.getUniqueID())).collect(Collectors.toList());
	}

	void setName(final IChatComponent newName) {
		this.name = newName;
		BossBars.change();
	}

	void setColor(final Color newColor) {
		this.color = newColor;
		BossBars.change();
	}

	void setStyle(final Style newStyle) {
		this.style = newStyle;
		BossBars.change();
	}

	public void setValue(final int newValue) {
		this.value = newValue;
		BossBars.change();
	}

	public void setMax(final int newMax) {
		this.max = newMax;
		BossBars.change();
	}

	void setVisible(final boolean isNowVisible) {
		this.isVisible = isNowVisible;
		BossBars.change();
	}

	/** Answers with whether these are others than before. */
	boolean setPlayers(final List<EntityPlayerMP> newPlayers) {
		Set<UUID> ids = newPlayers.stream().map(EntityPlayerMP::getUniqueID).collect(Collectors.toCollection(LinkedHashSet::new));
		if (ids.equals(this.players)) {
			return false;
		}
		this.players.clear();
		this.players.addAll(ids);
		BossBars.change();
		return true;
	}

	NBTTagCompound write() {
		NBTTagCompound nbt = new NBTTagCompound();
		nbt.setString("Name", IChatComponent.Serializer.componentToJson(this.name));
		nbt.setString("Color", this.color.id());
		nbt.setString("Overlay", this.style.id());
		nbt.setInteger("Value", this.value);
		nbt.setInteger("Max", this.max);
		nbt.setBoolean("Visible", this.isVisible);
		NBTTagList list = new NBTTagList();
		this.players.forEach(player -> list.appendTag(new NBTTagString(player.toString())));
		nbt.setTag("Players", list);
		return nbt;
	}

	static BossBar read(final ResourceLocation id, final NBTTagCompound nbt) {
		BossBar bar = new BossBar(id, IChatComponent.Serializer.jsonToComponent(nbt.getString("Name")));
		bar.color = Color.find(nbt.getString("Color"));
		bar.style = Style.find(nbt.getString("Overlay"));
		bar.value = nbt.getInteger("Value");
		bar.max = nbt.getInteger("Max");
		bar.isVisible = nbt.getBoolean("Visible");
		NBTTagList list = nbt.getTagList("Players", Constants.NBT.TAG_STRING);
		for (int index = 0; index < list.tagCount(); index++) {
			bar.players.add(UUID.fromString(list.getStringTagAt(index)));
		}
		return bar;
	}

	/** Its color, and the one that its name has in messages. */
	public enum Color {
		PINK(EnumChatFormatting.RED), BLUE(EnumChatFormatting.BLUE), RED(EnumChatFormatting.DARK_RED), GREEN(EnumChatFormatting.GREEN),
		YELLOW(EnumChatFormatting.YELLOW), PURPLE(EnumChatFormatting.DARK_BLUE), WHITE(EnumChatFormatting.WHITE);

		private final EnumChatFormatting text;

		Color(final EnumChatFormatting text) {
			this.text = text;
		}

		public String id() {
			return this.name().toLowerCase(Locale.ROOT);
		}

		static Color find(final String id) {
			for (Color color : values()) {
				if (color.id().equals(id)) {
					return color;
				}
			}
			return WHITE;
		}
	}

	/** Into how many parts it is divided. */
	public enum Style {
		PROGRESS, NOTCHED_6, NOTCHED_10, NOTCHED_12, NOTCHED_20;

		public String id() {
			return this.name().toLowerCase(Locale.ROOT);
		}

		static Style find(final String id) {
			for (Style style : values()) {
				if (style.id().equals(id)) {
					return style;
				}
			}
			return PROGRESS;
		}
	}
}
