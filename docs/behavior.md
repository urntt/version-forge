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

### Collision Order (`collision_order`, client feel)

- **1.8.9** (`Entity.moveEntity`): blocks stop the movement along y, then x, then z, each from where the one before ended. 1.7.10 does the same.
- **26.4.1** (`Entity.collideWithShapes`, `Direction.axisStepOrder`): along y first, then z before x if the movement along x is shorter than along z.
- **Here.** `PlayerCollision` works out the movement, together with Step-Up, for players on both sides: the server moves a player again to check the position they report. `PlayerCollisionMixin` hands the result to vanilla's `moveEntity` as the only box in the way (`ResolvedMovement`), so vanilla still does everything after the collision itself, and other mods' changes around it keep working. While both features are on 1.8.9, vanilla's own code runs.
- **Not reproduced.** 26.4.1 ignores overlaps below 1.0E-7 blocks; the boxes here follow 1.8.9, which does not.
- **Measured.** A movement by (0.3, 0.5) towards the corner of a pillar 0.1 blocks away on both axes gets the player (0.3, 0.1) in 1.8.9 and (0.1, 0.5) in 26.4.1.

### Step-Up (`step_up`, client feel)

- **1.8.9** (`Entity.moveEntity`): when a wall stops a player who is on the ground, or lands in the same movement, the whole box rises by up to 0.6 blocks from where it was before the movement, moves sideways, and comes down again. It tries this with the box stretched along the movement and with the box itself, and takes the one that gets farther, if it gets farther than without a step.
- **26.4.1** (`Entity.collide`, `Entity.collectCandidateStepUpHeights`): from where the player lands, it tries the bottoms and tops of the boxes around, up to 0.6 blocks, the lowest first, and takes the first that gets farther than without a step.
- **1.7.10** (`Entity.move`): as in 1.8.9, but by only 0.5 blocks, because a player's feet were 0.1 blocks below the origin of their eye height's step, only with the box itself, and coming down by the whole height.
- **Here.** `PlayerCollision`, see Collision Order. In 1.7.10, a sneaking player whose view was still coming up again could not step; that is not reproduced.
- **Measured.** Falling by 0.5 from 0.45 blocks above the ground next to a whole block puts the player on top of it in 1.8.9 only; from 0.52 blocks in 1.7.10 too. A bed, 9/16 high, can be stepped onto in 1.8.9 and 26.4.1, a slab in all three. 20000 random movements between slabs, stairs, snow, fences, and blocks give the same with this mod's version of 1.8.9's step, which only runs together with 26.4.1's order, as with vanilla's own.

### Sneak Edge (`sneak_edge`, client feel)

- **1.8.9** (`Entity.moveEntity`): only on the ground, a sneaking player's movement gets shorter in steps of 0.05 blocks until the whole box, one block lower, touches something. 1.7.10 does the same.
- **26.4.1** (`Player.maybeBackOffFromEdge`, `Player.canFallAtLeast`): in the same steps, but until something is within 0.6 blocks below the feet; also in the air while the player has fallen less than that and there is ground within the rest of it; never while flying or moving up.
- **Here.** `PlayerCollisionMixin` replaces when vanilla's rule applies and which boxes it asks for (`SneakEdge`), on both sides.
- **Measured.** Sneaking down from a block over snow, which is 0.625 blocks lower, works in 1.8.9 only. Over an edge from 0.1 blocks above the block, 26.4.1 holds the player and 1.8.9 does not; from 0.7 blocks, while moving up, and while flying, 26.4.1 does not.

### Ground Block (`movement_block`, client feel)

- **1.8.9** (`EntityLivingBase.moveEntityWithHeading`): the slipperiness of the block below the center of the player, one block under the feet, sets how fast the player gets and how far they slide. 1.7.10 does the same.
- **26.4.1** (`Entity.getBlockPosBelowThatAffectsMyMovement`, `Entity.checkSupportingBlock`): that of the block which holds the player up, the one whose center is closest to the feet, at the height half a block below them. A player who has just moved off the edge of a block still counts as held by it for one tick.
- **Here.** `SupportingBlock` finds the block at the end of each movement of the local player (`LocalPlayerMoveMixin`), and `GroundMovementMixin` hands it to vanilla.
- **Measured.** Pushed by 0.4 blocks per tick along the edge of ice with the center over air, the player slides 0.87 blocks in 1.8.9 and 3.65 in 26.4.1. In the tick after the end of the ice, the speed falls by the factor 0.546 of air in 1.8.9 and by the 0.892 of ice in 26.4.1.

### Ladder Jump (`ladder_jump`, client feel)

- **1.8.9** (`EntityLivingBase.moveEntityWithHeading`): a player on a ladder or a vine climbs while something stops them sideways. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.handleRelativeFrictionAndCalculateMovement`): also while they hold jump.
- **Here.** `GroundMovementMixin`, for the local player.
- **Measured.** How high holding jump for 40 ticks gets on a column of ladders: 1.249 blocks, which is a jump, and more than 4.5.

### Position Updates (`position_packets`, client feel)

- **1.8.9** (`EntityPlayerSP.onUpdateWalkingPlayer`): the client sends the position when it is more than 0.03 blocks from the last one it sent, and otherwise in every 21st tick. 1.7.10 does the same.
- **26.4.1** (`LocalPlayer.sendPosition`): when it is more than 0.0002 blocks away, and otherwise in every 20th tick.
- **Here.** `PositionPacketsMixin` replaces both constants.
- **Measured.** Movements by 0.031 and 0.029 blocks are reported after 1 and 21 ticks in 1.8.9, movements by 0.00021 and 0.00019 blocks after 1 and 20 ticks in 26.4.1.

### Sprint: Walls (`sprint_walls`, client feel)

- **1.8.9** (`EntityPlayerSP.onLivingUpdate`): a player who touched a wall in the last tick stops sprinting. 1.7.10 does the same.
- **26.4.1** (`LocalPlayer.isHorizontalCollisionMinor`): not if the angle between where the keys point and where the player moved is below 8 degrees.
- **Here.** `LocalPlayerSprintMixin`, with `WallCollision`.
- **Measured.** Sprinting along a wall 5 and 10 degrees towards it: 1.8.9 stops at both, 26.4.1 only at the second.

### Sprint: Slow Input (`sprint_slow_input`, client feel)

- **1.8.9** (`EntityPlayerSP.onLivingUpdate`): a sprint stops while the forward input is below 0.8, and sneaking (0.3) and using an item (0.2) make it so. 1.7.10 does the same.
- **26.4.1** (`LocalPlayer.shouldStopRunSprinting`): it stops without any forward input. Sneaking and using an item only keep a sprint from starting.
- **Here.** `LocalPlayerSprintMixin`.
- **Measured.** For how many of 8 ticks a sprint goes on while sneaking and while drawing a bow: none and all.

### Sprint: Blindness and Water (`sprint_blind_water`, client feel)

- **1.8.9** (`EntityPlayerSP.onLivingUpdate`): blindness keeps a sprint from starting and does not stop one; water does neither. 1.7.10 does the same.
- **26.4.1** (`LocalPlayer.canStartSprinting`, `LocalPlayer.isSprintingPossible`): both stop a sprint and keep it from starting, water only while the eyes are above it and the player does not fly.
- **Here.** `LocalPlayerSprintMixin`.
- **Measured.** Whether a sprint goes on and starts while blind, in water one block deep, and in water three blocks deep.

### Sprint: Double Tap (`sprint_start`, client feel)

- **1.8.9** (`EntityPlayerSP.onLivingUpdate`): a tap is a tick in which the forward input reaches 0.8, on the ground, unless the sneak key was held in the tick before. A second one within 7 ticks starts a sprint. Using an item forgets the first one, and letting go of the item with forward held counts as a tap, because the input rises again.
- **1.7.10** (`InputClientPlayerEntity.tickMovement`): the sneak key does not matter, so letting go of it with forward held counts as a tap too.
- **26.4.1** (`LocalPlayer.aiStep`): a tap is a press of the forward key, also in the air. Using an item, walking backward, and sneaking forget the first one.
- **Here.** `LocalPlayerSprintMixin`.
- **Measured.** Double taps on the ground, in the air, with backward or sneaking between them, by letting go of sneaking twice, and after a bow, each with both versions of Sneak Slowdown, whose timing a tap depends on.

### Sprint: Time Limit (`sprint_limit`, client feel)

- **1.8.9** (`EntityPlayerSP.setSprinting`): a sprint ends after 600 ticks. While the sprint key is held, the next one starts at once. 1.7.10 does the same.
- **26.4.1**: no limit.
- **Here.** `LocalPlayerSprintMixin` keeps the counter from running down.
- **Measured.** How long a sprint lasts: 600 ticks, and more than 610.

### Sneak Slowdown (`sneak_slowdown`, client feel)

- **1.8.9** (`MovementInputFromOptions.updatePlayerMoveState`): the input is multiplied by 0.3 exactly while the sneak key is held, also while flying. 1.7.10 does the same.
- **26.4.1** (`LocalPlayer.aiStep`, `LocalPlayer.modifyInput`): while the player crouches, which the game decides before it reads the keys, so from one tick after the key goes down to one tick after it comes up, and never while flying or riding.
- **Here.** `SneakSlowdownMixin`.
- **Measured.** The forward input in the two ticks after the key goes down and in the two after it comes up, and while flying.

### Sneak Eye Height (`sneak_eye`, server rule)

- **1.8.9** (`EntityPlayer.getEyeHeight`): the eyes of a sneaking player are 0.08 blocks lower, at 1.54.
- **1.7.10** (`ClientPlayerEntity`, `ServerPlayerEntity.getEyeHeight`): the client moves its own player down by 0.08 blocks instead, and the server does not know: there the eyes stay at 1.62, so arrows and thrown items start a little higher than the crosshair shows.
- **26.4.1** (`Avatar.getDefaultDimensions`): 1.27.
- **Here.** `PlayerPoseMixin`, with the pose instead of the sneak key: a player whom blocks keep from standing has the eyes of one who sneaks. A sneaking player who flies has the eyes of a standing one in 26.4.1.
- **Measured.** The eyes on both sides, on the ground, under slabs without the sneak key, and while flying.

### Sneak Hitbox (`sneak_box`, server rule)

- **1.8.9** (`EntityPlayer`): sneaking does not change the box, 0.6 x 1.8. 1.7.10 does the same.
- **26.4.1** (`Avatar.POSES`, `Player.updatePlayerPose`): 0.6 x 1.5. A player who lets go of the key where only that fits stays crouched, and as slow as while sneaking.
- **Here.** `PlayerPoseMixin` sets the box after each tick, on both sides. Vanilla pushes the local player out of blocks as if they were 1.8 blocks tall, so while they are smaller, `ClosestSpace` does it the way of 26.4.1, with their own height.
- **Measured.** The box on both sides, how far a sneaking player gets under slabs 1.5 blocks above the ground (1.8 blocks in two seconds, or up to their edge), that they stay slow and crouched there without the key, and that nothing pushes them out of such a gap.

### Swimming and Crawling (`poses`, server rule)

- **1.8.9**: a player always stands. 1.7.10 does the same.
- **26.4.1** (`Entity.updateSwimming`, `Player.updatePlayerPose`): a player who sprints with the eyes under water swims until they stop sprinting or leave the water. Their box is 0.6 x 0.6 with the eyes at 0.4, and so is that of a player who fits neither standing nor sneaking, who then crawls as slowly as others sneak.
    - `Player.travel`: a swimming player moves up and down with their look, by 0.06 (0.085 when looking down steeply) of the difference to it per tick, but upwards only while the block 0.9 above their feet is water or they hold jump.
    - `LocalPlayer.shouldStopSwimSprinting`: neither walls nor sneaking stop a swimming sprint, only hunger, leaving the water, or having no forward key while neither on the ground nor sneaking. It can start while sneaking under water.
    - `LocalPlayer.aiStep`: pressing jump twice does not start to fly.
    - `LivingEntity.jumpOutOfFluid`: a wall lifts a swimming player without the jump key.
    - `LocalPlayer.shouldStopRunSprinting`, `Entity.isInShallowWater`: a sprint stops in water that the eyes are not under, as they were a tick before. So a sprint always ends at the surface when a player gets into water. With the sprint key held, it starts again as soon as the eyes are under water, and the player swims a tick later. After pressing forward twice, it does not.
    - `AvatarRenderer.setupRotations`, `HumanoidModel.setupSwimAnimation`: the body lies down over eleven ticks, along the look while in water, and the arms and legs swim.
- **Here.** `PlayerPoseMixin` holds the pose and whether the player swims, on both sides; `FluidContactMixin` updates the latter after the fluids. `LocalPlayerSprintMixin`, `FluidMovementMixin`, `SneakSlowdownMixin`, and `PosedLocalPlayerMixin` hold the local player's rules, and `RenderPlayerMixin`, `PlayerModelMixin`, and `RenderedPlayer` draw it. With the box of 1.8.9 for sneaking, a player crawls in every gap lower than 1.8 blocks. Items, armor, and other layers on the body follow the model.
- **Limits.** While a player swims, Sprint: Slow Input and Sprint: Walls do not matter, but before that they do: with 1.8.9's Slow Input, a sneaking player cannot start to sprint under water. Other players are drawn in the pose that follows from whether they sprint and sneak, and from the blocks around them, as the server does not send it.
- **Measured.** The pose, box, and eyes on both sides, in a pool and in a tunnel one block high; the distance crawled in a second (1.28 blocks); the vertical speed while looking up, ahead, and down; how close to the surface looking up gets, with and without jump; the sprint against a wall, while sneaking, without any key, and its start while sneaking; after how many ticks the sprint of a player who runs or jumps off a cliff into deep water ends (6 and 12), starts again (27 and 17), and becomes swimming (28 and 18), and that only the first happens after pressing forward twice; pressing jump twice in creative mode; and where the neck and the soles of the player and of another one are drawn, and the angles of the limbs.

A server without the mod still moves every player as a standing one: it puts back those who get where only a smaller box fits.

### Sprint-Flying (`fly_sprint`, client feel)

- **1.8.9** (`EntityPlayer.moveEntityWithHeading`): sprinting doubles the flying speed. 26.4.1 does the same.
- **1.7.10** (`PlayerEntity.moveEntityWithHeading`): it does not matter.
- **Here.** `FlySprintMixin`, for the local player.
- **Measured.** The speed after 40 ticks: 1.064 blocks per tick, and 0.532 in 1.7.10.

### Water Sinking (`water_sinking`, client feel)

- **1.8.9** (`EntityLivingBase.moveEntityWithHeading`): after the drag, 0.02 blocks per tick are taken from the vertical speed. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.getFluidFallingAdjustedMovement`): a sixteenth of the gravity, 0.005, and nothing while sprinting.
- **Here.** `FluidMovementMixin` replaces the constant for the local player.
- **Measured.** The vertical speed after 15 ticks from rest in deep water: -0.0965 and -0.0241, and 0 while sprinting in 26.4.1.

### Diving (`water_descend`, client feel)

- **1.8.9** (`EntityPlayerSP.onLivingUpdate`): the sneak key does nothing in water. 1.7.10 does the same.
- **26.4.1** (`LocalPlayer.aiStep`, `LivingEntity.goDownInWater`, since 1.13): it takes 0.04 from the vertical speed each tick, as the jump key adds 0.04, unless the player flies.
- **Here.** `LocalPlayerWaterMixin`, for the local player. Swimming down by looking down belongs to Swimming and Crawling.
- **Measured.** The vertical speed after 15 ticks of holding the key in deep water: -0.096 in 1.8.9, -0.251 in 26.4.1, both with 1.8.9's Water Sinking; and that a flying player descends as fast as before.

### Sprinting in Water (`water_sprint_drag`, client feel)

- **1.8.9** (`EntityLivingBase.moveEntityWithHeading`): water leaves 0.8 of the horizontal speed in each tick, before Depth Strider. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.travelInWater`): 0.9 while sprinting.
- **Here.** `FluidMovementMixin`, for the local player.
- **Measured.** The speed after sprinting for 15 ticks under water: 0.0756 and 0.1401 blocks per tick.

### Water Currents (`water_current`, client feel)

- **1.8.9** (`World.handleMaterialAcceleration`): the directions of the currents in all blocks the player touches are added up, and the player is pushed by 0.014 blocks per tick in the direction of the sum. It happens at the start of each tick, and once more in the movement that gets the player into water. 1.7.10 does the same.
- **26.4.1** (`EntityFluidInteraction.update`, `CurrentAccumulator.getImpulse`, `EntityFluidInteraction.applyCurrentsTo`): the push is the average of the currents, in which one that reaches less than 0.4 blocks above the feet counts by that height. A push below 0.0045 is raised to it while the player rests, because the velocity cutoff would swallow it. Only at the start of each tick.
- **Here.** `FluidContactMixin` leaves the push out of vanilla's search for water, and `FluidCurrents` pushes instead, on both sides. With 1.8.9's Velocity Cutoff, the least push is 0.0075, one and a half times that cutoff as well; 0.0045 would never move a resting player.
- **Measured.** Resting for 20 ticks in a channel with water a third of a block deep: pushed by 1.12 and 0.37 blocks. With 1.8.9's Fluid Box, on a bed beside a current that is lower than the feet: pushed away in 1.8.9, not at all in 26.4.1.

### Ladders in Water (`water_ladder`, client feel)

- **1.8.9** (`EntityLivingBase.moveEntityWithHeading`): only the part for the air knows ladders, so walking into one in water does not climb it. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.travelInWater`): it climbs by 0.2 blocks per tick, before the drag.
- **Here.** `FluidMovementMixin`, for the local player.
- **Measured.** Walking into a ladder beside water for 20 ticks, with the box reaching into the water: 0 blocks up in 1.8.9, more than 2 in 26.4.1.

### Trapdoors on Ladders (`trapdoor_ladder`, client feel)

- **1.8.9** (`EntityLivingBase.isOnLadder`): trapdoors cannot be climbed. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.trapdoorUsableAsLadder`, since 1.9): an open one can, if there is a ladder below it that faces the same way.
- **Here.** `TrapdoorLadderMixin`, for players. An open trapdoor is 3/16 of a block thick and 1.8.9's ladder only 2/16, so with 1.8.9's Ladder Shape a player who walks into the ladder bumps into the trapdoor from below.
- **Measured.** Whether a player gets past a trapdoor above a ladder of 3 blocks, and past one that faces another way.

### Fluid Box (`fluid_box`, client feel)

- **1.8.9** (`Entity.handleWaterMovement`, `Entity.isInLava`): water touches a player whose box, 0.4 blocks shorter at the top and the bottom, reaches into its block, however low the water in it is. For lava, the box is also 0.1 blocks narrower on every side. 1.7.10 does the same.
- **26.4.1** (`EntityFluidInteraction.update`): the whole box counts, and only fluids that reach above the feet. In a boat, only the part of the player above the boat does (`AbstractBoat.modifyPassengerFluidInteractionBox`).
- **Here.** `FluidContactMixin` asks `FluidContact` for players, on both sides: the server decides with it when water ends a fall and lava burns. Fluids of other mods count with the height their blocks report.
- **Measured.** On a chest beside a water source, which is 0.014 blocks higher, and on a slab with the box 0.05 blocks over a lava source: touched in 26.4.1 only. On a bed beside water 0.444 blocks deep: in 1.8.9 only. In a floating boat: not touched in 26.4.1. All on both sides.

### Jumping in Fluids (`fluid_jump`, client feel)

- **1.8.9** (`EntityLivingBase.onLivingUpdate`): holding jump in water or lava swims up. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.aiStep`): a player on the ground jumps where the fluid is at most 0.4 blocks deep.
- **Here.** `FluidMovementMixin`, for the local player.
- **Measured.** How high holding jump gets in water and lava a third of a block deep: 0.712 and 0.605 blocks in 1.8.9, 1.340 and 0.760 in 26.4.1. In deep ones, both versions swim up the same way.

### Leaving Fluids (`fluid_ledge`, client feel)

- **1.8.9** (`EntityLivingBase.moveEntityWithHeading`): a player in water or lava who runs into a wall with room 0.6 blocks higher rises by 0.3 blocks per tick. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.jumpOutOfFluid`): only while they hold jump or swim.
- **Here.** `FluidMovementMixin`, for the local player.
- **Measured.** Walking into a wall two blocks high from a slab, with the box reaching into the water or lava beside it: more than a block up in 1.8.9, nothing in 26.4.1, and more than a block in both while holding jump.

### Shallow Lava (`lava_movement`, client feel)

- **1.8.9** (`EntityLivingBase.moveEntityWithHeading`): lava leaves half of the speed in each tick, and then takes 0.02 from the vertical speed. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.travelInLava`): in lava at most 0.4 blocks deep, 0.8 of the vertical speed is left, and another 0.005 is taken from it, unless the player sprints.
- **Here.** `FluidMovementMixin`, for the local player. The depth is that before the movement.
- **Measured.** What a tick makes of falling by 0.2 blocks per tick in lava 0.34 blocks above the feet: -0.12 and -0.185; -0.12 in both in deeper lava.

### Lava Currents (`lava_current`, client feel)

- **1.8.9**: lava does not push. 1.7.10 does the same.
- **26.4.1** (`LavaFluid.getFlowScale`): it pushes like water, by up to 0.0023 blocks per tick, and by 0.007 in the Nether, with the least push of 0.0045 for a resting player.
- **Here.** `FluidCurrents`. The faster push applies in every dimension in which water evaporates.
- **Measured.** Resting for 20 ticks in flowing lava in the overworld: 0.093 blocks in 26.4.1, and 0.135 with 1.8.9's Velocity Cutoff.

### Soul Sand (`soul_sand`, client feel)

- **1.8.9** (`BlockSoulSand.onEntityCollidedWithBlock`): every block of it that the player's box reaches into takes 0.6 of the horizontal speed, so two of them leave 0.16. 1.7.10 does the same.
- **26.4.1** (`Entity.getBlockSpeedFactor`): it does so once, if the feet are in it or, unless they are in water, it holds the player up, also up to half a block above it. Never while flying.
- **Here.** `SoulSandMixin` leaves vanilla's slowdown out for the local player, and `SoulSand` applies the other one after each movement.
- **Measured.** What a tick leaves of the speed in the middle of soul sand, on the seam between two rows, 0.3 and 0.7 blocks above it, in water above it, and while flying.

### Blocks Along a Move (`block_path`, client feel)

- **1.8.9** (`Entity.doBlockCollisions`): after a movement, the blocks the box is in then act on the entity. A cobweb, ladder, or portal that a fast movement passes does nothing. 1.7.10 does the same.
- **26.4.1** (`Entity.applyEffectsFromBlocks`, `Entity.checkInsideBlocks`, `ServerPlayer.fallDamageResettingHack`): every block along the movement does, one axis after the other as the player moved. A climbable block that the feet pass through ends a fall, as a cobweb does.
- **Here.** `BlockPathMixin` hands the movement of players to `BlockPath` on both sides, the server's for the positions it is told. Soul sand on the way does not slow the player: Soul Sand decides about it.
- **Measured.** Moved by 3 blocks past a cobweb, the player stops in 26.4.1 only. Around a corner with a cobweb, it depends on which axis comes first. Falling the last 3 of 13 blocks in one movement through a cobweb or past a ladder: 10 health in 1.8.9, none in 26.4.1; 10 in both if only the player's side passes the ladder.

### Entity Pushing (`entity_push`, server rule)

- **1.8.9** (`EntityLivingBase.collideWithNearbyEntities`, `Entity.applyEntityCollision`): in each tick on the server, a living entity pushes every entity that touches its box widened by 0.2 blocks on each side. The server does not tell a player that it pushed them, and the client leaves this step out, so nothing pushes a player. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.pushEntities`, `Entity.push`): the boxes themselves have to touch. Whoever is on a ladder, dead, or asleep is not moved, and neither are two that ride the same vehicle. On the client, every other living entity pushes the local player (`ClientLevel.getPushableEntities`, `RemotePlayer.aiStep`).
- The force is the same: 0.05 blocks per tick times the square root of the larger distance along x or z, at most 0.05.
- **Here.** `PushedEntitiesMixin` changes whom an entity pushes on the server, `PushForceMixin` whom the force moves, and `LocalPlayerPushMixin` with `OtherPlayerPushMixin` lets entities push the local player on the client. 26.4.1's teams can turn pushing off with a collision rule, which 1.8.9's teams do not have. Boats and minecarts are left as they are.
- **Not the damage.** That a crowd harms whoever is in it is the game rule `maxEntityCramming`.
- **Measured.** The speeds two pigs get while they touch (0.027), while they are 0.1 blocks apart (0.05 in 1.8.9, 0 in 26.4.1), and with one of them on a ladder, asleep, or riding. How far a pig, another player, and a bat, which pushes nobody, move the player.

## Camera and mouse

### Sneak Camera (`sneak_camera`, display)

- **1.8.9** (`EntityRenderer.orientCamera`): the camera is at the eye height of the entity it looks through (`Entity.getEyeHeight`), so it jumps when that changes.
- **1.7.10** (`Entity.move`, `eyeHeightSneakOffset`): the player's eyes themselves moved. Sneaking lowered them within the tick, and afterwards 0.4 of the way back was left after each tick. Between two ticks, the camera was between their heights.
- **26.4.1** (`Camera.tick`, called by `GameRenderer.tick` before the world's tick): the camera goes half of what is left of the way to the eye height each tick. It follows the height of the tick before, so it starts a tick after the eyes.
- **Here.** `SneakCamera` keeps both heights up to date, `EntityRendererMixin` asks it. With 1.8.9's Sneak Eye Height, the way is only 0.08 blocks; with 26.4.1's it is 0.35.
- **Measured.** The camera's height in the middle and at the end of three ticks while a player starts and stops sneaking, with 26.4.1's Sneak Eye Height.

### Bobbing Pitch (`bob_pitch`, display)

- **1.8.9** (`EntityPlayer.onLivingUpdate`, `EntityRenderer.setupViewBobbing`): a player in the air has a camera pitch that follows atan(-0.2 * the vertical speed) * 15 degrees, by 0.8 of what is left each tick, and view bobbing turns the camera by it. 1.7.10 does the same.
- **26.4.1** (`GameRenderer.bobView`): only the walk turns the camera; the rest of the bobbing is the same.
- **Measured.** How far view bobbing turns the camera up for a player who falls at 0.45 blocks per tick: 1.29 degrees in 1.8.9.

### Hurt Tilt (`hurt_tilt`, display)

- **1.8.9** (`EntityLivingBase.attackEntityFrom`, `EntityRenderer.hurtCameraEffect`): the server works out where a hit came from (`attackedAtYaw`) and never tells the client, whose own value stays 0. So the camera always tilts the same way. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.dealDefaultKnockback`, `ServerPlayer.indicateDamage`, `ClientboundHurtAnimationPacket`): the server tells the player's client the direction: from the entity that touched the player, or for a projectile, from where it flies. Damage without such an entity, as from falling, and explosions tell nothing, so the last direction stays.
- **Here.** `HurtPlayerMixin` sends the direction (`HurtPayload`) to clients with the mod, right after the packet that starts the tilt, whichever version anyone chose, and `HurtTilt` keeps it. Servers without the mod, and vanilla's, never tell it, so there the camera tilts as in 1.8.9. A falling block or anvil gives no direction, because 1.8.9's damage does not know it.
- **Measured.** Where the top of the view leans after hits by a pig on the player's right, by an arrow that has already passed the player, by falling, and by an explosion, and that a new connection forgets it.

### Targeting Delay (`target_lag`, client feel)

- **1.8.9** (`EntityRenderer.getMouseOver`, `EntityLivingBase.getLook`): the block and the entity the player aims at are looked for along the yaw of the head, which follows the player's in each tick. The camera turns with the player's own yaw, which the mouse changes in every frame. So for the rest of the tick after a quick turn, a click still hits what the player turned away from. Only turns to the sides lag: the pitch is the same for both.
- **26.4.1** (`Entity.getViewVector`, `LocalPlayer.getViewYRot`), since 1.11: along the camera. 1.7.10 does the same, because it did not have a yaw of the head there.
- **Here.** `EntityRendererMixin` changes where entities are looked for and `TargetedBlockMixin` where blocks are, both only for the local player's target. The server does not check it in any version. OptiFine lets 1.8.9 aim along the camera by itself (`AbstractClientPlayer.getLook`), so with it all versions do the same.
- **Measured.** What the player aims at right after turning by 90 degrees away from a block and from another player, and that all versions agree a tick later.

### Raw Mouse Input (`mouse_input`, display)

- **1.8.9** (`MouseHelper.mouseXYChange`, LWJGL 2's `org.lwjgl.input.Mouse`): while the game has the mouse, LWJGL measures how far the system's cursor moved and puts it back into the middle of the window. On Windows, the pointer speed and "Enhance pointer precision" therefore apply. 1.7.10 does the same.
- **26.4.1** (`MouseHandler`, SDL3's relative mode with the option "Raw Input", which is on by default): the mouse's own movement, whatever the pointer settings are.
- **Here.** `RawMouse` reads the mice with JInput, which comes with 1.8.9 but which the game does not use: through Windows' raw input there, and through JInput's default elsewhere. The movements of all mice are added up. `MouseHelperMixin` still lets vanilla put the cursor back and then replaces the distance. Where no mouse can be read, or the cursor moves 50 pixels without a word from the known ones, the cursor counts as in 1.8.9, and the mod looks for mice again every 5 seconds at most.
- **Not on Windows yet.** The tests run on Linux with mice of their own. That the raw input of Windows arrives as described follows from the code of JInput 2.0.5 and has not been tried.
- **Measured.** How far movements of a made-up mouse turn the player while the cursor stands still: 0.15 degrees for each step at the default sensitivity, as for a pixel of the cursor.

### Cinematic Camera Timing (`cinematic_camera`, display)

- **1.8.9** (`EntityRenderer.updateRenderer`, `EntityRenderer.updateCameraAndRender`, `MouseFilter`): the mouse's movement is added up and smoothed once per tick, and the frames of the next tick turn the player by their share of the result. So the view starts to turn up to a tick after the mouse. 1.7.10 does the same.
- **26.4.1** (`MouseHandler.turnPlayer`, `SmoothDouble`): each frame smooths the movement by the time it took, times the sensitivity factor, so the view starts to turn in the frame of the movement.
- **Here.** `CinematicCamera` does this with its own `SmoothTurn`.
- **Measured.** How far the view turned after the frame of a movement, and that it goes on turning afterwards.

### Bobbing Timing (`bob_timing`, display)

- **1.8.9** (`EntityPlayer.onLivingUpdate`): at the end of each tick, after the movement, the strength of view bobbing (`cameraYaw`) goes 0.4 of the way to the player's speed, at most 0.1. 1.7.10 does the same.
- **26.4.1** (`AbstractClientPlayer.aiStep`, `updateBob`): it does so before the movement, so it follows the speed of the tick before.
- **Swimming.** 26.4.1 does not bob the view while the player swims, although a swimming player can touch the ground. A player who swims with Swimming and Crawling keeps a still view too, whatever this feature follows (`PlayerPoseMixin`, `ViewBobMixin`).
- **Measured.** The strength in each of the first five ticks of walking, and while swimming along the bottom of a pool.

### Water on the Camera (`water_overlay`, display)

- **1.8.9** (`ItemRenderer.renderWaterOverlayTexture`): while the player's eyes are under water, `textures/misc/underwater.png` covers the picture with an opacity of 0.5, as bright as the light at the player. It moves with the view. 1.7.10 does the same.
- **26.4.1** (`LevelExtractor`, `ScreenEffectRenderer`): the same with an opacity of 0.1.
- **Measured.** The color of a white picture behind the overlay, with both opacities.

### Underwater Fog (`water_fog`, display)

- **1.7.10** (`GameRenderer`): as 1.8.9, but Water Breathing makes the fog five times as thick as there and does not brighten it.
- **1.8.9** (`EntityRenderer.setupFog`, `updateFogColor`): fog gets thicker with the distance by a density of 0.1, so nine tenths of what is 23 blocks away are fog. Each level of Respiration takes 0.03 from it, and Water Breathing leaves 0.01. The color is 0.02, 0.02, 0.2, plus 0.2 per level of Respiration or 0.6 and more with Water Breathing; the light around the player darkens it, and Night Vision brightens it.
- **26.4.1** (`WaterFogEnvironment`, `FogRenderer`, `LocalPlayer.getWaterVision`): fog grows evenly from 8 blocks behind the camera to 96 blocks in front of it, times how much the player's eyes are used to the water, at least 0.25. They are to 0.6 after 100 ticks and to 1 after 600; a spectator's are ten times as fast, and above the water they forget it at that speed. The color is 050533, and the more the eyes are used to it, the more it gets as bright as a color can be. Neither equipment, effects, nor the light change it. Swamps have 85 % of the distance and the color 232317, mixed by the biomes in 6x6 cells of 4 blocks. The sky's fog ends at the same distance but starts at the camera.
- **The same in all versions.** Blindness goes first. Near the bottom of the world and near a boss the fog is darker.
- **Here.** `WaterFog` holds how much the eyes are used to the water, `WaterFogMixin` sets the color and the distances. Fog that another mod sets with Forge's events goes first. OptiFine's Clear Water makes the older fog 0.02 thick; 26.4.1's fog takes its place. Of 26.4.1's biomes with a color of their own, 1.8.9 only has swamps.
- **Limits.** 26.4.1 has a second fog, which hides the end of the world within the view distance. 1.8.9 can only have one, so with a view distance of 5 chunks or less the fog under water ends there. 26.4.1's clouds fade out like the sky's fog; here there are none under water.
- **Measured.** Where the fog starts and ends in each of the first 125 ticks under water, once a spectator is used to it, after a while above the water, in a swamp and beside one, and with Respiration, Water Breathing, Night Vision, blindness, and another mod's fog, with their colors.

### Fog in the Distance (`distance_fog`, display)

- **1.8.9** (`EntityRenderer.setupFog`): fog grows evenly from three quarters of the view distance to its end, and the sky's from the camera to there. It is measured to the camera, or by the depth of the picture on graphics cards that cannot do the former. 1.7.10 does the same, and has [Void Fog](#void-fog-void_fog-display) besides.
- **26.4.1** (`FogRenderer`, `AtmosphericFogEnvironment`, and the shaders' `fog.glsl`): two fogs, of which the thicker one counts. One hides the end of the world: it grows over the last tenth of the view distance, but at least 4 and at most 64 blocks, and is measured along the ground, or up and down if that is farther. The other is that of the air: it grows from the camera to 1024 blocks away. The sky's ends after the view distance, but at most 512 blocks.
- **Here.** 1.8.9's OpenGL knows one fog. `WorldFog` gives it the one of the air, and `TerrainFog`, a small shader that only works out how thick the fog is at each corner of a block, adds the other one. Entities and block entities that are so far away get the fog that is thicker there (`WorldFog.startFar`). Without support for shaders, and while OptiFine draws with a shader pack, only the end of the world has fog. Fog that another mod sets with Forge's events goes first.
- **Limits.** Clouds keep 1.8.9's fog: they are only drawn about 400 blocks far there, so they have to end in it, while 26.4.1 draws them up to 2048 blocks away. With [Cloud Distance](#options), they fade instead.
- **Measured.** Where the fog starts and ends for the world, the sky, the clouds, and entities and chests far away, at view distances of 2, 8, 16, and 64 chunks; and, in pictures of the ground, how much of the color of the fog each pixel has, against the number that follows from 26.4.1's formulas.

### Fog in the Rain (`rain_fog`, display)

- **1.8.9**: rain changes the color of the fog, not where it is. 1.7.10 does the same.
- **26.4.1** (`AtmosphericFogEnvironment`): the fog of the air starts up to 160 blocks behind the camera and ends up to 256 blocks nearer, but no nearer than after 96. How much of that there is follows the strength of the rain times the sky's light at the camera (none up to 8, all from 15 on), half of it in biomes without rain or snow, by a fifth of the way in each tick.
- **Here.** `WorldFog`, which the 1.8.9 version of Fog in the Distance also uses while it rains. As that has clear air, it then gets the part of the fog that belongs to the rain: none while it is dry, and all of 26.4.1's once the rain is at its strongest.
- **Measured.** Where the fog of the air starts and ends in each of the first 40 ticks of rain, below a roof, and in a desert, with both versions of Fog in the Distance.

### Nether and End Fog (`nether_fog`, display)

- **1.8.9** (`EntityRenderer.setupFog`, `WorldProvider.doesXZShowFog`): in the Nether and the End, fog grows from a twentieth of the view distance to half of it, at most 96 blocks. 1.7.10 does the same.
- **26.4.1** (`DimensionTypes`, `FogRenderer`): the Nether's air has fog from 10 to 96 blocks, together with the fog that hides the end of the world. The End has the overworld's fog. A boss whose bar makes fog, which only the dragon's does, brings its end to 96 blocks.
- **Here.** `WorldFog`. A server without the mod does not tell whether a bar makes fog, so the dragon counts from when the client knows of it until it is gone, which is as long as its bar shows.
- **Measured.** Where the fog starts and ends in both dimensions at view distances of 2 and 16 chunks, with and without a dragon.

### Fog in Lava (`lava_fog`, display)

- **1.8.9** (`EntityRenderer.setupFog`, `updateFogColor`): fog gets thicker with the distance by a density of 2, so nine tenths of what is 1.15 blocks away are fog. Its color, 0.6, 0.1, 0, gets darker with the light around the player and near the bottom of the world, and black by blindness, which also takes the place of this fog. 1.7.10 does the same.
- **26.4.1** (`LavaFogEnvironment`): fog grows from 0.25 to 1 block, with Fire Resistance from 0 to 5, and for spectators from 8 blocks behind the camera to half of the view distance. It goes before blindness, and only bosses darken the color.
- **Here.** `WorldFogMixin` changes both once vanilla has set them. Fog that another mod sets with Forge's events goes first.
- **Measured.** Where the fog starts and ends, and its color, without anything, with Fire Resistance, as a spectator, and with blindness.

### Fog in the Dark (`dark_fog`, display)

- **1.8.9** (`EntityRenderer.updateRenderer`): in each tick, the brightness of the fog goes a tenth of the way to that of the block at the player, of which a share as large as the view distance divided by 32 chunks is always there. The game counts the light of the sky as by day, so nights do not darken the fog more than their sky. 1.7.10 divides by 16 chunks, and so does OptiFine.
- **26.4.1**: light changes no fog. Only the color of the sky does, and the bottom of the world.
- **Here.** `FogLightMixin` works the brightness out again for 1.7.10, and `WaterFogMixin`, which already leaves out the light for 26.4.1's fog of water, does so for all fog.
- **Measured.** The color of the fog with full light and with none around the player at a view distance of 8 chunks, after the 100 ticks that it takes to change.

### Void Fog (`void_fog`, display)

- **1.7.10** (`GameRenderer.setupFog`): near the bottom of the world the player sees 100·(s/16 + (y + 4)/32)² blocks far, at least 5, where s is the light of the sky, from 0 to 15, at two thirds of their height, and y how high their eyes are. From 1 in the brackets on, which is at a height of 28 without light and everywhere in full light, and wherever the view distance is shorter, nothing changes. The fog grows from three quarters of the way to there, and the sky's from the camera. Blindness, water, and lava go first. There is none in creative mode, in superflat worlds, in the Nether, and in the End. Whoever watches another entity sees as far as from that one's feet.
- **1.8.9**: none. 26.4.1 has none either. The color of the fog gets darker near the bottom of the world in all versions.
- **Here.** `VoidFog` works the distance out, and `WorldFog` uses it instead of all other fog of the air while it is the nearer one. Heights count from the bottom of the world, which is lower with the greater world height of [version-extra](https://github.com/urntt/version-extra). OptiFine's setting of where the fog starts also applies to this one. Spectators, whom 1.7.10 did not have, see through it like players in creative mode.
- **Measured.** Where the fog of the world and the sky starts and ends below the world, 1, 5, 20, and 27 blocks above its bottom, with a light of 0, 8, and 15, between two ticks, for a pig, in creative mode, in a superflat world, in the End, in a deeper world, and with both versions of Fog in the Distance.

### Void Particles (`void_particles`, display)

- **1.7.10** (`ClientWorld.doRandomDisplayTicks`): 1000 times in a tick, the game looks at a random block up to 15 blocks away from the player in each direction, nearby ones more often. If that is air, a random number from 0 to 7 is greater than its height, and the world is neither superflat nor the Nether or the End, a gray speck appears in it, also in creative mode and below the world. Specks drift slowly and are gone after 1 to 5 seconds.
- **1.8.9** (`WorldClient.doVoidFogParticles`): none, though the method and the particle (`SUSPENDED_DEPTH`) are still there. 26.4.1 has none either.
- **Here.** `VoidParticlesMixin` lets `VoidFog` look at blocks after vanilla did, if the player is near enough to the bottom of the world.
- **Measured.** How many specks appear above and below the bottom of the world in 1000 ticks, how high they are, and that there are none further up, in a superflat world, and in the End.

### Colors of Light (`lightmap`, display)

- **1.8.9** (`EntityRenderer.updateLightmap`): the light of blocks and of the sky are added in a curve that starts at 0.1 in the Nether and at 0 elsewhere; that of blocks loses green and blue where it is weak, that of the sky red and green at night. The End has a gray of its own. A twenty-fifth of each color is then replaced with a dark gray, Night Vision scales the colors up to the brightest one, and the brightness option brightens each color by itself. 1.7.10 does the same.
- **26.4.1** (`LightmapRenderStateExtractor`, `lightmap.fsh`, since 26.1): some light is everywhere, 0A0A0A in the overworld, 302821 in the Nether, and 3F473F in the End, or 999999 with Night Vision if that is brighter. To it come the light of the sky, which at night has 0.24 of its strength and the color 7A7AFF, and that of blocks, 1.4 times as strong and of the color FFD88C, which is mixed with white where it is very strong or very weak. Between day and night, both change evenly from tick 11270 to 13140 and from 22860 to 24730; rain takes them 5/16 and thunder 17/32 of the way to night, and lightning makes the sky as strong as by day. A boss darkens the colors, and the brightness option brightens them in the same ratio, so they keep their hue.
- **Here.** `NewerLightmap` works out the 256 colors with these formulas, and `LightmapMixin` gives them to the game's texture. Light colors of a resource pack with OptiFine go first. 26.4.1 also darkens the picture with the Darkness effect, which 1.8.9 does not have.
- **Measured.** All 256 colors by day, at dusk, at night, in rain, in a thunderstorm, with lightning, Night Vision, a boss, three values of the brightness option, and in the Nether and the End, against colors that a separate program made from 26.4.1's shader.

### Cloud Height (`cloud_height`, display)

- **1.8.9** (`WorldProvider.getCloudHeight`): 128, and the lower side of the clouds is 0.33 above that. 1.7.10 does the same.
- **26.4.1** (the attribute `minecraft:visual/cloud_height`), since 1.17: 192.33.
- **Here.** `CloudHeightMixin` for the clouds, and `CloudOrderMixin` for the height at which the game stops drawing them before the blocks and starts drawing them after. Worlds of other mods with clouds at another height keep it.
- **Measured.** The heights of the vertices of both kinds of clouds, and when they are drawn for a player at a height of 150.

### Sky Below the Horizon (`sky_below`, display)

- **1.8.9** (`RenderGlobal.renderSky`): below the horizon, at a height of 63 or 0 in flat worlds, there is a plane in a fifth of the sky's red and green and three fifths of its blue, plus 0.04, 0.04, and 0.1. Whose eyes are below the horizon sees a black plane and a black box instead. 1.7.10 does the same.
- **26.4.1** (`SkyRenderer`, `sky_occluder.fsh`): the color of the fog covers the sky, the sun, the moon, and the stars from 1 degree below the horizon on, and wholly from 8 degrees on. Below the bottom of the world that is from 15 to 10 degrees above the horizon, and in water from 40 to 20 degrees.
- **Here.** `SkyBelow` draws rings of that color around the camera in place of what vanilla draws there. The End and worlds of other mods with a sky of their own keep theirs.
- **Measured.** The color of the picture at 20 angles from −60 to 45 degrees above and below the sea level, in water, and below the bottom of the world, against the formula.

## Combat

What a player's hit is follows from 26.4.1's `Player.attack` (`Attack`): knocking back while the player sprints; critical by the rule of 1.8.9 (`EntityPlayer.attackTargetEntityWithCurrentItem`), under which a sprinting player's hit can be critical too; and without damage when `attackEntityFrom` refuses it, for example because the target was hurt within the last 10 ticks. Whether it has its full strength is up to Attack Cooldown. `PlayerAttackMixin` works it out on the server right before the target is hurt and acts on it right after.

### Attack Cooldown (`attack_cooldown`, server rule)

- **1.8.9** (`EntityPlayer.attackTargetEntityWithCurrentItem`): every hit has its full damage. 1.7.10 does the same.
- **26.4.1** (`Player.getAttackStrengthScale`, `baseDamageScaleFactor`), since 1.9: an attack charges for 20 ticks divided by the speed of the held item (4 attacks a second with an empty hand, 1.6 with a sword, 1.2 with a pickaxe, 1 with a shovel, 0.8 to 1 with an axe, 1 to 4 with a hoe; 10% more per level of Haste and less per level of Mining Fatigue). With the strength s, the weapon deals 0.2 + 0.8 · s² of its damage and an enchantment s of its own. Critical hits, sweeping, and the further push of sprinting need more than 0.9. Attacks, misses, dropping an item, and another item in the hand start it over, and mining does until it ends.
- **Here.** `AttackStrength` counts it on both sides, `AttackSpeeds` has the speeds. 1.8.9's client tells of an attack's swing before the attack, where 26.4.1's tells of it afterwards, so a swing only starts the charge over at the end of the tick when no attack followed. The players that machines of other mods use hit at full strength. `AttackIndicator` draws the bar below the crosshair or the sword next to the hotbar, by the [option](#options) Attack Indicator. The sound of a weak attack belongs to Attack Sounds.
- **Measured.** Damage of an iron sword 0, 6, 11, and 12 ticks after an attack: 1.409, 2.914, 6.14, and 7 in 26.4.1, 7 each time in 1.8.9; with Sharpness IV 1.609, 5.514, 10.74, and 12. Also clicks on the client: after a hit, after a miss, and after mining.

### Hand Dip (`hand_dip`, display)

- **1.8.9** (`ItemRenderer.updateEquippedItem`): the hand only goes down when the held item changes. 1.7.10 does the same.
- **26.4.1** (`FirstPersonHandsAndItems.tick`), since 1.9: it is as high as the charge of the attack to the third power, so it goes down after every swing. It moves by at most 0.4 per tick.
- **Measured.** How high the hand is in the ticks after a swing with an iron sword: 0.6, 0.2, 0.014, 0.033, 0.064, 0.111, 0.176, 0.262, 0.373, 0.512, 0.681, 0.885 in 26.4.1; 1 in 1.8.9.

### Critical Hits (`crits`, server rule)

- **1.8.9**: a hit while falling deals 1.5 times the weapon's damage, also while sprinting. 1.7.10 does the same.
- **26.4.1** (`Player.canCriticalAttack`), since 1.9: not while sprinting.
- **Measured.** A falling hit of an iron sword while walking and while sprinting: 10.5 and 10.5 in 1.8.9, 10.5 and 7 in 26.4.1.

### Knockback (`knockback`, server rule)

- **1.8.9** (`EntityLivingBase.knockBack`): a hit halves the target's speed and adds 0.4 away from the attacker and 0.4 up, to at most 0.4 up, in the air too. Knockback resistance is the chance that nothing happens. Sprinting and each level of Knockback then add 0.5 away and 0.1 up. A player who is hit is told of the speed at once, and the server then restores the one from before.
- **26.4.1** (`LivingEntity.knockback`), since 1.16: resistance makes the push weaker instead, and only targets on the ground are lifted. The further push goes the same way, so it halves the speed again and does not lift higher.
- **1.7.10** (`PlayerEntity.attack`, `TrackedEntity`): as 1.8.9, but the server kept the speed of a player who was hit, so the hits of a combo add up. Clients were told at the end of the tick. The server handled the packets of one connection after the other, so an attacker who had joined before the target got there first, and the target's own packet had already moved the speed on by a tick.
- **Here.** `Knockback` for 26.4.1, `KeptSpeed` for 1.7.10; the order of joining comes from the server's list of connections, because 1.8.9 handles packets as they arrive.
- **Measured.** Speeds after a hit, away and up. On the ground: 0.4 and 0.4 in all. Falling at 0.5: 0.4 and 0.15 in 1.8.9, 0.4 and −0.5 in 26.4.1. Sprinting or with Knockback I, also a zombie's: 0.9 and 0.5 in 1.8.9, 0.7 and 0.4 in 26.4.1. With a resistance of 0.5: either 0 or 0.4 in 1.8.9, always 0.2 in 26.4.1. Two hits in one tick on a player: told of 0.4 and 0.4 twice in 1.8.9, of 0.6 and 0.4 once in 1.7.10, and of 0.218 and 0.314 after one hit of an attacker who had joined first.

### Attack Exhaustion (`attack_exhaustion`, server rule)

- **1.8.9**: a hit costs 0.3 exhaustion. 1.7.10 does the same.
- **26.4.1** (`Player.attack`), since 1.11: 0.1.
- **Measured.** The exhaustion of a hit.

### Exhaustion (`exhaustion`, server rule)

- **1.8.9**: a jump costs 0.2, or 0.8 while sprinting (`EntityPlayer.jump`); a block of swimming or diving 0.015, of walking or sneaking 0.01, and of sprinting 0.1 (`addMovementStat`); a mined block 0.025 (`Block.harvestBlock`, `BlockIce.harvestBlock`); damage 0.3, except from inside, such as poison (`DamageSource.getHungerDamage`); and the Hunger effect 0.025 per level and tick (`Potion.performEffect`). 1.7.10 has the same numbers.
- **26.4.1** (`FoodConstants`, since 1.11): 0.05, 0.2, 0.01, nothing, 0.1, 0.005, 0.1 with the same exceptions, and 0.005.
- **Here.** `ExhaustionMixin`, `MiningExhaustionMixin`, and `HungerMixin` give `addExhaustion` a part of what vanilla does. What a hit costs is Attack Exhaustion, and healing Natural Regeneration.
- **Measured.** The exhaustion after each of these in both versions.

### Weapon Damage (`weapons`, server rule)

- **1.8.9**: on top of the player's 1, in wood, stone, iron, diamond, and gold, swords add 4, 5, 6, 7, and 4, axes 3, 4, 5, 6, and 3, pickaxes 2, 3, 4, 5, and 2, and shovels 1, 2, 3, 4, and 1. 1.7.10 does the same.
- **26.4.1** (`Items`, `ToolMaterial`), since 1.9: swords 3, 4, 5, 6, and 3, axes 6, 8, 8, 8, and 6, pickaxes 1, 2, 3, 4, and 1, shovels 1.5, 2.5, 3.5, 4.5, and 1.5.
- **Here.** The game adds the damage to its holder's attributes when the item is taken in hand, which is where `WeaponDamage` changes it. So a changed setting applies from the next time on; tooltips show it at once. Weapons of other mods keep theirs, unless their mod tells `OtherEquipment` what the newer game gives them, and so do those with a damage from a command.
- **Measured.** All of the above, a weapon of another mod with 20 of its own and after its mod told of 7, a zombie with a stone sword, and the tooltip.

### Sharpness (`sharpness`, server rule)

- **1.8.9** (`EnchantmentDamage.calcDamageByCreature`): 1.25 per level. 1.7.10 does the same.
- **26.4.1** (`enchantment/sharpness.json`), since 1.9: 1 for the first level and 0.5 for each further one. Smite and Bane of Arthropods are the same in both, 2.5 per level.
- **Measured.** An iron sword with Sharpness V deals 13.25 and 10; its tooltip says so too. Smite V adds 12.5 against a zombie in both.

### Strength and Weakness (`strength`, server rule)

- **1.8.9** (`Potion.damageBoost`, `PotionAttackDamage`): Strength multiplies the damage by 1 + 1.3 per level, Weakness takes away 0.5 per level. 1.7.10 does the same.
- **26.4.1** (`MobEffects`), since 1.9: Strength adds 3 per level, Weakness takes away 4.
- **Here.** As with weapons, a changed setting applies when an effect starts or changes; the tooltips of potions show it at once.
- **Measured.** An iron sword under Strength I, Strength II, and Weakness: 16.1, 25.2, and 6.5 in 1.8.9, 10, 13, and 3 in 26.4.1.

### Armor (`armor`, server rule)

- **1.8.9** (`EntityLivingBase.applyArmorCalculations`, Forge's `ISpecialArmor` for players): each point takes off 4%. 1.7.10 does the same.
- **26.4.1** (`CombatRules.getDamageAfterAbsorb`), since 1.9: a point per 2 damage does not count, down to a fifth of them. Diamond armor, with a toughness of 2 per piece, loses fewer, and so does diamond horse armor.
- **Here.** Together with armor of another mod that decides itself how it protects, Forge's calculation stays. Other mods can tell `OtherEquipment` how tough their armor and horse armor is.
- **Measured.** What 10 and 2 damage leave: 4 and 0.8 in iron armor in 1.8.9, 6 and 0.88 in 26.4.1; 2 and 0.4, and 3 and 0.44 in diamond armor. A skeleton's armor does the same as a player's. Damage that ignores armor stays, and a hit wears armor by the same amount. What 10 damage leaves of a horse in iron and in diamond (9.6 and 7.2), and of a skeleton in another mod's armor.

### Protection Enchantments (`protection`, server rule)

- **1.8.9** (`EnchantmentProtection.calcModifierDamage`, `EnchantmentHelper.getEnchantmentModifierDamage`): each level protects by more than the one before, and each hit picks between half and all of the sum at random; at most 80% in total. 1.7.10 does the same.
- **26.4.1** (`enchantment/*protection.json`), since 1.9: always 4% per level of Protection, 8% of Fire, Blast, and Projectile Protection, and 12% of Feather Falling, also at most 80%.
- **Measured.** The points of 4% over many hits, for Protection IV on one piece, on two, on four, and more: always 4, 8, and 16 in 26.4.1, for example 3 to 5 and 5 to 9 in 1.8.9.

### Sword Blocking (`sword_block`, server rule)

- **1.8.9** (`ItemSword`, `EntityPlayer.damageEntity`): using a sword blocks, which leaves half of 1 + the damage. 1.7.10 does the same.
- **26.4.1**, since 1.9: swords do nothing when used.
- **Here.** With 26.4.1's, the client does not tell a server without blocking of the click at all, as 26.4.1's does not. What another mod or a server without the mod binds to using a sword does not work then either. A server with 26.4.1's does not send the inventory again after such a click (`SwordUseMixin`), which would interrupt a player who blocks for themselves.
- **Measured.** Whether the client and the server see the player block, and what 10 damage leaves: 5.5 and 10.

### Fishing Rod Hits (`rod_hit`, server rule)

- **1.8.9** (`EntityFishHook.onUpdate`): a bobber hurts whom it hits by 0 and hooks them if that counted. Mobs are pushed by it. Players ignore a damage of 0, so nothing happens to them; the push known from servers is CraftBukkit's. 1.7.10 does the same.
- **26.4.1** (`FishingHook.onHitEntity`), since 1.13: it hooks whom it hits, players too, and hurts nobody. Dropped items are Fishing for Items.
- **Measured.** What a bobber does to a zombie and to another player.

### Fishing for Items (`hook_items`, server rule)

- **1.8.9** (`EntityFishHook.onUpdate`): a bobber passes everything that cannot be hit, such as dropped items. 1.7.10 does the same.
- **26.4.1** (`FishingHook.canHitEntity`, `retrieve`, since 1.10): it hooks them. Reeling in gives them a tenth of the way to the angler as speed and costs the rod 3 durability.
- **Here.** `FishHookMixin`. 1.8.9 pulls what is hooked a little further up, by the root of the distance; items are pulled as in 26.4.1, without it.
- **Measured.** Whether a bobber hooks a dropped item, the item's speed after reeling in, and what it costs.

### Treasure in Open Water (`open_water`, server rule)

- **1.8.9** (`EntityFishHook.getFishingResult`, with the chances in Forge's `FishingHooks`): junk, treasure, or fish by chance, wherever the bobber is. 1.7.10 does the same.
- **26.4.1** (`FishingHook.calculateOpenWater`, since 1.16): treasure only if, from when the fish swims to the bobber on, each of the four layers from one block below it to two above, two blocks to each side, is only still water or, from some layer on, only air and lily pads, and the bobber is not out of the water for 10 ticks in total.
- **Here.** `OpenWaterMixin` watches the water while the server's bobber floats, and lets vanilla roll again while it would be treasure, so that the others keep their shares.
- **Measured.** How many of 4000 catches are treasure in a pond, in a hole of one block, and under a roof.

### Punch Resistance (`punch_resistance`, server rule)

- **1.8.9** (`EntityArrow.onUpdate`): an arrow with Punch adds 0.6 per level along its way and 0.1 upwards, whoever it hits. 1.7.10 does the same.
- **26.4.1** (`AbstractArrow.doKnockback`, since 1.19): the target's knockback resistance takes its share of the 0.6, and with full resistance nothing is added.
- **Here.** `ArrowMixin`. The push that every hit gives is Knockback.
- **Measured.** The speed Punch II adds to zombies that have just been hurt and resist 0, 0.5, and all of it: 1.2, 0.6, and 0 in 26.4.1, 1.2 each in 1.8.9.

### Throwing on the Move (`shooter_motion`, server rule)

- **1.8.9**: an arrow (`EntityArrow`'s constructor for bows) and what is thrown (`EntityThrowable`'s) only have the speed that the bow or the hand gives them. 1.7.10 does the same.
- **26.4.1** (`Projectile.shootFromRotation`, `ServerPlayer.getKnownMovement`, since 1.9): the way that the player went in their last movement is added, the vertical part only off the ground. In a vehicle, that is the vehicle's.
- **Here.** `ShotArrowMixin` and `ThrownMixin` add it once the projectile has its speed. Mobs do not, as in 26.4.1, whose mobs shoot in another way. Neither does the bobber of a fishing rod.
- **Measured.** The speed of an arrow and a snowball from a player who has just moved by 0.25 blocks, on the ground and off it.

### Projectile Spread (`projectile_spread`, server rule)

- **1.8.9** (`EntityArrow.setThrowableHeading`, `EntityThrowable.setThrowableHeading`): each axis of the direction is off by a normally distributed number times 0.0075 for each point of inaccuracy, of which players have 1 and skeletons 2 to 14. 1.7.10 does the same.
- **26.4.1** (`Projectile.getMovementToShoot`, since 1.19): by the difference of two random numbers times 0.0172275, so never by more than that. The mean deviation is about the same.
- **Here.** `ShotArrowMixin` and `ThrownMixin` replace the random number. Bobbers and dispensers keep 1.8.9's.
- **Measured.** The largest and the mean deviation of 20000 arrows and snowballs in each version.

### Targeting Margin (`target_margin`, client feel)

- **1.8.9** (`Entity.getCollisionBorderSize`, `EntityRenderer.getMouseOver`): the box the player has to look into is 0.1 blocks bigger than the entity's on every side, 1 block for fireballs and 0 for item frames. 1.7.10 does the same.
- **26.4.1** (`Entity.getPickRadius`), since 1.9: only fireballs still have theirs.
- **Here.** `TargetMixin` and `TargetReach` drop margins of 0.1, only while the client looks for the player's target. The server does not check it in any version.
- **Measured.** How far from the middle of a pig and of a fireball the player can look and still aim at it: 0.55 and 1.5 blocks in 1.8.9, 0.45 and 1.5 in 26.4.1.

### Creative Reach (`creative_reach`, client feel)

- **1.8.9** (`EntityRenderer.getMouseOver`): in creative mode, entities are looked for within 6 blocks, but only up to the block the player aims at. Without a block, that is the last one the player looks into within 5 blocks (`World.rayTraceBlocks` with `returnLastUncollidableBlock`), at the side the view enters it by. So the reach depends on where in a block the player stands: 4 to 5 blocks along an axis, never 6. 1.7.10 does the same.
- **26.4.1** (`Player.entityInteractionRange`, `LocalPlayer.raycastHitResult`), since 1.20.5: 3 blocks plus 2 in creative mode, wherever the player stands. A block still hides what is behind it.
- **Measured.** How far away the near side of a pig can be, from three places in a block: 4.9, 4.5, and 4.1 blocks in 1.8.9, 5 in 26.4.1; with a block 4.5 blocks away, 4.5 in both. The reach in survival mode stays 3.

### Delay After a Miss (`miss_delay`, client feel)

- **1.8.9** (`Minecraft.clickMouse`): a click that hits nothing makes the attack key do nothing for 10 ticks (`leftClickCounter`), unless the player is in creative mode or lets go of the key. So holding attack while turning to a block starts to mine late, and of two clicks within a tick the second is lost. 26.4.1 does the same.
- **1.7.10** (`Minecraft.doAttack`): only without any target at all, and when the block was already gone.
- **Measured.** How long it takes until mining starts after a click into the air when the player turns to a block without letting go: 10 ticks in 1.8.9, 1 in 1.7.10.

### Blocks Behind Entities (`target_behind`, client feel)

- **1.8.9** (`EntityRenderer.getMouseOver`): an entity in front of everything else but farther than 3 blocks away makes the player aim at nothing, although a block within 4.5 blocks may be behind it. 26.4.1 does the same.
- **1.7.10** (`GameRenderer.updateTargetedEntity`): entities were only looked for within 3 blocks, so the player aims at the block.
- **Measured.** What the player aims at with a pig 2.8 and 3.2 blocks away in front of a block 3.5 blocks away.

### Mob Movement (`mob_motion`, client feel)

- **1.8.9** (`EntityLivingBase.moveEntityWithHeading`): only the server moves mobs; the client ignores the speed the server tells it. 26.4.1 does the same.
- **1.7.10** (`LivingEntity.moveRelative`): the client moved mobs by their speed, too, with gravity, friction, and collisions, after following the server's position. The server tells the speed after a hit, before the mob has moved, so mobs flew off a little earlier and higher.
- **Here.** `MobMotionMixin` applies to mobs only: other players did not move by themselves in 1.7.10 either, and it had no armor stands.
- **Measured.** How far the client moves a mob in the ticks after it is told a speed, without a word from the server about its position.

### Movement of Others (`entity_lerp`, client feel)

- **1.8.9** (`EntityLivingBase.setPositionAndRotation2`, `onLivingUpdate`, `EntityOtherPlayerMP`): a position from the server replaces the one before, and the entity goes there in the next 3 ticks. So it cuts corners, and a new position without a turn stops the turn before it. A teleport by less than 1/32 of a block (1/64 of its height) did not move it. 1.7.10 does the same.
- **26.4.1** (`SteppedInterpolationHandler`, `ServerEntity.sendChanges`), since 26.3: every position is a step of the way that lasts as long as the server took for it. All steps are gone by the time the next position is due, 2 ticks later for players and 3 for mobs, so the entity hurries when more of them wait. After a hit, an entity starts at once and forgets the rest of its way. Where a block threw an entity back up is a step of its own, so the lowest point can be seen.
- **Here.** `StepQueue` is the way, and `RemoteMovement` fills it; `MobPathMixin` and `OtherPlayerPathMixin` let vanilla go there. On servers without the mod, every step counts as the 2 or 3 ticks it usually takes, and hits and bounces are not told. Servers with the mod tell these, too, once they follow 26.4.1 themselves (`MovementReport`, `MovePayload`). Boats, minecarts, and items move as in 1.8.9. 26.4.1 also adds to the way whatever else moved the entity on the client, which the mod leaves out.
- **Measured.** Where a mob and a player are after each tick when they are told to go a block east and, a tick later, a block south: the mob at (0.33, 0), (0.56, 0.33), (0.78, 0.67), (1, 1) in 1.8.9 and at (0.33, 0), (0.89, 0), (1, 0.44), (1, 1) in 26.4.1. Also a turn, a small teleport, steps with a time of their own, a start at once, and whether the server tells that mobs falling from four heights touched a slime block.

### Sweeping (`sweep`, server rule)

- **1.8.9**: a hit only hurts its target. 1.7.10 does the same.
- **26.4.1** (`Player.isSweepAttack`, `Player.doSweepAttack`): a hit with a sword that hurt its target also hurts every other living entity that touches the target's box widened by 1 block to the sides and 0.25 blocks up and down, and whose feet are less than 3 blocks from the player's. It does not if the hit was critical, if the player sprints or is not on the ground, or if their last movement was longer than 2.5 times their speed attribute, 0.25 blocks for a player without effects. The damage is 1 plus the sword's enchantments, which apply as in a normal hit, and the entities are knocked back by 0.4 where the player looks.
- **The particle** (`AttackSweepParticle`) is an arc 1 block in front of the player at half of their height, which runs through 8 pictures in 5 ticks.
- **Here.** `SweepAttack` does this on the server. The movement is what the last movement packet moved the player by (`PlayerConnectionAccessor`), as in 26.4.1. 1.8.9 cannot show the particle, so clients with the mod draw it themselves (`SweepParticle`) when the server tells them about the hit, whichever version they chose for this feature, because the server decides it. Its sound belongs to Attack Sounds.
- **Measured.** The damage of pigs 0.9 and 1.1 blocks beside the target, 3.1 blocks from the player, and 0.2 and 0.3 blocks above the target; with Sharpness and Fire Aspect; with a speed of 0.249 and 0.251, sprinting, falling, rising, with an axe, and with an empty hand; the knockback in two directions; and the particle's place, pictures, and pixels.

## Survival and other server rules

### Natural Regeneration (`regen`, server rule)

- **1.8.9** (`FoodStats.onUpdate`): with 18 or more food, 1 health every 80 ticks for 3 exhaustion. 1.7.10 does the same.
- **26.4.1** (`FoodData.tick`), since 1.11: with full food and saturation, up to 1 health every 10 ticks for up to 6 saturation; otherwise 1 health every 80 ticks for 6 exhaustion.
- **Measured.** With full food and 5 saturation for 40 ticks: nothing in 1.8.9, 2.5 health in 26.4.1. With 18 food and none for 85 ticks: 1 health in both, for 3 and 6 exhaustion.

### Enchanted Golden Apple (`notch_apple`, server rule)

- **1.8.9** (`ItemAppleGold.onFoodEaten`): Regeneration V for 30 seconds and Absorption I. 1.7.10 does the same.
- **26.4.1** (`Consumables.ENCHANTED_GOLDEN_APPLE`), since 1.9: Regeneration II for 20 seconds and Absorption IV. Both add Resistance and Fire Resistance for 5 minutes, and the normal golden apple is the same.
- **Measured.** The effects of both apples.

### Splash Potions (`splash_potions`, server rule)

- **1.8.9**: a splash potion lasts three quarters of the time, rounded up (`PotionHelper.getPotionEffects`). Everyone whose box is within 4 blocks to the side and 2 up and down of the bottle gets a part of it that falls from 1 to 0 over 4 blocks, measured from where the bottle was before its last move to their feet. Whoever it hit gets all of it, and effects of a second or less are left out (`EntityPotion.onImpact`). 1.7.10 does the same.
- **26.4.1**: the whole time (`Potions`, since 1.9). The distance is that between the box of the bottle where it breaks and the box of the target, which grows from the third tick of the flight on by a twentieth of a block per tick to at most 0.3, and nobody is favored (`ThrownSplashPotion.onHitAsPotion`, since 1.21.5). Armor stands are left out.
- **Here.** `PotionTimesMixin` changes the times, and with them the tooltips of the player; `ThrownPotionMixin` and `SplashArea` measure the distance. Effects that a potion has in its own data are as long as the data say in both versions.
- **Measured.** What pigs have left at different distances and heights around a bottle that breaks on the ground, and one that is hit.

### Potion Durations (`potion_times`, server rule)

- **1.8.9** (`PotionHelper.getPotionEffects`): Poison II lasts 450 ticks, and extended Poison and Regeneration 2400. 1.7.10 does the same.
- **26.4.1** (`Potions`, since 1.9): 432 and 1800. All others last as long in both.
- **Here.** `PotionTimesMixin` changes what `ItemPotion.getEffects` answers for the number of a potion, so potions that are there already change, too, and tooltips show it.
- **Measured.** Every potion that the creative inventory of 1.8.9 has, in both versions.

### Fall Damage (`fall_damage`, server rule)

- **1.8.9** (`Entity.updateFallState`, `EntityLivingBase.fall`): the movement of the tick that lands is not added to the fall, and what is left past 3 blocks is rounded up. 1.7.10 does the same.
- **26.4.1** (`Entity.updateFallDistanceAndCheckFallDamage`, `LivingEntity.calculateFallDamage`), since 1.21.5: it is added, and the damage is rounded down.
- **Measured.** What counts of a real fall of 10 blocks, of a player and of a cow: 9.667 and 10. What falls that count for 3, 3.5, 4.25, and 5 blocks take: 0, 1, 2, and 2; 0, 0, 1, and 2.

### Respawn Protection (`respawn_protection`, server rule)

- **1.8.9** (`EntityPlayerMP.attackEntityFrom`): nothing but the void hurts a player for 60 ticks after they appeared. 1.7.10 does the same.
- **26.4.1** (`ServerGamePacketListenerImpl.hasClientLoaded`, since 1.21.4): until the client says that it has loaded the world, for at most 60 ticks.
- **Here.** A client of 1.8.9 does not say that. It closes its loading screen when it answers the position that the server gives it, so `RespawnProtectionMixin` ends the protection with the first movement packet that the server accepts.
- **Measured.** Whether damage 10 ticks after a respawn hurts.

### Trampling Farmland (`trampling`, server rule)

- **1.8.9** (`BlockFarmland.onFallenUpon`): whoever falls on farmland turns it into dirt with a chance of the fall less half a block. Mobs only do with the rule `mobGriefing`, and without it they are not hurt by the fall either. 1.7.10 does the same.
- **26.4.1** (`FarmlandBlock.fallOn`): only those whose width squared times height is more than 0.512 (since 1.9), and players only where they may build. The rule changes nothing about the damage.
- **Here.** `TrampledFarmlandMixin` answers the question for the rule and asks it, the size, and the spawn protection when the block would change.
- **Measured.** What chickens, pigs, and players leave of the farmland they fall on, and how the fall hurts a pig without the rule.

### Falling Through Water (`water_fall`, server rule)

- **1.8.9** (`EntityLivingBase.updateFallState`, `Entity.handleWaterMovement`): a player who is in water at the end of a tick has not fallen. A fast fall can pass a layer of water between two ticks. 1.7.10 does the same.
- **26.4.1** (`Entity.collidedWithFluid`, `ServerPlayer.fallDamageResettingHack`), since 26.4: water anywhere along the way ends the fall.
- **Here.** `WaterPath` looks along the way from the last place the client told of, for players on the server.
- **Measured.** Of a fall of 62 blocks past a layer of water between two ticks, 61.705 blocks count in 1.8.9 and 6.925 in 26.4.1. Of a fall of 10 blocks onto the floor of a pool one block deep, nothing counts in both.

### Arrows in Water (`arrow_water`, server rule)

- **1.8.9** (`EntityArrow.onUpdate`): an arrow keeps 0.6 of its speed per tick in water. 26.4.1 does the same.
- **1.7.10** (`ArrowEntity.tick`): 0.8.
- **Measured.** The share of its speed an arrow keeps.

### Food in Peaceful (`peaceful_food`, server rule)

- **1.8.9** (`EntityPlayer.onLivingUpdate`): on peaceful difficulty, health comes back every second and food every half second. 26.4.1 does the same.
- **1.7.10** (`PlayerEntity.tickAI`): only health.
- **Measured.** Whether each comes back.

### Air Refill (`air_refill`, server rule)

- **1.8.9** (`EntityLivingBase.onEntityUpdate`): in the first tick above the water, the air is full again (300). 1.7.10 does the same.
- **26.4.1** (`LivingEntity.baseTick`, `increaseAirSupply`): the air comes back by 4 in each tick, so within 75 ticks. Under water it also comes back while nothing can drown the entity, for example with Water Breathing.
- **Here.** `AirRefillMixin` replaces the value on both sides, because 1.8.9 counts the air on both. 1.8.9 only shows the bubbles under water, so the air that is still missing is seen on the next dive, unless Air Bubbles follows 26.4.1.
- **Measured.** The air of a pig after one tick on each side.

### Position Precision (`entity_precision`, server rule)

- **1.8.9** (`EntityTrackerEntry.updatePlayerList`): the server tells positions in 32nds of a block, turns in 256ths of a circle, and both only once they changed by 4 of these, or every 20 looks (3 seconds for mobs). Speeds are told from a change of 0.02 on. 1.7.10 does the same.
- **26.4.1** (`ServerEntity.sendChanges`, `VecDeltaCodec`), since 1.9: positions in 4096ths of a block from a movement of 1/362 of a block on, turns from one step on, and speeds from a change of 0.0003 on.
- **Here.** `EntityTrackerEntryMixin` makes vanilla's packets come from one 32nd and one step on, for everyone. `MovementReport` adds the exact position for clients with the mod (`MovePayload`), alone if the movement was too small for a packet. The client goes there as long as vanilla's packets name the same 32nd.
- **Measured.** Where the client has a mob that the server put at 0.013 blocks beside a 32nd, and moved by 0.08, 1.02, and 0.005 blocks: at (0, 0, 1.094, 1.094) in 1.8.9 and within 1/4096 of a block in 26.4.1, and that vanilla's packet told of the 0.08, too. Also where the client has it after it left the player's sight and came back.

### Ender Pearl Cooldown (`pearl_cooldown`, server rule)

- **1.8.9** (`ItemEnderPearl.onItemRightClick`): there is none, and creative players cannot throw pearls. 1.7.10 does the same.
- **26.4.1** (`ItemCooldowns`, `GuiGraphicsExtractor.itemCooldown`, since 1.9): 20 ticks after each throw, shown as a white bar over every pearl that gets lower. Creative players can throw them and keep their number.
- **Here.** `PearlCooldown` counts for each player on both sides. The server takes a throw up to 2 ticks early, because packets can arrive closer together than they were sent. A client without the mod believes that it has thrown a pearl, so the server sends it the slot again.
- **Measured.** The pearls that fly after 10 clicks within 45 ticks and the number left on both sides, the same in creative mode, the height of the bar, and a throw that the server refuses.

### Soft Landing (`soft_landing`, server rule)

- **1.8.9** (`Block.onFallenUpon`): every block but farmland and slime hurts the same. 1.7.10 does the same.
- **26.4.1** (`HayBlock.fallOn`, `BedBlock.fallOn`, since 1.9 and 1.12): hay bales multiply the damage by 0.2, and beds halve the distance.
- **Measured.** The damage after 13.5 blocks: 11 on stone, and on hay and a bed 11 and 11 in 1.8.9, 3 and 4 in 26.4.1.

### Bouncy Beds (`bed_bounce`, server rule)

- **1.8.9** (`Block.onLanded`): beds stop a fall. 1.7.10 does the same.
- **26.4.1** (`Entity.restituteMovementAfterCollisions`, since 1.12): a bed gives back 0.75 of the speed of a landing, and gravity and drag only count for the part of the tick before it. Sneaking players do not bounce.
- **Here.** `BedBounce`, for players and mobs. A player's client moves them, so the client needs the mod too. Dropped items bounce too, at 0.8 of what a mob would.
- **Measured.** After 5 blocks, a player and a pig bounce 2.036 blocks high, and a sneaking player does not.

### Slime Block Bounces (`slime_bounce`, server rule)

- **1.8.9** (`BlockSlime.onLanded`): the speed of a landing is turned around. Dropped items get it too, but `EntityItem.onUpdate` turns the speed of an item on the ground around once more and halves it, so they stay down. 1.7.10 has no slime blocks.
- **26.4.1** (`Entity.restituteMovementAfterCollisions`, since 26.2): gravity and drag only count for the part of the tick before the landing, and what falls no faster than gravity makes it in one tick stays down. What is not alive keeps 0.8 of the speed, dropped items included.
- **Here.** `Restitution` calculates it for slime blocks and beds. A player's client moves them, so the client needs the mod too.
- **Different.** In 26.4.1, an item that does not move sideways only moves in every fourth tick on the ground, so it lies for up to three ticks and bounces less high. 1.8.9's items always move.
- **Measured.** After 5 blocks, a player and a pig bounce 3.529 blocks high in 1.8.9 and 3.623 in 26.4.1, a dropped item 0 and 2.119. Nobody bounces while sneaking.

### Bed Respawn Point (`bed_spawn`, server rule)

- **1.8.9** (`EntityPlayer.wakeUpPlayer`): a bed becomes the place to respawn when a player wakes up in it. 1.7.10 does the same.
- **26.4.1** (`ServerPlayer.startSleepInBed`, since 1.15): it does when the player clicks it, also by day, unless it is too far away or blocks above it are in the way. The chat tells of it.
- **Here.** `BedSpawnMixin` at the start of `EntityPlayer.trySleep`.
- **Measured.** The place after clicking a bed by day, from too far away, and with a block above it, and that the message comes once.

### Monster Spawn Light (`spawn_dark`, server rule)

- **1.8.9** (`EntityMob.isValidLightLevel`): the light has to be at most a random number from 0 to 7. 1.7.10 does the same.
- **26.4.1** (`Monster.isDarkEnoughToSpawn`, since 1.18): the light of blocks has to be 0. The light of the sky still counts as before. The Nether has a limit of 15 for blocks, which is none.
- **Here.** `MonsterLight`, also for the zombies that a hurt one calls. Monsters with a rule of their own, such as slimes and blazes, keep it.
- **Measured.** The levels in which zombies can spawn: 0 to 7 in 1.8.9, 0 in 26.4.1. A hurt zombie calls another in both on a dark field, and in light 5 only in 1.8.9.

### Skeletons with Bows (`skeleton_fight`, server rule)

- **1.8.9** (`EntityAIArrowAttack`): a skeleton that has seen its target for a second within 15 blocks stands still and shoots every 20 to 60 ticks, by the distance, which also decides on the power of the arrow, from 0.1 to 1. 1.7.10 does the same.
- **26.4.1** (`RangedBowAttackGoal`, since 1.9): it draws its bow for 20 ticks and shoots at full power, then waits for 40 ticks, or 20 on hard difficulty. Once it has seen its target for 20 ticks within 15 blocks, it walks around it at a quarter of its speed, forwards from three quarters of the squared distance on and backwards within a quarter, and may turn around every 20 ticks. It does not walk where there is no floor, or next to water, lava, fire, and cactuses.
- **Here.** `SkeletonFightMixin` replaces the tick of the task for skeletons, and `StrafingMixin` teaches the move helper to walk sideways. How the skeleton holds the bow does not change. Skeletons without a bow already fight with their hands in 1.8.9.
- **Measured.** How far a skeleton goes within 10 seconds, whether it comes closer or backs off, and when it shoots with which speed.

### Baby Zombies in Sunlight (`baby_zombie_sun`, server rule)

- **1.8.9** (`EntityZombie.onLivingUpdate`): only grown zombies burn under the open sky by day. 1.7.10 does the same.
- **26.4.1** (`Zombie`, `EntityTypeTags.BURN_IN_DAYLIGHT`, since 1.13): all do.
- **Here.** `SunlitZombieMixin` answers that the zombie is not a child where the game looks for the sun.
- **Measured.** Whether a baby zombie burns after 10 seconds under the sun at noon, and that a grown one does in both versions.

### Experience Orb Merging (`orb_merge`, server rule)

- **1.8.9** (`EntityXPOrb`): each orb is an entity. 1.7.10 does the same.
- **26.4.1** (`ExperienceOrb`, since 1.17): an orb takes in others of the same value within half a block whose ids are a multiple of 40 apart, once per second, and a new orb joins one of a random such group. The orb counts how many it is, and players collect them one by one.
- **Here.** `MergedOrb`. The count is saved under 26.4.1's name. 1.8.9's clients take an orb out of the world when a player collects it, so the server shows them the rest as a new one, and players do not need the mod. Without the mod, a saved orb counts as one.
- **Measured.** 200 orbs in one place stay 200 in 1.8.9 and become 40 in 26.4.1, with the same experience. Three merged orbs give their experience one by one while the client goes on showing them.

### Editing Signs (`sign_edit`, server rule)

- **1.8.9** (`BlockSign.onBlockActivated`): a click only runs the commands of a sign. 1.7.10 does nothing.
- **26.4.1** (`SignBlock.useWithoutItem`, since 1.20): a click opens the screen in which the sign was written, unless it runs commands, is waxed, or someone else is writing on it.
- **Here.** `SignEditing` lets the server open 1.8.9's own screen, so players do not need the mod. A sign that shows names, scores, or translations stays as it is, because 1.8.9 sends the lines as plain text. There is no wax and no text on the back.
- **Measured.** Which signs open, the text on both sides after editing it twice, and that the server takes no text without a click.

### Chat Length (`chat_length`, server rule)

- **1.8.9** (`GuiChat`, `C01PacketChatMessage`): 100 characters. The server disconnects a player who sends more. 1.7.10 does the same.
- **26.4.1** (`ChatScreen`, `ServerboundChatPacket`, since 1.11): 256 characters.
- **Here.** The client only allows more where the server has said that it follows 26.4.1, or where it is known to be of 1.11 or newer.
- **Measured.** How many of 300 letters the field takes and how many arrive.

### Locate Command (`locate_command`, server rule)

- **1.8.9**: no such command. Only eyes of ender look for a structure, the nearest stronghold. 1.7.10 does the same.
- **26.4.1** (`LocateCommand`, since 1.11): `/locate structure <structure>` for operators tells the first chunk of the nearest one, without its height, and how far it is away horizontally. A click on the place suggests the command that teleports there.
- **Here.** `NewerCommand` makes the command unknown while the feature follows 1.8.9. `Structure` asks the world's own generators whether a structure starts in a chunk, ring by ring up to 2048 chunks away, with the same random numbers as when the chunk is made, so nothing is generated for it. It knows 1.8.9's structures by 26.4.1's names. There are no biomes and points of interest.
- **Measured.** For every structure, that a new generator starts one exactly where the command says, and none nearer to a place close by.

### Tick Command (`tick_command`, server rule)

- **1.8.9**: no such command. The server's loop (`MinecraftServer.run`) runs a tick every 50 ms. 1.7.10 does the same.
- **26.4.1** (`TickCommand`, `ServerTickRateManager`, since 1.20.3): `/tick` for administrators has `query`, `rate` (1 to 10000 ticks per second), `freeze`, `unfreeze`, `step` (some ticks of a frozen world), and `sprint` (some ticks without waiting). In a frozen world, only players, what they ride, and commands go on. The client gets slower with the server, but never faster.
- **Here.** `ServerTicks` sets the pace of vanilla's loop, and `Ticks.isFrozen` stops the worlds on both sides. `TickPayload` tells clients with the mod. Clients without it go on moving items and arrows by themselves until the server corrects them. Nobody can sleep through the night while the world is frozen. When the feature goes back to 1.8.9, the world runs normally again.
- **Measured.** That a falling pig, sand, a furnace, and the time stay as they are in a frozen world on both sides while the player walks, and move exactly 5 ticks in 5 steps; a sprint's number of ticks and duration; the server's ticks per second at four rates; the client's speed; and every answer.

### Advancements (`advancements`, server rule)

- **1.8.9** (`AchievementList`, `GuiAchievements`): 34 fixed achievements in one picture. 1.7.10 has the same without the Overpowered of 1.8.
- **26.4.1** (`ServerAdvancementManager`, `PlayerAdvancements`, `AdvancementsScreen`, since 1.12): trees of advancements. Each has criteria, and each criterion a trigger with conditions; data packs add trees and replace what is there (`TreeNodePosition` places them, `AdvancementVisibilityEvaluator` shows what is up to two steps behind one that is done). A message in the corner of the screen tells the player, and the chat everyone. `/advancement` grants and revokes them.
- **Here.** `Advancements` holds the trees, and `PlayerAdvancements` what a player has done, in the file and format of newer versions (`advancements/<uuid>.json` in the world). Players without the mod keep 1.8.9's achievements. Players with the mod get no achievements while the feature is 26.4.1's, so the scoreboard's criteria for them do not count either. Whether the chat tells everyone follows `announce-player-achievements` in `server.properties`.
- **What comes with the mod.** The 49 advancements of 26.4.1 that a 1.8.9 world allows (`assets/version/advancements.json`), with 26.4.1's names. Their lists are 1.8.9's: Monsters Hunted has its monsters, Two by Two its animals, A Balanced Diet its food, and How Did We Get Here? the effects that players can get. The top of the world is at 255 blocks.
- **Data packs.** `DataPacks` reads folders and zip files with a `pack.mcmeta` in the world's `datapacks` folder, in the order of their names, and `/reload` reads them again. Folders named `advancement` and `advancements` both work, and so do the names of items, blocks, entities, effects, potions, biomes, and structures in newer versions if 1.8.9 has the thing. An advancement that asks for something else (tags other than those of damage, recipes, wear of items by name, blocks that 1.8.9 lacks) is left out with a line in the log, together with those behind it. The same goes for those with rewards other than experience; recipes to unlock are ignored.
- **Screen.** `AdvancementsScreen` has 26.4.1's window and tabs, and `Toasts` its messages. The key is L, as in 26.4.1, but it is left to other bindings that use it. The button for achievements in the game menu opens the screen, too.
- **Measured.** Every advancement that comes with the mod by doing what it asks for, and each trigger with a data pack; that others do not count; the window, the tabs, the texts, and the messages with their places; every form of `/advancement`; packs that replace, hide, or do not work; and that the file is read again. The places in the trees equal those of 26.4.1's own code in 20000 random trees.

### Recipe Command (`recipe_command`, server rule)

- **1.8.9**: none. 1.7.10 does the same.
- **26.4.1** (`RecipeCommand`, since 1.12): `/recipe give|take <players> <recipe>|*` for administrators. It answers with the number of recipes that changed, and fails if there are none. Whoever lost a recipe does not unlock it again by getting its ingredients, because the advancement behind it stays made, but by making it or with the command.
- **Here.** The same. Recipes have the names of what they make in 1.8.9, with the number of its kind behind `@` and, for more ways to make the same, a number behind `#`: `chest`, `planks@4`, `dye@7#2`. What takes coal or charcoal is one recipe, as in 26.4.1, where 1.8.9 has two. The Tab key lists them. The command works with and without [`doLimitedCrafting`](#limited-crafting).
- **Measured.** What both forms answer and change for one recipe and for all of them, for what the player has and lacks already, with a wrong name, no player, and too few or too many words, and for players without permission; what the Tab key offers; and that a recipe that was taken only comes back by making it.

### Execute Subcommands (`execute_command`, server rule)

- **1.8.9** (`CommandExecuteAt`): `/execute <entity> <x> <y> <z> [detect <x> <y> <z> <block> <data>] <command>`. 1.7.10 does not have the command.
- **26.4.1** (`ExecuteCommand`, since 1.13): `align`, `anchored`, `as`, `at`, `facing`, `if`, `in`, `on`, `positioned`, `rotated`, `run`, `store`, `summon`, and `unless` in any order. Each may run what follows for several entities, or for none. Conditions at the end answer with a number, and `store` puts the result of a command into a score, some data, or a boss bar.
- **Here.** `CommandSource` is a sender with an entity, a place, a view, and a world of its own, so 1.8.9's commands and those of other mods run after `run` without knowing. `/tp` then counts `~` from that place and reaches other dimensions, as in 26.4.1. A first word that is none of the ones above is 1.8.9's form, so command blocks keep working; a player with such a name needs a selector. Selectors with `@s` work in every command while this is 26.4.1's. `summon` makes entities from data as 1.8.9's `/summon` does, since a painting without a picture, for example, would stop the server, but always the kind that was asked for, where 1.8.9 may make a wither skeleton of a skeleton.
- **Differences.** There is no `if predicate`. `if items` and the like know 1.8.9's items by name, but no groups of them. A command runs at most 65536 times.
- **Measured.** Each condition, step, and form of `store` in a world, where 1.8.9's `/setblock` and `/summon` act after them, and the answers. That each kind of entity comes as itself, and the completions.

### Newer Target Selectors (`target_selectors`, server rule)

- **1.8.9** (`PlayerSelector`): `@p`, `@a`, `@r`, and `@e` with `r`, `rm`, `c`, `l`, `lm`, `m`, `score_<name>`, `rx`, `ry`, `x`, `y`, `z`, `dx`, `dy`, `dz`, `team`, `name`, and `type`. 1.7.10 has no `@e`.
- **26.4.1** (`EntitySelectorParser`, `EntitySelectorOptions`, since 1.13; `@n` since 1.21): also `@s` and `@n`, and the options `advancements`, `distance`, `gamemode`, `level`, `limit`, `nbt`, `scores`, `sort`, `tag`, `x_rotation`, and `y_rotation`. Values can be ranges, quoted, or negated.
- **Here.** `Selector` reads those that 1.8.9 does not understand, for every command, sign, and book that takes a selector. All others are left to 1.8.9. Names of entities are 26.4.1's or 1.8.9's. A mistake is told in red.
- **Measured.** Which of a player, two pigs, and a sheep each option finds with 1.8.9's `/testfor`, and the mistakes.

### Coordinates with ^ (`local_coordinates`, server rule)

- **1.8.9** (`CommandBase.parseCoordinate`): numbers, and `~` with or without one. 1.7.10 does the same.
- **26.4.1** (`LocalCoordinates`, since 1.13): `^left ^up ^forward` counts from the feet, or the eyes with `anchored eyes`, along the view of whoever runs the command.
- **Here.** `VanillaArguments` turns three such words in a row into numbers before one of the 14 commands of 1.8.9 that take a place sees them. It leaves the older form of `/execute` alone. All newer commands of this mod understand them, too.
- **Measured.** Where `/setblock` and `/tp` act for a player who looks to the west.

### Newer Command Forms (`command_forms`, server rule)

- **1.8.9** (`CommandEffect`, `CommandXP`, `CommandBase.getBlockByText`): `/effect <player> <effect> [<seconds>] [<level>]`, `/xp <number>[L] [<player>]`, and blocks as a name with a number after it. 1.7.10 does the same.
- **26.4.1** (since 1.13): `/effect give` and `clear`, `/experience add`, `set`, and `query` with points or levels, and blocks with properties and data, such as `chest[facing=west]{CustomName:"Box"}`. `/fill` also has `outline`, `hollow`, `strict`, and any block to replace.
- **Here.** `NewerForms` runs a command if its words are of a newer form, and 1.8.9 the rest. Properties and values are those of 1.8.9's blocks. An infinite effect lasts 2147483647 ticks, more than three years.
- **Measured.** The effect that a player gets; levels and points after each form; the blocks that `/setblock`, `/fill`, and `/clone` place and `/testforblock` finds; the older forms next to them.

### Data, Item, and Tag Commands (`data_commands`, server rule)

- **1.8.9**: `/entitydata` and `/blockdata` merge data, `/replaceitem` puts an item into a slot, and nothing reads a single value. 1.7.10 does not have them.
- **26.4.1** (`DataCommands`, `ItemCommands`, `TagCommand`, since 1.13): `/data get`, `merge`, `modify`, and `remove` for blocks, entities, and storages, by paths such as `Items[{Slot:0b}].Count`. `/item` replaces, fills, or overrides slots, also with what another slot has. `/tag` gives entities words that selectors find.
- **Here.** The data are those that 1.8.9 saves. Storages are in the world's files (`data/version_command_storage.dat`), and an entity's tags in its data (`Tags`), as in newer versions. `/item` takes a number and a value after the item like `/give`.
- **Differences.** There are no item modifiers, no arrays of longs, and no lists of mixed values, which 1.8.9 cannot save.
- **Measured.** Every action on an entity, a block, and a storage with the values that are left, and the items in the slots.

### Entity Commands (`entity_commands`, server rule)

- **1.8.9**: there are none of them. 1.7.10 does not have them either.
- **26.4.1** (`AttributeCommand`, `DamageCommand`, `RideCommand`, `RotateCommand`, `SpectateCommand`, `SwingCommand`, since 1.15): `/attribute` reads and changes attributes and their modifiers, `/damage` hurts with a kind of damage, `/ride` lets entities ride and get off, `/rotate` turns them, `/spectate` shows a spectator what an entity sees, and `/swing` swings an arm.
- **Here.** Attributes and kinds of damage are those of 1.8.9 by their newer names. A modifier's name becomes its UUID (`UUID.nameUUIDFromBytes`). Only a newer boat takes a second passenger, and 1.8.9 has only one kind of swing.
- **Measured.** The values, the health, who rides what, the view of a pig and of the client, and the answers.

### World Commands (`world_commands`, server rule)

- **1.8.9**: there are none of them. 1.7.10 does not have them either.
- **26.4.1** (`FillBiomeCommand`, `ForceLoadCommand`, `PlaceCommand`, since 1.13): `/fillbiome` changes the biomes of up to 32768 blocks, `/forceload` keeps up to 256 chunks at once loaded, and `/place` puts a feature or a structure into the world.
- **Here.** 1.8.9 has one biome for a whole column, so `/fillbiome` counts columns and ignores the height. Clients with the mod see the change at once (`version:biomes`), others when they get the chunk again. `ForcedChunks` uses Forge's chunk tickets, so Forge's own limits apply. `PlacedFeatures` maps 26.4.1's names to what 1.8.9 generates, and structures are the ones that `/locate` knows.
- **Measured.** The biomes on the client; that an item falls in a chunk far away from all players, that the chunk is loaded again with the world, and that it goes once nothing keeps it; a tree and a pyramid.

### Functions (`function_commands`, server rule)

- **1.8.9**: commands are only in command blocks. 1.7.10 does the same.
- **26.4.1** (`ServerFunctionManager`, `CommandFunction`, `ScheduleCommand`, `ReturnCommand`, `RandomCommand`, since 1.12): `data/<namespace>/function/<name>.mcfunction` in a data pack holds commands, one in each line. `/function` runs them, also with values for the gaps `$(name)` in lines that start with `$`, or the functions of a group (`tags/function`). Those of `minecraft:load` and `minecraft:tick` run by themselves. `/schedule` runs them later, `/return` ends one with a number, and `/random` draws numbers.
- **Here.** `DataPacks` reads the files; the older folder `functions` works, too, and `/reload` reads them again. Any command of 1.8.9 or a mod can stand in them. They run as administrators of level 2 without messages. A function runs at most 65536 commands (`maxCommandChainLength`'s default), and at most 400 can wait for each other.
- **Differences.** `/random` draws other numbers from the same sequence than 26.4.1.
- **Measured.** What is left in scores after functions with comments, long lines, gaps, `/return`, and themselves in them; groups; the ones for each tick and for loading; schedules by the tick; and sequences that start again.

### Team Commands (`team_commands`, server rule)

- **1.8.9** (`CommandScoreboard`): `/scoreboard teams`. 1.7.10 does the same with fewer options.
- **26.4.1** (`TeamCommand`, `TeamMsgCommand`, since 1.13): `/team` also has names and prefixes as texts and a collision rule: `always`, `never`, `pushOwnTeam` (pushes those of other teams only), and `pushOtherTeams` (the other way round), the last two of which the game itself mixes up. `/teammsg` and `/tm` talk to the own team.
- **Here.** The same teams as 1.8.9's, so both commands go together. 1.8.9 sends 16 characters of a name, a prefix, or a suffix, and 32 of a display name, colors included; longer ones are refused, since clients would lose the connection. What 1.8.9 does not save is in the same file (`scoreboard.dat`). The collision rule works with Entity Pushing of 26.4.1 (`CollisionRule`), and clients with the mod know it (`version:collisions`).
- **Measured.** Every option and answer, the player's name on the client, the options after loading the world again, and which of two pigs and a player push each other with each rule.

### Boss Bar and Sound Commands (`display_commands`, server rule)

- **1.8.9**: there are none of them. 1.7.10 does not have them either.
- **26.4.1** (`BossBarCommands`, `StopSoundCommand`, `StopwatchCommand`; since 1.13, 1.9.3, and 1.21.11): `/bossbar` makes bars with a name, a color, a style, a value, and players who see them. `/stopsound` ends sounds by their name and source, and `/stopwatch` measures real time.
- **Here.** The bars are in the world's files (`data/version_boss_bars.dat`), and clients with the mod draw them (`version:boss_bars`) below those of real bosses. Without the mod, nobody sees them or hears a sound end. Sounds and sources are 1.8.9's.
- **Measured.** The answers; the bars on the client with their parts and widths, with both versions of [Boss Bars](#boss-bars-boss_bars-display); after joining again; and which of three waiting sounds are left.

### Offhand (`offhand`, server rule)

- **1.8.9**: a player holds one item. 1.7.10 does the same.
- **26.4.1** (`Minecraft.startUseItem`, `MultiPlayerGameMode.useItem`, `ServerGamePacketListenerImpl`, since 1.9): the other hand has a slot of its own. A right click first tries the main hand and, if that does nothing, the offhand; a block that cannot be placed ends the click. The key F exchanges the hands' items, or a slot under the cursor with the offhand's. The offhand swings, holds bobbers, tempts animals, steers pigs, and its arrows are shot first. Items like those in it go there when they are picked up.
- **Here.** 1.8.9's code asks for "the held item" in many places. `Offhand.act` lets the two hands' items change places for as long as the offhand has its turn, so that all of it, and the code of other mods, works without knowing of a second hand. Meanwhile, `HeldBackSlots` keeps back what the server would tell the client about these slots. The item is in slot 40 of the inventory and slot 45 of its window, which are the newer game's numbers, but `getSizeInventory` does not count it. It is saved under slot -106, as in the newer game, so vanilla 1.8.9 drops it when it loads the player. `OffhandPayload` tells the server which hand a use belongs to; `HandsPayload` tells clients what other players hold, use, and swing. The server decides whether there is an offhand; when it no longer does, `Offhand.tick` puts the item into the inventory.
- **Without the mod.** A client without it never hears of slot 45. It sees what others do with the offhand as if it was the main hand. On a server of 1.9 or later behind ViaVersion that offers `/offhand`, the key sends this command; there is no slot then. If that server has urntt/version, it tells which arm others use and swing (`version:arms`) and what their offhand holds, which `Hands` shows as if one of this mod's servers had told it.
- **Looks.** The offhand's item is the main hand's in a mirror. For most tools and blocks, 26.4.1's models turn it by 180 degrees around the vertical axis (`display` in the models, `HeldItems.leftTurn`). 1.8.9 draws players 3 pixels wider in the inventory, so the slot is 3 pixels farther to the right than in 26.4.1.
- **Swords.** Blocking with a sword (`sword_block`) comes last: 26.4.1's swords do nothing on a right click, so the offhand has its turn first. Other items that block, such as version-extra's shield, take their turn like any item.
- **Measured.** Items on both sides after the key, clicks in the windows, and right clicks with a torch, blocks without room, snowballs, a bucket on a cow, and a crafting table with and without sneaking; eating, drawing a bow, blocking, fishing, and writing a book with the offhand; picking up, `/clear`, dying, saving, and turning the feature off; the places of ten items in the first person and eight in the third against the mirrored main hand; the arms while swinging and blocking; the slot on the HUD; and what a client learns of another player.

### Boats (`boats`, server rule)

- **1.8.9** (`EntityBoat.onUpdate`): the server moves the boat with what its passenger's keys say, to where they look. It carries one, breaks when it hits something at more than 0.2975 blocks per tick or falls more than 3 blocks, and is 1.5 blocks wide. 1.7.10 does the same.
- **26.4.1** (`AbstractBoat`, `ServerGamePacketListenerImpl.handleMoveVehicle`, since 1.9): the client of whoever rows moves the boat and tells the server, as with their own movement. Forward adds 0.04 to the speed and back takes away 0.005; left and right turn it by one more degree in each tick. Water and air keep 0.9 of the speed, the ground as much as its slipperiness, on average of the blocks below, and soul sand slows once more by 0.4. The boat is 1.375 blocks wide, 0.5625 high, and floats with 65% of that under water. It carries two; players take the front seat from mobs, which get in by themselves if they are narrower than the boat. Nothing breaks it except hits. Under water, it sinks and everyone has to leave after 60 ticks. Passengers face the front and can turn their heads by 105 degrees, mobs by 75; animals in a full boat sit sideways. Getting out puts them beside the boat where they look if there is a floor, else on top of it. Whoever rows has no hand free.
- **Here.** `RowedBoat` replaces `EntityBoat.onUpdate`. An entity of 1.8.9 carries one other, so the second passenger rides on the first one, which the game's packets and saved worlds know, and `Boats` puts them on the second seat. The client sends `BoatPayload` at the end of each tick. The server checks it as 26.4.1 does: it puts the boat back if it moved by more than 10 blocks or into something, and counts for how long it floats in the air. Data 20 of the entity, which 1.8.9 does not use, says which oars move. The model has 26.4.1's measures, and `BoatPictures.keepWaterOut` writes the depth of the boat's inside before the water is drawn.
- **Players without the mod.** They row as in 1.8.9: the server moves the boat with 1.8.9's code while it hears nothing from their mod, for up to 60 ticks if they turned it off, but crashes and falls do not break it. They see a second passenger on the first one's head. On newer servers behind ViaVersion, boats stay 1.8.9's.
- **Differences.** There is only the oak boat, without a chest, and boats cannot be led or lifted by bubble columns. A player who logs out leaves the boat to a mob in it, while 26.4.1 takes both along. Mobs that carry someone do not get in.
- **Lily pads.** Boats of both versions break those that they touch.
- **Measured.** 26.4.1's own boats were rowed in a client game test, and the ways, heights, and turns here differ by less than 0.0005 blocks: rowing for 39 ticks goes 12.059 blocks on water, 19 ticks go 6.761 blocks on ice, 1.750 on stone, and 0.983 on soul sand, and holding left for 19 ticks turns by 112.16 degrees. Also compared: falling into water and on stone, sinking, currents, two boats that touch, the seats of eleven kinds of mobs, the places to get out beside five kinds of walls, and all parts of the drawn boat.

### Glowing Entities (`glowing`, server rule)

- **1.8.9**: nothing glows. Its client has a shader that outlines other players for spectators who hold a key, with the bodies only. 1.7.10 does not have that either.
- **26.4.1** (since 1.9): the server sets the entity flag 6 for an entity with the Glowing effect or the tag `Glowing`. The client draws the shape of such an entity, with what it wears and holds and even when it is invisible, into an image of its own in the color of its team, and a shader turns the shapes into outlines on top of the world.
- **Here.** `NewerEffect.GLOWING` and the tag, which `/entitydata` and `/summon` set, mark entities with the same flag, which Via servers pass on from newer ones. `Outlines` draws the shapes for 1.8.9's shader, which is the same: a fourth texture unit gives every pixel the color of the team. 1.8.9's clients do not get to know the unique ids of mobs and items, by which teams know them, so the server tells the color (`GlowPayload`). Names, leashes, shadows, and fire are left out. Outlines on a newer server show without regard to the multiplayer mode, because that server decides who glows. In third person, the player's own outline shows as well.
- **Measured.** The flag for the effect, the tag, and the feature; the color of the pixels around a mob behind a wall, with and without a team; that an invisible mob and an item have outlines.

### Levitation and Slow Falling (`levitation`, server rule)

- **1.8.9**: these effects do not exist. 1.7.10 does not have them either.
- **26.4.1** (`LivingEntity.travelInAir`, since 1.9 and 1.13): Levitation changes the vertical speed in the air by a fifth of the way to 0.05 blocks per tick per level instead of gravity. With Slow Falling, gravity is 0.01 instead of 0.08 while the entity does not rise. With either, a fall never hurts. A server does not kick levitating players for flying.
- **Here.** Only `/effect` gives the effects; 26.4.1's potions of Slow Falling and shulkers belong to version-extra. A player moves on their own client, and one that does not know an effect crashes, so the server does not tell clients without the mod about them.
- **Measured.** How far a player and a pig rise and fall in 20 ticks and how fast they get; the damage after a deep fall; that clients without the mod are not told.

### Mending (`mending`, server rule)

- **1.8.9**: the enchantment does not exist. 1.7.10 does not have it either.
- **26.4.1** (`ExperienceOrb.repairPlayerItems`, since 1.9): a collected orb repairs a random damaged item with Mending that the player holds or wears by 2 per point, then the next one, and only the rest counts as experience. Weight 2, costs 25 to 75 levels, one level, not together with Infinity. It is a treasure: not on enchanting tables, but from librarians for twice the price, by fishing, and in chests.
- **Here.** `NewerEnchantment` adds it with the number 70, which 1.9 to 1.12 used. 1.8.9 skips enchantments it does not know, so clients without the mod can join and only miss the line in the tooltip. Chests keep 1.8.9's books, because the mod does not change what the world is made with. While the feature follows 1.8.9, items keep the enchantment, but it does nothing, and commands, trades, and the creative inventory do not know it.
- **Measured.** The durability and experience after orbs of several values with one and two items; what tables, fishing, and librarians offer in many tries with either version; the anvil with Infinity.

### Sweeping Edge (`sweeping_edge`, server rule)

- **1.8.9**: neither the enchantment nor sweeping exists. 1.7.10 does not have them either.
- **26.4.1** (`Attributes.SWEEPING_DAMAGE_RATIO`, since 1.11.1): those next to the target of a sweeping hit take 1 plus a half, two thirds, or three quarters of its damage without enchantments, for the levels 1 to 3. Weight 2, costs from 5 levels, 9 more per level, for swords.
- **Here.** As above, with the number 22. `SweepAttack` adds the part.
- **Measured.** The damage next to the target with a diamond sword of every level.

### Walking Enchantments (`walker_enchants`, server rule)

- **1.8.9**: none of the three exists. 1.7.10 does not have them either.
- **26.4.1**:
  - Frost Walker (since 1.9, boots, 2 levels, a treasure, not together with Depth Strider): whenever the wearer is in another block on the ground or lands, still water within 2 blocks plus one per level around the block below their feet becomes frosted ice, which melts in 4 steps in the light (`FrostedIceBlock`).
  - Soul Speed (since 1.16, boots, 3 levels, only from piglins and bastions): on soul sand, which does not slow the wearer, and during jumps from it, the walking speed is 0.0405 higher, and 0.0105 more for each further level. In one of 25 blocks, the boots wear out by 1. Souls rise from the ground.
  - Swift Sneak (since 1.19, leggings, 3 levels, only from ancient cities): 15 % more of the walking speed per level is left while sneaking.
- **Here.** The numbers are 9, 11, and 12. A new block would keep players without the mod out, so `FrostWalker` makes normal ice, and `FrostedIce` remembers in the world's data which ice it is and how far it has melted. It shows no cracks, and Silk Touch does not collect it. Clients without the mod get the higher speed on soul sand from the server, but still slow down by themselves. The last two enchantments come from structures that 1.8.9 does not have, so only commands and creative mode give them.
- **Measured.** The shape of the ice for both levels; how long it takes to melt at noon, that it does not in the dark, and that it is remembered; the distances over soul sand and while sneaking for every level; the wear; the souls.

### Curses (`curses`, server rule)

- **1.8.9**: neither of the two exists. 1.7.10 does not have them either.
- **26.4.1** (since 1.11, both with weight 1, for 25 to 50 levels, one level, and treasures like Mending; their names are red):
  - Curse of Binding, on everything that is worn: nobody but creative players takes such armor off (`ArmorSlot.mayPickup`), and using another piece does not swap it (`Equippable.swapWithEquipmentSlot`). It leaves the wearer when they die, or breaks.
  - Curse of Vanishing, on everything that wears out, compasses, skulls, and pumpkins: such items are gone when a player dies (`Player.destroyVanishingCursedItems`), unless `keepInventory` is on, and mobs do not drop them.
- **Here.** The numbers are 10 and 71, as in 1.9 to 1.12. `Slot.canTakeStack` refuses to give the armor away, which covers clicks, the number keys, the offhand's key, Armor Swapping, and other mods that ask. Clients without the mod see the armor come back after a click.
- **Measured.** Which items the curses fit on; every way to take a cursed helmet off, also in creative mode; what a player and a zombie with cursed and ordinary items leave.

### Lingering Potions (`lingering_potions`, server rule)

- **1.8.9**: they do not exist. 1.7.10 does not have them either.
- **26.4.1** (`ThrownLingeringPotion`, `AreaEffectCloud`, since 1.9): the bottle leaves a cloud where it breaks, or at the feet of the entity it hits. After 10 ticks, it has a radius of 3 blocks, which gets 0.005 smaller in each tick and 0.5 with each use, and it is gone below 0.5, or after 600 ticks. Every 5 ticks, those in it that have not had it in the last 20 get the effects: a quarter of the time that they last for whoever drinks the potion, and half the strength of healing and harming.
- **Here.** A new item would keep players without the mod out, so `PotionItems` marks a splash potion (`VersionLingering`), which is what players without the mod see. The cloud (`PotionCloud`) is an entity that only the server knows. It tells clients with the mod where it is and how large (`CloudPayload`), which then draw 26.4.1's particles, and sends the others a few particles instead. The world saves it under 1.9's name, and 1.8.9 leaves it out. The potions are in the creative inventory, and brewing them takes dragon's breath, which version-extra adds. While the feature follows 1.8.9, marked potions splash.
- **Measured.** What a bottle does to a cow it hits; how long a cloud lasts; when a cow in it, one just outside it, and an armor stand get the effect, for how long, and how the radius changes; the damage of harming; what is saved; the number, color, and places of the particles, with and without the mod.

### Tipped Arrows (`tipped_arrows`, server rule)

- **1.8.9**: they do not exist. 1.7.10 does not have them either.
- **26.4.1** (`Arrow`, `ImbueRecipe`, since 1.9): 8 arrows around a lingering potion make 8 arrows with it. Whoever they hit gets the effects for an eighth of the time that they last for whoever drinks the potion. Infinity does not spare them, dispensers shoot them, and they can be picked up again. After 600 ticks in a block, an arrow loses its potion.
- **Here.** They are arrows with the number of the potion in their data (`VersionPotion`), so they stack apart from ordinary ones, and players without the mod see ordinary ones. Clients with the mod hear which arrows carry a potion (`PotionPayload`) and draw 26.4.1's texture and particles.
- **Measured.** The recipe; what a bow shoots and takes, also with Infinity and in creative mode; a dispenser; the effects on a cow; what is picked up before and after an arrow dries; the arrow's texture and particles.

## Blocks and sounds

### Mining Fatigue (`mining_fatigue`, server rule)

- **1.8.9** (`EntityPlayer.getBreakSpeed`): the breaking speed is multiplied by 0.3, 0.09, 0.0027, and 0.00081 for the levels I, II, III, and IV and above.
- **26.4.1** (`Player.getDestroySpeed`): by 0.3 to the power of the level.
- **1.7.10** (`PlayerEntity.getMiningSpeed`): each level takes away 0.2 of the speed, all of it from level V on.
- **Here.** `MiningFatigueMixin` replaces the four factors on both sides: the client breaks blocks with this speed, and the server checks how far a block was broken with it (`ItemInWorldManager.blockRemoving`).
- **Measured.** The share of the speed left with the levels I to V, on the client and on the server.

### Block shapes

- **Here.** `BlockShapes` has the newer shapes, each with where it counts: for collisions on both sides (`WorldShapesMixin`), for what lines through the world hit (`World.rayTraceBlocks`: looks, projectiles, and the sight of mobs), and for the outline drawn (`BlockOutlineMixin`, `BlockOutline`, which draws the edges of a shape and not of the boxes it consists of). The particles of a block that is hit come from the bounds of its newer shape. An arrow that sticks in a block finds it again by the shape it hit (`ArrowMixin`). Vanilla's `getCollisionBoundingBox` and block bounds stay as they are, because both sides share them and some blocks set theirs only once. So path finding, and whether a block may be placed where an entity stands, keep 1.8.9's shapes.
- **Measured.** For 96 states of the blocks of all features about shapes and aiming, against the shapes 26.4.1 itself has for them (`version-gametest/shapes.txt`, from its own code): the space that collisions fill, what 32 by 32 lines from each of the six sides hit and on which side, on the client and on the server, and the edges of the outline. With the features on 1.8.9, everything is as without the mod.

### Ladder Shape (`ladder_shape`, server rule)

- **1.8.9** (`BlockLadder.setBlockBoundsBasedOnState`): 2/16 of a block thick. 1.7.10 does the same.
- **26.4.1** (`LadderBlock.SHAPES`), since 1.9: 3/16.

### Lily Pad Shape (`lily_pad_shape`, server rule)

- **1.8.9** (`BlockLilyPad`): the whole block wide and 0.25/16 high. 1.7.10 does the same.
- **26.4.1** (`LilyPadBlock.SHAPE`), since 1.9: 14/16 wide and 1.5/16 high.
- **Here.** Boats pass through lily pads and break them with either version, as 1.8.9's do. 26.4.1's boats collide with them, but also float higher; 1.8.9's would crash.
- **Measured.** The height of the feet of a player who stands on one: 0.25/16 and 1.5/16.

### Farmland Shape (`farmland_shape`, server rule)

- **1.8.9** (`BlockFarmland.getCollisionBoundingBox`): collides as a whole block, although it is drawn and aimed at 15/16 high. 1.7.10 does the same.
- **26.4.1** (`FarmlandBlock.SHAPE`), since 1.10: 15/16 high for everything.
- **Measured.** The height of the feet: 16/16 and 15/16.

### Pane and Bars Shape (`pane_shape`, server rule)

- **1.8.9** (`BlockPane.addCollisionBoxesToList`): along each axis, the half towards the one side a pane connects to, or the whole width if it connects to both sides or to nothing, 2/16 thick. So a pane that connects to nothing is a cross. It is aimed at as one box around that. 1.7.10 does the same.
- **26.4.1** (`CrossCollisionBlock`), since 1.9: a post 2/16 wide with an arm to each side it connects to.
- **Here.** The connections are 1.8.9's.

### End Portal Frame Shape (`end_portal_frame_shape`, server rule)

- **1.8.9** (`BlockEndPortalFrame.addCollisionBoxesToList`): the eye is 6/16 wide, and not part of what is aimed at. 1.7.10 does the same.
- **26.4.1** (`EndPortalFrameBlock.SHAPE_FULL`), since 1.13: 8/16 wide, for everything.

### Brewing Stand Shape (`brewing_stand_shape`, server rule)

- **1.8.9** (`BlockBrewingStand.addCollisionBoxesToList`): a rod 2/16 wide and 14/16 high on a base the whole block wide and 2/16 high, which alone is aimed at. 1.7.10 does the same.
- **26.4.1** (`BrewingStandBlock.SHAPE`), since 1.13: the base is 14/16 wide, and the rod is aimed at too.

### Cauldron Shape (`cauldron_shape`, server rule)

- **1.8.9** (`BlockCauldron.addCollisionBoxesToList`): a floor 5/16 high without legs and walls 2/16 thick; it is aimed at as the whole block. 1.7.10 does the same.
- **26.4.1** (`AbstractCauldronBlock.SHAPE`), since 1.13: a floor at 4/16 on four legs, for everything. A look into the opening meets the inner walls and the floor, but the top counts as the side that is hit (`getInteractionShape`).
- **Measured.** The height of the feet inside: 5/16 and 4/16.

### Hopper Shape (`hopper_shape`, server rule)

- **1.8.9** (`BlockHopper.addCollisionBoxesToList`): a base the whole block wide and 10/16 high with walls 2/16 thick on it; it is aimed at as the whole block. 1.7.10 does the same.
- **26.4.1** (`HopperBlock.makeShapes`), since 1.13: a bowl with its floor at 11/16 on a funnel 8/16 wide and a spout, for everything.
- **Measured.** The height of the feet inside: 10/16 and 11/16. An arrow shot down into the bowl stops 16/16 high with 1.8.9, whose whole block it hits, and 11/16 with 26.4.1.

### Anvil Shape (`anvil_shape`, server rule)

- **1.8.9** (`BlockAnvil.setBlockBoundsBasedOnState`): one box 12/16 wide. 1.7.10 does the same.
- **26.4.1** (`AnvilBlock.SHAPES`), since 1.13: a base 12/16 wide, a waist, and a top 10/16 wide.

### Carpets and Cakes (`carpet_shape`, server rule)

- **1.8.9**: carpets collide 1/16 high and cakes 8/16, as they look. 26.4.1 does the same.
- **1.7.10** (`CarpetBlock.getCollisionShape`, `CakeBlock.getCollisionShape`): a carpet collides without any height, a cake 7/16 high. Both are aimed at as they look.
- **Measured.** The height of the feet: 0 and 7/16 in 1.7.10, 1/16 and 8/16 in 1.8.9. Also beside a cake with bites taken.

### Boxes of Blocks (`block_boxes`, server rule)

- **1.8.9** (`Block.setBlockBounds`): all blocks of a type share one box, which code sets for a position and then reads ([MC-73302](https://bugs.mojang.com/browse/MC-73302)). The client's main thread, the server of a singleplayer world, and the threads that draw chunks do so at the same time, so a slab can have the height of another one for a moment, and players and mobs fall into it. Chests and anvils collide with the box set last for any of them, and so do blocks that a piston moves or that are about to be placed. 1.7.10 does the same, but its main thread draws the chunks.
- **26.4.1**, since 1.9 (15w38a): each state of a block has a shape of its own.
- **Here.** `BlockBoxes` gives every other thread than the client's main one a box of its own for each type. `BlockBoxTransformer` sends every use of the six fields there, also in other mods. Where 1.8.9 forgets to set the box, the mod sets it (`BlockBoxMixin`, `MovedBlockBoxMixin`, `PlacedBlockBoxMixin`). A dedicated server has no other thread that uses the boxes, so only the latter applies there. A moved block still collides with a single box, a pair of stairs with a whole block.
- **Measured.** A slab on the server while the client looks at another one, the other way around, and on a thread that draws chunks; a block of another mod that uses the fields; and the boxes of a chest, an anvil, a moved slab, and an anvil to be placed after another block of the type was aimed at.

### Free Trapdoors (`free_trapdoor`, server rule)

- **1.8.9** (`BlockTrapDoor`): only at the side of a solid block, and they fall without it. 1.7.10 does the same.
- **26.4.1** (`TrapDoorBlock.getStateForPlacement`, since 1.9): anywhere. On the floor or below a ceiling they open towards the player, and next to a redstone signal they are placed open.
- **Here.** `TrapdoorMixin`, on both sides, because 1.8.9's client checks the place itself before it tells the server.
- **Measured.** The state of trapdoors at a wall, once that is gone, on the floor, below a ceiling, and next to a redstone block, on both sides.

### Placing Without Support (`free_placing`, server rule)

- **1.8.9** (`BlockFenceGate`, `BlockPumpkin`, `BlockFlowerPot`, `ItemBed`): fence gates need a block of a solid material below them to be placed; pumpkins, jack o'lanterns, flower pots, and both halves of beds one with a solid top. Flower pots also fall when it goes. Beds and doors are only placed by clicking the top of a block (`ItemBed.onItemUse`, `ItemDoor.onItemUse`). 1.7.10 does the same.
- **26.4.1** (since 1.13): none of them need anything, and beds and doors (since 1.9) also go next to a block whose side is clicked. Doors still need a block below them.
- **Here.** `FreeFenceGateMixin`, `FreePumpkinMixin`, `FreeFlowerPotMixin`, `FreeBedMixin`, and `SidePlacingMixin`, on both sides, because 1.8.9's client checks the place itself before it tells the server.
- **Measured.** Which of them a player places at the side of a block with nothing below, on both sides, whether a bed and a door go to the ground next to a block, and whether a flower pot stays when the block below it goes.

### Attaching to Glass (`attaching`, server rule)

- **1.8.9** (`World.isSideSolid`, `World.doesBlockHaveSolidTopSurface`): opaque full blocks hold everything, and so do some faces of slabs, stairs, hoppers, and pistons that the game (and Forge) lists. Torches also stand on fences, walls, and glass, and redstone wire lies on glowstone. 1.7.10 does the same.
- **26.4.1** (`BlockState.isFaceSturdy`, since 1.13): the shape of the block decides. Torches at walls, levers, buttons, ladders, redstone wire, tripwire hooks, and doors need the whole face; standing torches only its middle; rails, repeaters, and comparators its rim, as a hopper or cauldron has it; pressure plates the middle or the rim. Leaves hold nothing.
- **Here.** `Supports` looks at the boxes that entities bump into, one pixel at a time, with 26.4.1's exceptions (farmland, soul sand, eight layers of snow, leaves), and the `Attached…Mixin`s ask it on both sides. Blocks of other mods also hold what they say they hold. Wire that climbs a slab or stairs is drawn as connected, which 1.8.9 leaves out.
- **Measured.** The faces of 56 block states compared with the ones of 26.4.1, what a player attaches to a block of glass on both sides and what is left of it when the glass goes, and how wire next to a slab looks.

### Chests Side by Side (`chest_pairs`, server rule)

- **1.8.9** (`BlockChest`): two chests of a kind next to each other are always a large one, so no third one can be put next to them. 1.7.10 does the same.
- **26.4.1** (`ChestBlock.getStateForPlacement`, since 1.13): a chest has a type, single, left, or right. One that a player puts next to a single one that looks the same way goes together with it. One put there while sneaking stays single, unless the click was at the side of a single chest, which it then joins.
- **Here.** 1.8.9's chests have no state for that, so `ChestPairs` keeps the direction of the other half in the block entity (`VersionPartner` in the world's files) and tells clients with the mod (`version:chests`). Chests about which nothing is saved, such as those that commands and the world's generation make, go together as in 1.8.9 once they are looked at. The order of the slots stays 1.8.9's. Players without the mod see chests next to each other as large ones. With 1.8.9 again, all of them go together, and nothing is lost.
- **Measured.** Chests put next to each other with and without sneaking, in front of each other, at the side of another one, and next to a large one; what is left when a half is broken, and that three in a row stay as they are when the world is loaded again. All on both sides.

### Waterlogged Blocks (`waterlogging`, server rule)

- **1.8.9**: a block is water or something else. What a player puts into water takes its place, and flowing water washes rails away. 1.7.10 does the same.
- **26.4.1** (`SimpleWaterloggedBlock`, `FlowingFluid`, `BucketItem`, since 1.13): single slabs, stairs, fences, walls, panes and bars, ladders, trapdoors, signs, all chests, rails, leaves, and barriers can have a source of water in them, but nothing that flows. One that a player puts into a source keeps it, and a bucket pours it in or takes it out; only sneaking players pour it next to the block. The water flows out where the shapes of the two blocks leave something of their common side open, and it stays when the block is broken. Pistons take it away. Such a block does not burn, and explosions do not break it.
- **Here.** 1.8.9's states have no room for the property, so `WateredChunk` keeps the places of a chunk (`VersionWater` and `VersionFlowingWater` in the world's files), and clients with the mod are told (`version:water`). `Waterlogging.fluidAt` answers those who look for water: what entities and the camera are in, sponges, farmland, sugar cane, lily pads, bottles, lava, bubbles, boats, and this mod's own movement. `WaterFlow` and `WaterTicks` let the water flow out with 1.8.9's rules for a source, and `WaterFlowMixin` lets other water flow on next to it. The chunk draws it into the layer of other water.
- **Differences.** Water in blocks does not take light away, and mobs do not plan their way around it. Players without the mod see the blocks dry, so their own movement in them is that of dry blocks. With 1.8.9 again, the places are kept, but there is no water in them. Blocks with water on newer servers through ViaForge look dry, as without the mod.
- **Measured.** Which of 21 kinds of blocks keep the water of a source; between which of 51 pairs of blocks water passes, compared with `FlowingFluid.canPassThroughWall`; how far the water of a slab, stairs, a chest, and a fence flows, and that it dries up; new sources between two in slabs; buckets, bottles, and dispensers; a player, a falling pig, and a boat in it; the blocks around it, fire, and an explosion; what is left of it; which sides of it the chunk draws; and that it is saved.

### Light in Water (`water_light`, server rule)

- **1.8.9**: water and ice have a light opacity of 3 (`Block.registerBlocks`, `Block.getLightOpacity`), so light loses 3 levels in each block of them, both from the sky (`Chunk.generateSkylightMap`) and from block to block (`World.getRawLight`). 1.7.10 does the same.
- **26.4.1** (`BlockBehaviour.getLightDampening`, since 1.13): 1 level.
- **Here.** `LightOpacityMixin` and `LitChunkMixin` change the number where light is worked out. Grass still dies under water, for which 1.8.9 asks for the same number, and ice still melts from the same light around it (`MeltingIceMixin`).
- Light is saved with chunks, so each chunk notes which version its light is of. `Relighting` works out the others again, the nearest ones first and for at most 10 milliseconds in each tick, once the two chunks around them are loaded, and the server sends them again. A client does so by itself where it follows another version than the server.
- **Measured.** The light from the sky at depths of 1, 2, and 5 in a tank of water, and the light of glowstone behind ice, on both sides: for water placed with each version, after a change of the version, and after a world was saved with one version and loaded with the other.

### Bubble Columns (`bubble_columns`, server rule)

- **1.8.9**: water is water, whatever is below it.
- **26.4.1** (`BubbleColumnBlock`, since 1.13): still water above soul sand turns into bubble columns, block by block up to the surface, and so does water above magma blocks, where they go down. In each tick, every block of a column that an entity is in changes its vertical speed: by 0.06 up to 0.7, or by -0.03 down to -0.3 (`Entity.onInsideBubbleColumn`). The block at the top, with nothing above it, does so by 0.1 up to 1.8, or by -0.03 down to -0.9, and splashes (`onAboveBubbleColumn`). Projectiles get the same without a limit; arrows in the ground, flying players, and spectators get nothing. Nobody drowns with their eyes in a column. A boat at the top rocks for 60 ticks; then it goes up at 0.6, or it goes down by 0.7 and loses its passengers.
- **Here.** There is no new block. `BubbleColumns` looks down from the water that something is in: a column is there if only still water is between it and soul sand. Worlds stay as they are, and columns are there at once instead of 20 ticks later. Soul sand below a slab with water in it, or flowing water, has none, as in 26.4.1. Each side moves what it moves anyway: a client its own player and the boat that they row, the server mobs and other boats, and both sides items, arrows, and the like. This comes after the tick of an entity, as 26.4.1 does it after moving. The bubbles, their sounds, and the sound of getting into a column are the client's (`ColumnAmbience`).
- **With [version-extra](https://github.com/urntt/version-extra)**, the water above its magma blocks pulls down.
- **Measured.** The speed of a player, a pig, an item, an arrow, and an ender pearl in, at the top of, and next to a column, tick by tick; that a player gets up to the surface and is thrown out of it, and that flying players stay; the air under water; how long a boat rocks, how high it is thrown with and without a player in it, and that it sinks without its passengers above a block that pulls; that a column ends at flowing water and at blocks with water in them; and the bubbles and sounds.

### Aiming at Crops (`crop_outline`, client feel)

- **1.8.9** (`BlockCrops`, `BlockNetherWart`, `BlockStem`): crops are aimed at in the lowest 4/16 of the block at any age, stems in a box 4/16 wide that grows with them. 1.7.10 does the same.
- **26.4.1** (`SHAPES` of each), since 1.9: wheat 2/16 to a whole block high by its age, carrots and potatoes 2/16 to 9/16, nether wart 5/16 to 14/16; stems 2/16 wide, and next to a fruit 10/16 high and reaching it.
- **Here.** This and the next three features only change what the look of a player meets (`Aim`), on both sides, since the server looks again for buckets, bottles, spawn eggs, lily pads, and boats. 1.8.9 uses the same lines for projectiles and for the sight of mobs, which keep its shapes.
- **Measured.** Looking at a point 10/16 up fully grown wheat: the crosshair is on what is behind it with 1.8.9, and on the wheat with 26.4.1, for the server too. A mob sees through it with both.

### Aiming at Fences and Walls (`fence_outline`, client feel)

- **1.8.9** (`BlockFence`, `BlockWall`): one box around the post and every side it connects to, so the corners between two connections count. 1.7.10 does the same.
- **26.4.1** (`CrossCollisionBlock`, `WallBlock.shapes`), since 1.13: the post and the arms on their own.
- **Here.** The arms of walls are 13/16 high, as 1.8.9 draws them; 26.4.1's walls are drawn and aimed at 14/16 high. Walls that rise higher below other blocks do not exist in 1.8.9.

### Aiming at Redstone Wire (`wire_outline`, client feel)

- **1.8.9** (`BlockRedstoneWire`): the whole floor of the block, 1/16 high. 1.7.10 does the same.
- **26.4.1** (`RedstoneWireBlock.makeShapes`), since 1.13: from 3/16 to 13/16, and to the sides it connects to, also up the blocks it climbs.
- **Here.** 1.8.9 draws wire that connects to one side through to the other side, so it is aimed at there too, as 26.4.1's wire connects to both sides then.

### Aiming at Small Blocks (`small_outline`, client feel)

- **1.8.9**: flowers are aimed at in the middle of the block, although they are drawn up to a quarter of a block beside it; mushrooms, saplings, grass, ferns, dead bushes, torches, levers, tripwire hooks, and tripwire in boxes that are mostly bigger than they look; rails on slopes 10/16 high; and vines on more than one side as the whole block. 1.7.10 does the same.
- **26.4.1** (the shapes of each block), since 1.13: flowers where they are drawn, and all of them closer to how they look; rails on slopes 8/16 high.
- **Measured.** The middle of a poppy's outline is where the poppy is drawn, at four places.

### Aiming With Full Buckets (`bucket_aim`, server rule)

- **1.8.9** (`ItemBucket.onItemRightClick`, `World.rayTraceBlocks`): a full bucket looks for its block again and ignores blocks without a collision box, so water ends up behind grass and flowers. 1.7.10 does the same.
- **26.4.1** (`BucketItem.use`, `Item.getPlayerPOVHitResult`, since 1.13): it finds what the crosshair is on, and the water goes next to the side that was hit, or on top.
- **Here.** `ItemAimMixin`, on both sides, since the client predicts it. Empty buckets find grass in both versions.
- **Measured.** Where the water is after using a bucket on grass with solid ground behind it, on the server and the client: behind it in 1.8.9, before it in 26.4.1.

### Outline of Stairs (`stair_outline`, display)

- **1.8.9** (`RenderGlobal.drawSelectionBox`): the outline goes around the whole block, although looks and collisions meet the steps. 1.7.10 does the same.
- **26.4.1** (`StairBlock.getShape`): around the steps, also at corners.

### Mining While Using Items (`mining_while_using`, client feel)

- **1.8.9** (`Minecraft.sendClickBlockToController`, `rightClickMouse`): mining stops while an item is in use, and no item can be used while a block is being broken. 26.4.1 does the same.
- **1.7.10** (`Minecraft.handleMouseDown`, `doUse`): both go on at the same time, and the arm swings. Clicks do not attack while an item is in use in any version.
- **Measured.** Blocking with a sword and then mining, and mining and then blocking.

### Spawner Mob (`spawner_mob`, display)

- **1.8.9** (`TileEntityMobSpawnerRenderer.renderMob`): the mob turns around a point 0.4 above the spawner's bottom, tilted by 30 degrees, moved 0.4 down along its tilted axis, and scaled by 0.4375, whatever its size. 1.7.10 does the same.
- **26.4.1** (`SpawnerRenderer.submitEntityInSpawner`): it turns around the same point, is moved 0.2 down and then tilted, and scaled by 0.53125 divided by its largest size when that is over a block: 0.272 for a zombie.
- **Here.** Minecarts with spawners keep 1.8.9's; 26.4.1 draws no mob in them.
- **Measured.** The matrices a zombie and a pig are drawn with, against those of 26.4.1's own code.

### Beacon Beam (`beacon_beam`, display)

- **1.8.9** (`TileEntityBeaconRenderer`): the inner beam turns by 0.0375 radians (2.149 degrees) per tick; the glow around it is 0.6 wide; both keep their width at any distance and end at the top of the world. 1.7.10 does the same.
- **26.4.1** (`BeaconRenderer`): it turns by 2.25 degrees per tick; the glow is 0.5 wide; both widen by the distance over 96 blocks; and the last segment is 2048 blocks high. The texture is not stretched while the beam appears.
- **Here.** 26.4.1 also draws the beam as far as the render distance, 1.8.9 within 256 blocks, which stays.
- **Measured.** Every side of a beam of two colors nearby and of one 240 blocks away, against those of 26.4.1's own code.

### End Portal Surface (`end_portal`, display)

- **1.8.9** (`TileEntityEndPortalRenderer`): sixteen layers on the top only, whose texture moves with the camera as if they lay far below. 1.7.10 does the same.
- **26.4.1** (`TheEndPortalRenderer`, `rendertype_end_portal.fsh`): a shader adds up the end's sky and 15 layers of the portal's texture, each placed on the screen and scrolled with the time of day, on the top, 0.75 up, and on the bottom, 0.375 up.
- **Here.** `EndPortalSurface` draws the layers one after another and adds them to the picture, with the same colors and places. Fog covers their sum, as in the shader.
- **Measured.** The color of each of 128 by 128 pixels at three times, from above and from below, against the shader's calculation.

### Attack Sounds (`attack_sounds`, display)

- **1.8.9**: hitting makes no sound of its own, only the target does. 1.7.10 does the same.
- **26.4.1** (`Player.attack`, `Player.attackVisualEffects`): the server plays, where the player is and at full volume, the knockback sound for a sprinting player, and then the sound of a sweeping, critical, or strong hit, or of one without damage. A weak hit, one before the attack cooldown is over, cannot happen here yet.
- **Here.** A server with the mod tells the clients near a hit what it was (`AttackPayload`), and each plays the sounds if it wants them (`AttackEffects`), so the hits of others are heard too. A server without the mod says nothing, and the client works out the player's own hits right before it runs them itself (`PlayerAttackSoundMixin`). It then takes a target that was hurt within the last 10 ticks for one that takes no damage; the server lets a harder hit through, which the client cannot know.
- **Measured.** The sounds of a first hit and of one right after it: standing, sprinting, falling, with a sword, and with Sweeping. The player's own hit is heard once in singleplayer, and on a server without the mod.

### Armor Sounds (`armor_sounds`, display)

- **1.8.9**: putting on armor makes no sound. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.onEquipItem`): the server plays a sound of the armor's material when a slot gets another item, except for spectators and silent entities and in an entity's first tick. Pumpkins and heads have the generic sound.
- **Here.** The client notices the change (`ArmorSounds`), so it works on every server: for the player by comparing their armor in each tick, starting when the server has sent their inventory, and for others when the server tells about their equipment, except within 5 ticks after the entity appeared. A piece that only got more damaged is still the same piece. Armor of a mod's own material has the generic sound, unless the mod names another one (`OtherEquipment`).
- **Measured.** The sound of each material, of a pumpkin, and of a head; of a piece that is worn out, repaired, enchanted, taken off, and in a slot where it does not belong; nothing after a respawn; and a zombie's armor when it appears, when it changes, and while the zombie is silent.

### Sounds (`sounds`, display)

- **1.8.9**: one sound for many things. `random.chestopen` is every chest, `random.door_open` every door, trapdoor, and fence gate, `random.click` buttons, plates, and levers, `mob.zombie.say` zombie villagers, too, and note blocks know five instruments.
- **26.4.1**: the events were split and renamed (1.9), and many got other recordings, volumes, or pitches: rain, caves, pistons, wooden buttons and plates, chests, doors, anvils, grass, gravel, sand, wooden steps, hoes, cats, chickens, horses, guardians, swimming, thorns, and throwing fishing rods and eyes of ender. Young chickens, pigs, wolves, cats, and horses have sounds of their own. A note block plays another ten instruments on wool, gold, iron, clay, soul sand, glowstone, emerald, hay, packed ice, and pumpkins. Most other sounds are the same recordings under new names, so they are not here.
- **Here.** `SoundReplacements` lets the game go on with 1.8.9's sound, by which other mods, `/playsound`, and the subtitles know it, but takes the newer file, its volume, and its range (`WorldSounds`). The block at the place of the sound or the nearest mob of that kind, within two blocks, tells which one it is. 1.8.9 plays some sounds that it does not have, such as a slime's attack; they are heard now, too. Mobs whose hurt and death sounds share one event cannot be told apart. If a resource pack of the player changes the file that 1.8.9 would play, it stays.
- **Not covered.** What is silent in 1.8.9, such as filling a bucket: see [More Sounds](#more-sounds-more_sounds-display).
- **Measured.** Which file plays, with its volume and pitch, for each of the rules, with the mob or the block there and without; that a sound of 1.8.9 plays while a newer file is missing, and that the resource pack's sound stays.

### Block Sounds (`block_sounds`, display)

- **1.8.9**: `Block.stepSound` has one sound for breaking, one for steps, hits, and falls, and one for placing, for each of about ten materials.
- **26.4.1** (`SoundType`): the same five moments, with more materials. Those that 1.8.9's blocks got are for netherrack, soul sand, nether bricks, nether wart, quartz ore, ice, packed ice, cobwebs, sponges, vines, crops, lily pads, iron, and spawners. The slab of nether bricks and wet sponges have them, too. Placing crops, lily pads, and nether wart is silent in 1.8.9: see [More Sounds](#more-sounds-more_sounds-display).
- **Here.** `BlockSounds` takes the newer file for 1.8.9's sound, as [Sounds](#sounds-sounds-display) does. The game plays a step's sound at 0.5 times the pitch for a hit and at 0.75 times for a fall, and that of placing at 0.8 times, which tells them apart. The sound of a block that another player places comes before the block, so it waits for a tick.
- **Measured.** The files for breaking, placing, hitting, falling on, and walking on each of the blocks, with their volume and pitch; a block that another player places; and that stone slabs and dry sponges keep apart from the others.

### More Sounds (`more_sounds`, display)

- **1.8.9**: much happens silently. Only blocks that an `ItemBlock` places have a sound then, `EntityArmorStand` makes itself silent, and squids, witches, and snow golems have no sounds at all.
- **26.4.1**: 51 events for it, added from 1.9 to 1.21:
  - Buckets and bottles that are filled and emptied, also by dispensers and at cauldrons; cows and mooshrooms that are milked.
  - Doors, signs, banners, heads, beds, redstone, and cocoa beans that are placed, with the sound of their block at half the volume above 1 and at 0.8 times the pitch; seeds, nether wart, and lily pads, with their own.
  - Bone meal, dye on sheep and collars, empty maps, fishing lines that come back, ender pearls that take their thrower along, and eyes of ender that fall or shatter.
  - Enchanting, brewing, furnaces (every tenth time that they show a flame), and beacons: turning on and off, choosing a power, and a hum every 80 ticks that is only heard for 7 blocks.
  - An eye in the frame of an end portal. When the portal opens, every player on the server hears it from two blocks away in its direction, unless the game rule `globalSoundEvents` is off (`LevelEventHandler`).
  - Item frames, paintings, armor stands, and leads that are placed, used, and taken off; a lead that tears.
  - Squids, witches, and snow golems: what they say, and when they are hurt and die. Snow golems say nothing in 26.4.1, either. Witches that drink and throw.
  - The player's head, when it gets under water and out of it.
- **Here.** The mixins in `mixin/sound` call `MoreSounds`, which tells clients with the mod within 16 blocks (`SoundPayload`), and each client decides whether to play it (`AddedSounds`). As in 26.4.1, the client plays at once what its own player does with an item, and the server leaves that player out. Without the mod on the server, the client plays what it notices by itself: what its own player does with items, frames, paintings, and leads, beacons, and when mobs are hurt, die, and say something; it does not hear what others do with items, what happens in cauldrons, enchanting tables, brewing stands, and dispensers, nor beds, armor stands, leads at fences, villagers, and witches that drink and throw. Bone meal, furnaces, and diving need no server. Until the newer files are there, similar sounds of 1.8.9 play.
- **Not covered.** The ambience under water and in the Nether, which goes on all the time, and blocks that 1.8.9 does not let players use in that way.
- **Measured.** Each of the sounds with its volume, pitch, and place, once from the player's own click and once from another player's, and silence with 1.8.9's version; that failed tries, silent mobs, and hits that do nothing make none; that it ends 16 blocks away; how far the hum of a beacon is heard; which sound plays without the files; and what is left on a server without the mod.

### Background Music (`music`, display)

- **1.8.9** (`MusicTicker`): seven kinds of music by the dimension, the game mode, and the dragon. A song ends when another kind is due. The breaks are 10 to 20 minutes in survival mode, but only 1 to 3 in creative mode and in the Nether. A paused game pauses its sounds, and so the music.
- **26.4.1** (`MusicManager`, `BackgroundMusic`): 59 songs for what 1.8.9's worlds have. Biomes choose the music, and oceans and rivers have some for under water (1.13, 1.18). The breaks are 10 to 20 minutes everywhere but in menus and the End. Only the menu, the credits, the End, and the dragon end a song that plays; others wait for its end. Music goes on while the game is paused (1.21.6).
- **Here.** `NewerMusic` does the same and keeps `MusicTicker` quiet. The game takes a song for 1.8.9's music of that kind (`SongSound`), so the volume slider and other mods know it. The songs have 213 MB, so the mod gets each one when its turn comes, from the player's own copy of 26.4.1 or from Mojang's server; that takes the time of the download. If that fails, it is another song of the kind that is there, or else one of 1.8.9's. Nothing is downloaded while the music is turned down to nothing. If the player's resource pack has songs of its own for 1.8.9, they play at the newer times. The wither's boss bar in the End counts as the dragon's, as in 1.8.9. The engine begins a song in its own thread. If that takes longer than a tick, 1.8.9 takes the song for over and later plays another one at the same time. `PlayingSongs` keeps that from happening to the newer music and to 1.8.9's, whose name [Music Toast](#options) could not show otherwise.
- **Measured.** The kind of music in the menu, in each biome with its own, under water, in creative mode, in the Nether, in the End, and with a dragon; the breaks; what ends a song; that a song plays from its file and goes on while the game is paused; what plays without the file and without the permission to download it; and that a song which the engine has yet to begin is not taken for over, in both versions.

## Animations

The Forge mod converts every place, whether of a held or a flying item, into 1.8.9's frames. The numbers of 26.4.1 and 1.7.10 were compared with 1.8.9's by calculating the matrices of all three, and the game tests compare what OpenGL gets with a table of them.

### Held Items in First Person (`first_person_items`, display)

- **1.8.9** (`ItemRenderer.renderItemInFirstPerson`, `ItemCameraTransforms`): fishing rods and carrots on a stick have the place of other flat items, turned around; trapdoors and daylight detectors are raised by 5/16, carpets by 5.25/16; fence gates are turned by 90 degrees; other blocks have no transform, so furnaces, dispensers, pumpkins, and chests show a side. The models of pressure plates have their middle in that of the block's space.
- **26.4.1** (`ItemTransform.apply`): fishing rods are held 0.1 blocks lower and 0.07 further in, fence gates are not turned, blocks with a front face the player, and trapdoors, daylight detectors, and pressure plates are raised by 4.2/16.
- **1.7.10** (`ItemInHandRenderer.render`): its code placed every flat item a little further left, lower, and at another angle: a sword's handle is 0.15 blocks away. Blocks were turned by 90 degrees, except fences, anvils, cacti, beacons, and dragon eggs, so blocks with a front showed their backs, and carpets, daylight detectors, trapdoors, and pressure plates lay at the bottom or in the middle of their space. A drawn bow was stretched along its own depth instead of the arm's.
- **Here.** `HeldItems` replaces a transform only where a model still has vanilla's, so resource packs keep their own. Forge gives flat items models that place themselves (`IPerspectiveAwareModel`), which `ModelPlace` asks. Skulls and banners, which code draws, keep 1.8.9's places, and the models stay 1.8.9's: its pressure plates are thicker in the hand than those of 26.4.1.
- **Measured.** The place of 36 items, and of a drawn bow, against matrices calculated from the code of each version.

### Held Items in Third Person (`third_person_items`, display)

- **1.8.9** (`LayerHeldItem`): the models' third-person transforms, after the arm. Flat items show their front towards the hand. An arm that blocks with a sword is raised by 54 degrees and turned in by 30, whatever the head does. Slim arms hold items one pixel further out.
- **26.4.1** (`ItemInHandLayer`, `HumanoidModel.poseBlockingArm`): flat items are turned around, bows are smaller (0.9), and fishing rods, blaze rods, fences, fence gates, anvils, buttons, chests, and thin blocks sit differently. A blocking arm follows the head, up to 80 degrees up, 25 down, and 30 to the sides. Slim arms hold items half a pixel further out.
- **1.7.10** (`PlayerRenderer.renderMore`): the code placed blocks, tools, bows, and other items, each in its own way. A fishing rod whose bobber is out was a stick. A blocking arm was not turned in; the sword was turned instead.
- **Measured.** The place of the same items, of a blocking sword, and of what a fishing player holds; the turns of a blocking arm while the head looks ahead, a little, and far to the side.

### Sneaking Held Item (`sneak_held_item`, display)

- **1.8.9** (`LayerHeldItem`): the model of a sneaking player is drawn 0.2 lower, which the item does not follow; it moves 0.203125 along the arm instead.
- **26.4.1** (`HumanoidModel.setupAnim`): the arm itself moves down, and the item with it. 1.7.10's stayed in the hand, too.
- **Measured.** Where a sneaking player's stone block is, from the arm.

### Sneaking Bodies (`own_sneak_offset`, display)

- **1.8.9** (`RenderPlayer.doRender`): sneaking players are drawn 0.125 lower, except the client's own player.
- **26.4.1** (`AvatarRenderer.getRenderOffset`): the own player, too.
- **1.7.10** (`PlayerRenderer.render`): as 1.8.9, but the model did not move down by 0.2 (0.1875 at the size of players) when it bent over, so everyone is that much higher.
- **Measured.** How high the own and another player are drawn, standing and sneaking.

### Hand Dip on Use (`use_dip`, display)

- **1.8.9** (`Minecraft.rightClickMouse`, `PlayerControllerMP.sendUseItem`): using an item in the air lowers the hand if the use changed the stack or its count, so not for blocking, eating, drawing a bow, or casting a rod.
- **26.4.1** (`Minecraft.startUseItem`, `LocalPlayer.itemUsed`): every use that succeeds does.
- **Here.** 1.8.9 does not say whether a use succeeded. `ItemUses` takes it for successful if it changed the item, started a use that takes time, or was counted in the statistics, and looks at eyes of ender, spawn eggs, buckets, and fishing rods one by one.
- **Measured.** What the hand does after 19 uses, with each of both features, for example a snowball, blocking, food while hungry and while full, and an emptied bucket in survival and in creative mode.

### Swing on Use (`use_swing`, display)

- **1.8.9**: the arm swings after a click on a block that did something, after casting a rod, and after lighting a creeper.
- **26.4.1** (`InteractionResult.Success`): it swings after most uses, also in the air and on entities, but not when a use that takes time starts.
- **Here.** The swing is only drawn on the player's own screen. The server is not told, because it would show others a swing that 1.8.9 does not have. Shearing, mounting a saddled pig, and telling a pet to sit are only known to 1.8.9's server, so the client looks whether they are possible. A carrot on a stick does not swing.
- **Measured.** The same uses, and 11 entities, for example milking a cow, shearing a shorn sheep, and touching the wolf of someone else.

### Swing on Drop (`drop_swing`, display)

- **1.8.9**: dropping an item does not swing the arm.
- **26.4.1** (`MultiPlayerGameMode.dropItem`, `LivingEntity.drop`): it does, with the drop key and out of a screen. As above, only the player themselves sees it here.
- **Measured.** Both, and the drop key with an empty hand.

### Hand on Item Changes (`held_count`, display)

- **1.8.9** (`ItemRenderer.updateEquippedItem`): the hand goes down and up when the count, the damage, or the NBT of the held item changes. 26.4.1 does the same, except for the damage.
- **1.7.10** (`ItemInHandRenderer.tick`): only for another item or another damage value.
- **Measured.** The lowest height of the hand after the count and the name change.

### Hand on Wear (`held_wear`, display)

- **1.8.9**: the hand also goes down and up when only the damage changes. The client wears a tool down by itself, so this shows when the server disagrees, which Unbreaking decides at random on each side.
- **26.4.1** (`ItemStack.matchesIgnoringComponents`): changes of the damage are ignored.
- **Measured.** The lowest height of the hand after the damage changes.

### Fishing Line (`rod_line`, display)

- **1.8.9** (`RenderFish.doRender`): in first person, the line starts at (-0.36, 0.03, 0.35) from the eyes, turned with the head and swung with the arm. In third person it starts 0.35 to the side, 0.45 below the eyes, and 0.8 ahead, 0.1875 lower while sneaking.
- **26.4.1** (`FishingHookRenderer.getPlayerHandPos`): in first person, it starts at a point of the screen, whatever the field of view, which lies at the tip of the rod. In third person as 1.8.9.
- **1.7.10** (`FishingBobberRenderer.render`): (-0.5, 0.03, 0.8) in first person; in third person 0.85 ahead, and not lower while sneaking.
- **Measured.** The start of the line in both views, for two directions, standing and sneaking.

### Hurt Tint (`hurt_tint`, display)

- **1.8.9** (`RendererLivingEntity.setBrightness`): hurt and dying mobs and players turn 30% red. 26.4.1 does the same.
- **1.7.10** (`LivingEntityRenderer.render`): 40%.
- **Measured.** The color that a hurt cow is mixed with.

### Enchantment Glint (`glint`, display)

- **1.8.9** (`RenderItem.renderEffect`): two layers of upright stripes, turned by -50 and 10 degrees, which move by a texture in 3 and in 4.9 seconds. Armor has two more at a third of the size (`LayerArmorBase.renderGlint`).
- **26.4.1** (`TextureTransform.setupGlintTexturing`): one texture of crossed stripes, turned by 10 degrees, which moves by one texture in 27.5 seconds sideways and in 7.5 seconds upwards, at three quarters of its brightness, on items as on armor.
- **1.7.10** (`ItemInHandRenderer.render`, `ItemRenderer.renderGuiItem`): 1.8.9's layers, but twice as wide and only 0.76 as bright on held items; in screens a pixel of the item is a pixel of the stripes, sheared instead of turned, and brighter. Its blocks had no glint in the hand, which is left out here, and its armor was as in 1.8.9.
- **Here.** `Glint` uses 26.4.1's texture, see [Newer sounds and textures](#newer-sounds-and-textures), and stripes that the mod draws until it has it. In 26.4.1 the pattern lies on the texture atlas, so its size on an item depends on the size of the atlas; the mod uses that of the plain game. Its speed and strength are [options](#options).
- **Measured.** How much of the texture lies on a sword, a block, and armor, where it moves over time, and the color it is drawn with.

### Potion Glint (`potion_glint`, display)

- **1.8.9** (`ItemPotion.hasEffect`): potions with an effect glint. 1.7.10 does the same.
- **26.4.1** (since 1.19.4): only enchanted ones do, as other items.
- **Measured.** Whether water, a potion, and an enchanted potion glint.

### Potion Colors (`potion_colors`, display)

- **1.8.9** (`Potion.getLiquidColor`, `PotionHelper.calcPotionLiquidColor`): each effect has a color, and a potion, and the particles around whoever has several effects, have the average, in which each effect counts once per level. 1.7.10 does the same.
- **26.4.1** (`MobEffects`, `PotionContents.getColorOptional`, since 1.19.4): 12 of the 23 effects have another color, such as cyan instead of gray blue for Speed.
- **Here.** Servers only tell the color that they have mixed. `PotionColors` recognizes which effect with up to 5 levels, or which two with up to 2, it was mixed from, and draws the newer mix. Other colors stay as they are. Whether particles show the mix at all is Particles of Several Effects.
- **Measured.** The colors of potions and of the particles around a player with one and two effects.

### Particles of Several Effects (`effect_particles`, display)

- **1.8.9** (`EntityLivingBase.updatePotionEffects`): the server tells everyone the mix of the effects' colors, which all particles have. One appears in half of the ticks, a fifth of that if all effects come from beacons, and 1 of 15 for the invisible. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.tickEffects`, since 1.20.5): the server tells which effects show, and each particle has the color of one of them. One appears in a quarter of the ticks.
- **Here.** `EffectsPayload` tells clients with the mod which effects someone shows. Without it, the client knows its own effects, which vanilla servers do tell, and recognizes a mix of two like Potion Colors does; other mixes stay as they are. With 26.4.1's Potion Colors, the particles have the newer colors.
- **Measured.** The colors and the number of particles in 1000 ticks, around the player and around a cow with one, two, and three effects, with and without the server's help.

### Block and Item Textures (`block_item_textures`, display)

- **1.8.9**: its own textures. 1.7.10 has nearly the same ones.
- **26.4.1**: most textures were drawn anew for 1.14, and some later.
- **Here.** Every texture of a block, an item, a chest, a sign, a minecart, an armor stand, the enchanting table's book, and worn armor whose picture differs between the two releases. All have the same size, and 1.8.9's models take the same parts of them. `features.json` pairs their names (`replaces`), and `NewerTexturePack` hands them out under 1.8.9's. `RebuiltTextures` puts together those that 26.4.1 arranges differently: ender chests (the box lies upside down and backwards in the older texture), signs, beds, redstone dust, water (its texture is gray since 1.13), and clocks and compasses (a texture for each position of the hands). Spawn eggs get a model each, because 1.8.9 has one for all.
- **Different.** Beds and banners stay flat as items, and command blocks have the back of 26.4.1's on all sides, because 1.8.9 has no other models for them. Water has the color of most of 26.4.1's biomes, times that of 1.8.9's biome. Mobs and screens have [features of their own](#mob-textures-mob_textures-display), and the newer boat comes with [Boats](#boats-boats-server-rule). Paintings, particles, the sun, the moon, the sky, and the patterns of banners look the same in both releases, pixel by pixel.
- **Switching.** The game takes its textures up when it loads its resources, so `NewerTextures` makes it do so again (`Minecraft.refreshResources`) once the wanted textures differ from those in use, but not while a screen of a mod is open.
- **Measured.** Each texture that the game finds, and the pixels on its texture atlas, against the files; those of 1.8.9 after switching back; the eggs' models; the frames of clocks and compasses; and which of the mod's and a resource pack's textures wins. Unit tests check the place of each pixel of the rebuilt ones.

### Mob Textures (`mob_textures`, display)

- **1.8.9**: its own textures. 1.7.10 has nearly the same ones.
- **26.4.1**: most were drawn anew for 1.14, and some later.
- **Here.** As [Block and Item Textures](#block-and-item-textures-block_item_textures-display), for every mob whose model still takes the same parts of its texture, the end crystal, arrows, and the skins Steve and Alex of players without one of their own. Four are put together: cows have no muzzle in 1.8.9, so its front is painted on their flat face; magma cubes have their slices in other places; villagers wear the clothes of the plains and of their trade in layers, which 1.8.9 needs in one picture, with the hat painted on the head; and zombie villagers have the body of a zombie, which is less deep than a villager's. 1.8.9 only tells the client which of five kinds a villager is, so it gets the trade that 26.4.1 makes of such a villager if it does not know more: farmer, librarian, cleric, armorer, or butcher.
- **Different.** Horses, rabbits, bats, and zombie pigmen keep 1.8.9's textures, because the newer ones belong to models of a different shape. Creepers, endermen, silverfish, endermites, and the ender dragon look the same in both releases. Players without a skin of their own are Steve or Alex as in 1.8.9 and not one of nine.
- **Measured.** As the blocks and items: what the game finds under each name, each feature on its own and all together, and the place of each pixel of those put together.

### Swing While Using Items (`swing_while_using`, display)

- **1.8.9** (`ItemRenderer.renderItemInFirstPerson`): the swing does not show while an item is in use. 26.4.1 does the same.
- **1.7.10** (`ItemInHandRenderer.renderHand`): the item is turned with the swing in its pose, the look of block-hitting. Clicks do not swing the arm while an item is in use in any version; what does is mining, see Mining While Using Items.
- **Measured.** The place of a sword, a bow, and an apple in use, with and without a swing.

### Item Pickup (`pickup_anim`, display)

- **1.8.9** (`EntityPickupFX`): the item flies to half a block above the feet.
- **26.4.1** (`ItemPickupParticle.updatePosition`): to halfway up to the eyes.
- **1.7.10** (`EntityPickupParticle`): to half a block below the position, which was at the feet, but for the own player at the eyes.
- **Measured.** Where an item ends that the player, another player, and a cow pick up: 0.81, 0.81, and 0.65 in 26.4.1, 1.12, -0.5, and -0.5 in 1.7.10.

### Thrown Items (`thrown_items`, display)

- **1.8.9** (`RenderSnowball`): the middle of the item is where the entity is, and its back faces the camera, so the picture is mirrored.
- **26.4.1** (`ThrownItemRenderer`): the item is 1/8 higher, and its front faces the camera. 1.7.10 does the same, with a sprite.
- **Here.** Seen from the front in third person, 1.8.9 tilts thrown items the wrong way (`RenderManager.playerViewX`), and that stays.
- **Measured.** The place of a snowball.

### Fireballs (`fireballs`, display)

- **1.8.9** (`RenderFireball`): a sprite without depth, 2 blocks wide, those of blazes 0.5, whose light comes from the camera's top. 1.7.10 does the same.
- **26.4.1** (`ThrownItemRenderer`): the item's model, three quarters as wide, lit from where it faces.
- **Measured.** The place of both kinds.

### Dropped Items (`dropped_items`, display)

- **1.8.9** (`RenderEntityItem`): the middle of an item is 0.25 above the ground at its lowest, so flat items touch it and blocks stay 1/8 above it. Forge's version of the renderer shifts all copies of a stack, also the flat ones, by up to 0.15 along each axis, and so does this mod's 1.8.9.
- **26.4.1** (`ItemEntityRenderer`): the lowest point of every model stays 1/16 above the ground. The copies of a flat item are 1.5 times its depth apart and shifted by up to 0.075, starting from other random numbers.
- **1.7.10** (`ItemRenderer`): blocks touch the ground, too. Stacks of blocks show one more copy above 1, 5, 20, and 40 items, shifted by up to 0.2, those of flat items above 1, 15, and 31 items, lined up 0.042 apart. 1.8.9 and 26.4.1 show one more above 1, 16, 32, and 48.
- **Here.** Items that a resource pack or a mod places on the ground in a way of its own are left alone.
- **Measured.** The place of each copy of 9 counts of apples, stone, and carpets.

### Flat Dropped Items (`flat_dropped_items`, display)

- **1.8.9**: they spin and have depth. 26.4.1 does the same.
- **1.7.10** (`ItemRenderer`), only with fast graphics: they are sprites that face the camera, lit from above, with as many copies as blocks. That option was off by default, so its preset leaves this alone.
- **Measured.** The corners of six dropped apples: three squares, which face the camera from two sides.

### Bits of Broken Blocks (`break_particles`, display)

- **1.8.9** (`EffectRenderer.addBlockDestroyEffects`): 4 bits in each direction, all over the cube, flying away from its middle. 1.7.10 does the same.
- **26.4.1** (`ClientLevel.addDestroyBlockEffect`), since 1.13: for each box of the block's outline, a bit for every quarter of a block in each direction, but at least 2, flying away from the middle of that box. Fire and barriers have none.
- **Here.** `BlockBits`. The shapes are 26.4.1's, also where the outline of 1.8.9 is chosen; blocks whose shape did not change, and those of other mods, give the box that players aim at. Blocks of other mods that make their own bits keep them.
- **Measured.** How many bits there are of stone, a slab, stairs, a torch, a fence with and without neighbors, a carpet, and a barrier, the box they fill, and how fast they fly.

### Damage Hearts (`damage_hearts`, display)

- **1.8.9**: none. 1.7.10 neither.
- **26.4.1** (`Player.damageStatsAndHearts`, `CritParticle.DamageIndicatorProvider`), since 1.9: if a player's hit takes more than 2 from the health of a living target, the server sends half as many particles as that to everyone within 32 blocks. They start around the middle of the target, jump up, and fall for 20 ticks while they turn red.
- **Here.** `PlayerAttackMixin` measures the damage on the server, `HeartsPayload` tells clients with the mod, and `HeartParticle` moves as 26.4.1's. The picture comes from the newer game's files.
- **Limits.** Servers without the mod do not tell the damage of a hit, so there are none.
- **Measured.** How many hearts there are after hits of 1 to 9 damage on a pig, one with little health left, and an armored player, where they start, how large they are, and their color.

### Body Turning (`body_turn`, display)

- **1.8.9** (`EntityLivingBase.updateDistance`): in each tick, the body goes 0.3 of the way to where the player walks or attacks. The head is at most 75 degrees ahead of it, and where it is more than 50, the body goes on by a fifth of the difference. Who walks backwards turns their body towards that way, so that it is seen from the side. 1.7.10 does the same.
- **26.4.1** (`LivingEntity.tickHeadTurn`, `Player.getMaxHeadRotationRelativeToBody`): the head is at most 50 degrees ahead, or 15 while the player blocks, and the body goes along at once. The first since 1.9, the second since 1.20. Where the way is more than 95 degrees away from where the player looks, the body turns the other way around, so that it faces ahead, since 1.12.
- **Here.** `BodyTurnMixin`, for all players that the client shows. Mobs and armor stands have rules of their own, which did not change.
- **Measured.** The angle of the body in each of the first ticks after a player turned by 60, 170, and -100 degrees, while walking sideways and backwards, and while blocking; and of the player of the game after 10 ticks.

### Capes (`cape`, display)

- **1.8.9** (`LayerCape`): a cape rises by half of how far its wearer goes ahead of it, and swings to the side by half of that, both without a limit. Sneaking raises it by another 25 degrees and lowers it by 2 pixels. It does not follow the body, which turns while the player swings an arm. 1.7.10 does the same.
- **26.4.1** (`AvatarRenderer.extractCapeState`, `CapeLayer`, `PlayerCapeModel`): the numbers behind both angles are at most 150 and 20. A chestplate moves the cape 1.1 pixels back and 0.85 up. The cape is a part of the body, so it goes down by 3.2 pixels and bends forwards by half a radian with it, and turns with it during a swing.
- **Here.** `NewerCape` draws the cape in vanilla's place, with OptiFine's capes too. OptiFine limits the first number to 165 by itself.
- **Measured.** The place of the cape's corners for a player who stands, runs, falls, turns, and swings, with and without a chestplate and sneaking, against numbers worked out from 26.4.1's formulas.

### Name Tags (`name_tags`, display)

- **1.8.9** (`Render.renderLivingLabel`, `RendererLivingEntity.renderName`): each pixel of a name is 0.02667 blocks large. Through blocks, and for players who sneak, the text has an eighth of its strength. The names of the latter are a quarter of a block lower and have no score, and those of baby animals half the height of their body. The part that is seen through blocks comes first, so where nothing hides the name, all of it is white. 1.7.10 does the same.
- **26.4.1** (`SubmitNodeCollection.submitNameTag`): 0.025 blocks, half of the strength, and no difference in height; sneaking players keep their score. A name is as bright as in a light of at least 2. The part that is seen through blocks comes last, without fog and darkness, so it also covers the name where nothing hides it, which makes that a little less white. The background, a quarter of black in both, can be changed in its options.
- **Here.** `NameTags` draws all names in 26.4.1's way. Names that another mod draws itself stay.
- **Limits.** 26.4.1 draws the part that is seen through blocks after everything else in the world. Here each name is drawn with its mob or player, so water or whoever is drawn later can cover it.
- **Measured.** The size and the height of the names of a pig, a piglet, a player, one with a score, and one who sneaks; and in which order the text and the background are drawn, how strong and how lit they are, and whether blocks and fog hide them.

## HUD and screens

### Air Bubbles (`air_bubbles`, display)

- **1.8.9** (`GuiIngame.renderPlayerStats`, in Forge `GuiIngameForge.renderAir`): the bubbles are shown while the player's head is underwater: the full ones, and one that pops for the last two ticks of its air. 1.7.10 does the same.
- **26.4.1** (`Hud.extractAirBubbles`): they are also shown above the water until the air is full again. Bubbles that are gone are shown as empty ones, underwater one tick after they have popped, and tremble when all of them are empty. Each bubble that pops underwater makes a sound, which gets louder and higher from the third and the fifth empty bubble on.
- **Here.** `AirBubblesMixin` draws them in Forge's place, on the row Forge reserves for them. The full and the popping bubble are those of 1.8.9's `icons.png`, so they follow the player's resource pack. Whether the air comes back at once or bit by bit is Air Refill.
- **Measured.** The ten bubbles, read from the frame, with 300, 271, 150, 149, 121, 1, and 0 ticks of air, underwater and above; and the volume and pitch of each pop.

### Effect Icons on the HUD (`hud_effects`, display)

- **1.8.9**: the HUD shows no effects. 1.7.10 does the same.
- **26.4.1** (`Hud.extractEffects`): an icon in a frame for each effect, in the top right corner. Beneficial effects are in the first row and harmful ones in the second, each from the right in the order of the effects: a beacon's last, and otherwise the one that lasts longest first. The icon blinks in the last 10 seconds. Effects without an icon are left out, and all of them are hidden while a screen lists the effects.
- **Here.** `EffectIcons` draws 1.8.9's icons (`inventory.png`) in 26.4.1's frames, see [Newer sounds and textures](#newer-sounds-and-textures), before the screen darkens for sleep. 1.8.9 only knows whether an effect has particles, and a command that hides the particles in 26.4.1 hides the icon too, so an effect without particles has no icon.
- **Measured.** The place of each frame and icon with four effects, one of them from a beacon, one about to end, and one without particles; and that they are hidden next to either version's list and shown where 26.4.1's list has no room.

### Effect List in the Inventory (`inventory_effects`, display)

- **1.8.9** (`InventoryEffectRenderer`): the inventory moves 60 pixels to the right while the player has effects, and boxes of 140 pixels are to its left. 1.7.10 does the same.
- **26.4.1** (`EffectsInInventory`): the inventory stays in the middle, and the boxes are to its right: as wide as their text if there are at least 120 pixels, only the icon if there are at least 32, and none otherwise. With only the icon, or with a name that is cut off, the mouse shows the name and the time left.
- **Here.** `InventoryEffects`. The boxes are 26.4.1's, and the icons and names 1.8.9's. As in 1.8.9, an effect at its longest duration shows `**:**`.
- **Measured.** The boxes and texts of four effects on screens 427, 420, 320, and 240 pixels wide, and what the mouse shows.

### Durability Bar (`durability_bar`, display)

- **1.8.9** (`RenderItem.renderItemOverlayIntoGUI`): the bar mixes red and green by how worn the item is, so half of it is an olive (128, 127, 0), and the track behind it has a quarter of that color. 1.7.10 does the same.
- **26.4.1** (`Item.getBarColor`): the color goes along the hue from red to green, so half of it is yellow, and the track is black.
- **Here.** `DurabilityBarMixin`. The length is the same in both, and Forge asks the item for it.
- **Measured.** The rectangles and colors of a half worn sword.

### Tooltip Attributes (`tooltip_attributes`, display)

- **1.8.9** (`ItemStack.getTooltip`): a blue line for each attribute modifier. An item's own damage includes Sharpness. Armor has no such line, because its points are no attribute. 1.7.10 does the same.
- **26.4.1** (`ItemStack.addAttributeTooltips`): the lines are under a heading for the slot in which they apply. An item's own damage and attack speed are dark green totals with those of an empty hand, without enchantments.
- **Here.** `AttributeLines`. It lists what this game does: the attack speed only if Attack Cooldown is 26.4.1's, the damage of Weapon Damage's version, and armor toughness only if Armor is 26.4.1's. Armor of other mods that resists knockback says so, if their mod told `OtherEquipment` of it. Modifiers that a command gave an item are under "When equipped:", because 1.8.9 lets them apply in any slot. 26.4.1 also lists the attributes of some enchantments, such as Efficiency's; 1.8.9 has no such attributes, so they are left out.
- **Measured.** Every line and color of the tooltips of weapons, a hoe, an apple, armor, a sword with hidden modifiers, and a chestplate with modifiers of its own, with the related features at both versions.

### Held Item Name (`item_name_color`, display)

- **1.8.9** (`GuiIngame.renderSelectedItem`, and Forge's `renderToolHightlight` in its place): the name is white, and in italics if a player gave it. A color code in it still counts. 1.7.10 does the same.
- **26.4.1** (`Hud.extractSelectedItemName`, since 1.13): the name has the color of the item's rarity.
- **Here.** The color goes in front of the name that Forge asks the item for, so mods can still change the text. 1.8.9 decides how rare an item is, just as for the tooltip.
- **Measured.** The text that is drawn for a common, a rare, an enchanted, and a renamed item.

### Action Bar Shadow (`action_bar_shadow`, display)

- **1.8.9** (`GuiIngame.renderGameOverlay`, and Forge's `renderRecordOverlay` in its place): the text is drawn without a shadow. 1.7.10 does the same.
- **26.4.1** (`Hud.extractOverlayMessage`, since 1.16): with one. The color, the place, and the time are the same.
- **Measured.** Whether the text is drawn with a shadow, and where.

### Heart Flash (`heart_flash`, display)

- **1.8.9** (`GuiIngame.renderPlayerStats`, in Forge `GuiIngameForge.renderHealth`): the hearts flash for 20 ticks after damage, or for 10 after healing within that time, 3 ticks at a time, and those lost since the last second are shown lighter. 26.4.1 does the same.
- **1.7.10** (`GuiIngame.renderPlayerStats`): they flash while the player cannot be hurt again, that is in two parts within the first 10 ticks after damage. It meant to show the lost hearts, but by the time it draws them it only knows the new health.
- **Here.** `ForgeHudMixin` answers Forge's two fields as 1.7.10 would.
- **Measured.** In which ticks the hearts flash, and whether with lost ones, after 4 points of damage and after healing 3 points a little later.

### Hunger Bar in Vehicles (`boat_food`, display)

- **1.8.9** (`GuiIngame.renderPlayerStats`, in Forge `GuiIngameForge.renderFood`): the hunger bar is hidden in every vehicle. 1.7.10 does the same.
- **26.4.1** (`Hud.extractPlayerHealth`): it is only hidden if the health of the vehicle takes its place.
- **Here.** `ForgeHudMixin` tells Forge's HUD that the player is in no vehicle unless it is alive.
- **Measured.** The pieces of food on foot, in a boat, in a minecart, and on a horse.

### Crosshair in Third Person (`crosshair_f5`, display)

- **1.8.9** (`GuiIngame.showCrosshair`): the crosshair is drawn in every view. 1.7.10 does the same.
- **26.4.1** (`Hud.extractCrosshair`): only in first person.
- **Here.** `CrosshairMixin`. The attack indicator below it follows it.
- **Measured.** The crosshairs that are drawn in the three views.

### Chat Position (`chat_position`, display)

- **1.8.9** (`GuiIngame.renderGameOverlay`, in Forge `GuiIngameForge.renderChat`): the last line of the chat ends 28 pixels above the bottom of the screen. 1.7.10 does the same.
- **26.4.1** (`ChatComponent.BOTTOM_MARGIN`): 40 pixels.
- **Here.** `ForgeHudMixin` moves the chat, and `ChatMixin` where the mouse finds its lines. Mods that move the chat through Forge's event move it from there. 1.8.9 starts the lines 2 pixels from the left edge and 26.4.1 fills those too; that is the look of the chat and stays.
- **Measured.** Where two lines end, and which line the mouse finds below, on, and above them.

### Player List (`tab_list`, display)

- **1.8.9** (`GuiPlayerTabOverlay.renderPlayerlist`): the players who are there, sorted by team and name, with their heads if the connection is encrypted, and the server's header and footer. 26.4.1 does the same.
- **1.7.10** (`GuiIngame.renderGameOverlay`): a slot for every player the server has room for, in columns of at most 20 rows and 150 pixels, filled row by row in the order in which the players were announced. There are no heads, and a server could not send a header or footer.
- **Here.** `OlderPlayerList`. `PlayerOrderMixin` keeps the players in the order in which they were announced, which 1.8.9 does not.
- **Measured.** The slots, names, scores, and ends of the pings with six players on servers with room for 8 and for 45.

### Boss Bars (`boss_bars`, display)

- **1.8.9** (`BossStatus`, `GuiIngame.renderBossHealth`): the renderers of withers and dragons note the boss they draw, so there is one bar, of the boss drawn last, which stays for 100 frames. 1.7.10 does the same.
- **26.4.1** (`BossHealthOverlay`, `LerpingBossEvent`): the server tells of its bosses. The first bar is 12 pixels below the top, each other 19 below the one before, and none starts below a third of the screen. Withers have purple bars, the dragon a pink one. A bar takes 0.1 seconds to follow the health.
- **Here.** `BossBars` draws a bar for every `IBossDisplayData` in the client's world, in the order in which they arrived. That includes the hidden withers that servers and ViaRewind use as bars. Without any, a bar that another mod has set in `BossStatus` is drawn as before.
- **Measured.** The bars and names of two withers and a dragon, how a bar follows a loss of health, and a bar without a boss.

### Screen Textures (`screen_textures`, display)

- **1.8.9**: its own pictures. 1.7.10 has the same ones.
- **26.4.1**: most pictures of screens still are the same, pixel by pixel, although they lie in files of their own now. Different are the title, the button one points at (gray in a white frame instead of blue) with the locks of the world options, the empty and the half icon of the armor bar, the hammer on the anvil's screen, and the edges of books.
- **Here.** `RebuiltTextures` puts the new parts into copies of 1.8.9's pictures (`gui/widgets`, `gui/icons`, `gui/container/anvil`, `gui/book`). The title has four pixels where 1.8.9's has one, and 1.8.9 draws it in two halves, so it is cut the same way.
- **Different.** The words on the button one points at stay yellow, as 1.8.9 writes them. Screens whose arrangement has changed keep 1.8.9's picture: the brewing stand (which burns blaze powder now), the inventory, the creative tabs, the enchanting table, and those of horses and beacons. [Trade List](#trade-list-trade_list-client-feel) has the newer villager's screen. The view behind the title stays 1.8.9's.
- **Measured.** As Mob Textures. Unit tests check which pixels change.

### Names (`names`, display)

- **1.8.9**: the names of its language files. Some things share one, such as both mushrooms with their blocks ("Mushroom"), the two buttons, and the two golden apples.
- **26.4.1**: about 100 of 1.8.9's blocks and items have another name in English, and about 130 in Simplified Chinese. All spawn eggs are items of their own, and wither skeletons, elder guardians, and zombie villagers have names.
- **Here.** `names.json` says which of the newer texts is the name of what; it has only the keys. The texts are those of the language that the player has chosen, from their own copy of 26.4.1 or from Mojang's server. `NewerNames` gives them to the game as a language file of the mod, which it loads after 1.8.9's, but leaves out what a resource pack of the player changes. What a server writes into the chat itself keeps the server's names. The two languages that 26.4.1 does not have, Manx and Maori, keep 1.8.9's.
- **Measured.** That every key in `names.json` is one of 1.8.9's; the names of items, blocks, mobs, effects, and enchantments in English and Chinese, of everything that shares a name, and with a resource pack that changes one; and that 1.8.9's come back.

### GUI Scales (`gui_scale`, display)

- **1.8.9** (`GameSettings.setOptionValue`, `ScaledResolution`): small, normal, large, and auto, that is 1 to 3 and as large as fits. Languages that need the Unicode font, such as Chinese, only have even scales. 1.7.10 does the same.
- **26.4.1** (`Options.guiScale`, `Window.calculateScale`): 0 to the largest scale that fits, shown as numbers. Only the option to use the Unicode font everywhere asks for even scales.
- **Here.** `GuiScaleMixin` changes what the button does and says, and `ScreenSizeMixin` allows odd scales. In 26.4.1 an odd scale is rounded up with the Unicode font everywhere, and here down as in 1.8.9, because a larger one might not fit.
- **Measured.** The labels and scales for a window of 1600x1000, and the scale 3 in Chinese.

### Debug Keys (`debug_keys`, display)

- **1.8.9** (`Minecraft.runTick`): F3 shows the debug screen when it is pressed. Held F3 and C crash the game after 6 seconds, at the next key.
- **26.4.1** (`KeyboardHandler`, `ChunkBorderRenderer`): F3 shows the debug screen when it is released, unless a combination was used. F3+G shows chunk borders. F3+C copies `/execute in … run tp @s …`, and held for 10 seconds it crashes the game, with a countdown in the chat. F3+I copies a `/setblock` or `/summon` command for what the player looks at, with the server's data, or with shift the client's. A combination's key does nothing else.
- **Here.** `DebugKeys` hears of a key after the game has handled it, and takes back what F3 did until it is released. The commands are written the way 1.8.9 reads them, so the location comes without its dimension. Only the integrated server is asked for its data, because 1.8.9 has no packet for that; elsewhere the client's data is used. F3+Q lists what works in the chat, as in 1.12 to 1.20; 26.4.1 itself no longer has it, but still has its texts. The list only has what works at the moment, such as Game Mode Switcher's keys only with that feature, and nothing that reduced debug information takes away.
- **Measured.** The debug screen after F3 alone and with other keys, the lines that are drawn, the commands, which the game then runs, the chat while F3 and C are held for 6.5 seconds, and which keys F3+Q lists.

### Game Mode Switcher (`mode_switcher`, display)

- **1.8.9**: there is none.
- **26.4.1** (`GameModeSwitcherScreen`): F3+F4 opens it. It starts with the mode the player had before, F4 goes on, the mouse selects a mode once it moves, and releasing F3 changes the mode. F3+N switches to spectating, and back to the mode before (`KeyboardHandler.handleDebugKeys`).
- **Here.** `ModeSwitcherScreen` sends `/gamemode`. 1.8.9's client does not know whether it may, except in its own world, where the screen does not open without permission. With this feature, too, F3 alone works when it is released. Whoever has always been spectating gets to creative mode with F3+N, as in 26.4.1.
- **Measured.** F3+N, the panel, slots, and names, the order of the modes, the mouse, and the mode on both sides afterwards.

### Saved Hotbars (`saved_hotbars`, display)

- **1.8.9**: there are none.
- **26.4.1** (`Minecraft.handleKeybinds`, `CreativeModeInventoryScreen.handleHotbarLoadOrSave`, `HotbarManager`): in creative mode and without a screen, a number key saves the hotbar while the key C is held and loads it while X is held.
- **Here.** `SavedHotbars` keeps them in `config/version-hotbars.nbt`, because the newer game could not read 1.8.9's items in its own `hotbar.nbt`. 1.8.9 gives a key to the last key binding that uses it, so the mod's two come first in the list and look at the keys themselves.
- **Measured.** The items on both sides after loading a hotbar in another world, and that survival players get nothing.

### Creative Tabs (`creative_tabs`, display)

- **1.8.9** (`CreativeTabs`, `GuiContainerCreative`): ten pages, each in the order of the items' numbers. 1.7.10 does the same.
- **26.4.1** (`CreativeModeTabs`, since 1.19.3): ten other pages in an order that puts what belongs together side by side, and a page for operators.
- **Here.** `creative_tabs.json` lists 26.4.1's order for everything that 1.8.9 has. What 1.8.9 has but the list does not, such as items that other mods put on vanilla's pages, goes to the end of the page that replaces theirs. Pages of other mods are on further screens, where Search, Inventory, and the pages for saved hotbars and operators stay. The tabs are cut out of 1.8.9's picture, as narrow as 26.4.1's. 1.8.9 has a model for farmland as an item, but never loads it, so `CreativeItems` does. Saved hotbars have a page with [Saved Hotbars](#saved-hotbars-saved_hotbars-display) of 26.4.1.
- **Differences.** Colored beds and rockets with a flight time do not exist in 1.8.9 or are only one item there.
- **Measured.** The names and places of the tabs, that a click hits what is drawn, that no item of 1.8.9's pages is missing and which are added, that all of them have a model, the order of each page, the search, the saved hotbars, and pages of another mod.

### Pick Block From Inventory (`pick_inventory`, client feel)

- **1.8.9** (`ForgeHooks.onPickBlock`, vanilla's `InventoryPlayer.setCurrentItem`): in survival mode, only an item in the hotbar is selected. 1.7.10 does the same.
- **26.4.1** (`Inventory.pickSlot`, since 1.9): an item from the rest of the inventory changes places with the next empty slot of the hotbar, else with the next one that is not enchanted.
- **Here.** `InventorySwaps` clicks into the player's inventory as the number keys do, which every server knows. It only works for blocks, as 1.8.9's survival mode has no items for entities.
- **Measured.** The selected slot, and the items on both sides, with an empty slot, an enchanted item, and without the block.

### Armor Swapping (`armor_swap`, client feel)

- **1.8.9** (`ItemArmor.onItemRightClick`): only puts armor on where there is none. 1.7.10 does the same.
- **26.4.1** (`Equippable.swapWithEquipmentSlot`, since 1.19.4): it changes places with what the player wears, unless both are the same.
- **Here.** `InventorySwaps`, in the same way.
- **Measured.** The held and the worn armor on both sides.

### Trade List (`trade_list`, client feel)

- **1.8.9** (`GuiMerchant`): the window shows one trade at a time, and two arrows go through them. The player puts in the items. 1.7.10 does the same.
- **26.4.1** (`MerchantScreen`, `MerchantMenu.tryMoveItems`, since 1.14): a list of all trades next to the slots, seven at a time, with a scroll bar. A click selects a trade; the server then puts what is in the payment slots back into the inventory and fills them with as much of the costs as fits.
- **Here.** `TradeList` adds the list to the left of 1.8.9's window, which moves to the right if there is not enough room, and draws it from the edges and the background of the window's own texture. 1.8.9's message `MC|TrSel` selects the trade. Then the client clicks the slots like a player would (`playerController.windowClick`), so any server accepts it, which is why it counts as client feel. A newer server behind ViaForge fills the slots itself. The key that repeats a recipe also repeats the trade chosen last (since 26.4, `AbstractContainerScreen.keyPressed`); held down, it counts once, because 1.8.9's windows do not repeat keys.
- **Measured.** What the key does before and after a trade is chosen and with a full hand. Which trades the list shows before and after scrolling, and what is in the slots after a click on the client and on the server: for two costs, damaged and named items, and a full hand; that a trade can be paid that way; and the place of the window with little room.

### Recipe Book (`recipe_book`, client feel)

- **1.8.9**: none. 1.7.10 does the same.
- **26.4.1** (`RecipeBookComponent`, since 1.12): a button in the inventory and the crafting table opens a book to the left of the window, which moves to the right; on screens less than 379 wide, the book takes the window's place and closes after a click. It has five tabs, a search field, a button that leaves out what the player cannot craft, and pages of twenty. Recipes of one group share a place, and a right-click on it shows all of them. A click puts what the recipe takes into the grid, once more with each click, and as often as possible with Shift; worn, enchanted, and named items are left alone. If something is missing, the grid is emptied and shows the recipe. The server does the moving (`ServerPlaceRecipe`), and the book only lists recipes that the player has unlocked.
- **Here.** `RecipeBook` is laid out the same and uses 1.8.9's recipes, all of them from the start unless [`doLimitedCrafting`](#limited-crafting) is on or [New Recipes](#new-recipes-new_recipes-display) is 26.4.1's, also those of other mods, except the ones that depend on what is put in, such as those of fireworks. `recipe_book.json` holds 26.4.1's order and groups for them; other mods' recipes come last in the tab that fits to their creative tab, as in 1.12. `GridFiller` moves the items with the clicks that a player would need (`playerController.windowClick`), so any server accepts it, which is why it counts as client feel. What was in the grid therefore goes where a shift-click puts it. Whether the book is open and filters is remembered in `config/version.json`, not by the server. While the book is open, 1.8.9's own list of status effects is hidden, as in 1.12. The key R chooses the last recipe of this window again, with Shift as often as possible (since 26.4); held down, it counts once, because 1.8.9's windows do not repeat keys. Furnaces have no book, and fences, doors, and the like have the ingredients of 1.8.9.
- **Measured.** What each tab, the search, and the filter list; the place of the window and the book; and the grid and the inventory on both sides after clicks on recipes: once, again, with Shift, with several kinds and stacks of an ingredient, with a full hand, a full inventory, and too few items; the key, also with Shift, as a mouse button, while searching, and in a new window; and the small screen.

### New Recipes (`new_recipes`, display)

- **1.8.9**: no recipe book, so there is nothing to tell. 1.7.10 does the same.
- **26.4.1** (`ServerRecipeBook`, `ClientRecipeBook`, `RecipeToast`, `RecipeBookPage`, since 1.12): the book only lists recipes that the player has unlocked, as [`doLimitedCrafting`](#limited-crafting) describes. A message in the upper right corner tells of new ones, for five seconds after the last one, and shows what they make in turns; the crafting table, which everyone has, comes without one. The first time that the open book shows a new recipe, its place grows by a tenth and shrinks again within 750 milliseconds. Before that, tabs with new recipes, all but the first one, do so in height when the book opens, its filter changes, or more recipes come. The server remembers what the book has shown.
- **Here.** `OwnRecipes` holds what the server told (`RecipesPayload`), and tells it what the book has shown (`SeenRecipesPayload`), which Forge keeps with the player (`KnownRecipes`). A server without the mod tells nothing, so the book has everything there. The message (`RecipeToast`) shares its places with those about advancements, and only comes if [Recipe Book](#recipe-book-recipe_book-client-feel) is 26.4.1's as well. It always shows a crafting table as the place to make things.
- **Measured.** The texts, the items, their places, and the sounds of the message, also for another recipe while it is there; which places and tabs of the book grow and by how much, half way and at the end; that they do so once, not on other pages, not while the book is closed, and still after the world was left; and the whole book with 1.8.9's version and without the mod on the server.

### Command Hints (`command_hints`, display)

- **1.8.9** (`GuiChat`): the Tab key asks the server for the words that can come next (`C14PacketTabComplete`), writes the first one, and lists all of them in the chat. 1.7.10 does the same.
- **26.4.1** (`CommandSuggestions`, since 1.13): the server tells the client all commands on joining, so that the list above the text field opens and changes with every letter. It has ten lines. Up and Down select, Tab uses the selected word and then goes on to the next, a click uses a word, and Escape closes the list. The rest of the selected word is shown in gray behind the cursor.
- **Here.** `CommandHints` works like that with 1.8.9's question to the server. It asks 4 ticks after the last letter and never before the last answer has come, so that no server takes it for spam. More letters of the same word only make the list shorter. The usage of a command and the colors of its parts are missing, because 1.8.9's servers do not tell them.
- **Measured.** What the client asks and when, what the list shows, and what each key, the wheel, and a click do.

### Saving Indicator (`saving_indicator`, display)

- **1.8.9**: none. A single player world is saved every 900 ticks and when the game pauses. 1.7.10 does the same.
- **26.4.1** (`Hud.extractSavingIndicator`, since 1.18; the option "Autosave Indicator" turns it off): in each tick, the text goes a fifth of the way to full strength while the server saves, and back afterwards. It is in the bottom right corner, over screens, too. Worlds are saved every 5 minutes.
- **Here.** `SavingIndicator` does the same. 1.8.9 often saves within less than a tick, so a save that ended since the last tick counts as one. When the world is saved is up to 1.8.9, which writes the chunks to the disk only afterwards.
- **Measured.** The strength of the text in each tick after a save, where it is, and that it is there in front of a screen.

## Servers of other versions

With ViaForge, a server takes this client for one of its own version. `Choices.expectedAt` then says what it expects of a player, and that acts as its suggestion: the newer behavior of each client feel and server rule feature from the release on that brought it, 1.7.10's before 1.8, and 1.8.9's otherwise. The releases were found in the changes ViaFabricPlus undoes for older servers, and in the clients around them:

| From | Newer behavior |
| --- | --- |
| 1.9 | Velocity Cutoff, Sprint: Time Limit, Entity Pushing, Targeting Margin, Position Precision, Sweeping, Attack Cooldown, Critical Hits, Weapon Damage, Sharpness, Strength and Weakness, Armor, Protection Enchantments, Enchanted Golden Apple, Sword Blocking, Ladder Shape, Lily Pad Shape, Pane and Bars Shape, Boxes of Blocks, Aiming at Crops, Trapdoors on Ladders, Ender Pearl Cooldown, Glowing Entities, Mending, Free Trapdoors, Pick Block From Inventory, Offhand, Boats, Lingering Potions, Tipped Arrows, Boss Bar and Sound Commands, Throwing on the Move, Splash Potions, Potion Durations, Trampling Farmland, Skeletons with Bows |
| 1.10 | Farmland Shape, Fishing for Items |
| 1.11 | Sneak Edge, Targeting Delay, Attack Exhaustion, Natural Regeneration, Chat Length, Locate Command, Curses, Exhaustion |
| 1.11.1 | Sweeping Edge |
| 1.12 | Soft Landing, Bouncy Beds, Recipe Book, Advancements, Recipe Command, Functions |
| 1.13 | Water Sinking, Sprinting in Water, Water Currents, Fluid Box, Jumping in Fluids, Air Refill, Fishing Rod Hits, End Portal Frame Shape, Brewing Stand Shape, Cauldron Shape, Hopper Shape, Anvil Shape, Aiming at Fences and Walls, Aiming at Redstone Wire, Aiming at Small Blocks, Levitation and Slow Falling, Placing Without Support, Attaching to Glass, Chests Side by Side, Waterlogged Blocks, Execute Subcommands, Newer Target Selectors, Coordinates with ^, Newer Command Forms, Data, Item, and Tag Commands, World Commands, Team Commands, Diving, Aiming With Full Buckets, Baby Zombies in Sunlight, Light in Water, Bubble Columns |
| 1.14 | Collision Order, Ladder Jump, Sneak Eye Height, Sneak Hitbox, Swimming and Crawling, Ladders in Water, Trade List |
| 1.14.2 | Sprint: Slow Input |
| 1.15 | Ground Block, Sneak Slowdown, Soul Sand, Bed Respawn Point, Entity Commands |
| 1.16 | Shallow Lava, Lava Currents, Knockback, Treasure in Open Water |
| 1.17 | Experience Orb Merging |
| 1.18 | Sprint: Walls, Monster Spawn Light |
| 1.18.2 | Position Updates |
| 1.19 | Walking Enchantments, Punch Resistance, Projectile Spread |
| 1.19.4 | Armor Swapping |
| 1.20 | Editing Signs |
| 1.20.3 | Tick Command |
| 1.20.5 | Creative Reach, Particles of Several Effects |
| 1.21 | Step-Up |
| 1.21.4 | Respawn Protection |
| 1.21.5 | Sprint: Blindness and Water, Sprint: Double Tap, Blocks Along a Move, Fall Damage |
| 26.2 | Slime Block Bounces |
| 26.3 | Mining Fatigue |
| 26.4 | Leaving Fluids, Falling Through Water |

- ViaForge changes nothing about how the player moves or hits, so nothing is applied twice.
- Its connection remembers the version chosen for it (`ExtendedNetworkManager.viaForge$getTrackedVersion`). Its numbers for versions before 1.7 do not follow the order of the releases, so `ViaForgeIntegration` compares the versions themselves.
- **Behind a proxy**, a player gets to another server on the same connection. Every server names itself (`MC|Brand`) while a player joins it, before the mod can suggest anything, so the earlier server's suggestions end there (`ServerBrandMixin`).
- **Measured.** On Mojang's 1.16.5 server, joined through ViaForge with the default settings: the highest jump is 1.25220 blocks, and a sneaking player gets under a ceiling of 1.5 blocks, where the server sees them too. Without following the server for Sneak Hitbox, the ceiling stops them.

## Options

26.4.1 has options that 1.8.9 lacks. `NewerOption` lists them, and one that no version has, with the values at which the game behaves like 1.8.9 as defaults.

- **FOV Effects** (`fovEffectScale`). 26.4.1 (`AbstractClientPlayer.getFieldOfViewModifier`, `Camera.modifyFovBasedOnDeathOrFluid`) moves the modifier of the player's speed, flying, and bow from 1 towards its full value by the option's share, and the narrowing of water (60/70) and of dying the same way. 1.8.9 has them in full (`AbstractClientPlayer.getFovModifier`, `EntityRenderer.getFOVModifier`). `PlayerFovMixin` changes the modifier before Forge's event, so other mods still have the last word. Sprinting widens the view by 15 % at 100 %, by 1.5 % at 10 %, and by 0.45 % at 3 %.
- **Slider of FOV Effects.** 26.4.1 (`Options.fovEffectScale`, `Mth.square`) puts the handle at the square root of the value: in the middle, the effects have 25 % of their strength, which is also what the slider shows. The slider here does the same. OneConfig's goes evenly.
- **Distortion Effects** (`screenEffectScale`). 26.4.1 (`GameRenderer`) multiplies the effect by the square of the option and then distorts the view as 1.8.9 does (`EntityRenderer.setupCameraTransform`). While the option is below 100 %, `Hud.extractConfusionOverlay` draws a green texture over the screen for nausea, not for portals: its strength is the effect times what the option lacks to 1, and it shrinks from twice the screen to the screen as it gets stronger. 1.8.9 counts nausea and portals with one number (`timeInPortal`), so `NauseaOverlay` appears whenever the player has the effect.
- **Damage Tilt** (`damageTiltStrength`). 26.4.1 (`GameRenderer.bobHurt`) multiplies the 14 degrees by which being hurt tilts the view by the option. `CameraOptionsMixin` does the same in 1.8.9's `EntityRenderer.hurtCameraEffect`.
- **Hide Sky Flashes** (`hideLightningFlashes`). In 26.4.1 the sky and the light do not hear of a flash (`ClientLevel.getSkyFlashTime`). `SkyFlashMixin` keeps `World.setLastLightningBolt` at 0 on the client.
- **Glint Speed and Glint Strength** (`glintSpeed`, `glintStrength`). `Glint` applies them to 26.4.1's glint, whose defaults are 50 % and 75 %. The glint of 1.8.9 and 1.7.10 has no options.
- **Biome Blend** (`biomeBlendRadius`). 1.8.9 (`BiomeColorHelper.getColorAtPos`) mixes the colors of 3x3 blocks, which is 26.4.1's radius of 1; 26.4.1 allows 0 to 7 with a default of 2. `BiomeBlend` hands the radius to the threads that draw chunks and draws all chunks again when it changes. A new chunk also changes colors in its neighbors as far as the radius reaches, so `NewChunkMixin` draws those blocks again.
- **Entity Distance** (`entityDistanceScaling`). Both versions draw an entity up to 64 times its average side away, times this option in 26.4.1 (`Entity.shouldRenderAtSqrDistance`), which goes from 50 to 500 % in steps of 25. As there, thrown things, armor stands, and others with a rule of their own stay as they are. An integrated server also tells its players of entities up to this many times as far away (`EntityTrackerEntryMixin`; `ChunkMap.TrackedEntity`). 26.4.1 further multiplies the distance by the render distance divided by 8 chunks, from 1 to 2.5 times (`Entity.setViewScale`); that is not part of the option, so 100 % is 1.8.9's distance here.
- **Chunk Fade** (`chunkFade`). In 26.4.1 (`RenderSection.getVisibility`, `terrain.vsh`) a section that is drawn for the first time appears out of the color of the fog, over 0 to 2 seconds, 0.75 by default. Sections within 16 blocks are there at once, and those up to 32 take less time. 1.8.9 shows sections at once. `ChunkFade` gives each section's color to a third texture unit, which mixes it with what OpenGL has drawn so far. Entities and block entities in a section only appear once 30 % of it is to be seen. It does nothing while OptiFine draws with a shader pack or its "Render Regions".
- **Simulation Distance** (`simulationDistance`). 26.4.1 (`DistanceManager`) moves entities only up to this many chunks around the players, 5 to 32, and blocks one chunk further. 1.8.9 moves what is within the render distance, but at most 32 blocks from the edge of what is loaded. `SimulationDistance` leaves out the entities, the block entities, the ticks of blocks, random or planned, and the spawning beyond it. Ticks that were planned there come once a player is near. The chunks around the spawn and those that another mod keeps loaded go on, as 1.8.9 never stops them. Only the world of the player who chooses it changes.
- **Cloud Distance** (`cloudRange`). 26.4.1 (`CloudRenderer`, `clouds.fsh`) draws clouds 2 to 128 chunks far, 128 by default, and the farther away the more transparent. 1.8.9 draws about 400 blocks of them, which end in the fog. With a distance, `FarClouds` draws the same clouds that far, fancy or fast as the game's own option says. In water, in lava, and while the player is blind, 1.8.9's clouds stay, as they do with the clouds of other mods.
- **Weather Effect Radius** (`weatherRadius`). 26.4.1 (`WeatherEffectRenderer`) draws rain and snow 3 to 10 blocks around the camera, 10 by default, and makes 0.225 drops on the ground for each block in it. 1.8.9 (`EntityRenderer.renderRainSnow`, `addRainParticles`) draws 10 blocks, or 5 with fast graphics, and 100 drops, and the option changes both below 10.
- **Reduce FPS When** (`inactivityFpsLimit`). 26.4.1 (`FramerateLimitTracker`) lets the game draw at most 10 frames per second while its window is minimized, and, with "AFK", 30 after a minute without input and 10 after ten minutes. `ReducedFrames` does the same with what `Minecraft.getLimitFramerate` answers. 26.4.1 starts with "AFK", 1.8.9 has no such limit.
- **Bold Outline** (`highContrastBlockOutline`). 26.4.1 (`LevelRenderer`) draws the outline twice: black and 7 pixels wide, then in the color 57ffe1 and as wide as usual there (2.5 pixels, more in windows wider than 1920). 1.8.9 draws one line of 2 pixels in black with an opacity of 0.4.
- **Attack Indicator** (`attackIndicator`). 26.4.1 (`Hud.extractCrosshair`, `extractItemHotbar`) shows the charge of an attack below the crosshair, which is the default, as a sword of 18 pixels next to the hotbar on the main hand's side, which fills from the bottom, or not at all. At the hotbar it is there until the attack has charged, and nothing tells that the attack is ready. Only with 26.4.1's Attack Cooldown.
- **Swing on Clicks.** No version of the game has it; urntt/version has it as a version of its own of Swing While Using Items. A click on the attack key while the player uses an item starts the swing, unless one has just begun. The game drops these clicks in every version, so nothing is hit, and the server hears nothing. Holding the key swings while mining, which belongs to Mining While Using Items. Only 1.7.10's Swing While Using Items shows a swing during the use.
- **Subtitles** (`showSubtitles`). 26.4.1 (`SubtitleOverlay`) lists the sounds of the last 3 seconds that the player is near enough to hear, one line for each name, and fades them. An arrow points to the last one unless it is within 60 degrees of the view. 1.8.9 has no names for sounds, so `assets/version/subtitles.json` gives each of them one of the mod's own. Another mod names its sounds with translations: `subtitles.<mod id>.<sound>`. 1.8.9 plays the same sound for placing and breaking a block, which have one name here, and the sound of steps at half the pitch for hitting one.
- **Chat Drafts** (`saveChatDrafts`). 26.4.1 (`ChatScreen`, `ChatComponent.Draft`) shows the last unsent message in gray and italics when the chat opens, deletes all of it with one press of Backspace, and forgets it once a message is sent or the field is empty. The key for commands only restores commands. 26.4.1 also keeps the message without the option when something else closes the chat, such as dying; 1.8.9 does not, and neither does this mod.
- **Chat Line Spacing** (`chatLineSpacing`). 26.4.1 (`ChatComponent`) makes a line 9 times 1 to 2 pixels high and puts the text in the middle of what is added. The same number of lines fits into less room. `ChatLines` has the numbers for 1.8.9's `GuiNewChat`.
- **Chat Delay** (`chatDelay`). 26.4.1 (`ChatListener`) keeps back what players say while the last of their messages is not older than the option, from 0 to 6 seconds, and shows the rest at once when the option is turned off. What the game tells comes at once. `DelayedChat` does the same with the chat packets of the kind 0; servers with plugins often send what players say as messages of the game, which then do not wait. The line that tells how many are waiting is the mod's own text.
- **Text Background and Text Background Opacity** (`backgroundForChatOnly`, `textBackgroundOpacity`). In 1.8.9 the background of the chat is half as dark as the text is opaque, and other texts have backgrounds of their own or none. 26.4.1 (`Options.getBackgroundColor`) has the option for the chat, 50 % by default, and "Everywhere" uses it for the others, too, also for those without a background (`GuiGraphicsExtractor.textWithBackdrop`): the messages above the hotbar, titles, the name of the item, the menu of spectators, and the hint that the world is saved. Here the opacity of the chat still counts, as in 1.8.9: 26.4.1 leaves the background out of it.
- **Toggle Sneak, Sprint, Attack, and Use** (`toggleCrouch`, `toggleSprint`, `toggleAttack`, `toggleUse`). In 26.4.1 (`ToggleKeyMapping`) each press flips the state and releasing the key does nothing. A screen releases the keys; when it closes, sneaking, sprinting, and attacking go on if they are bound to the keyboard and were on, using does not. Respawning turns them off. `ToggledKeys` does the same.
- **Invert Mouse X** (`invertXMouse`). `MouseTurn` turns what the mouse has moved from side to side around, also for the cinematic camera.
- **Scroll Sensitivity and Discrete Scrolling** (`mouseWheelSensitivity`, `discrete_mouse_scroll`). 26.4.1 (`MouseHandler.onScroll`) multiplies what the wheel moved by the sensitivity, 0.01 to 10 on a slider that goes by powers of 10, and takes each event for a whole step with "Discrete Scrolling". What can only move by whole steps, such as the hotbar, adds them up (`ScrollWheelHandler`). 1.8.9 takes each event for one step, whatever it says, which is why the second option is on by default here. `MouseWheel` does it for the hotbar, the chat, the creative inventory, the game's and Forge's lists, and the mod's own screens. Other mods read the wheel themselves.
- **Sprint Window** (`sprintWindow`). In 26.4.1 (`LocalPlayer.aiStep`) the second tap on the forward key starts a sprint while the time that the first one set has not run out: 0 to 10 ticks, 7 by default, so up to 6 ticks later. 1.8.9 and 1.7.10 (`EntityPlayerSP.onLivingUpdate`) always set 7. Which taps count is up to [Sprint: Double Tap](#sprint-double-tap-sprint_start-client-feel). The double tap that starts flying keeps its 7 ticks in every version.
- **Operator Items Tab** (`operatorItemsTab`). 26.4.1 shows the page with command blocks, barriers, and the like to operators in creative mode who have turned the option on. 1.8.9's client cannot know its permissions on a server, so the option alone decides. It shows the command block, the minecart with one, and the barrier, also next to 1.8.9's pages.
- **Left Main Hand** (`mainHand`). 26.4.1 draws the main hand on the left, both for the player and, because clients tell the server (`ServerboundClientInformationPacket`), for everyone else. Attacks and clicks stay the same. `OwnHands` tells the server with `OffhandPayload`, which passes it on with `HandsPayload`. It works without Offhand too.
- **Auto-Jump** (`autoJump`). 26.4.1 (`LocalPlayer.updateAutoJump`) looks ahead after every move of a player on the ground: if something within the next 7 ticks of walking is higher than half a block and not higher than a jump, including Jump Boost, and there is room above it and the player, the player jumps in the next tick. `AutoJump` does the same. 26.4.1 does not jump from honey, which 1.8.9 does not have.
- **Interface Volume** (`soundCategory.ui`). 26.4.1 plays the sounds of buttons and of messages with a volume of their own. `InterfaceVolumeMixin` applies the option to the sounds whose names start with `gui.` or `ui.toast.`, on top of the master volume.
- **Music Frequency** (`musicFrequency`). 26.4.1 (`MusicManager.MusicFrequency`) limits the breaks between songs to 20 minutes, to 10, or lets them always be 5 seconds; a change draws a new break. `MusicFrequency` does it for 26.4.1's [Background Music](#background-music-music-display) and for 1.8.9's, whose breaks "Default" leaves alone. Music that ends another kind of music, as in the End, comes as soon as before.
- **Music Toast** (`musicToast`). 26.4.1 (`NowPlayingToast`) shows the name of the song, with notes that change their color, in the pause menu as long as it plays, or also for 5 seconds after it starts. `SongToast` does it for the music of both versions. The names, with their composers, are texts of 26.4.1, so they come from the player's copy or from Mojang's servers like the other [newer files](#newer-sounds-and-textures); without them, the message has what the file is called there, such as "Sweden". 1.8.9's files have other names; `SongNames` knows which song each of them is, as their lengths are equal to a tenth of a second.
- **Sound Device** (`soundDevice`). 26.4.1 (`SoundEngine`, `Library.init`) opens the chosen device, and the system's if there is none with that name, and starts all sounds again when the option changes. 1.8.9 always opens the system's. `SoundOutput` does it through 1.8.9's LWJGL, which reads and writes names in UTF-8 although OpenAL Soft uses the code page of Windows, so names with other letters than English ones would not work. The name belongs to the computer: it is saved in `config/version.json` also while OneConfig manages the other options. Devices that are plugged in while the game runs are in the list when the settings open the next time. When a song begins in the very moment in which the game loads its resources again, 1.8.9 cannot read it, fails to close the device, and then cannot open any until the next start; `SoundOutput` closes what was left open first. Without the mod, the game stays silent.
- **Directional Audio** (`directionalAudio`). 26.4.1 asks OpenAL Soft for HRTF. 1.8.9 has OpenAL Soft 1.15.1, which cannot be asked, but reads a file with settings whenever it starts. With the option, `SoundOutput` writes `config/version-openal.conf` and points the variable `ALSOFT_CONF` of the game's own process to it. That version only has measurements for 44100 Hz, which Windows often only offers through DirectSound, so the file also asks for that. It changes nothing in the system or for other programs.
- **Menu Background Blur** (`menuBackgroundBlurriness`). 26.4.1 (`Screen.extractBlurredBackground`, `blur.json`) gives each pixel the average of those around it, three times from side to side and up and down, with a radius of 0 to 10, 5 by default. `MenuBlur` does the same with a small shader. As there, containers, books, signs, and command blocks do not blur the world. It needs framebuffers and OpenGL 2.1.
- **High Contrast** (`highContrast`). 26.4.1 puts its resource pack `high_contrast` over all others: buttons and sliders are black with turquoise edges, or violet ones if they cannot be used, with a dark green below the mouse; menus and lists are black with yellow lines between them; and tooltips have a turquoise edge. `HighContrast` paints the same colors over 1.8.9's textures itself, with its own signs for the lock and the language, so nothing has to be downloaded and the hotbar in the same texture stays. 26.4.1's pack does not change containers either.
- **Monochrome Logo** (`darkMojangStudiosBackground`). 26.4.1 (`LoadingOverlay`) draws the logo in white on black instead of on red. 1.8.9's is red and black on white, drawn by Forge (`SplashProgress`) or by vanilla (`Minecraft.drawSplashScreen`), before there are mods. `DarkStart` therefore reads what the mod wrote into `config/version.json` the last time the options changed. Colors that the player has set in Forge's `splash.properties` stay.
- **Hide Splash Texts** (`hideSplashTexts`). 26.4.1 leaves out the yellow text on the title screen, as `TitleScreenMixin` does.
- **Panorama Speed** (`panoramaScrollSpeed`). 26.4.1 (`Panorama.extractRenderState`) multiplies how far the landscape behind the title screen has turned by the option. `TitleScreenMixin` counts the time of 1.8.9's in the same way.

### Keys

26.4.1 lets the player change keys that 1.8.9 has fixed in `Minecraft.runTick`: F1, F3, F4, each key that does something while F3 is held, and the middle mouse button that opens the menu of spectators. `GameKey` adds them to the controls, those with F3 in a category of their own, and tells vanilla the key that it expects. 1.8.9 has room for only one binding of each key, so they are not in its table, and take no key away from other bindings. The controls warn of a key that two of them have only if one can get in the way of the other: what needs F3 and what does not never can, and neither do the usual keys.

- F3+F, which should change the render distance, does nothing in 1.8.9 (`GameSettings.setOptionValue` has no case for it), and does not exist in 26.4.1 anymore, so there is no key for it. F3+S does the same as F3+T in 1.8.9 and stays as it is.
- If the key for the debug screen is another one than the one held for the others, it shows the screen when pressed, as in 26.4.1.
- While the mod is off, the usual keys count.

## Newer sounds and textures

`assets/version/newer_assets/features.json` lists the features that use sounds and textures of 26.4.1 which 1.8.9 lacks, and the files of each. The jar contains none of them; `com.urntt.version.client.assets` finds or downloads them, and `NewerAssetPack` gives them to the game as a resource pack above the mod's own and below the player's. Until then the game uses the mod's own files under the same names; only the features about textures that 1.8.9 has itself, such as [Block and Item Textures](#block-and-item-textures-block_item_textures-display), have none. The sounds of 1.8.9 in the mod's `sounds.json` were chosen by comparing how the spectra of all of 1.8.9's sounds at several pitches change over time with those of the newer ones, and for armor by what they are the sound of.

- **Later.** Songs and languages are not among the files that the mod asks for at once. `NewerAssets.fetch` gets one of them when it is needed, once the player has allowed downloads. Without an answer, the mod still has to ask (`undecided`).
- **From an installed copy**, the sounds are found by their hash in the launcher's `assets/objects`, which all versions share, and the textures in the version's jar.
- **From Mojang's servers**, sounds are single files. Of the client's jar, only the bytes of the wanted entries are requested (`Range`), and the mod unpacks them. One request gets entries that are close to each other, with what lies between them.
- **Measured.** Unit tests cover damaged files, wrong answers, and an interrupted download with a server of their own. The game test sees the question, checks what the game uses without the files, downloads the real ones, and checks that the game then uses those.

## Game rules

The rules of 26.4.1 that 1.8.9 lacks (`NewerGameRule`). They are game rules in 26.4.1 too, so they are not features with versions: each world sets them with `/gamerule`, and their defaults keep 1.8.9's behavior. The names are the older ones, which 26.4.1 still converts when it loads a world (`GameRuleRegistryFix`), because 1.8.9's own rules look like them; the table lists 26.4.1's. All of them but `locatorBar` work on the server alone.

| Rule | 26.4.1 | Where 1.8.9 decides it |
| --- | --- | --- |
| `allowEnteringNetherUsingPortals` | `allow_entering_nether_using_portals` | Forge's `EntityTravelToDimensionEvent` |
| `blockExplosionDropDecay` | `block_explosion_drop_decay` | `Explosion.doExplosionB`: each block drops with a chance of 1 / size. Without an exploding entity, a block caused it |
| `commandBlocksEnabled` | `command_blocks_work` | `CommandBlockLogic.trigger` |
| `commandModificationBlockLimit` | `max_block_modifications` | `CommandFill.processCommand`, `CommandClone.processCommand` |
| `disablePlayerMovementCheck` | `player_movement_check`, the other way around | `NetHandlerPlayServer.processPlayer`: more than 10 blocks farther than the speed allows |
| `doImmediateRespawn` | `immediate_respawn` | The server acts at the end of the tick as if the player had clicked "Respawn"; 26.4.1 tells the client to skip the screen |
| `doLimitedCrafting` | `limited_crafting` | `ContainerWorkbench.onCraftMatrixChanged`, `ContainerPlayer.onCraftMatrixChanged`, see [Limited crafting](#limited-crafting) |
| `doVinesSpread` | `spread_vines` | `BlockVine.updateTick` |
| `doWeatherCycle` | `advance_weather` | `World.updateWeatherBody`, `WorldServer.resetRainAndThunder` |
| `drowningDamage` | `drowning_damage` | Forge's `LivingAttackEvent`, for players |
| `enderPearlsVanishOnDeath` | `ender_pearls_vanish_on_death` | `EntityEnderPearl.onUpdate`; a respawned player is a new entity, which `onImpact` then has to find |
| `fallDamage` | `fall_damage` | Forge's `LivingAttackEvent`, for players. Landing with an ender pearl counts as falling |
| `fireDamage` | `fire_damage` | Forge's `LivingAttackEvent`, for players |
| `fireSpreadRadiusAroundPlayer` | `fire_spread_radius_around_player` | `BlockFire.updateTick`, `BlockStaticLiquid.updateTick`. Fire out of reach waits instead of going out |
| `forgiveDeadPlayers` | `forgive_dead_players` | `EntityPigZombie.updateAITasks`, see [Angry mobs](#angry-mobs) |
| `globalSoundEvents` | `global_sound_events` | `WorldManager.broadcastSound`. In 26.4.1 the sound is then played near its source instead; its client has no such sound for the wither and the dragon, so nobody hears them there either |
| `lavaSourceConversion` | `lava_source_conversion` | `BlockDynamicLiquid.updateTick`, which only turns water into sources |
| `locatorBar` | `locator_bar`, since 1.21.6 | Nowhere, see [Locator bar](#locator-bar) |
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
| `spectatorsGenerateChunks` | `spectators_generate_chunks` | `PlayerManager`, see [Spectators and chunks](#spectators-and-chunks) |
| `tntExplodes` | `tnt_explodes` | `BlockTNT`, `EntityTNTPrimed.explode`, `EntityMinecartTNT`, and `BlockDispenser.dispense` |
| `tntExplosionDropDecay` | `tnt_explosion_drop_decay` | As `blockExplosionDropDecay`, for TNT and TNT minecarts |
| `universalAnger` | `universal_anger` | `EntityAIHurtByTarget.shouldExecute`, see [Angry mobs](#angry-mobs) |
| `waterSourceConversion` | `water_source_conversion` | `BlockDynamicLiquid.updateTick` |

- **Differences.** With `tntExplodes` off, flint and steel used on TNT lights a fire next to it; in 26.4.1 it does nothing. A hardcore world has no immediate respawn, because "Respawn" deletes the world in 1.8.9.
- **Not here.** Rules about things 1.8.9 does not have (raids, patrols, wandering traders, wardens, phantoms, freezing, elytra, chains of command blocks), rules 1.8.9 has already (such as `keepInventory`, and for `show_advancement_messages` the setting `announce-player-achievements`), and `max_minecart_speed` and `projectiles_can_break_blocks`.
- **Measured.** Each rule on and off: for example, TNT, a TNT minecart, a creeper, a ghast's fireball, and a bed drop between a sixth and a third of the blocks they destroy, and all of them once their own rule is off.

- **All at once.** `/version gamerules <version>` sets all of them to what 26.4.1 or 1.8.9 starts with (`NewerGameRule.newerDefaultValue`, `defaultValue`). The presets of the settings screen leave the rules alone, because these belong to the world.

### Limited crafting

- **26.4.1** (`RecipeCraftingHolder.setRecipeUsed`, `ServerRecipeBook`): with the rule, nothing comes out of a grid whose recipe the player has not unlocked. An advancement for each recipe unlocks it, nearly always when the player gets one of the ingredients; a boat's when they enter water, a chest's when 10 slots of their inventory are in use, and a crafting table's at once. Making something unlocks it, too. Recipes that depend on what is put in, such as those of fireworks and repairs, need no unlocking. Players unlock recipes with and without the rule.
- **Here.** `recipe_unlocks.json` holds what 26.4.1's advancements ask for, for 1.8.9's recipes. Recipes that it does not list, such as those of other mods and that of the enchanted golden apple, are unlocked by any of their ingredients (`Unlocks`). Forge keeps the unlocked ones with the player (`KnownRecipes`). `LimitedCraftingMixin` takes the result out of the grids of the inventory and the crafting table, and tells the client, which finds the result by itself. A client with the mod knows what is unlocked (`RecipesPayload`), so it shows no result, and its [Recipe Book](#recipe-book-recipe_book-client-feel) lists only that while the rule is on. 26.4.1's book always does, which is [New Recipes](#new-recipes-new_recipes-display) here. [`/recipe`](#recipe-command-recipe_command-server-rule) changes what is unlocked. Crafting windows of other mods are not limited.
- **Measured.** That each of 1.8.9's recipes can be unlocked; what comes out of the grid on both sides without the rule, for a locked recipe, after getting what unlocks it, for repairs and fireworks, and with a client without the mod; a boat, a chest, and making something; the book; and what is still unlocked after a death and in the world that is opened again.

### Angry mobs

- **1.8.9**: wolves, iron golems, endermen, and zombie pigmen go for whoever hurts them (`EntityAIHurtByTarget`), and forget players who die. Only zombie pigmen remember for 20 to 40 seconds who it was, even after a respawn, and while they are angry, they also go for the nearest player (`EntityPigZombie.AITargetAggressor`).
- **26.4.1** (`NeutralMob`, `ResetUniversalAngerTargetGoal`): with `universal_anger`, a mob that a player hurts forgets who it was and goes for any player it sees for the next 20 to 39 seconds, and then stays with that one. Wolves and zombified piglins make others of their kind within their range angry, too. No other mob goes for the player who hurt it then, either (`HurtByTargetGoal`). With `forgive_dead_players`, all angry mobs within 32 blocks calm down when the player they are after dies.
- **Here.** `NeutralMobs` gives the four mobs the same goals (`UniversalAnger`); zombie pigmen keep 1.8.9's count. The one that endermen get comes before their own goals, because `AIFindPlayer` takes up whoever they see in every third tick and lets go of them in the next, so that no goal after it ever gets its turn. 26.4.1 saves the anger with the mob; here, only that of zombie pigmen is, as in 1.8.9.
- **Measured.** Whom two mobs of each kind go for when a player hits one of them and is then out of reach while another player stands next to them, with and without the rule; and whether a mob hunts a player who died and is back.

### Spectators and chunks

- **1.8.9** (`PlayerManager`): a spectator loads and generates chunks like anyone else.
- **26.4.1** (`ChunkMap.skipPlayer`): without `spectators_generate_chunks`, spectators do not count. They only see what is loaded for others.
- **Here.** `WatchedChunkMixin` puts off loading a chunk (`PlayerManager.PlayerInstance`) for as long as only ignored spectators would see it, and lets go of it when the last other player leaves; spectators then see it no longer. What is loaded without players stays visible, such as the chunks around the spawn. Chances for blocks to grow and [Simulation Distance](#options) leave these spectators out, too. 1.8.9 does not expect players where nothing is loaded: it loads a chunk to look for lava in it, takes players out of the world with the chunk that they are in, and only updates those with chunks around them, which also sends them chunks. `SpectatorMoveMixin`, `LoadedChunksMixin`, `UnloadedChunkMixin`, and `SpectatorUpdateMixin` change that for these spectators. Who joins or changes the world far out still loads the one chunk they are in.
- **Measured.** What the server has loaded and the client sees: for a spectator who flies far out with and without the rule, around the spawn, next to another player who comes, leaves, and returns, just outside what that player keeps loaded, and after changes of the game mode and the rule; what something loads only for a moment, and what a spectator who joins far out does; that a flight makes no new chunks; and that the server still updates a spectator where nothing is loaded.

### Locator bar

- **26.4.1** (`ServerWaypointManager`, `WaypointTransmitter`, `contextualbar.LocatorBar`): each server tick, the server tells the players of a world what has changed about where the others are: the block of those whose chunk the player's client has, otherwise the chunk, and only the direction from 332 blocks on. Nobody is told of players who sneak, are invisible, wear a pumpkin or a head, or carry the one who asks. Spectators see everyone and are only seen by each other. The bar shows a dot for everyone at most 60 degrees to either side, in the color of their team or one made from their id, with one of four pictures for the distance. An arrow points up or down at someone nearby who is above or below the screen; for all others, it is the horizon that counts.
- **Here.** `Locator` does this on the server and sends what is new to players with the mod (`LocatorPayload`); `LocatorBar` draws it. As in 26.4.1, the experience is shown instead for 5 seconds after it changes or a player opens an anvil or enchanting table, and the jump of a horse while it is charged. The two attributes for the ranges, `/waypoint`, and the second style are left out. The rule is off by default, because 1.8.9 tells nobody where players far away are.
- **Measured.** What the client is told and what it draws for a player ahead, 30 degrees and 59 degrees to the side, beyond 60 degrees, behind, above and below, and 100, 200, 300, and 340 blocks away; each way to hide; the colors with and without a team against 26.4.1's code; the experience, the jump, creative mode, and the main toggle.
