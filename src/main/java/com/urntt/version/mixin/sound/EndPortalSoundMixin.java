package com.urntt.version.mixin.sound;

import com.urntt.version.feature.Features;
import com.urntt.version.gamerule.NewerGameRule;
import com.urntt.version.sound.MoreSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemEnderEye;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#MORE_SOUNDS}: an eye of ender in the frame of an end portal, and the portal that opens ({@code EnderEyeItem}). */
@Mixin(ItemEnderEye.class)
public abstract class EndPortalSoundMixin {
	/** Where a portal has just opened. Only servers open one. */
	@Unique
	private final List<BlockPos> version$portal = new ArrayList<>();

	@ModifyArg(method = "onItemUse", index = 0, at = @At(value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/BlockPos;Lnet/minecraft/block/state/IBlockState;I)Z"))
	private BlockPos version$notePortal(final BlockPos pos) {
		this.version$portal.add(pos);
		return pos;
	}

	@Inject(method = "onItemUse", at = @At("RETURN"))
	private void version$soundEye(final ItemStack stack, final EntityPlayer player, final World world, final BlockPos pos,
			final EnumFacing side, final float hitX, final float hitY, final float hitZ, final CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ()) {
			return;
		}
		MoreSounds.play(world, pos, "block.end_portal_frame.fill");
		if (!world.isRemote && !this.version$portal.isEmpty()) {
			// From one corner to the other.
			BlockPos first = this.version$portal.get(0);
			BlockPos last = this.version$portal.get(this.version$portal.size() - 1);
			this.version$portal.clear();
			if (NewerGameRule.GLOBAL_SOUND_EVENTS.isOn(world)) {
				MoreSounds.playToAll(world, new Vec3((first.getX() + last.getX() + 1) / 2.0, first.getY() + 0.5, (first.getZ() + last.getZ() + 1) / 2.0),
						"block.end_portal.spawn");
			}
		}
	}
}
