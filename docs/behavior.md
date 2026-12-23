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

## Blocks and sounds

### Mining Fatigue (`mining_fatigue`, server rule)

- **1.8.9** (`EntityPlayer.getBreakSpeed`): the breaking speed is multiplied by 0.3, 0.09, 0.0027, and 0.00081 for the levels I, II, III, and IV and above.
- **26.4.1** (`Player.getDestroySpeed`): by 0.3 to the power of the level.
- **1.7.10** (`PlayerEntity.getMiningSpeed`): each level takes away 0.2 of the speed, all of it from level V on.
- **Here.** `MiningFatigueMixin` replaces the four factors on both sides: the client breaks blocks with this speed, and the server checks how far a block was broken with it (`ItemInWorldManager.blockRemoving`).
- **Measured.** The share of the speed left with the levels I to V, on the client and on the server.
