package com.urntt.version.mixin.gamerule;

import com.urntt.version.gamerule.NewerGameRule;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@link NewerGameRule#ENDER_PEARLS_VANISH_ON_DEATH}: while it is off, a pearl flies on after its thrower died, and takes the
 * player along if they respawned before it lands. {@link NewerGameRule#SPAWN_MONSTERS} also covers its endermites.
 */
@Mixin(EntityEnderPearl.class)
public abstract class EnderPearlMixin {
	/** Without a thrower, the pearl does not vanish. */
	@Redirect(method = "onUpdate", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/item/EntityEnderPearl;getThrower()Lnet/minecraft/entity/EntityLivingBase;"))
	private EntityLivingBase version$keepFlying(final EntityEnderPearl pearl) {
		return NewerGameRule.ENDER_PEARLS_VANISH_ON_DEATH.isOn(pearl.worldObj) ? pearl.getThrower() : null;
	}

	/** Respawning gives the player a new entity, while the pearl still knows the dead one. */
	@Redirect(method = "onImpact", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/item/EntityEnderPearl;getThrower()Lnet/minecraft/entity/EntityLivingBase;"))
	private EntityLivingBase version$findThrower(final EntityEnderPearl pearl) {
		EntityLivingBase thrower = pearl.getThrower();
		if (!(thrower instanceof EntityPlayerMP) || NewerGameRule.ENDER_PEARLS_VANISH_ON_DEATH.isOn(pearl.worldObj)) {
			return thrower;
		}
		EntityPlayerMP player = ((EntityPlayerMP) thrower).mcServer.getConfigurationManager()
				.getPlayerByUUID(thrower.getUniqueID());
		return player != null && player.isEntityAlive() ? player : null;
	}

	@Redirect(method = "onImpact", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/GameRules;getBoolean(Ljava/lang/String;)Z"))
	private boolean version$spawnEndermite(final GameRules rules, final String name) {
		return rules.getBoolean(name) && NewerGameRule.SPAWN_MONSTERS.isOn(((EntityEnderPearl) (Object) this).worldObj);
	}
}
