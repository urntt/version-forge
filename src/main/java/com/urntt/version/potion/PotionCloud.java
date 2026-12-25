package com.urntt.version.potion;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.CloudPayload;
import com.urntt.version.network.VersionNetworking;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S2APacketParticles;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * {@link Features#LINGERING_POTIONS}: what a lingering potion leaves behind ({@code AreaEffectCloud}). Only the server knows
 * it as an entity, because clients without the mod cannot know what kind it is. The server tells clients with the mod where
 * clouds are, and shows the others some particles. It is saved like 1.9's, so that newer releases can read it.
 */
public final class PotionCloud extends Entity {
	/** The name that 1.9 gave it. */
	public static final String NAME = "AreaEffectCloud";
	public static final float LEAST_RADIUS = 0.5F;
	public static final float MOST_RADIUS = 32.0F;
	private static final float HEIGHT = 0.5F;
	private static final int ENDLESS = -1;
	/** What {@code /summon} makes. */
	private static final float DEFAULT_RADIUS = 3.0F;
	private static final int DEFAULT_WAIT = 20;
	/** What a potion makes. */
	private static final float POTION_RADIUS_ON_USE = -0.5F;
	private static final int POTION_DURATION = 600;
	private static final int POTION_WAIT = 10;
	/** How many ticks there are between looks for new victims. */
	private static final int LOOK_TICKS = 5;
	private static final double INSTANT_STRENGTH = 0.5;
	/** As far as players see entities like it, and particles without the mod. */
	private static final double RANGE = 160.0;
	private static final double PARTICLE_RANGE = 32.0;
	private static final int PARTICLES = 6;
	/** How often clients hear of a cloud that goes on as expected. */
	private static final int TELL_TICKS = 20;

	private final Map<Entity, Integer> victims = new WeakHashMap<>();
	private List<PotionEffect> effects = new ArrayList<>();
	private float radius = DEFAULT_RADIUS;
	private float radiusOnUse;
	private float radiusPerTick;
	private int duration = ENDLESS;
	private int durationOnUse;
	private int waitTime = DEFAULT_WAIT;
	private int reapplicationDelay = DEFAULT_WAIT;
	private int color = PotionItems.waterColor();
	private UUID ownerId;
	private boolean hasChanged = true;

	public PotionCloud(final World world) {
		super(world);
		this.noClip = true;
		this.isImmuneToFire = true;
		this.setSize(this.radius * 2.0F, HEIGHT);
	}

	/** Makes the kind known to the game, but not its number, which another mod may have. */
	public static void register() {
		EntityList.stringToClassMapping.put(NAME, PotionCloud.class);
		EntityList.classToStringMapping.put(PotionCloud.class, NAME);
	}

	/** The cloud of a potion with {@code effects} that {@code owner}, or nobody, has thrown there. */
	public static PotionCloud ofPotion(final World world, final double x, final double y, final double z, final EntityLivingBase owner,
			final List<PotionEffect> effects) {
		PotionCloud cloud = new PotionCloud(world);
		cloud.effects = new ArrayList<>(effects);
		cloud.color = PotionItems.color(effects);
		cloud.radiusOnUse = POTION_RADIUS_ON_USE;
		cloud.duration = POTION_DURATION;
		cloud.waitTime = POTION_WAIT;
		cloud.radiusPerTick = -DEFAULT_RADIUS / POTION_DURATION;
		cloud.ownerId = owner == null ? null : owner.getUniqueID();
		cloud.setPosition(x, y, z);
		return cloud;
	}

	@Override
	protected void entityInit() {
	}

	@Override
	public void onUpdate() {
		super.onUpdate();
		if (this.worldObj.isRemote) {
			return;
		}
		if (VersionRules.server(Features.LINGERING_POTIONS) != GameVersion.V26_4_1 || !this.live()) {
			this.setDead();
			return;
		}
		if (this.hasChanged || this.ticksExisted % TELL_TICKS == 0) {
			this.tell(this.radius);
			this.hasChanged = false;
		}
		this.showOthers();
	}

	private boolean isWaiting() {
		return this.ticksExisted < this.waitTime;
	}

	/** Goes on for a tick ({@code AreaEffectCloud.serverTick}). Answers with whether there is anything left. */
	private boolean live() {
		if (this.duration != ENDLESS && this.ticksExisted - this.waitTime >= this.duration) {
			return false;
		}
		if (this.isWaiting()) {
			return true;
		}
		if (this.ticksExisted == this.waitTime) {
			this.hasChanged = true;
		}
		if (this.radiusPerTick != 0.0F && !this.grow(this.radiusPerTick)) {
			return false;
		}
		return this.ticksExisted % LOOK_TICKS != 0 || this.affect();
	}

	/** Answers with whether the cloud is still large enough. */
	private boolean grow(final float change) {
		this.setRadius(this.radius + change);
		return this.radius >= LEAST_RADIUS;
	}

	private void setRadius(final float radius) {
		this.radius = MathHelper.clamp_float(radius, 0.0F, MOST_RADIUS);
		this.setSize(this.radius * 2.0F, HEIGHT);
		// Vanilla lets it grow towards one corner.
		this.setPosition(this.posX, this.posY, this.posZ);
	}

	private boolean affect() {
		this.victims.values().removeIf(end -> this.ticksExisted >= end);
		if (this.effects.isEmpty()) {
			this.victims.clear();
			return true;
		}
		for (EntityLivingBase victim : this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.getEntityBoundingBox())) {
			double x = victim.posX - this.posX;
			double z = victim.posZ - this.posZ;
			if (this.victims.containsKey(victim) || victim instanceof EntityArmorStand
					|| this.effects.stream().noneMatch(victim::isPotionApplicable) || x * x + z * z > this.radius * this.radius) {
				continue;
			}
			this.victims.put(victim, this.ticksExisted + this.reapplicationDelay);
			this.affect(victim);
			if (!this.isLeftAfterUse()) {
				return false;
			}
		}
		return true;
	}

	private void affect(final EntityLivingBase victim) {
		for (PotionEffect effect : this.effects) {
			Potion potion = Potion.potionTypes[effect.getPotionID()];
			if (potion.isInstant()) {
				potion.affectEntity(this, this.owner(), victim, effect.getAmplifier(), INSTANT_STRENGTH);
			} else {
				victim.addPotionEffect(new PotionEffect(effect));
			}
		}
	}

	private boolean isLeftAfterUse() {
		if (this.radiusOnUse != 0.0F) {
			this.hasChanged = true;
			if (!this.grow(this.radiusOnUse)) {
				return false;
			}
		}
		if (this.durationOnUse != 0 && this.duration != ENDLESS) {
			this.duration += this.durationOnUse;
			return this.duration > 0;
		}
		return true;
	}

	private EntityLivingBase owner() {
		Entity owner = this.ownerId == null ? null : ((WorldServer) this.worldObj).getEntityFromUuid(this.ownerId);
		return owner instanceof EntityLivingBase ? (EntityLivingBase) owner : null;
	}

	/** Tells clients with the mod how large the cloud is, and none at all if {@code size} is 0. */
	private void tell(final float size) {
		CloudPayload payload = new CloudPayload(this.getEntityId(), this.posX, this.posY, this.posZ, size,
				this.isWaiting() ? 0.0F : this.radiusPerTick, this.color, this.isWaiting());
		for (EntityPlayer player : this.worldObj.playerEntities) {
			if (player instanceof EntityPlayerMP && this.isNear(player, RANGE)) {
				VersionNetworking.sendCloud((EntityPlayerMP) player, payload);
			}
		}
	}

	private boolean isNear(final EntityPlayer player, final double range) {
		return player.getDistanceSq(this.posX, this.posY, this.posZ) < range * range;
	}

	/** Shows players without the mod where the cloud is. */
	private void showOthers() {
		if (this.isWaiting()) {
			return;
		}
		for (EntityPlayer player : this.worldObj.playerEntities) {
			if (player instanceof EntityPlayerMP && this.isNear(player, PARTICLE_RANGE)
					&& !VersionNetworking.takesClouds((EntityPlayerMP) player)) {
				for (int i = 0; i < PARTICLES; i++) {
					((EntityPlayerMP) player).playerNetServerHandler.sendPacket(this.particle());
				}
			}
		}
	}

	private S2APacketParticles particle() {
		float angle = this.rand.nextFloat() * (float) Math.PI * 2.0F;
		float distance = MathHelper.sqrt_float(this.rand.nextFloat()) * this.radius;
		// With a count of 0, this particle takes its speed as its color, which is not to be all black.
		return new S2APacketParticles(EnumParticleTypes.SPELL_MOB, true, (float) this.posX + MathHelper.cos(angle) * distance, (float) this.posY,
				(float) this.posZ + MathHelper.sin(angle) * distance, Math.max(this.color >> 16 & 0xFF, 1) / 255.0F,
				(this.color >> 8 & 0xFF) / 255.0F, (this.color & 0xFF) / 255.0F, 1.0F, 0);
	}

	@Override
	public void setDead() {
		if (!this.isDead && !this.worldObj.isRemote) {
			this.tell(0.0F);
		}
		super.setDead();
	}

	/** Pistons do not move it ({@code getPistonPushReaction}), and nothing else does either. */
	@Override
	public void moveEntity(final double x, final double y, final double z) {
	}

	@Override
	public boolean doesEntityNotTriggerPressurePlate() {
		return true;
	}

	@Override
	protected void readEntityFromNBT(final NBTTagCompound tag) {
		this.ticksExisted = tag.getInteger("Age");
		this.duration = tag.hasKey("Duration") ? tag.getInteger("Duration") : ENDLESS;
		this.waitTime = tag.hasKey("WaitTime") ? tag.getInteger("WaitTime") : DEFAULT_WAIT;
		this.reapplicationDelay = tag.hasKey("ReapplicationDelay") ? tag.getInteger("ReapplicationDelay") : DEFAULT_WAIT;
		this.durationOnUse = tag.getInteger("DurationOnUse");
		this.radiusOnUse = tag.getFloat("RadiusOnUse");
		this.radiusPerTick = tag.getFloat("RadiusPerTick");
		this.setRadius(tag.hasKey("Radius") ? tag.getFloat("Radius") : DEFAULT_RADIUS);
		this.ownerId = tag.hasKey("OwnerUUIDMost") ? new UUID(tag.getLong("OwnerUUIDMost"), tag.getLong("OwnerUUIDLeast")) : null;
		this.effects = PotionItems.load(tag, "Effects");
		this.color = tag.hasKey("Color") ? tag.getInteger("Color") : PotionItems.color(this.effects);
		this.hasChanged = true;
	}

	@Override
	protected void writeEntityToNBT(final NBTTagCompound tag) {
		tag.setInteger("Age", this.ticksExisted);
		tag.setInteger("Duration", this.duration);
		tag.setInteger("WaitTime", this.waitTime);
		tag.setInteger("ReapplicationDelay", this.reapplicationDelay);
		tag.setInteger("DurationOnUse", this.durationOnUse);
		tag.setFloat("RadiusOnUse", this.radiusOnUse);
		tag.setFloat("RadiusPerTick", this.radiusPerTick);
		tag.setFloat("Radius", this.radius);
		tag.setString("Particle", "mobSpell");
		tag.setInteger("Color", this.color);
		if (this.ownerId != null) {
			tag.setLong("OwnerUUIDMost", this.ownerId.getMostSignificantBits());
			tag.setLong("OwnerUUIDLeast", this.ownerId.getLeastSignificantBits());
		}
		tag.setTag("Effects", PotionItems.save(this.effects));
	}
}
