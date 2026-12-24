package com.urntt.version.mixin.client.hand;

import com.urntt.version.hand.Offhand;
import net.minecraft.client.gui.GuiScreenBook;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A book that the {@link Offhand} opened is written with it too. */
@Mixin(GuiScreenBook.class)
public abstract class BookScreenMixin {
	@Shadow
	@Final
	private EntityPlayer editingPlayer;
	@Unique
	private boolean version$isInOffhand;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void version$rememberHand(final EntityPlayer player, final ItemStack book, final boolean isUnsigned, final CallbackInfo info) {
		this.version$isInOffhand = Offhand.isActing(player);
	}

	@Inject(method = "sendBookToServer", at = @At("HEAD"))
	private void version$startWriting(final boolean publish, final CallbackInfo info) {
		if (this.version$isInOffhand) {
			Offhand.start(this.editingPlayer);
		}
	}

	@Inject(method = "sendBookToServer", at = @At("RETURN"))
	private void version$finishWriting(final boolean publish, final CallbackInfo info) {
		if (this.version$isInOffhand) {
			Offhand.end(this.editingPlayer);
		}
	}
}
