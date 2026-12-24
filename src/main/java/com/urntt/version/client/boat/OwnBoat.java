package com.urntt.version.client.boat;

import com.urntt.version.boat.Boats;
import com.urntt.version.boat.RowedBoat;
import com.urntt.version.client.sound.NewerSounds;
import com.urntt.version.network.BoatPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;

/** The newer boat that this client's player rows, see {@link RowedBoat}. */
public final class OwnBoat {
	private static boolean isRowing;

	private OwnBoat() {
	}

	/** Whether the player's hands are at the oars, so that they do nothing else. */
	public static boolean isRowing() {
		return isRowing;
	}

	/** Called at the end of each of the client's ticks: tells the server where the boat is now, and how it is rowed next. */
	public static void tick(final Minecraft client) {
		EntityPlayerSP player = client.thePlayer;
		RowedBoat boat = player == null ? null : rowed(player);
		if (boat == null) {
			isRowing = false;
		} else if (!client.isGamePaused()) {
			GameSettings settings = client.gameSettings;
			boolean left = settings.keyBindLeft.isKeyDown();
			boolean right = settings.keyBindRight.isKeyDown();
			boolean forwards = settings.keyBindForward.isKeyDown();
			boolean backwards = settings.keyBindBack.isKeyDown();
			isRowing = left || right || forwards || backwards;
			boat.steer(left, right, forwards, backwards);
			PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
			boat.describe().write(buffer);
			player.sendQueue.addToSendQueue(new C17PacketCustomPayload(BoatPayload.ROWED_CHANNEL, buffer));
		}
	}

	/** The server does not believe where the boat is. */
	public static void onCorrected(final BoatPayload told) {
		EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
		RowedBoat boat = player == null ? null : rowed(player);
		if (boat != null) {
			boat.onCorrected(told);
		}
	}

	/** The newer boat that {@code player} rows, or {@code null}. */
	private static RowedBoat rowed(final EntityPlayerSP player) {
		return player.ridingEntity instanceof EntityBoat && Boats.of(player) != null ? RowedBoat.of((EntityBoat) player.ridingEntity) : null;
	}

	public static void playOar(final boolean isInWater, final double x, final double y, final double z) {
		NewerSounds.play(isInWater ? NewerSounds.PADDLE_WATER : NewerSounds.PADDLE_LAND, x, y, z, 1.0F,
				0.8F + 0.4F * Minecraft.getMinecraft().theWorld.rand.nextFloat());
	}
}
