package com.urntt.version.gametest;

import static com.urntt.version.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.version.gametest.ClientGameTestContext.check;
import static com.urntt.version.gametest.GameRuleValues.player;
import static com.urntt.version.gametest.GameRuleValues.waitForAnswer;
import static com.urntt.version.gametest.GameRuleValues.world;

import com.mojang.authlib.GameProfile;
import com.urntt.version.feature.Features;
import com.urntt.version.gametest.HeardSounds.Heard;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** A place for what has a sound with {@link Features#MORE_SOUNDS}, and who does it. */
final class SoundChecks {
	static final int GROUND = 4;
	/** In front of the player. */
	static final BlockPos PLACE = new BlockPos(0, GROUND, 2);
	static final BlockPos FLOOR = PLACE.down();
	private static final int ANSWER_TICKS = 3;
	private static final int LATE_TICKS = 20;
	private static final int AROUND = 5;
	private static final int ABOVE = 4;
	private static final int SEND = 2;
	/** The server tells places in eighths of a block. */
	private static final double PRECISION = 0.13;
	private static final float TOLERANCE = 0.001F;

	private final ClientGameTestContext context;
	/** Whether the sounds are on. */
	private final boolean isNewer;

	SoundChecks(final ClientGameTestContext context, final boolean isNewer) {
		this.context = context;
		this.isNewer = isNewer;
	}

	/** Brings the player to the place, where they look at {@link #FLOOR}. */
	static void goThere(final ClientGameTestContext context) {
		context.runCommand("gamerule doMobSpawning false");
		context.runCommand("gamerule doDaylightCycle false");
		context.runCommand("gamerule doFireTick false");
		// Dry farmland does not stay.
		context.runCommand("gamerule randomTickSpeed 0");
		context.runCommand("gamemode survival @a");
		lookAt(context, 0.0F, 39.0F);
	}

	static void lookAt(final ClientGameTestContext context, final float yaw, final float pitch) {
		context.runCommand("tp @p 0.5 " + GROUND + " 0.5 " + yaw + " " + pitch);
		context.waitFor("the player at the place", client -> client.thePlayer.posX == 0.5 && client.thePlayer.rotationPitch == pitch
				&& client.thePlayer.rotationYaw == yaw);
		context.waitTicks(ANSWER_TICKS);
	}

	boolean isNewer() {
		return this.isNewer;
	}

	/** Takes away what earlier checks left. */
	void clear() {
		this.context.runOnServer(server -> {
			WorldServer world = world(server);
			for (BlockPos pos : BlockPos.getAllInBox(PLACE.add(-AROUND, -1, -AROUND), PLACE.add(AROUND, ABOVE, AROUND))) {
				world.setBlockState(pos, (pos.getY() == FLOOR.getY() ? Blocks.grass : Blocks.air).getDefaultState(), SEND);
			}
			for (Entity entity : new ArrayList<>(world.loadedEntityList)) {
				if (!(entity instanceof EntityPlayer)) {
					world.removeEntity(entity);
				}
			}
			player(server).clearActivePotions();
			player(server).extinguish();
			player(server).setHealth(player(server).getMaxHealth());
		});
		this.waitForClient();
		this.context.waitFor("the client to know nothing else", client -> client.theWorld.loadedEntityList.size() == 1);
	}

	void waitForClient() {
		waitForAnswer(this.context, ANSWER_TICKS);
	}

	/** Changes the world without a sound. */
	void prepare(final Consumer<WorldServer> change) {
		this.context.runOnServer(server -> change.accept(world(server)));
		this.waitForClient();
	}

	<T extends Entity> T spawn(final Function<World, T> kind, final Consumer<T> change) {
		return this.spawn(kind, change, new Vec3(PLACE.getX() + 0.5, PLACE.getY(), PLACE.getZ() + 0.5));
	}

	<T extends Entity> T spawn(final Function<World, T> kind, final Consumer<T> change, final Vec3 place) {
		T entity = this.context.computeOnServer(server -> {
			T created = kind.apply(world(server));
			created.setPosition(place.xCoord, place.yCoord, place.zCoord);
			change.accept(created);
			world(server).spawnEntityInWorld(created);
			return created;
		});
		this.context.waitFor(entity + " on the client", client -> client.theWorld.getEntityByID(entity.getEntityId()) != null);
		this.waitForClient();
		return entity;
	}

	/** Gives the player {@code stack}. */
	void hold(final ItemStack stack) {
		this.context.runOnServer(server -> player(server).inventory.setInventorySlotContents(player(server).inventory.currentItem, stack));
		this.context.waitFor("the player to hold " + stack, client -> ItemStack.areItemStacksEqual(client.thePlayer.getHeldItem(), stack));
	}

	/** What is heard when the server does {@code action}. */
	void onServer(final String what, final Vec3 place, final Consumer<WorldServer> action, final String... sounds) {
		HeardSounds.take(this.context);
		this.context.runOnServer(server -> action.accept(world(server)));
		this.waitForClient();
		this.expect(what, place, sounds);
	}

	/** What is heard when the player clicks a block, and when somebody else does. */
	void click(final String what, final Consumer<WorldServer> prepare, final ItemStack stack, final BlockPos pos, final EnumFacing side, final Vec3 place,
			final String... sounds) {
		this.both(what, prepare, stack, () -> this.context.runOnClient(client -> client.playerController.onPlayerRightClick(client.thePlayer,
				client.theWorld, client.thePlayer.getHeldItem(), pos, side, new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5))),
				other -> {
					World world = other.worldObj;
					if (!world.getBlockState(pos).getBlock().onBlockActivated(world, pos, world.getBlockState(pos), other, side, 0.5F, 0.5F, 0.5F)
							&& other.getHeldItem() != null) {
						other.getHeldItem().onItemUse(other, world, pos, side, 0.5F, 0.5F, 0.5F);
					}
				}, place, sounds);
	}

	/** What is heard when the player uses an item without clicking a block, and when somebody else does. */
	void use(final String what, final Consumer<WorldServer> prepare, final ItemStack stack, final Vec3 place, final String... sounds) {
		this.both(what, prepare, stack,
				() -> this.context.runOnClient(client -> client.playerController.sendUseItem(client.thePlayer, client.theWorld, client.thePlayer.getHeldItem())),
				other -> other.getHeldItem().useItemRightClick(other.worldObj, other), place, sounds);
	}

	/** What is heard when the player uses an item on an entity that {@code target} makes, and when somebody else does. */
	void interact(final String what, final ItemStack stack, final Function<EntityPlayer, Entity> target, final Vec3 place, final String... sounds) {
		Entity[] entity = new Entity[1];
		this.both(what, world -> { }, stack, () -> {
			entity[0] = this.context.computeOnServer(server -> target.apply(player(server)));
			this.context.waitFor("what the player uses", client -> client.theWorld.getEntityByID(entity[0].getEntityId()) != null);
			this.waitForClient();
			HeardSounds.take(this.context);
			this.context.runOnClient(client -> client.playerController.interactWithEntitySendPacket(client.thePlayer,
					client.theWorld.getEntityByID(entity[0].getEntityId())));
		}, other -> other.interactWith(target.apply(other)), place, sounds);
	}

	private void both(final String what, final Consumer<WorldServer> prepare, final ItemStack stack, final Runnable own, final Consumer<EntityPlayer> others,
			final Vec3 place, final String... sounds) {
		this.clear();
		this.prepare(prepare);
		this.hold(stack == null ? null : stack.copy());
		HeardSounds.take(this.context);
		own.run();
		this.waitForClient();
		this.expect(what, place, sounds);
		this.context.setScreen(() -> null);
		this.hold(null);

		this.clear();
		this.prepare(prepare);
		this.onServer(what + " by somebody else", place, world -> {
			EntityPlayerMP player = player(world.getMinecraftServer());
			EntityPlayer other = new Somebody(world);
			other.setLocationAndAngles(player.posX, player.posY, player.posZ, player.rotationYaw, player.rotationPitch);
			other.inventory.setInventorySlotContents(other.inventory.currentItem, stack == null ? null : stack.copy());
			others.accept(other);
		}, sounds);
	}

	/**
	 * Checks what was heard since the last call.
	 *
	 * @param place  where all of it should come from, or {@code null} if that is not to be checked
	 * @param sounds the events with their volumes and pitches, and with two pitches if it is a random one in between; in the order in which
	 *               they are heard
	 */
	void expect(final String what, final Vec3 place, final String... sounds) {
		List<ResourceLocation> events = new ArrayList<>();
		for (String sound : sounds) {
			events.add(HeardSounds.event(sound.split(" ")[0]));
		}
		List<Heard> heard = new ArrayList<>();
		this.takeTo(heard, events);
		// On a busy computer, the client gets to know it later.
		for (int tick = 0; tick < LATE_TICKS && this.isNewer && heard.size() < sounds.length; tick++) {
			this.context.waitTick();
			this.takeTo(heard, events);
		}
		LOGGER.info("{} sounds like {} in {}", what, heard, this.isNewer ? "the newer release" : "1.8.9");
		if (!this.isNewer) {
			check(heard.isEmpty(), what + " should be silent in 1.8.9, was " + heard);
			return;
		}
		check(heard.size() == sounds.length, what + " should sound like " + String.join(", ", sounds) + ", was " + heard);
		for (int i = 0; i < Math.min(heard.size(), sounds.length); i++) {
			String[] words = sounds[i].split(" ");
			Heard one = heard.get(i);
			float pitch = one.sound().getPitch();
			check(one.sound().getSoundLocation().equals(events.get(i)) && Math.abs(one.sound().getVolume() - Float.parseFloat(words[1])) < TOLERANCE
					&& pitch > Float.parseFloat(words[2]) - TOLERANCE && pitch < Float.parseFloat(words[words.length - 1]) + TOLERANCE,
					what + " should sound like " + sounds[i] + ", was " + one + " with " + one.sound().getVolume() + " and " + pitch);
			Vec3 from = new Vec3(one.sound().getXPosF(), one.sound().getYPosF(), one.sound().getZPosF());
			check(place == null || Math.abs(from.xCoord - place.xCoord) < PRECISION && Math.abs(from.yCoord - place.yCoord) < PRECISION
					&& Math.abs(from.zCoord - place.zCoord) < PRECISION, what + " should sound at " + place + ", was at " + from);
			check(words[0].contains(":") || one.file().getResourceDomain().equals("version"), what + " should sound like the newer release, was " + one);
		}
	}

	private void takeTo(final List<Heard> heard, final List<ResourceLocation> events) {
		for (Heard one : HeardSounds.take(this.context)) {
			ResourceLocation event = one.sound().getSoundLocation();
			if (events.contains(event) || event.getResourceDomain().equals("version")) {
				heard.add(one);
			}
		}
	}

	static Vec3 middle(final BlockPos pos) {
		return new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
	}

	static ItemStack stack(final Item item) {
		return new ItemStack(item);
	}

	/** Another player, who is not connected. */
	private static final class Somebody extends EntityPlayer {
		private Somebody(final World world) {
			super(world, new GameProfile(new UUID(0L, 5L), "Somebody"));
		}

		@Override
		public boolean isSpectator() {
			return false;
		}
	}
}
