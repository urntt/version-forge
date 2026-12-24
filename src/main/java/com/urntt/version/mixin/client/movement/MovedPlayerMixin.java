package com.urntt.version.mixin.client.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.client.movement.AutoJump;
import com.urntt.version.client.movement.MovedPlayer;
import com.urntt.version.client.movement.SoulSand;
import com.urntt.version.client.movement.SupportingBlock;
import com.urntt.version.client.movement.WallCollision;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.entity.EntityPlayerSP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What newer versions work out at the end of each of the local player's movements, which {@link LocalPlayerMoveMixin} reports. */
@Mixin(EntityPlayerSP.class)
public abstract class MovedPlayerMixin implements MovedPlayer {
	@Unique
	private final SupportingBlock version$supportingBlock = new SupportingBlock();
	@Unique
	private final AutoJump version$autoJump = new AutoJump();
	@Unique
	private boolean version$onlyBrushesWall;

	@Override
	public void version$moved(final double x, final double z) {
		EntityPlayerSP self = (EntityPlayerSP) (Object) this;
		boolean soulSand = version$isNewer(Features.SOUL_SAND);
		if (soulSand || version$isNewer(Features.MOVEMENT_BLOCK)) {
			this.version$supportingBlock.update(self, x, z);
		}
		if (soulSand) {
			SoulSand.slow(self, this.version$supportingBlock);
		}
		this.version$onlyBrushesWall = self.isCollidedHorizontally && WallCollision.isMinor(self, x, z);
		this.version$autoJump.update(self, x, z);
	}

	@Override
	public SupportingBlock version$supportingBlock() {
		return this.version$supportingBlock;
	}

	@Override
	public AutoJump version$autoJump() {
		return this.version$autoJump;
	}

	/** After vanilla has looked for a double tap of the jump key, which makes creative players fly. */
	@Inject(method = "onLivingUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/AbstractClientPlayer;onLivingUpdate()V"))
	private void version$jump(final CallbackInfo ci) {
		if (this.version$autoJump.poll()) {
			((EntityPlayerSP) (Object) this).movementInput.jump = true;
		}
	}

	@Override
	public boolean version$onlyBrushesWall() {
		return this.version$onlyBrushesWall;
	}

	@Unique
	private static boolean version$isNewer(final Feature feature) {
		return VersionRules.client(feature) == GameVersion.V26_4_1;
	}
}
