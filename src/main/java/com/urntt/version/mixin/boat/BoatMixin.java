package com.urntt.version.mixin.boat;

import com.urntt.version.boat.Boats;
import com.urntt.version.boat.ColumnBoat;
import com.urntt.version.boat.RowedBoat;
import com.urntt.version.boat.RowedEntity;
import com.urntt.version.feature.Features;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraft.world.World;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#BOATS}: boats that {@link RowedBoat} moves and {@link Boats} seats two in. */
@Mixin(EntityBoat.class)
public abstract class BoatMixin extends Entity implements RowedEntity {
	@Unique
	private static final float version$VANILLA_WIDTH = 1.5F;
	@Unique
	private static final float version$VANILLA_HEIGHT = 0.6F;

	@Unique
	private RowedBoat version$rowed;
	@Unique
	private ColumnBoat version$column;

	private BoatMixin(final World world) {
		super(world);
	}

	@Override
	public RowedBoat version$rowed() {
		if (this.version$rowed == null) {
			this.version$rowed = new RowedBoat((EntityBoat) (Object) this);
		}
		return this.version$rowed;
	}

	@Override
	public ColumnBoat version$column() {
		if (this.version$column == null) {
			this.version$column = new ColumnBoat((EntityBoat) (Object) this);
		}
		return this.version$column;
	}

	@Override
	public void version$resize(final boolean isNewer) {
		float newWidth = isNewer ? Boats.WIDTH : version$VANILLA_WIDTH;
		if (this.width != newWidth) {
			double x = this.posX;
			double y = this.posY;
			double z = this.posZ;
			this.setSize(newWidth, isNewer ? Boats.HEIGHT : version$VANILLA_HEIGHT);
			this.setPosition(x, y, z);
		}
	}

	@Inject(method = "<init>(Lnet/minecraft/world/World;)V", at = @At("RETURN"))
	private void version$size(final World world, final CallbackInfo ci) {
		// Worlds are absent while the game looks at what entities there are.
		if (world != null) {
			version$resize(Boats.isNewer(world));
		}
	}

	@Inject(method = "entityInit", at = @At("RETURN"))
	private void version$addData(final CallbackInfo ci) {
		this.dataWatcher.addObject(RowedBoat.OARS_DATA, (byte) 0);
		this.dataWatcher.addObject(ColumnBoat.ROCKING_DATA, (byte) 0);
	}

	@Inject(method = "onUpdate", at = @At("HEAD"), cancellable = true)
	private void version$row(final CallbackInfo ci) {
		boolean isNewer = Boats.isNewer(this.worldObj) && !version$rowed().isRowedByOldClient();
		version$resize(isNewer);
		if (isNewer) {
			version$rowed().tick();
			ci.cancel();
		}
	}

	/** Vanilla breaks a boat that is fast and bumps into something. */
	@Redirect(method = "onUpdate", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/item/EntityBoat;isCollidedHorizontally:Z",
			opcode = Opcodes.GETFIELD))
	private boolean version$crashes(final EntityBoat boat) {
		return boat.isCollidedHorizontally && !Boats.isNewer(boat.worldObj);
	}

	@Inject(method = "updateFallState", at = @At("HEAD"), cancellable = true)
	private void version$fall(final double y, final boolean isOnGround, final Block block, final BlockPos pos, final CallbackInfo ci) {
		if (Boats.isNewer(this.worldObj)) {
			version$rowed().onFell(isOnGround);
			ci.cancel();
		}
	}

	/** Vanilla knows one passenger. */
	@Inject(method = "getCollisionBox", at = @At("HEAD"), cancellable = true)
	private void version$passThrough(final Entity entity, final CallbackInfoReturnable<AxisAlignedBB> cir) {
		if (Boats.of(entity) == (Object) this) {
			cir.setReturnValue(null);
		}
	}

	@Inject(method = "attackEntityFrom", at = @At("HEAD"), cancellable = true)
	private void version$ignorePassenger(final DamageSource source, final float amount, final CallbackInfoReturnable<Boolean> cir) {
		if (source instanceof EntityDamageSourceIndirect && source.getEntity() != null && Boats.of(source.getEntity()) == (Object) this) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "interactFirst", at = @At("HEAD"), cancellable = true)
	private void version$enter(final EntityPlayer player, final CallbackInfoReturnable<Boolean> cir) {
		if (Boats.isNewer(this.worldObj)) {
			cir.setReturnValue(!player.isSneaking() && !version$rowed().isLost()
					&& (this.worldObj.isRemote || Boats.enter(player, (EntityBoat) (Object) this)));
		}
	}

	@Inject(method = "updateRiderPosition", at = @At("HEAD"), cancellable = true)
	private void version$seat(final CallbackInfo ci) {
		if (Boats.seat(this)) {
			ci.cancel();
		}
	}
}
