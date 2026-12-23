# Behavior of each feature

How each feature behaves in each version, where that behavior lives in the game's code, and what the tests measure. Everything here was read in the decompiled code of the versions themselves. Names of 1.8.9 are MCP's (`stable_22`), those of 1.7.10 Feather's, and those of 26.4.1 Mojang's. "Vanilla" is 1.8.9 as Forge patches it.

[urntt/version](https://github.com/urntt/version/blob/main/docs/behavior.md) documents the same features the other way around, with more about the code of 26.4.1.

## Movement

### Velocity Cutoff (`velocity_cutoff`, client feel)

- **1.8.9** (`EntityLivingBase.onLivingUpdate`): at the start of each tick, each axis of the velocity becomes 0 on its own while it is below 0.005. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.aiStep`): a player's horizontal velocity becomes 0 as a whole while its length is below 0.003 (its square below 9.0E-6), and the vertical one while it is below 0.003.
- **Effect.** One tick before the top of a jump the vertical speed is 0.00302, which only 1.8.9 sets to 0.
- **Here.** `VelocityCutoffMixin` replaces the three constants, for the local player only: other players and mobs keep 1.8.9's cutoff, because the client only shows where the server moves them.
- **Measured.** Highest jump: 1.24919 blocks in 1.8.9, 1.25220 in 26.4.1. A speed of 0.0031 along one axis, or of 0.0022 along both, moves the player in 26.4.1 only.

### Entity Pushing (`entity_push`, server rule)

- **1.8.9** (`EntityLivingBase.collideWithNearbyEntities`, `Entity.applyEntityCollision`): in each tick on the server, a living entity pushes every entity that touches its box widened by 0.2 blocks on each side. The server does not tell a player that it pushed them, and the client leaves this step out, so nothing pushes a player. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.pushEntities`, `Entity.push`): the boxes themselves have to touch. Whoever is on a ladder, dead, or asleep is not moved, and neither are two that ride the same vehicle. On the client, every other living entity pushes the local player (`ClientLevel.getPushableEntities`, `RemotePlayer.aiStep`).
- The force is the same: 0.05 blocks per tick times the square root of the larger distance along x or z, at most 0.05.
- **Here.** `PushedEntitiesMixin` changes whom an entity pushes on the server, `PushForceMixin` whom the force moves, and `LocalPlayerPushMixin` with `OtherPlayerPushMixin` lets entities push the local player on the client. 26.4.1's teams can turn pushing off with a collision rule, which 1.8.9's teams do not have. Boats and minecarts are left as they are.
- **Not the damage.** That a crowd harms whoever is in it is the game rule `maxEntityCramming`.
- **Measured.** The speeds two pigs get while they touch (0.027), while they are 0.1 blocks apart (0.05 in 1.8.9, 0 in 26.4.1), and with one of them on a ladder, asleep, or riding. How far a pig, another player, and a bat, which pushes nobody, move the player.

## Survival

### Air Refill (`air_refill`, server rule)

- **1.8.9** (`EntityLivingBase.onEntityUpdate`): in the first tick above the water, the air is full again (300). 1.7.10 does the same.
- **26.4.1** (`LivingEntity.baseTick`, `increaseAirSupply`): the air comes back by 4 in each tick, so within 75 ticks. Under water it also comes back while nothing can drown the entity, for example with Water Breathing.
- **Here.** `AirRefillMixin` replaces the value on both sides, because 1.8.9 counts the air on both. 1.8.9 only shows the bubbles under water, so the air that is still missing is seen on the next dive.
- **Measured.** The air of a pig after one tick on each side.

## Blocks and sounds

### Mining Fatigue (`mining_fatigue`, server rule)

- **1.8.9** (`EntityPlayer.getBreakSpeed`): the breaking speed is multiplied by 0.3, 0.09, 0.0027, and 0.00081 for the levels I, II, III, and IV and above.
- **26.4.1** (`Player.getDestroySpeed`): by 0.3 to the power of the level.
- **1.7.10** (`PlayerEntity.getMiningSpeed`): each level takes away 0.2 of the speed, all of it from level V on.
- **Here.** `MiningFatigueMixin` replaces the four factors on both sides: the client breaks blocks with this speed, and the server checks how far a block was broken with it (`ItemInWorldManager.blockRemoving`).
- **Measured.** The share of the speed left with the levels I to V, on the client and on the server.

## Game rules

The rules of 26.4.1 that 1.8.9 lacks (`NewerGameRule`). They are game rules in 26.4.1 too, so they are not features with versions: each world sets them with `/gamerule`, and their defaults keep 1.8.9's behavior. The names are the older ones, which 26.4.1 still converts when it loads a world (`GameRuleRegistryFix`), because 1.8.9's own rules look like them; the table lists 26.4.1's. All of them work on the server alone.

| Rule | 26.4.1 | Where 1.8.9 decides it |
| --- | --- | --- |
| `allowEnteringNetherUsingPortals` | `allow_entering_nether_using_portals` | Forge's `EntityTravelToDimensionEvent` |
| `blockExplosionDropDecay` | `block_explosion_drop_decay` | `Explosion.doExplosionB`: each block drops with a chance of 1 / size. Without an exploding entity, a block caused it |
| `commandBlocksEnabled` | `command_blocks_work` | `CommandBlockLogic.trigger` |
| `commandModificationBlockLimit` | `max_block_modifications` | `CommandFill.processCommand`, `CommandClone.processCommand` |
| `disablePlayerMovementCheck` | `player_movement_check`, the other way around | `NetHandlerPlayServer.processPlayer`: more than 10 blocks farther than the speed allows |
| `doImmediateRespawn` | `immediate_respawn` | The server acts at the end of the tick as if the player had clicked "Respawn"; 26.4.1 tells the client to skip the screen |
| `doVinesSpread` | `spread_vines` | `BlockVine.updateTick` |
| `doWeatherCycle` | `advance_weather` | `World.updateWeatherBody`, `WorldServer.resetRainAndThunder` |
| `drowningDamage` | `drowning_damage` | Forge's `LivingAttackEvent`, for players |
| `enderPearlsVanishOnDeath` | `ender_pearls_vanish_on_death` | `EntityEnderPearl.onUpdate`; a respawned player is a new entity, which `onImpact` then has to find |
| `fallDamage` | `fall_damage` | Forge's `LivingAttackEvent`, for players. Landing with an ender pearl counts as falling |
| `fireDamage` | `fire_damage` | Forge's `LivingAttackEvent`, for players |
| `fireSpreadRadiusAroundPlayer` | `fire_spread_radius_around_player` | `BlockFire.updateTick`, `BlockStaticLiquid.updateTick`. Fire out of reach waits instead of going out |
| `globalSoundEvents` | `global_sound_events` | `WorldManager.broadcastSound`. In 26.4.1 the sound is then played near its source instead; its client has no such sound for the wither and the dragon, so nobody hears them there either |
| `lavaSourceConversion` | `lava_source_conversion` | `BlockDynamicLiquid.updateTick`, which only turns water into sources |
| `maxEntityCramming` | `max_entity_cramming` | `EntityLivingBase.collideWithNearbyEntities`. From `LivingEntity.pushEntities`: 6 damage in one of 4 ticks while at least as many entities as the limit, not counting riders, touch the entity |
| `mobExplosionDropDecay` | `mob_explosion_drop_decay` | As `blockExplosionDropDecay`. 1.8.9 explodes a ghast's fireball without naming it, so `FireballExplosionMixin` does |
| `playersNetherPortalCreativeDelay` | `players_nether_portal_creative_delay` | `EntityPlayer.getMaxInPortalTime` |
| `playersNetherPortalDefaultDelay` | `players_nether_portal_default_delay` | `EntityPlayer.getMaxInPortalTime` |
| `playersSleepingPercentage` | `players_sleeping_percentage` | `WorldServer.areAllPlayersAsleep`. At 100, 1.8.9 decides: a spectator then keeps everyone awake |
| `pvp` | `pvp` | `EntityPlayerMP.canPlayersAttack`, along with the server's own setting |
| `snowAccumulationHeight` | `max_snow_accumulation_height` | `WorldServer.updateBlocks`, which only places a first layer. Entities are lifted onto a new layer, as in 26.4.1 |
| `spawnMonsters` | `spawn_monsters` | `WorldServer.tick` (natural spawning and village sieges), `BlockPortal.updateTick`, `EntityEnderPearl.onImpact`, and Forge's `ZombieEvent.SummonAidEvent` |
| `spawnRadius` | `respawn_radius` | `WorldProvider.getRandomizedSpawnPoint`, which Forge changed: players appear beside the spawn point, not around it |
| `spawnerBlocksEnabled` | `spawner_blocks_work` | `MobSpawnerBaseLogic.isActivated` |
| `tntExplodes` | `tnt_explodes` | `BlockTNT`, `EntityTNTPrimed.explode`, `EntityMinecartTNT`, and `BlockDispenser.dispense` |
| `tntExplosionDropDecay` | `tnt_explosion_drop_decay` | As `blockExplosionDropDecay`, for TNT and TNT minecarts |
| `waterSourceConversion` | `water_source_conversion` | `BlockDynamicLiquid.updateTick` |

- **Differences.** With `tntExplodes` off, flint and steel used on TNT lights a fire next to it; in 26.4.1 it does nothing. A hardcore world has no immediate respawn, because "Respawn" deletes the world in 1.8.9.
- **Not here.** Rules about things 1.8.9 does not have (raids, patrols, wandering traders, wardens, phantoms, freezing, elytra, chains of command blocks, angry neutral mobs, recipes to unlock, the locator bar, advancements), rules 1.8.9 has already (such as `keepInventory`), and `spectators_generate_chunks`, `max_minecart_speed`, and `projectiles_can_break_blocks`.
- **Measured.** Each rule on and off: for example, TNT, a TNT minecart, a creeper, a ghast's fireball, and a bed drop between a sixth and a third of the blocks they destroy, and all of them once their own rule is off.
