package com.urntt.version.mixin.movement;

import com.google.common.base.Predicate;
import com.google.common.base.Predicates;
import com.urntt.version.VersionRules;
import com.urntt.version.entity.EntityPush;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * {@link Features#ENTITY_PUSH}: whom a living entity pushes in each tick on the server. Vanilla also reaches 0.2 blocks
 * beside its box ({@code EntityLivingBase.collideWithNearbyEntities}); in 26.4.1 the boxes have to touch, and fewer
 * entities can be pushed ({@code LivingEntity.pushEntities}).
 */
@Mixin(EntityLivingBase.class)
public abstract class PushedEntitiesMixin {
	private static final String SEARCH = "Lnet/minecraft/world/World;getEntitiesInAABBexcluding(Lnet/minecraft/entity/Entity;"
			+ "Lnet/minecraft/util/AxisAlignedBB;Lcom/google/common/base/Predicate;)Ljava/util/List;";

	@ModifyArg(method = "collideWithNearbyEntities", index = 1, at = @At(value = "INVOKE", target = SEARCH))
	private AxisAlignedBB version$reach(final AxisAlignedBB expanded) {
		return this.version$isNewer() ? ((Entity) (Object) this).getEntityBoundingBox() : expanded;
	}

	@ModifyArg(method = "collideWithNearbyEntities", index = 2, at = @At(value = "INVOKE", target = SEARCH))
	private Predicate<? super Entity> version$pushable(final Predicate<? super Entity> pushable) {
		return this.version$isNewer() ? Predicates.and(pushable, other -> EntityPush.isPushableBy((Entity) (Object) this, other)) : pushable;
	}

	@Unique
	private boolean version$isNewer() {
		return VersionRules.server(Features.ENTITY_PUSH) == GameVersion.V26_4_1;
	}
}
