package com.urntt.version.client.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.VersionRules;
import com.urntt.version.network.SoundPayload;
import com.urntt.version.sound.MoreSounds;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** {@link Features#MORE_SOUNDS} on the client: {@link MoreSounds} says when. */
public final class AddedSounds {
	private static final String UNDERWATER = "ambient.underwater.";

	private EntityPlayerSP player;
	private boolean wasUnderwater;

	/** The server tells of something that 1.8.9 does silently. */
	public static void onTold(final SoundPayload sound) {
		if (Minecraft.getMinecraft().theWorld != null) {
			play(sound.name(), sound.x(), sound.y(), sound.z(), sound.volume(), sound.pitch());
		}
	}

	public static void play(final String name, final double x, final double y, final double z, final float volume, final float pitch) {
		if (VersionRules.client(Features.MORE_SOUNDS) == GameVersion.V26_4_1) {
			NewerSounds.play(name, x, y, z, volume, pitch);
		}
	}

	/** What the player hears when their head gets under water and out of it ({@code LocalPlayer.updateIsUnderwater}). */
	@SubscribeEvent
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END || Minecraft.getMinecraft().isGamePaused()) {
			return;
		}
		EntityPlayerSP current = Minecraft.getMinecraft().thePlayer;
		if (current != this.player) {
			this.player = current;
			this.wasUnderwater = false;
		}
		if (current == null) {
			return;
		}
		boolean isUnderwater = current.isInsideOfMaterial(Material.water);
		if (isUnderwater != this.wasUnderwater && !current.isSpectator()) {
			play(UNDERWATER + (isUnderwater ? "enter" : "exit"), current.posX, current.posY, current.posZ, 1.0F, 1.0F);
		}
		this.wasUnderwater = isUnderwater;
	}
}
