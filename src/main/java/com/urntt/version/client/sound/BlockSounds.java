package com.urntt.version.client.sound;

import com.google.common.collect.ImmutableMap;
import com.urntt.version.feature.Features;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSponge;
import net.minecraft.block.BlockStoneSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

/**
 * {@link Features#BLOCK_SOUNDS}: 26.4.1 gave many blocks sounds of their own that have those of stone, wood, grass, or sand in
 * 1.8.9. What happened to the block follows from the sound's pitch, as the game plays a step's sound lower for hits and falls.
 */
final class BlockSounds {
	/** Between the pitches of the same sound for a hit, a fall, placing, and a step: 0.5, 0.75, 0.8, and 1 times the block's. */
	private static final float HIGHEST_HIT = 0.625F;
	private static final float HIGHEST_FALL = 0.775F;
	private static final float HIGHEST_PLACE = 0.9F;

	private static final SoundSet WET_SPONGE = SoundSet.of("block.wet_sponge");

	private final Map<Block, SoundSet> sets;
	/** What 1.8.9 plays for the blocks that have others in the newer release. */
	private final Set<Block.SoundType> olderTypes = new HashSet<>();

	BlockSounds() {
		SoundSet nether = SoundSet.of("block.nether_bricks");
		SoundSet iron = SoundSet.of("block.iron").pitch(1.0F);
		SoundSet wood = SoundSet.older("wood");
		SoundSet stone = SoundSet.older("stone");
		SoundSet crop = new SoundSet("block.crop.break", null, null, null);
		Map<Block, SoundSet> all = new HashMap<>();
		put(all, SoundSet.of("block.cobweb"), Blocks.web);
		put(all, crop, Blocks.wheat, Blocks.carrots, Blocks.potatoes);
		put(all, new SoundSet("block.ice.break", "block.ice.step", "block.ice.place", "block.ice.hit").fall("block.ice.hit"), Blocks.ice);
		put(all, new SoundSet("block.packed_ice.break", "block.packed_ice.step", "block.packed_ice.place", "block.packed_ice.hit")
				.fall("block.packed_ice.hit"), Blocks.packed_ice);
		put(all, iron, Blocks.iron_block, Blocks.iron_door, Blocks.iron_bars, Blocks.iron_trapdoor, Blocks.heavy_weighted_pressure_plate);
		// Its material is metal, which sounds as higher stone in both versions.
		put(all, SoundSet.older("stone").pitch(1.5F), Blocks.light_weighted_pressure_plate);
		put(all, new SoundSet("block.big_dripleaf.break", null, null, null), Blocks.waterlily);
		put(all, nether, Blocks.nether_brick, Blocks.nether_brick_fence, Blocks.nether_brick_stairs, Blocks.stone_slab, Blocks.double_stone_slab);
		put(all, SoundSet.of("block.nether_ore"), Blocks.quartz_ore);
		put(all, new SoundSet("block.nether_wart.break", null, null, null), Blocks.nether_wart);
		put(all, SoundSet.of("block.netherrack").hit("block.netherrack.hit"), Blocks.netherrack);
		put(all, SoundSet.of("block.soul_sand").hit("block.soul_sand.hit"), Blocks.soul_sand);
		put(all, SoundSet.of("block.spawner").pitch(1.0F), Blocks.mob_spawner);
		put(all, SoundSet.of("block.sponge").hit("block.sponge.hit"), Blocks.sponge);
		put(all, new SoundSet("block.vine.break", "block.vine.step", "block.vine.break", null).fall("block.vine.step"), Blocks.vine);
		put(all, wood, Blocks.noteblock, Blocks.jukebox, Blocks.tripwire_hook);
		put(all, stone, Blocks.lever, Blocks.unpowered_repeater, Blocks.powered_repeater, Blocks.unpowered_comparator, Blocks.powered_comparator);
		this.sets = Collections.unmodifiableMap(all);
		this.sets.keySet().forEach(block -> this.olderTypes.add(block.stepSound));
	}

	private static void put(final Map<Block, SoundSet> all, final SoundSet set, final Block... blocks) {
		for (Block block : blocks) {
			all.put(block, set);
		}
	}

	/** Whether {@code sound} can be that of a block that is placed, which other players' blocks are a moment after it. */
	boolean canBePlacing(final PlayedSound sound) {
		return this.olderTypes.stream().anyMatch(type -> isPlacing(sound, type));
	}

	/** Whether {@code sound} is that of placing {@code state}, and not of a block that will be there instead of it, such as air. */
	boolean isThere(final PlayedSound sound, final IBlockState state) {
		return isPlaced(sound, state) && (this.set(state) != null || !state.getBlock().getMaterial().isReplaceable());
	}

	/** Whether {@code state} makes the sound of being placed that {@code sound} is. */
	private static boolean isPlaced(final PlayedSound sound, final IBlockState state) {
		return isPlacing(sound, state.getBlock().stepSound);
	}

	private static boolean isPlacing(final PlayedSound sound, final Block.SoundType type) {
		float pitch = sound.pitch() / type.getFrequency();
		return type.getPlaceSound().equals(sound.name()) && pitch > HIGHEST_FALL && pitch < HIGHEST_PLACE;
	}

	/** What the newer release plays when {@code state} breaks, or {@code null} if the same. */
	PlayedSound broken(final PlayedSound sound, final IBlockState state) {
		Block.SoundType type = state.getBlock().stepSound;
		SoundSet set = type.getBreakSound().equals(sound.name()) ? this.set(state) : null;
		return set == null ? null : set.choose(sound, type, set.breaking);
	}

	/** What the newer release plays instead of {@code sound}, or {@code null} if the same. */
	PlayedSound newer(final PlayedSound sound, final SoundPlace place) {
		IBlockState here = place.block();
		if (isPlaced(sound, here)) {
			SoundSet set = this.set(here);
			return set == null ? null : set.choose(sound, here.getBlock().stepSound, set.placing);
		}
		Block.SoundType type = here.getBlock().stepSound;
		if (type.getStepSound().equals(sound.name()) && sound.pitch() / type.getFrequency() < HIGHEST_HIT) {
			SoundSet set = this.set(here);
			return set == null ? null : set.choose(sound, type, set.hitting);
		}
		IBlockState ground = place.ground();
		type = ground.getBlock().stepSound;
		SoundSet set = type.getStepSound().equals(sound.name()) ? this.set(ground) : null;
		if (set == null) {
			return null;
		}
		float pitch = sound.pitch() / type.getFrequency();
		return pitch < HIGHEST_HIT ? null : set.choose(sound, type, pitch < HIGHEST_FALL ? set.falling : set.step);
	}

	/** The newer sounds of {@code state}, or {@code null} if it has those of 1.8.9. */
	private SoundSet set(final IBlockState state) {
		Block block = state.getBlock();
		if (block instanceof BlockStoneSlab && state.getValue(BlockStoneSlab.VARIANT) != BlockStoneSlab.EnumType.NETHERBRICK) {
			return null;
		}
		if (block == Blocks.sponge && state.getValue(BlockSponge.WET)) {
			return WET_SPONGE;
		}
		return this.sets.get(block);
	}

	/** The names of a block's sounds, of which {@code null} ones are 1.8.9's. */
	private static final class SoundSet {
		/** What 1.8.9 calls the sounds of its materials. */
		private static final Map<String, String[]> OLDER = ImmutableMap.of("wood", new String[] {"dig.wood", "step.wood"},
				"stone", new String[] {"dig.stone", "step.stone"});

		private final String breaking;
		private final String step;
		private final String placing;
		private final String hitting;
		private final String falling;
		private final boolean isOlder;
		/** The pitch of the newer sounds, or 0 for that of the block in 1.8.9. */
		private final float pitch;

		private SoundSet(final String breaking, final String step, final String placing, final String hitting, final String falling,
				final boolean isOlder, final float pitch) {
			this.breaking = breaking;
			this.step = step;
			this.placing = placing;
			this.hitting = hitting;
			this.falling = falling;
			this.isOlder = isOlder;
			this.pitch = pitch;
		}

		private SoundSet(final String breaking, final String step, final String placing, final String hitting) {
			this(breaking, step, placing, hitting, step, false, 0.0F);
		}

		/** Most blocks have the sound of breaking for placing, too, and that of a step for hits and falls. */
		private static SoundSet of(final String block) {
			return new SoundSet(block + ".break", block + ".step", block + ".break", block + ".step");
		}

		/** The sounds that 1.8.9 has for the blocks of a material. */
		private static SoundSet older(final String material) {
			String[] names = OLDER.get(material);
			return new SoundSet(names[0], names[1], names[0], names[1], names[1], true, 0.0F);
		}

		private SoundSet hit(final String newer) {
			return new SoundSet(this.breaking, this.step, this.placing, newer, this.falling, this.isOlder, this.pitch);
		}

		private SoundSet fall(final String newer) {
			return new SoundSet(this.breaking, this.step, this.placing, this.hitting, newer, this.isOlder, this.pitch);
		}

		private SoundSet pitch(final float newer) {
			return new SoundSet(this.breaking, this.step, this.placing, this.hitting, this.falling, this.isOlder, newer);
		}

		private PlayedSound choose(final PlayedSound sound, final Block.SoundType type, final String name) {
			if (name == null) {
				return null;
			}
			PlayedSound chosen = this.isOlder ? sound.asOlder(name) : sound.asNewer(name);
			return this.pitch == 0.0F ? chosen : chosen.times(1.0F, this.pitch / type.getFrequency());
		}
	}
}
