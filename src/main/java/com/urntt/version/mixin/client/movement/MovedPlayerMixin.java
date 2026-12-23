package com.urntt.version.mixin.client.movement;

import com.urntt.version.VersionRules;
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

/** What newer versions work out at the end of each of the local player's movements, which {@link LocalPlayerMoveMixin} reports. */
@Mixin(EntityPlayerSP.class)
public abstract class MovedPlayerMixin implements MovedPlayer {
	@Unique
	private final SupportingBlock version$supportingBlock = new SupportingBlock();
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
	}

	@Override
	public SupportingBlock version$supportingBlock() {
		return this.version$supportingBlock;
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
