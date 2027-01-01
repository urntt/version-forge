package com.urntt.version.mixin.entity;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.combat.KeptSpeed;
import com.urntt.version.entity.Bouncing;
import com.urntt.version.entity.MovementReport;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.MovePayload;
import com.urntt.version.network.VersionNetworking;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityTrackerEntry;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * How the server tells clients that an entity moved, for {@link Features#ENTITY_PRECISION} and {@link Features#ENTITY_LERP};
 * see {@link MovementReport}. Also how it tells them of the speed of a hit player, see {@link KeptSpeed}.
 */
@Mixin(EntityTrackerEntry.class)
public abstract class EntityTrackerEntryMixin {
	/** 26.4.1 tells of any turn that its 256 steps of a circle can show; vanilla of 4 of them, as of 4/32 of a block. */
	@Unique
	private static final int LEAST_STEPS = 1;
	/** 26.4.1 tells of a changed speed from this square of the difference on. */
	@Unique
	private static final double LEAST_SPEED = Math.sqrt(1.0E-7);

	@Shadow
	public int trackingDistanceThreshold;
	@Shadow
	public Entity trackedEntity;
	@Shadow
	public Set<EntityPlayerMP> trackingPlayers;

	@Unique
	private final MovementReport version$report = new MovementReport();
	@Unique
	private boolean version$reported;

	@Shadow
	public abstract void sendPacketToTrackedPlayers(Packet<?> packet);

	@Inject(method = "updatePlayerList", at = @At("HEAD"))
	private void version$startTick(final List<EntityPlayer> players, final CallbackInfo info) {
		this.version$report.startTick(this.trackedEntity, ((Bouncing) this.trackedEntity).version$takeBounce());
		this.version$reported = false;
	}

	/** The host of a world can choose to see entities from farther away, and then has to know of them. */
	@Redirect(method = "func_180233_c", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/entity/EntityTrackerEntry;trackingDistanceThreshold:I"))
	private int version$scaleDistance(final EntityTrackerEntry entry) {
		return (int) (this.trackingDistanceThreshold * VersionMod.proxy.entityDistance());
	}

	@ModifyConstant(method = "updatePlayerList", constant = @Constant(intValue = 4))
	private int version$leastSteps(final int vanilla) {
		return version$isPrecise() ? LEAST_STEPS : vanilla;
	}

	@ModifyConstant(method = "updatePlayerList", constant = @Constant(doubleValue = 0.02))
	private double version$leastSpeed(final double vanilla) {
		return version$isPrecise() ? LEAST_SPEED : vanilla;
	}

	/** The third packet of the method is the one about the movement. */
	@Redirect(method = "updatePlayerList", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/EntityTrackerEntry;sendPacketToTrackedPlayers(Lnet/minecraft/network/Packet;)V", ordinal = 2))
	private void version$reportWithPacket(final EntityTrackerEntry entry, final Packet<?> packet) {
		this.version$report(packet);
		entry.sendPacketToTrackedPlayers(packet);
	}

	@Inject(method = "updatePlayerList",
			at = @At(value = "FIELD", target = "Lnet/minecraft/entity/EntityTrackerEntry;ridingEntity:Z", opcode = Opcodes.PUTFIELD, ordinal = 0))
	private void version$endLook(final List<EntityPlayer> players, final CallbackInfo info) {
		if (!this.version$reported) {
			this.version$report(null);
		}
		this.version$report.endLook();
	}

	@Inject(method = "updatePlayerList",
			at = @At(value = "FIELD", target = "Lnet/minecraft/entity/EntityTrackerEntry;ridingEntity:Z", opcode = Opcodes.PUTFIELD, ordinal = 1))
	private void version$ride(final List<EntityPlayer> players, final CallbackInfo info) {
		this.version$report.ride();
	}

	/** The one packet about a speed that a hit changed. */
	@ModifyArg(method = "updatePlayerList",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityTrackerEntry;func_151261_b(Lnet/minecraft/network/Packet;)V"))
	private Packet<?> version$speedOfHit(final Packet<?> packet) {
		return packet instanceof S12PacketEntityVelocity ? KeptSpeed.packet(this.trackedEntity, (S12PacketEntityVelocity) packet)
				: packet;
	}

	/** After the packet that makes the entity known to {@code player}. */
	@Inject(method = "updatePlayerEntity",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/network/NetHandlerPlayServer;sendPacket(Lnet/minecraft/network/Packet;)V", ordinal = 0,
					shift = At.Shift.AFTER))
	private void version$tellNewClient(final EntityPlayerMP player, final CallbackInfo info) {
		this.version$report.forNewClient(this.trackedEntity).ifPresent(move -> VersionNetworking.sendMove(player, move));
	}

	@Unique
	private void version$report(final Packet<?> packet) {
		this.version$reported = true;
		this.version$report.next(this.trackedEntity, packet).ifPresent(this::version$send);
	}

	@Unique
	private void version$send(final MovePayload move) {
		for (EntityPlayerMP player : this.trackingPlayers) {
			VersionNetworking.sendMove(player, move);
		}
	}

	@Unique
	private static boolean version$isPrecise() {
		return VersionRules.server(Features.ENTITY_PRECISION) == GameVersion.V26_4_1;
	}
}
