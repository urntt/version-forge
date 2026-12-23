package com.urntt.version.client.hud;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.client.hud.KeyBindingAccessor;
import java.io.File;
import java.io.IOException;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * {@link Features#SAVED_HOTBARS}: nine hotbars that a player in creative mode saves and loads with two keys and the number
 * keys, as in 26.4.1 ({@code HotbarManager}). They are the same in every world.
 *
 * <p>26.4.1 keeps them in {@code hotbar.nbt}, in a form 1.8.9 cannot read, so the mod has its own file.
 */
public final class SavedHotbars {
	public static final String SAVE_KEY_NAME = "key.version.save_hotbar";
	public static final String LOAD_KEY_NAME = "key.version.load_hotbar";
	/** With the names of the two keys that load the hotbar. */
	public static final String SAVED_MESSAGE_KEY = "message.version.hotbar_saved";
	private static final Logger LOGGER = LogManager.getLogger(VersionMod.MOD_ID);
	private static final String FILE_NAME = "version-hotbars.nbt";
	private static final String SLOT_KEY = "Slot";
	/** Where the hotbar starts in the player's inventory screen, which is how creative mode names slots to the server. */
	private static final int FIRST_SLOT = 36;
	/** Mouse buttons are key codes from this one on. */
	private static final int FIRST_MOUSE_BUTTON = -100;

	private final File file;
	private final KeyBinding saveKey;
	private final KeyBinding loadKey;
	/** A list of items for each number that has a hotbar, or {@code null} before the file is read. */
	private NBTTagCompound hotbars;

	public SavedHotbars(final File configDirectory, final String keyCategory) {
		this.file = new File(configDirectory, FILE_NAME);
		this.saveKey = sharedKey(SAVE_KEY_NAME, Keyboard.KEY_C, keyCategory);
		this.loadKey = sharedKey(LOAD_KEY_NAME, Keyboard.KEY_X, keyCategory);
	}

	/**
	 * In 1.8.9, only the last of several key bindings with the same key hears of it. These only matter together with a number
	 * key in creative mode, so they leave the key to any other, such as the zoom of another mod, and look at the key itself.
	 */
	private static KeyBinding sharedKey(final String name, final int key, final String category) {
		KeyBinding binding = new KeyBinding(name, key, category);
		ClientRegistry.registerKeyBinding(binding);
		List<KeyBinding> all = KeyBindingAccessor.version$all();
		all.remove(binding);
		all.add(0, binding);
		KeyBinding.resetKeyBindingArrayAndHash();
		return binding;
	}

	/** Whether a number key saves or loads a hotbar right now instead of selecting a slot; it does so then. */
	public boolean handle(final int index) {
		Minecraft minecraft = Minecraft.getMinecraft();
		if (VersionRules.client(Features.SAVED_HOTBARS) != GameVersion.V26_4_1 || minecraft.currentScreen != null
				|| !minecraft.thePlayer.capabilities.isCreativeMode) {
			return false;
		}
		if (isHeld(this.loadKey)) {
			this.load(index, minecraft);
		} else if (isHeld(this.saveKey)) {
			this.save(index, minecraft);
		} else {
			return false;
		}
		return true;
	}

	private static boolean isHeld(final KeyBinding binding) {
		int key = binding.getKeyCode();
		return key < 0 ? Mouse.isButtonDown(key - FIRST_MOUSE_BUTTON) : key != Keyboard.KEY_NONE && Keyboard.isKeyDown(key);
	}

	private void load(final int index, final Minecraft minecraft) {
		ItemStack[] items = new ItemStack[InventoryPlayer.getHotbarSize()];
		NBTTagList saved = this.hotbars().getTagList(Integer.toString(index), Constants.NBT.TAG_COMPOUND);
		for (int i = 0; i < saved.tagCount(); i++) {
			NBTTagCompound tag = saved.getCompoundTagAt(i);
			int slot = tag.getByte(SLOT_KEY);
			if (slot >= 0 && slot < items.length) {
				// Nothing if the item belongs to a mod that is gone.
				items[slot] = ItemStack.loadItemStackFromNBT(tag);
			}
		}
		EntityPlayerSP player = minecraft.thePlayer;
		for (int slot = 0; slot < items.length; slot++) {
			player.inventory.setInventorySlotContents(slot, items[slot]);
			minecraft.playerController.sendSlotPacket(items[slot], FIRST_SLOT + slot);
		}
		player.inventoryContainer.detectAndSendChanges();
	}

	private void save(final int index, final Minecraft minecraft) {
		NBTTagList items = new NBTTagList();
		for (int slot = 0; slot < InventoryPlayer.getHotbarSize(); slot++) {
			ItemStack stack = minecraft.thePlayer.inventory.getStackInSlot(slot);
			if (stack != null) {
				NBTTagCompound tag = new NBTTagCompound();
				tag.setByte(SLOT_KEY, (byte) slot);
				items.appendTag(stack.writeToNBT(tag));
			}
		}
		this.hotbars().setTag(Integer.toString(index), items);
		try {
			CompressedStreamTools.safeWrite(this.hotbars(), this.file);
		} catch (IOException e) {
			LOGGER.error("Could not save the hotbars to {}", this.file, e);
		}
		minecraft.ingameGUI.setRecordPlaying(I18n.format(SAVED_MESSAGE_KEY, GameSettings.getKeyDisplayString(this.loadKey.getKeyCode()),
				GameSettings.getKeyDisplayString(minecraft.gameSettings.keyBindsHotbar[index].getKeyCode())), false);
	}

	private NBTTagCompound hotbars() {
		if (this.hotbars == null) {
			this.hotbars = new NBTTagCompound();
			try {
				NBTTagCompound read = CompressedStreamTools.read(this.file);
				if (read != null) {
					this.hotbars = read;
				}
			} catch (IOException | RuntimeException e) {
				LOGGER.error("Could not read the hotbars in {}", this.file, e);
			}
		}
		return this.hotbars;
	}
}
