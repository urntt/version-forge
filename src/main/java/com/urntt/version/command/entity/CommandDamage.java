package com.urntt.version.command.entity;

import com.urntt.version.command.parse.CommandReader;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.util.IChatComponent;

/** The damage of {@code /damage}: one of 1.8.9's kinds by its newer name, from anyone or nobody. */
final class CommandDamage extends DamageSource {
	private static final Map<String, Kind> KINDS = new TreeMap<>();
	private static final String GENERIC = "generic";

	static {
		add("arrow", new DamageSource("arrow").setProjectile(), true);
		add("cactus", DamageSource.cactus, false);
		add("drown", DamageSource.drown, false);
		add("explosion", new DamageSource("explosion").setDifficultyScaled().setExplosion(), false);
		add("fall", DamageSource.fall, false);
		add("falling_anvil", DamageSource.anvil, false);
		add("falling_block", DamageSource.fallingBlock, false);
		add("fireball", new DamageSource("fireball").setFireDamage().setProjectile(), true);
		add(GENERIC, DamageSource.generic, false);
		add("generic_kill", new DamageSource(GENERIC).setDamageBypassesArmor().setDamageAllowedInCreativeMode(), false);
		add("in_fire", DamageSource.inFire, false);
		add("in_wall", DamageSource.inWall, false);
		add("indirect_magic", new DamageSource("indirectMagic").setDamageBypassesArmor().setMagicDamage(), true);
		add("lava", DamageSource.lava, false);
		add("lightning_bolt", DamageSource.lightningBolt, false);
		add("magic", DamageSource.magic, false);
		add("mob_attack", new DamageSource("mob"), true);
		add("mob_projectile", new DamageSource("mob").setProjectile(), true);
		add("on_fire", DamageSource.onFire, false);
		add("out_of_world", DamageSource.outOfWorld, false);
		add("player_attack", new DamageSource("player"), true);
		add("player_explosion", new DamageSource("explosion.player").setDifficultyScaled().setExplosion(), true);
		add("starve", DamageSource.starve, false);
		add("thorns", new DamageSource("thorns").setMagicDamage(), true);
		add("thrown", new DamageSource("thrown").setProjectile(), true);
		add("unattributed_fireball", new DamageSource("onFire").setFireDamage().setProjectile(), false);
		add("wither", DamageSource.wither, false);
	}

	private final Kind kind;
	private final Entity direct;
	private final Entity cause;

	/**
	 * @param direct what touches the victim, such as an arrow, or null
	 * @param cause who is to blame, such as the archer, or null
	 */
	CommandDamage(final Kind kind, final Entity direct, final Entity cause) {
		super(kind.source.getDamageType());
		this.kind = kind;
		this.direct = direct;
		this.cause = cause;
		if (kind.source.isUnblockable()) {
			this.setDamageBypassesArmor();
		}
		if (kind.source.canHarmInCreative()) {
			this.setDamageAllowedInCreativeMode();
		}
		if (kind.source.isDamageAbsolute()) {
			this.setDamageIsAbsolute();
		}
		if (kind.source.isFireDamage()) {
			this.setFireDamage();
		}
		if (kind.source.isMagicDamage()) {
			this.setMagicDamage();
		}
		if (kind.source.isProjectile()) {
			this.setProjectile();
		}
		if (kind.source.isExplosion()) {
			this.setExplosion();
		}
	}

	private static void add(final String name, final DamageSource source, final boolean namesCause) {
		KINDS.put(name, new Kind(source, namesCause));
	}

	static Kind generic() {
		return KINDS.get(GENERIC);
	}

	static Kind read(final CommandReader reader) throws CommandException {
		int start = reader.place();
		String name = reader.name(KINDS::keySet);
		Kind kind = KINDS.get(name);
		if (kind == null) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.damage_type", name);
		}
		return kind;
	}

	/** One of 1.8.9's own sources if it is just that, because the game compares with them. */
	DamageSource simplest() {
		return this.direct == null && this.cause == null && !this.kind.namesCause ? this.kind.source : this;
	}

	@Override
	public Entity getSourceOfDamage() {
		return this.direct;
	}

	@Override
	public Entity getEntity() {
		return this.cause;
	}

	@Override
	public boolean isDifficultyScaled() {
		return this.kind.source.isDifficultyScaled() || this.cause instanceof EntityLivingBase && !(this.cause instanceof EntityPlayer);
	}

	@Override
	public IChatComponent getDeathMessage(final EntityLivingBase victim) {
		if (this.cause != null) {
			return new EntityDamageSourceIndirect(this.damageType, this.direct, this.cause).getDeathMessage(victim);
		}
		EntityLivingBase enemy = victim.getAttackingEntity();
		return !this.kind.namesCause ? super.getDeathMessage(victim) : enemy == null ? DamageSource.generic.getDeathMessage(victim)
				: new ChatComponentTranslation("death.attack." + this.damageType, victim.getDisplayName(), enemy.getDisplayName());
	}

	/** One of 1.8.9's kinds of damage. */
	static final class Kind {
		private final DamageSource source;
		/** Whether the message about a death names who is to blame. */
		private final boolean namesCause;

		private Kind(final DamageSource source, final boolean namesCause) {
			this.source = source;
			this.namesCause = namesCause;
		}
	}
}
