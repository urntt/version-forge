package com.urntt.version.gametest;

import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.world;
import static com.urntt.version.gametest.VersionDamageGameTest.compare;
import static com.urntt.version.gametest.VersionDamageGameTest.format;
import static com.urntt.version.gametest.VersionDamageGameTest.spawn;

import com.mojang.authlib.GameProfile;
import com.urntt.version.combat.AttackStrength;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.combat.NetworkSystemAccessor;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.util.FakePlayer;

/** Measures how hits push cows and players. */
final class VersionKnockbackGameTest implements ClientGameTest {
	/** Facing the target, which is east of the player. */
	private static final float EAST = -90.0F;
	private static final int ROLLS = 60;
	/** How the packet counts blocks per tick. */
	private static final double PACKET_SPEED = 8000.0;

	@Override
	public void run(final ClientGameTestContext context) {
		context.createWorld();
		GameRuleValues.moveToOrigin(context);
		// So long nothing hurts a player who has just appeared.
		GameRuleValues.waitForServer(context, 60);
		// 1.7.10 pushes mobs as 1.8.9 does.
		compareAll(context, "how a hit pushes a cow on the ground, one that falls, one hit by a sprinting player, and with Knockback I",
				VersionKnockbackGameTest::cows, "0.4 0.4, 0.4 0.15, 0.9 0.5, 0.9 0.5", "0.4 0.4, 0.4 0.15, 0.9 0.5, 0.9 0.5",
				"0.4 0.4, 0.4 -0.5, 0.7 0.4, 0.7 0.4");
		compareAll(context, "how hits push a cow that resists half of it", VersionKnockbackGameTest::resisting, "[0, 0.4]", "[0, 0.4]", "[0.2]");
		compareAll(context, "how a zombie with Knockback I pushes a cow", VersionKnockbackGameTest::zombie, "0.9 0.5", "0.9 0.5", "0.7 0.4");
		Settings.choose(context, Features.ATTACK_COOLDOWN, GameVersion.V26_4_1);
		compareAll(context, "how a sprinting hit right after another pushes a cow", VersionKnockbackGameTest::weak, "0.9 0.5", "0.9 0.5", "0.4 0.4");
		Settings.choose(context, Features.ATTACK_COOLDOWN, GameVersion.VANILLA);
		compareAll(context, "the speeds a player is told of after two hits in one tick", test -> hitPlayer(test, 2, false), "0.4 0.4, 0.4 0.4",
				"0.6 0.4", "0.4 0.4, 0.4 0.4");
		compareAll(context, "the speed a player is told of when they had joined after the attacker", test -> hitPlayer(test, 1, true), "0.4 0.4",
				"0.218 0.314", "0.4 0.4");
		context.leaveWorld();
	}

	private static void compareAll(final ClientGameTestContext context, final String what,
			final Function<ClientGameTestContext, String> measure, final String in189, final String in1710, final String in26) {
		compare(context, Features.KNOCKBACK, what, measure, version -> version == GameVersion.V26_4_1 ? in26
				: version == GameVersion.V1_7_10 ? in1710 : in189);
	}

	private static String cows(final ClientGameTestContext context) {
		return context.computeOnServer(server -> pushed(server, null, 0.0, false) + ", " + pushed(server, null, -0.5, false) + ", "
				+ pushed(server, null, 0.0, true) + ", " + pushed(server, knockingBack(), 0.0, false));
	}

	/** Lets the player hit a cow that falls with {@code motionY}, if it is not 0, and returns its speed to the east and up. */
	private static String pushed(final MinecraftServer server, final ItemStack held, final double motionY, final boolean sprinting) {
		EntityPlayerMP player = player(server);
		EntityCow cow = spawn(server, new EntityCow(world(server)));
		cow.onGround = motionY == 0.0;
		cow.motionY = motionY;
		player.inventory.mainInventory[player.inventory.currentItem] = held;
		player.rotationYaw = EAST;
		player.setSprinting(sprinting);
		player.attackTargetEntityWithCurrentItem(cow);
		player.setSprinting(false);
		player.inventory.mainInventory[player.inventory.currentItem] = null;
		return speed(server, cow);
	}

	private static String speed(final MinecraftServer server, final Entity entity) {
		world(server).removeEntity(entity);
		return format(entity.motionX) + " " + format(entity.motionY);
	}

	private static ItemStack knockingBack() {
		ItemStack sword = new ItemStack(Items.iron_sword);
		sword.addEnchantment(Enchantment.knockback, 1);
		return sword;
	}

	private static String resisting(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			TreeSet<String> speeds = new TreeSet<>();
			for (int roll = 0; roll < ROLLS; roll++) {
				EntityCow cow = spawn(server, new EntityCow(world(server)));
				cow.onGround = true;
				cow.getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(0.5);
				player(server).attackTargetEntityWithCurrentItem(cow);
				speeds.add(format(cow.motionX));
				speed(server, cow);
			}
			return speeds.toString();
		});
	}

	private static String zombie(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			EntityZombie zombie = new EntityZombie(world(server));
			zombie.setPositionAndRotation(player(server).posX, player(server).posY, player(server).posZ, EAST, 0.0F);
			zombie.setCurrentItemOrArmor(0, knockingBack());
			EntityCow cow = spawn(server, new EntityCow(world(server)));
			cow.onGround = true;
			zombie.attackEntityAsMob(cow);
			return speed(server, cow);
		});
	}

	private static String weak(final ClientGameTestContext context) {
		return context.computeOnServer(server -> {
			AttackStrength.of(player(server)).reset();
			return pushed(server, null, 0.0, true);
		});
	}

	/** Lets another player hit the player {@code hits} times in one tick, and returns the speeds their client is told of. */
	private static String hitPlayer(final ClientGameTestContext context, final int hits, final boolean attackerJoinedFirst) {
		SpeedPackets packets = new SpeedPackets();
		context.runOnServer(server -> {
			EntityPlayerMP player = player(server);
			packets.listen(player);
			FakePlayer attacker = new FakePlayer(world(server), new GameProfile(new UUID(0L, 3L), "Attacker"));
			attacker.setPositionAndRotation(player.posX - 1.5, player.posY, player.posZ, EAST, 0.0F);
			List<NetworkManager> connections = ((NetworkSystemAccessor) server.getNetworkSystem()).version$connections();
			NetworkManager connection = new NetworkManager(EnumPacketDirection.SERVERBOUND);
			new NetHandlerPlayServer(server, connection, attacker);
			connections.add(attackerJoinedFirst ? 0 : connections.size(), connection);
			player.motionX = 0.0;
			player.motionY = 0.0;
			player.motionZ = 0.0;
			for (int hit = 0; hit < hits; hit++) {
				player.setHealth(player.getMaxHealth());
				player.hurtResistantTime = 0;
				attacker.attackTargetEntityWithCurrentItem(player);
			}
			connections.remove(connection);
		});
		GameRuleValues.waitForServer(context, 3);
		context.runOnServer(server -> packets.stop(player(server)));
		GameRuleValues.moveToOrigin(context);
		context.waitTicks(20);
		return String.join(", ", packets.speeds);
	}

	/** Records the speeds the server tells a player to have. */
	private static final class SpeedPackets extends ChannelOutboundHandlerAdapter {
		private static final String NAME = "version-test-speeds";

		private final List<String> speeds = Collections.synchronizedList(new ArrayList<>());
		private int player;

		void listen(final EntityPlayerMP target) {
			this.player = target.getEntityId();
			pipeline(target).addBefore("packet_handler", NAME, this);
		}

		void stop(final EntityPlayerMP target) {
			// Waiting for the network's thread could block both, as the server runs its tasks with a lock that this thread needs.
			ChannelPipeline pipeline = pipeline(target);
			pipeline.channel().eventLoop().execute(() -> pipeline.remove(NAME));
		}

		private static ChannelPipeline pipeline(final EntityPlayerMP target) {
			return target.playerNetServerHandler.getNetworkManager().channel().pipeline();
		}

		@Override
		public void write(final ChannelHandlerContext context, final Object packet, final ChannelPromise promise) throws Exception {
			if (packet instanceof S12PacketEntityVelocity && ((S12PacketEntityVelocity) packet).getEntityID() == this.player) {
				S12PacketEntityVelocity speed = (S12PacketEntityVelocity) packet;
				this.speeds.add(format(speed.getMotionX() / PACKET_SPEED) + " " + format(speed.getMotionY() / PACKET_SPEED));
			}
			super.write(context, packet, promise);
		}
	}
}
