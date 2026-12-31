package com.urntt.version.mixin.mob;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mob.BowFight;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIArrowAttack;
import net.minecraft.entity.monster.EntitySkeleton;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#SKELETON_FIGHT}. The skeleton only has this task while it holds a bow. */
@Mixin(EntityAIArrowAttack.class)
public abstract class SkeletonFightMixin {
	@Shadow
	@Final
	private EntityLiving entityHost;
	@Shadow
	private EntityLivingBase attackTarget;
	@Shadow
	private double entityMoveSpeed;
	@Shadow
	private float maxAttackDistance;

	@Unique
	private BowFight version$fight;

	@Inject(method = "updateTask", at = @At("HEAD"), cancellable = true)
	private void version$fight(final CallbackInfo info) {
		if (!(this.entityHost instanceof EntitySkeleton) || VersionRules.server(Features.SKELETON_FIGHT) != GameVersion.V26_4_1) {
			return;
		}
		if (this.version$fight == null) {
			this.version$fight = new BowFight(this.entityHost, this.entityMoveSpeed, this.maxAttackDistance);
		}
		this.version$fight.update(this.attackTarget);
		info.cancel();
	}

	@Inject(method = "resetTask", at = @At("RETURN"))
	private void version$stop(final CallbackInfo info) {
		if (this.version$fight != null) {
			this.version$fight.stop();
		}
	}
}
