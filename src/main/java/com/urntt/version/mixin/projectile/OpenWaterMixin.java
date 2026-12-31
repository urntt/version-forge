package com.urntt.version.mixin.projectile;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.projectile.OpenWater;
import java.util.Random;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#OPEN_WATER}: only a bobber in open water catches treasure ({@code FishingHook.isOpenWaterFishing}). */
@Mixin(EntityFishHook.class)
public abstract class OpenWaterMixin extends Entity {
	/** For how many ticks the bobber may be out of the water in total. */
	@Unique
	private static final int version$MOST_TICKS_OUTSIDE = 10;

	@Shadow
	public EntityPlayer angler;
	@Shadow
	public Entity caughtEntity;
	@Shadow
	private boolean inGround;
	/** For how much longer the fish bites. */
	@Shadow
	private int ticksCatchable;
	/** For how much longer the fish swims to the bobber. */
	@Shadow
	private int ticksCatchableDelay;

	@Unique
	private boolean version$isBobbing;
	@Unique
	private boolean version$isOpen = true;
	@Unique
	private int version$ticksOutside;

	private OpenWaterMixin(final World world) {
		super(world);
	}

	@Inject(method = "onUpdate", at = @At("HEAD"))
	private void version$lookAround(final CallbackInfo info) {
		if (this.worldObj.isRemote || this.caughtEntity != null || this.inGround) {
			return;
		}
		BlockPos pos = new BlockPos(this);
		boolean isInWater = OpenWater.isWater(this.worldObj, pos);
		this.version$isBobbing |= isInWater;
		if (!this.version$isBobbing) {
			return;
		}
		if (this.ticksCatchable <= 0 && this.ticksCatchableDelay <= 0) {
			this.version$isOpen = true;
		} else {
			this.version$isOpen = this.version$isOpen && this.version$ticksOutside < version$MOST_TICKS_OUTSIDE && OpenWater.isAround(this.worldObj, pos);
		}
		this.version$ticksOutside = isInWater ? Math.max(this.version$ticksOutside - 1, 0)
				: Math.min(this.version$ticksOutside + 1, version$MOST_TICKS_OUTSIDE);
	}

	/** Vanilla rolls once for junk, treasure, or fish. Without treasure, the others share its part as they share the rest. */
	@Redirect(method = "getFishingResult", at = @At(value = "INVOKE", target = "Ljava/util/Random;nextFloat()F", remap = false))
	private float version$roll(final Random random) {
		if (this.version$isOpen || VersionRules.server(Features.OPEN_WATER) != GameVersion.V26_4_1) {
			return random.nextFloat();
		}
		return OpenWater.rollWithoutTreasure(random, EnchantmentHelper.getLuckOfSeaModifier(this.angler), EnchantmentHelper.getLureModifier(this.angler));
	}
}
