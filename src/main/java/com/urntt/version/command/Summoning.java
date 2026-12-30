package com.urntt.version.command;

import com.urntt.version.command.parse.CommandReader;
import com.urntt.version.data.EntityNames;
import net.minecraft.command.CommandException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** Makes the entity of {@code /execute summon}. */
final class Summoning {
	private final String name;

	private Summoning(final String name) {
		this.name = name;
	}

	static Summoning read(final CommandReader reader) throws CommandException {
		int start = reader.place();
		String name = reader.name(EntityNames::summonable);
		if (!EntityNames.isSummonable(name)) {
			reader.goTo(start);
			throw reader.error("commands.version.parse.type", name);
		}
		return new Summoning(name);
	}

	Entity summon(final CommandSource source) throws CommandException {
		World world = source.getEntityWorld();
		Vec3 position = source.getPositionVector();
		if (!world.isBlockLoaded(new BlockPos(position))) {
			throw Replies.failure(source, "commands.version.not_loaded");
		}
		if (EntityNames.isLightning(this.name)) {
			Entity lightning = new EntityLightningBolt(world, position.xCoord, position.yCoord, position.zCoord);
			world.addWeatherEffect(lightning);
			return lightning;
		}
		Entity entity = EntityNames.create(this.name, world);
		if (entity == null) {
			throw new CommandException("commands.summon.failed");
		}
		entity.setLocationAndAngles(position.xCoord, position.yCoord, position.zCoord, entity.rotationYaw, entity.rotationPitch);
		if (entity instanceof EntityLiving) {
			((EntityLiving) entity).onInitialSpawn(world.getDifficultyForLocation(new BlockPos(entity)), null);
			EntityNames.setKind(entity, this.name);
		}
		world.spawnEntityInWorld(entity);
		return entity;
	}
}
