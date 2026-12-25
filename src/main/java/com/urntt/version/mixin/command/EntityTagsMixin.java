package com.urntt.version.mixin.command;

import com.urntt.version.command.Tags;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraftforge.common.util.Constants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the tags of each entity, also while no command looks at them. */
@Mixin(Entity.class)
public abstract class EntityTagsMixin implements Tags.TaggedEntity {
	@Unique
	private Set<String> version$tags;

	@Override
	public Set<String> version$tags() {
		if (this.version$tags == null) {
			this.version$tags = new LinkedHashSet<>();
		}
		return this.version$tags;
	}

	@Inject(method = "writeToNBT", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/Entity;writeEntityToNBT(Lnet/minecraft/nbt/NBTTagCompound;)V"))
	private void version$saveTags(final NBTTagCompound nbt, final CallbackInfo info) {
		if (this.version$tags != null && !this.version$tags.isEmpty()) {
			NBTTagList list = new NBTTagList();
			this.version$tags.forEach(tag -> list.appendTag(new NBTTagString(tag)));
			nbt.setTag(Tags.KEY, list);
		}
	}

	@Inject(method = "readFromNBT", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/entity/Entity;readEntityFromNBT(Lnet/minecraft/nbt/NBTTagCompound;)V"))
	private void version$loadTags(final NBTTagCompound nbt, final CallbackInfo info) {
		if (nbt.hasKey(Tags.KEY, Constants.NBT.TAG_LIST) || this.version$tags != null) {
			this.version$tags().clear();
			NBTTagList list = nbt.getTagList(Tags.KEY, Constants.NBT.TAG_STRING);
			for (int index = 0; index < list.tagCount(); index++) {
				Tags.add((Entity) (Object) this, list.getStringTagAt(index));
			}
		}
	}
}
