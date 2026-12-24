package com.urntt.version.mixin.potion;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.potion.CarriesPotion;
import com.urntt.version.potion.PotionCloud;
import com.urntt.version.potion.PotionItems;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#LINGERING_POTIONS}: thrown potions that leave a cloud instead of a splash ({@code ThrownLingeringPotion}). */
@Mixin(EntityPotion.class)
public abstract class ThrownPotionMixin extends EntityThrowable implements CarriesPotion {
	/** What vanilla's event of a breaking bottle is called. */
	@Unique
	private static final int version$BREAK = 2002;

	@Shadow
	private ItemStack potionDamage;

	private ThrownPotionMixin(final World world) {
		super(world);
	}

	@Shadow
	public abstract int getPotionDamage();

	@Override
	public ItemStack version$potion() {
		return PotionItems.isLingering(this.potionDamage) ? this.potionDamage : null;
	}

	@Override
	public void version$setPotion(final ItemStack potion) {
		if (potion != null) {
			this.potionDamage = potion;
		}
	}

	@Inject(method = "onImpact", at = @At("HEAD"), cancellable = true)
	private void version$linger(final MovingObjectPosition hit, final CallbackInfo info) {
		if (this.worldObj.isRemote || this.version$potion() == null
				|| VersionRules.server(Features.LINGERING_POTIONS) != GameVersion.V26_4_1) {
			return;
		}
		List<PotionEffect> effects = PotionItems.effects(this.potionDamage);
		if (!effects.isEmpty()) {
			Entity place = hit.entityHit == null ? this : hit.entityHit;
			this.worldObj.spawnEntityInWorld(
					PotionCloud.ofPotion(this.worldObj, place.posX, place.posY, place.posZ, this.getThrower(), effects));
		}
		this.worldObj.playAuxSFX(version$BREAK, new BlockPos(this), this.getPotionDamage());
		this.setDead();
		info.cancel();
	}
}
