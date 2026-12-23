package com.urntt.version.enchantment;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** What the server does for {@link NewerEnchantment}s that Forge has events for. */
public final class EnchantmentEvents {
	@SubscribeEvent
	public void onWorldTick(final TickEvent.WorldTickEvent event) {
		if (event.phase == TickEvent.Phase.END && event.world instanceof WorldServer) {
			FrostedIce ice = FrostedIce.of((WorldServer) event.world);
			if (NewerEnchantment.FROST_WALKER.exists()) {
				ice.tick();
			} else {
				ice.meltAll();
			}
		}
	}

	/** {@link FrostedIce} cannot be collected. The event comes when the block is gone, and Forge then takes it for air. */
	@SubscribeEvent
	public void onHarvest(final BlockEvent.HarvestDropsEvent event) {
		if (event.isSilkTouching && event.world instanceof WorldServer && FrostedIce.of((WorldServer) event.world).contains(event.pos)) {
			event.drops.removeIf(stack -> stack.getItem() == Item.getItemFromBlock(Blocks.ice));
		}
	}
}
