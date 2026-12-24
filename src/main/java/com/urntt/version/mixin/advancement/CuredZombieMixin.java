package com.urntt.version.mixin.advancement;

import com.urntt.version.advancement.Breeding;
import com.urntt.version.advancement.Trigger;
import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Remembers who began to cure a villager, and tells when they succeed. */
@Mixin(EntityZombie.class)
public abstract class CuredZombieMixin extends EntityMob {
	@Unique
	private static final String version$HEALER = "version:healer";

	private CuredZombieMixin() {
		super(null);
	}

	@Inject(method = "interact", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/monster/EntityZombie;startConversion(I)V"))
	private void version$rememberHealer(final EntityPlayer player, final CallbackInfoReturnable<Boolean> info) {
		this.getEntityData().setString(version$HEALER, player.getUniqueID().toString());
	}

	@ModifyArg(method = "convertToVillager", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/World;spawnEntityInWorld(Lnet/minecraft/entity/Entity;)Z"))
	private Entity version$noticeCure(final Entity villager) {
		if (this.getEntityData().hasKey(version$HEALER)) {
			EntityPlayer healer = this.worldObj.getPlayerEntityByUUID(UUID.fromString(this.getEntityData().getString(version$HEALER)));
			if (healer != null) {
				Trigger.CURED_ZOMBIE_VILLAGER.fire(healer, new Breeding(this, this, villager));
			}
		}
		return villager;
	}
}
