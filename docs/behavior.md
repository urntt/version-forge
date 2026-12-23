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

## Combat

What a player's hit is follows from 26.4.1's `Player.attack` (`Attack`): knocking back while the player sprints; critical by the rule of 1.8.9 (`EntityPlayer.attackTargetEntityWithCurrentItem`), under which a sprinting player's hit can be critical too; and without damage when `attackEntityFrom` refuses it, for example because the target was hurt within the last 10 ticks. Hits always have full strength, because 1.8.9 has no attack cooldown. `PlayerAttackMixin` works it out on the server right before the target is hurt and acts on it right after.

### Sweeping (`sweep`, server rule)

- **1.8.9**: a hit only hurts its target. 1.7.10 does the same.
- **26.4.1** (`Player.isSweepAttack`, `Player.doSweepAttack`): a hit with a sword that hurt its target also hurts every other living entity that touches the target's box widened by 1 block to the sides and 0.25 blocks up and down, and whose feet are less than 3 blocks from the player's. It does not if the hit was critical, if the player sprints or is not on the ground, or if their last movement was longer than 2.5 times their speed attribute, 0.25 blocks for a player without effects. The damage is 1 plus the sword's enchantments, which apply as in a normal hit, and the entities are knocked back by 0.4 where the player looks.
- **The particle** (`AttackSweepParticle`) is an arc 1 block in front of the player at half of their height, which runs through 8 pictures in 5 ticks.
- **Here.** `SweepAttack` does this on the server. The movement is what the last movement packet moved the player by (`PlayerConnectionAccessor`), as in 26.4.1. 1.8.9 cannot show the particle, so clients with the mod draw it themselves (`SweepParticle`) when the server tells them about the hit, whichever version they chose for this feature, because the server decides it. Its sound belongs to Attack Sounds.
- **Measured.** The damage of pigs 0.9 and 1.1 blocks beside the target, 3.1 blocks from the player, and 0.2 and 0.3 blocks above the target; with Sharpness and Fire Aspect; with a speed of 0.249 and 0.251, sprinting, falling, rising, with an axe, and with an empty hand; the knockback in two directions; and the particle's place, pictures, and pixels.

## Survival

### Air Refill (`air_refill`, server rule)

- **1.8.9** (`EntityLivingBase.onEntityUpdate`): in the first tick above the water, the air is full again (300). 1.7.10 does the same.
- **26.4.1** (`LivingEntity.baseTick`, `increaseAirSupply`): the air comes back by 4 in each tick, so within 75 ticks. Under water it also comes back while nothing can drown the entity, for example with Water Breathing.
- **Here.** `AirRefillMixin` replaces the value on both sides, because 1.8.9 counts the air on both. 1.8.9 only shows the bubbles under water, so the air that is still missing is seen on the next dive, unless Air Bubbles follows 26.4.1.
- **Measured.** The air of a pig after one tick on each side.

## Blocks and sounds

### Mining Fatigue (`mining_fatigue`, server rule)

- **1.8.9** (`EntityPlayer.getBreakSpeed`): the breaking speed is multiplied by 0.3, 0.09, 0.0027, and 0.00081 for the levels I, II, III, and IV and above.
- **26.4.1** (`Player.getDestroySpeed`): by 0.3 to the power of the level.
- **1.7.10** (`PlayerEntity.getMiningSpeed`): each level takes away 0.2 of the speed, all of it from level V on.
- **Here.** `MiningFatigueMixin` replaces the four factors on both sides: the client breaks blocks with this speed, and the server checks how far a block was broken with it (`ItemInWorldManager.blockRemoving`).
- **Measured.** The share of the speed left with the levels I to V, on the client and on the server.

### Attack Sounds (`attack_sounds`, display)

- **1.8.9**: hitting makes no sound of its own, only the target does. 1.7.10 does the same.
- **26.4.1** (`Player.attack`, `Player.attackVisualEffects`): the server plays, where the player is and at full volume, the knockback sound for a sprinting player, and then the sound of a sweeping, critical, or strong hit, or of one without damage. A weak hit, one before the attack cooldown is over, cannot happen here yet.
- **Here.** A server with the mod tells the clients near a hit what it was (`AttackPayload`), and each plays the sounds if it wants them (`AttackEffects`), so the hits of others are heard too. A server without the mod says nothing, and the client works out the player's own hits right before it runs them itself (`PlayerAttackSoundMixin`). It then takes a target that was hurt within the last 10 ticks for one that takes no damage; the server lets a harder hit through, which the client cannot know.
- **Measured.** The sounds of a first hit and of one right after it: standing, sprinting, falling, with a sword, and with Sweeping. The player's own hit is heard once in singleplayer, and on a server without the mod.

### Armor Sounds (`armor_sounds`, display)

- **1.8.9**: putting on armor makes no sound. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.onEquipItem`): the server plays a sound of the armor's material when a slot gets another item, except for spectators and silent entities and in an entity's first tick. Pumpkins and heads have the generic sound.
- **Here.** The client notices the change (`ArmorSounds`), so it works on every server: for the player by comparing their armor in each tick, starting when the server has sent their inventory, and for others when the server tells about their equipment, except within 5 ticks after the entity appeared. A piece that only got more damaged is still the same piece. 26.4.1 has no sound for armor of a mod's own material; here it is the generic one.
- **Measured.** The sound of each material, of a pumpkin, and of a head; of a piece that is worn out, repaired, enchanted, taken off, and in a slot where it does not belong; nothing after a respawn; and a zombie's armor when it appears, when it changes, and while the zombie is silent.

## HUD and screens

### Air Bubbles (`air_bubbles`, display)

- **1.8.9** (`GuiIngame.renderPlayerStats`, in Forge `GuiIngameForge.renderAir`): the bubbles are shown while the player's head is underwater: the full ones, and one that pops for the last two ticks of its air. 1.7.10 does the same.
- **26.4.1** (`Hud.extractAirBubbles`): they are also shown above the water until the air is full again. Bubbles that are gone are shown as empty ones, underwater one tick after they have popped, and tremble when all of them are empty. Each bubble that pops underwater makes a sound, which gets louder and higher from the third and the fifth empty bubble on.
- **Here.** `AirBubblesMixin` draws them in Forge's place, on the row Forge reserves for them. The full and the popping bubble are those of 1.8.9's `icons.png`, so they follow the player's resource pack. Whether the air comes back at once or bit by bit is Air Refill.
- **Measured.** The ten bubbles, read from the frame, with 300, 271, 150, 149, 121, 1, and 0 ticks of air, underwater and above; and the volume and pitch of each pop.

## Newer sounds and textures

Four features use files of 26.4.1 that 1.8.9 lacks (`assets/version/newer_assets/features.json`): 12 sound events with their sounds, the empty bubble, and the 8 pictures of the sweep. The jar contains none of them; `com.urntt.version.client.assets` finds or downloads them, and `NewerAssetPack` gives them to the game as a resource pack above the mod's own and below the player's. Until then the game uses the mod's own files under the same names. The sounds of 1.8.9 in the mod's `sounds.json` were chosen by comparing how the spectra of all of 1.8.9's sounds at several pitches change over time with those of the newer ones, and for armor by what they are the sound of.

- **From an installed copy**, the sounds are found by their hash in the launcher's `assets/objects`, which all versions share, and the textures in the version's jar.
- **From Mojang's servers**, sounds are single files. Of the client's jar, only the bytes of the wanted entries are requested (`Range`), and the mod unpacks them.
- **Measured.** Unit tests cover damaged files, wrong answers, and an interrupted download with a server of their own. The game test sees the question, checks what the game uses without the files, downloads the real ones, and checks that the game then uses those.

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
