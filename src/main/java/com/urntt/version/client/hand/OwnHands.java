package com.urntt.version.client.hand;

import com.urntt.version.VersionRules;
import com.urntt.version.client.ClientProxy;
import com.urntt.version.client.SharedKeys;
import com.urntt.version.client.option.NewerOption;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.hand.Offhand;
import com.urntt.version.network.OffhandPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;

/** What the player tells the server about their hands: which one is the main hand, and when they swap their items. */
public final class OwnHands {
	public static final String SWAP_KEY_NAME = "key.version.swap_offhand";
	/** Newer servers with ViaVersion and ViaRewind have it for clients of 1.8.9. */
	private static final String SWAP_COMMAND = "/offhand";

	private final KeyBinding swapKey;
	private boolean toldLeftHanded;

	public OwnHands(final String keyCategory) {
		this.swapKey = SharedKeys.register(SWAP_KEY_NAME, Keyboard.KEY_F, keyCategory);
	}

	public boolean isSwapKey(final int keyCode) {
		return keyCode != Keyboard.KEY_NONE && keyCode == this.swapKey.getKeyCode();
	}

	/** A new server takes everyone for right-handed. */
	public void reset() {
		this.toldLeftHanded = false;
	}

	/** Called after each tick. */
	public void tick(final Minecraft client) {
		if (client.thePlayer != null && ClientProxy.controller().hasServerMod() && this.toldLeftHanded != NewerOption.MAIN_HAND.isOn()) {
			this.toldLeftHanded = !this.toldLeftHanded;
			send(client.thePlayer, OffhandPayload.mainHand(this.toldLeftHanded));
		}
	}

	@SubscribeEvent
	public void onKey(final InputEvent.KeyInputEvent event) {
		this.swapHands();
	}

	@SubscribeEvent
	public void onMouseButton(final InputEvent.MouseInputEvent event) {
		this.swapHands();
	}

	/** The server swaps the items, and then tells the client. */
	private void swapHands() {
		while (this.swapKey.isPressed()) {
			EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
			if (player.isSpectator()) {
				continue;
			}
			if (Offhand.applies(player)) {
				send(player, OffhandPayload.SWAP);
			} else if (!ClientProxy.controller().hasServerMod() && VersionRules.client(Features.OFFHAND) == GameVersion.V26_4_1) {
				player.sendChatMessage(SWAP_COMMAND);
			}
		}
	}

	/** What is sent for {@code packet}, which cannot tell that the player does it with the offhand. */
	public static Packet<?> nameHand(final Packet<?> packet) {
		EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
		OffhandPayload payload = player != null && Offhand.isActing(player) ? OffhandPayload.with(packet) : null;
		return payload == null ? packet : packet(payload);
	}

	private static void send(final EntityPlayerSP player, final OffhandPayload payload) {
		player.sendQueue.addToSendQueue(packet(payload));
	}

	private static Packet<?> packet(final OffhandPayload payload) {
		PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
		payload.write(buffer);
		return new C17PacketCustomPayload(OffhandPayload.CHANNEL, buffer);
	}
}
