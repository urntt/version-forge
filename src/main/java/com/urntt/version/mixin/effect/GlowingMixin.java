package com.urntt.version.mixin.effect;

import com.urntt.version.effect.Glowing;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The mark of {@link Glowing} entities, which the game tells clients of together with others such as sneaking. */
@Mixin(Entity.class)
public abstract class GlowingMixin implements Glowing {
	/** As in newer versions. */
	@Unique
	private static final String version$TAG = "Glowing";
	/** The same as in newer versions, which is why it gets through from their servers. */
	@Unique
	private static final int version$FLAG = 6;

	@Unique
	private boolean version$tagged;
	@Unique
	private int version$color = WHITE;

	@Shadow
	protected abstract boolean getFlag(int flag);

	@Shadow
	protected abstract void setFlag(int flag, boolean value);

	@Override
	public boolean version$isTagged() {
		return this.version$tagged;
	}

	@Override
	public boolean version$isMarked() {
		return this.getFlag(version$FLAG);
	}

	@Override
	public void version$mark(final boolean marked) {
		this.setFlag(version$FLAG, marked);
	}

	@Override
	public int version$color() {
		return this.version$color;
	}

	@Override
	public void version$setColor(final int color) {
		this.version$color = color;
	}

	@Inject(method = "writeToNBT", at = @At("RETURN"))
	private void version$write(final NBTTagCompound nbt, final CallbackInfo ci) {
		if (this.version$tagged) {
			nbt.setBoolean(version$TAG, true);
		}
	}

	@Inject(method = "readFromNBT", at = @At("RETURN"))
	private void version$read(final NBTTagCompound nbt, final CallbackInfo ci) {
		this.version$tagged = nbt.getBoolean(version$TAG);
	}
}
