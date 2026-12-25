package com.urntt.version.mixin.client.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.client.LocalPlayerPusher;
import com.urntt.version.client.entity.TeamCollisions;
import com.urntt.version.entity.EntityPush;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#ENTITY_PUSH}, for the local player. Vanilla only lets entities push each other on the server
 * ({@code EntityLivingBase.onLivingUpdate}), which does not tell a player that it pushed them, so nothing pushes the
 * player. In 26.4.1 every other living entity also pushes the local player on the client ({@code LivingEntity.aiStep},
 * {@code ClientLevel.getPushableEntities}).
 */
@Mixin(EntityLivingBase.class)
public abstract class LocalPlayerPushMixin implements LocalPlayerPusher {
	@Shadow
	protected abstract void collideWithEntity(Entity entity);

	@Inject(method = "onLivingUpdate", at = @At("RETURN"))
	private void version$pushAfterUpdate(final CallbackInfo ci) {
		if (((Entity) (Object) this).worldObj.isRemote) {
			this.version$pushLocalPlayer();
		}
	}

	@Override
	public void version$pushLocalPlayer() {
		Entity self = (Entity) (Object) this;
		EntityPlayerSP player = Minecraft.getMinecraft().thePlayer;
		if (player == null || self == player || VersionRules.client(Features.ENTITY_PUSH) != GameVersion.V26_4_1
				|| !player.getEntityBoundingBox().intersectsWith(self.getEntityBoundingBox()) || !EntityPush.isPushable(player)
				|| !TeamCollisions.allow(self, player)) {
			return;
		}
		double motionX = self.motionX;
		double motionZ = self.motionZ;
		this.collideWithEntity(player);
		// The server moves this entity. For another player, 1.8.9 never uses up a velocity on the client.
		self.motionX = motionX;
		self.motionZ = motionZ;
	}
}
