# version

## English

English | [中文](#中文)

A Forge mod for Minecraft: Java Edition 1.8.9 that lets you choose, for each part of how the game feels, which Minecraft version it behaves like, and combine the choices freely.

This is the Minecraft 1.8.9 Forge counterpart of [version](https://github.com/urntt/version), which brings the feel of 1.8.9 and 1.7.10 to the latest Minecraft release on Fabric. This mod goes the other way: it brings newer behavior to 1.8.9.

**This mod is in development.** There is no release to download yet.

- Every feature can be set on its own to the behavior of 1.8.9 or of 26.4.1, some also to that of 1.7.10, and presets set all of them at once. [docs/behavior.md](docs/behavior.md) describes each one.
- Everything starts on 1.8.9's own behavior, so installing the mod changes nothing until you choose.
- The mod works on its own in singleplayer and on servers. Servers can install it too: they then apply the server-side rules to every player and suggest their settings to players who have the mod, who can follow or decline each suggestion.
- The mod works together with [OptiFine](https://optifine.net/), tested with HD U M5. OptiFine lets your clicks aim where the camera looks by itself, so Targeting Delay then changes nothing.

## Risks

**Read this before using the mod in multiplayer.**

- **Anti-cheat.** Many features change how your player moves, when your attacks happen, which entities your hits reach, or how you collide with blocks. Servers that run anti-cheat systems expect a 1.8.9 client to move like 1.8.9. They may detect the difference and set your movement back, kick you, or ban you, and some features give an advantage that breaks a server's rules. The mod does not try to hide itself from or bypass any anti-cheat. Check each server's rules first, and use it in multiplayer at your own risk.
- **Disabled on servers by default.** On servers without the mod, every feature that changes movement, timing, hit detection, or server-side rules stays off until you allow the server in the multiplayer settings. Features that only change what you see or hear are not limited. In OneConfig mode, the mod is off until you turn it on there, and then applies on every server.
- **Disagreeing with the server.** If you choose a different version than the server uses, or decline a server's suggestion, your game and the server work by different rules. Expect rubber-banding, blocks that reappear, hits that do not count, or getting stuck.
- **Server-side rules affect everyone.** On a server or in a world where the server-side features are on, they change the rules for every player and every mob.
- **Not the newer game.** The newer behavior is reproduced inside 1.8.9, not by running newer code, so some details cannot be identical.
- **Other mods.** Mods that change the same things, such as combat, animation, or protocol mods, may conflict with this one.

## Features

| Feature | Kind | 1.8.9 | 26.4.1 | 1.7.10 |
| --- | --- | --- | --- | --- |
| Velocity Cutoff | Client feel | Each axis of your speed is set to 0 on its own below 0.005 blocks per tick, so your highest jump is 1.24919 blocks. | Your horizontal speed is set to 0 below 0.003, and your vertical speed below 0.003, so your highest jump is 1.25220 blocks. | As 1.8.9. |
| Collision Order | Client feel | Blocks stop your movement up and down first, then east and west, then north and south. | Up and down first, then along the axis you move farther along. Moving diagonally into a corner leaves you in a different place. | As 1.8.9. |
| Step-Up | Client feel | You are lifted 0.6 blocks from where you were before the move, so landing right next to a full block steps you onto it. | The tops of nearby blocks are tried from where you land, so you stay in front of a full block. | As in 1.8.9, but only onto blocks up to 0.5 high. |
| Sneak Edge | Client feel | Sneaking only holds you on edges while you are on the ground, and lets you walk down onto anything up to one block below. | You may only walk down 0.6 blocks while sneaking, also just after leaving the ground. | As 1.8.9. |
| Ground Block | Client feel | The block under your center decides how slippery the ground is, even if you stand on another one. On the edge of ice with your center over air, you slide no farther than on other blocks. | The block that actually holds you up decides it. | As 1.8.9. |
| Ladder Jump | Client feel | Only walking into a ladder climbs it. | Holding jump climbs it too. | As 1.8.9. |
| Position Updates | Client feel | Your game tells the server where you are after you move 0.03 blocks, or once a second. | After 0.0002 blocks, or once a second. | As 1.8.9. |
| Sprint: Walls | Client feel | Touching any wall stops sprinting. | Only running into a wall stops it; brushing along one at a small angle does not. | As 1.8.9. |
| Sprint: Slow Input | Client feel | Sneaking or using an item, for example drawing a bow, stops sprinting. | They only keep you from starting to sprint. | As 1.8.9. |
| Sprint: Blindness and Water | Client feel | Neither blindness nor shallow water stops sprinting, and you can start sprinting in shallow water. Blindness only keeps you from starting. | Both stop sprinting and keep you from starting. | As 1.8.9. |
| Sprint: Double Tap | Client feel | Double-tapping forward only starts sprinting on the ground, and only using an item cancels the first tap. | It also works in the air, and walking backward or sneaking also cancels the first tap. | As in 1.8.9, and letting go of sneak twice while walking works too. |
| Sprint: Time Limit | Client feel | Sprinting ends after 30 seconds, and you walk on unless you hold the sprint key. | You can sprint for as long as you like. | As 1.8.9. |
| Sneak Slowdown | Client feel | You are slow exactly while you hold the sneak key, also while flying. | You slow down a tick after you press the key and speed up again a tick after you let go, and sneaking does not slow you while flying. | As 1.8.9. |
| Sneak Eye Height | Server rule | Your eyes are 1.54 blocks high while sneaking, only 0.08 lower than standing. | 1.27 blocks. | 1.54 blocks for you, but 1.62 on the server, so your arrows start a little higher than you aim. |
| Sneak Hitbox | Server rule | Sneaking keeps you 1.8 blocks tall, so you do not fit under 1.5 blocks. | You are 1.5 blocks tall while sneaking. | As 1.8.9. |
| Swimming and Crawling | Server rule | You never swim or crawl: you stay standing when you sprint under water or end up in a gap one block high. | Sprinting under water makes you swim, and you crawl where you fit neither standing nor sneaking. | As 1.8.9. |
| Sprint-Flying | Client feel | Sprinting makes you fly twice as fast. | As 1.8.9. | Sprinting does not make you fly faster. |
| Water Sinking | Client feel | You sink four times as fast, up to 0.1 blocks per tick. | You sink up to 0.025 blocks per tick, and not at all while sprinting. | As 1.8.9. |
| Diving | Client feel | The sneak key does nothing in water; you only sink. | It pulls you down, as strongly as the jump key pulls you up. | As 1.8.9. |
| Sprinting in Water | Client feel | The water slows you as much as when walking, so sprinting does not make you faster in water. | The water slows you less while sprinting, which almost doubles your speed in water. | As 1.8.9. |
| Water Currents | Client feel | Flowing water always pushes you with its full strength along the flow. | It pushes you less where it is shallower than 0.4 blocks or where the flows you touch disagree, for example at the edge of a current. | As 1.8.9. |
| Ladders in Water | Client feel | Walking into a ladder in water does not climb it. | It climbs as on land. | As 1.8.9. |
| Trapdoors on Ladders | Client feel | You stop climbing below the trapdoor. | An open trapdoor that is on the same side as the ladder below can be climbed like it. | As 1.8.9. |
| Fluid Box | Client feel | Water counts only where its block reaches the middle of your body, more than 0.4 blocks from your feet and head, at any depth, even below your feet; lava also only more than 0.1 blocks in from your sides. | Any water or lava that reaches above your feet touches you. | As 1.8.9. |
| Jumping in Fluids | Client feel | Holding jump in water or lava always swims up, also where it is shallow. | You jump from the ground where the water or lava reaches 0.4 blocks above your feet or less. | As 1.8.9. |
| Leaving Fluids | Client feel | At a wall with room above, you are lifted out of water or lava without jumping. | Only while you jump or swim. | As 1.8.9. |
| Shallow Lava | Client feel | Shallow lava slows your falling and rising as much as deep lava. | Lava 0.4 blocks deep or less slows them less, and you sink a little faster. | As 1.8.9. |
| Lava Currents | Client feel | Flowing lava does not push you. | It pushes you slowly along the flow. | As 1.8.9. |
| Soul Sand | Client feel | Every soul sand block you touch slows you, so walking on the seam between two slows you twice. | Only the block you stand on slows you, once. | As 1.8.9. |
| Blocks Along a Move | Client feel | Only the blocks you are in after a move act on you, so a fast move through a cobweb, a ladder, or a vine passes them by. | Every block along the move acts on you: a cobweb you pass through stops you, and it or a climbable block takes away your fall. | As 1.8.9. |
| Entity Pushing | Server rule | Mobs push each other apart from 0.2 blocks away. Nothing pushes you. | Mobs push each other apart when they touch, except on ladders. Mobs and other players also push you. | As 1.8.9. |
| Sneak Camera | Display | The camera moves to your eye height at once, for example when you start sneaking. | It glides there over a few ticks. | It moves down within a tick when you sneak, and back up over a few ticks. |
| Bobbing Pitch | Display | View bobbing also tilts the camera up or down while you are in the air, more the faster you rise or fall. | It does not. | As 1.8.9. |
| Hurt Tilt | Display | The camera always tilts the same way when you are hurt. | The tilt depends on where the hit came from. In singleplayer and on servers with this mod only, because other servers do not tell. | As 1.8.9. |
| Targeting Delay | Client feel | Your clicks aim where you looked at the last tick, so right after a quick turn you can still hit what you turned away from. | Your clicks aim where the camera looks. | As 26.4.1. |
| Raw Mouse Input | Display | The game reads how far the cursor moved, so your system's pointer speed and "Enhance pointer precision" apply. | The game reads how far the mouse itself moved, whatever the pointer settings are. | As 1.8.9. |
| Cinematic Camera Timing | Display | The cinematic camera follows the mouse once per tick, so the view starts turning up to a tick after you move the mouse. | It follows every frame, from the frame you move the mouse in. | As 1.8.9. |
| Bobbing Timing | Display | View bobbing follows your speed right after you move. | It follows a tick later. | As 1.8.9. |
| Targeting Margin | Client feel | Every entity counts as 0.1 blocks bigger on each side when you aim at it. | Only the entity's own box counts. | As 1.8.9. |
| Creative Reach | Client feel | In creative mode you reach entities up to where you look into the last block of air within 5 blocks, which is 4 to 5 blocks away. | Always up to 5 blocks. | As 1.8.9. |
| Delay After a Miss | Client feel | After a click that hits nothing, holding attack does nothing for 10 ticks, and a second click within the same tick is lost. | As 1.8.9. | A click that hits nothing has no consequences. |
| Blocks Behind Entities | Client feel | When an entity out of reach is in front of a block within reach, you target nothing. | As 1.8.9. | You target the block. |
| Mob Movement | Client feel | Mobs only follow the server. | As 1.8.9. | Your game moves mobs by their speed itself, so they fly off at once when they are hit, and the server corrects them. |
| Movement of Others | Client feel | Players and mobs move straight to the newest position from the server, in 3 ticks, so stops, turns, and jumps look different. | They follow every position the server sent, one after the other, players in 2 ticks. | As 1.8.9. |
| Hand Dip | Display | Your hand stays up after a swing. | It dips, and rises again as your attack charges. | As 1.8.9. |
| Attack Cooldown | Server rule | Every hit deals full damage, however quickly you click. | A hit deals less damage, down to a fifth, until your attack has charged: 0.25 seconds with an empty hand, about 0.6 with a sword, and 1 with a diamond axe. A bar below the crosshair, or a sword next to the hotbar, shows how far it has charged. | As 1.8.9. |
| Sweeping | Server rule | A sword's hit only hurts its target. | On the ground, unless you sprint, a sword's hit also hurts those within a block of the target by 1 and knocks them back. | As 1.8.9. |
| Critical Hits | Server rule | A falling hit is critical even while you sprint. | Not while you sprint, and only with a charged attack. | As 1.8.9. |
| Knockback | Server rule | Hits push their target up in the air too; knockback resistance is a chance to ignore a push; sprinting and the Knockback enchantment add their push on top, with a little lift. | Hits only lift a target on the ground; resistance weakens every push; the further push of sprinting needs a charged attack. | As 1.8.9, but a player who is hit keeps the speed on the server, so the hits of a combo add up and push further. |
| Attack Exhaustion | Server rule | A hit costs 0.3 exhaustion. | 0.1 exhaustion. | As 1.8.9. |
| Weapon Damage | Server rule | Swords add 4, axes 3, pickaxes 2, and shovels 1 to your damage, plus 0 for wood and gold, 1 for stone, 2 for iron, and 3 for diamond. | Axes add 6 for wood and gold and 8 for the others. Swords add 3, pickaxes 1, and shovels 1.5, plus the same for the material. A change applies when you next take the weapon in hand. | As 1.8.9. |
| Sharpness | Server rule | Sharpness adds 1.25 damage per level. | 1, plus 0.5 per level above I. | As 1.8.9. |
| Strength and Weakness | Server rule | Strength multiplies your attack damage by 1 + 1.3 per level; Weakness takes 0.5. | Strength adds 3 per level; Weakness takes 4. | As 1.8.9. |
| Armor | Server rule | Each armor point takes 4% of any hit. | Armor takes less of a big hit, except that the toughness of diamond armor helps. | As 1.8.9. |
| Protection Enchantments | Server rule | The armor's protection enchantments add up with a random part, to at most 80% less damage. | A fixed amount per level, to at most 80%. | As 1.8.9. |
| Natural Regeneration | Server rule | From 18 food you heal 1 health every 4 seconds for 3 exhaustion; full food does not heal faster. | Full food heals quickly from saturation; the slow healing costs 6 exhaustion. | As 1.8.9. |
| Enchanted Golden Apple | Server rule | Regeneration V for 30 seconds and Absorption I, plus Resistance and Fire Resistance. | Regeneration II for 20 seconds and Absorption IV, plus the same. | As 1.8.9. |
| Sword Blocking | Server rule | Using a sword blocks: you take about half the damage, before armor. | Swords cannot block. Servers do not hear of your right-clicks with a sword then, so what they or other mods bind to those does not work either. | As 1.8.9. |
| Fishing Rod Hits | Server rule | A bobber hurts the mob it hits by 0, which knocks it back, and then hooks it. Players ignore damage of 0, so they are neither pushed nor hooked, as in vanilla 1.8.9. | The bobber only hooks what it hits. | As 1.8.9. |
| Fishing for Items | Server rule | A bobber flies through dropped items. | It hooks them, and reeling in pulls them to you. | As 1.8.9. |
| Punch Resistance | Server rule | An arrow from a bow with Punch pushes everyone equally far. | It pushes those who resist knockback less, and iron golems not at all. | As 1.8.9. |
| Falling Through Water | Server rule | Water takes away your fall if you are in it when a tick ends, so a fast fall through a thin layer of it can still hurt. | Water you pass through within a tick takes it away too. | As 1.8.9. |
| Fall Damage | Server rule | The way you fall in the tick you land in does not count, and the damage is rounded up. | The whole fall counts, and the damage is rounded down. | As 1.8.9. |
| Air Refill | Server rule | Above the water, you get all of your air back at once. | You get it back bit by bit, all of it within 3.75 seconds, and under water too with Water Breathing. | As 1.8.9. |
| Arrows in Water | Server rule | Arrows keep 60% of their speed each tick in water. | As 1.8.9. | 80%, so they go twice as far. |
| Food in Peaceful | Server rule | Peaceful difficulty restores health and food. | As 1.8.9. | Only health. |
| Position Precision | Server rule | The server tells you where others are to 1/32 of a block, once they moved by 1/8 along an axis, so you see them up to 1/8 of a block off. | To 1/4096 of a block, at almost every move. Players without this mod get 1/32. | As 1.8.9. |
| Ender Pearl Cooldown | Server rule | At once. In creative mode you cannot throw any. | After one second, which a bar on the item shows. Creative mode can throw them too. | As 1.8.9. |
| Soft Landing | Server rule | No, landing on them hurts like any block. | Hay bales take away 80% of the damage, and beds halve the height you fell. | As 1.8.9. |
| Bouncy Beds | Server rule | No. | Yes, lower than slime blocks do, unless you sneak. | As 1.8.9. |
| Slime Block Bounces | Server rule | You bounce as fast as you fell. Dropped items stay on slime blocks. | You bounce a little higher, by where in the tick you landed. Dropped items bounce too. | As 1.8.9; there are no slime blocks. |
| Bed Respawn Point | Server rule | Once you have slept in it. | As soon as you click it, by day too. | As 1.8.9. |
| Monster Spawn Light | Server rule | At most light level 7, so torches protect a small area. | No light from blocks at all, except in the Nether. A torch protects everything it lights. | As 1.8.9. |
| Experience Orb Merging | Server rule | No, each stays an entity of its own, and many of them slow the game down. | Orbs of the same value merge. You still collect them one by one. | As 1.8.9. |
| Editing Signs | Server rule | No. | Yes, with a right click. Signs that run commands stay as they are. | As 1.8.9. |
| Chat Length | Server rule | 100 characters. | 256 characters. Works where the server is known to accept it. | As 1.8.9. |
| Locate Command | Server rule | There is no such command. | /locate structure tells where the nearest village, stronghold, or other structure is. | As 1.8.9. |
| Tick Command | Server rule | There is no such command. | /tick freezes the world, moves it step by step, slows it down, or speeds it up. Players can still move. | As 1.8.9. |
| Advancements | Server rule | A fixed list of achievements. | Trees of advancements, which data packs can add to. The key L opens them. Players without the mod keep the achievements. | As 1.8.9. |
| Execute Subcommands | Server rule | /execute <entity> <x> <y> <z> [detect ...] <command>. | Also as, at, positioned, facing, if, unless, store, and run, in any combination, and @s for the one who runs the command. | As 1.8.9. |
| Newer Target Selectors | Server rule | @p, @a, @r, and @e with options such as r=5, c=1, and lm=10. | Also @s and @n, and options such as distance=..5, limit, sort, tag, nbt, and scores. They can have spaces. | As 1.8.9. |
| Coordinates with ^ | Server rule | Only numbers and ~. | ^left ^up ^forward also go where the one who runs the command looks. The old form of /execute does not have them. | As 1.8.9. |
| Newer Command Forms | Server rule | Effects and blocks by numbers, experience with /xp. | Also /effect give and clear with infinite, /experience add, set, and query, and blocks such as wool[color=red] in /setblock, /fill, /clone, and /testforblock. | As 1.8.9. |
| Data, Item, and Tag Commands | Server rule | /entitydata and /blockdata only add to what is there. | /data reads, changes, and removes values by their path, /item changes any slot, and /tag gives entities tags. | As 1.8.9. |
| Entity Commands | Server rule | There are no such commands. | /attribute, /damage, /ride, /rotate, /swing, and /spectate, for 1.8.9's attributes and kinds of damage. | As 1.8.9. |
| World Commands | Server rule | There are no such commands. | /fillbiome changes biomes, /forceload keeps chunks loaded, and /place puts one of 1.8.9's trees, structures, or other features there. | As 1.8.9. |
| Functions | Server rule | Only in command blocks. | /function runs a file of commands in the world's datapacks folder, and /schedule does later. /return and /random go with them. | As 1.8.9. |
| Team Commands | Server rule | /scoreboard teams. | Also /team, with which teams can stop pushing others if Entity Pushing is 26.4.1's, and /teammsg to talk to the own team. | As 1.8.9. |
| Boss Bar and Sound Commands | Server rule | There are no such commands. | /bossbar shows your own bars, /stopsound ends sounds, and /stopwatch measures time. Only players with the mod see the bars. | As 1.8.9. |
| Offhand | Server rule | Players only use one hand. | Right-clicking uses the item in the offhand if the one in the main hand does nothing. A sword then only blocks if neither does anything. | As 1.8.9. |
| Boats | Server rule | One passenger. The boat turns to where they look, and breaks when it hits something fast. | Room for two. The left and right keys each move one oar, and the boat is faster and does not break. The passenger in front rows. | As 1.8.9. |
| Glowing Entities | Server rule | Nothing glows. | Entities glow by command, and those that glow on newer servers show it, too. | As 1.8.9. |
| Levitation and Slow Falling | Server rule | They do not exist. | They do. On a server, only players who have the mod can get them. | As 1.8.9. |
| Mending | Server rule | It does not exist. | Librarians sell it, and you can fish for it. | As 1.8.9. |
| Sweeping Edge | Server rule | It does not exist. | Enchanting tables offer it. It only works while Sweeping is 26.4.1, too. | As 1.8.9. |
| Walking Enchantments | Server rule | They do not exist. | They do. Librarians and fishing give Frost Walker, only commands and creative mode give the others. | As 1.8.9. |
| Curses | Server rule | They do not exist. | They do. Librarians and fishing give them. | As 1.8.9. |
| Lingering Potions | Server rule | They do not exist. | The creative inventory has one of each. Brewing them takes dragon's breath. | As 1.8.9. |
| Tipped Arrows | Server rule | They do not exist. | Eight arrows around a lingering potion make them. Infinity does not spare them. | As 1.8.9. |
| Mining Fatigue | Server rule | Levels III and IV slow breaking ten times as much as in 26.4.1. | Each level multiplies the breaking speed by 0.3. | Each level takes away 20% of the speed, so level V stops you. |
| Ladder Shape | Server rule | Ladders are 2/16 of a block thick. | 3/16 thick. | As 1.8.9. |
| Lily Pad Shape | Server rule | Lily pads are the whole block wide and 0.25/16 high. | 14/16 wide and 1.5/16 high. | As 1.8.9. |
| Farmland Shape | Server rule | Farmland collides as a whole block, so you stand 1/16 above it. | You stand on its top, 15/16 high. | As 1.8.9. |
| Pane and Bars Shape | Server rule | A glass pane or iron bars that connect to nothing are a cross the whole block wide. | They are a thin post. | As 1.8.9. |
| End Portal Frame Shape | Server rule | The eye on an end portal frame is 6/16 wide, and the outline leaves it out. | It is 8/16 wide. | As 1.8.9. |
| Brewing Stand Shape | Server rule | A brewing stand's base is the whole block wide, and its outline is only the base. | The base is 14/16 wide. | As 1.8.9. |
| Cauldron Shape | Server rule | A cauldron's floor is 5/16 high, with no gaps under it. | The floor is 4/16 high, on legs. | As 1.8.9. |
| Hopper Shape | Server rule | A hopper has a solid base 10/16 high, with the bowl's floor on it. | It has a narrow funnel below a bowl whose floor is 11/16 up. | As 1.8.9. |
| Anvil Shape | Server rule | An anvil is one box, 12/16 wide. | It has a base, a waist, and a top 10/16 wide. | As 1.8.9. |
| Carpets and Cakes | Server rule | Carpets are 1/16 high, and cakes 8/16. | As 1.8.9. | Carpets have no height to stand on, and cakes are 7/16 high. |
| Boxes of Blocks | Server rule | All blocks of a type share one box. The client, the server of a singleplayer world, and the drawing of chunks change it at the same time, so you can fall into slabs and stairs, and chests and anvils can have the box of another one. | Each has its own. | As 1.8.9. |
| Free Trapdoors | Server rule | Only at the side of a block. They fall when that block is gone. | Anywhere, also on the floor, below a ceiling, and in the air next to other blocks. | As 1.8.9. |
| Placing Without Support | Server rule | They need a solid block below to be placed, and flower pots fall without it. | They can be placed anywhere, also in the air next to other blocks. | As 1.8.9. |
| Attaching to Glass | Server rule | Mostly opaque blocks. Glass, ice, sea lanterns, and other see-through blocks do not. | Every block whose face there is whole, such as glass, except leaves. | As 1.8.9. |
| Chests Side by Side | Server rule | All chests next to each other, so there is no place next to a large one. | The ones that you put next to each other without sneaking. Others stay apart, also next to a large one. Sneak and click a chest to put one next to it. | As 1.8.9. |
| Waterlogged Blocks | Server rule | A block takes the place of water, and rails are washed away. | A block put into a water source keeps the water, which flows out of it. Buckets fill and empty blocks, unless you sneak. Broken ones leave the water behind. | As 1.8.9. |
| Aiming at Crops | Client feel | Your crosshair only hits the lowest 4/16 of a crop's block, at any age. | It hits crops as high as they look. | As 1.8.9. |
| Aiming at Fences and Walls | Client feel | One box around every connection, so your crosshair also hits the empty corners between them. | Only the post and the parts it connects with. | As 1.8.9. |
| Aiming at Redstone Wire | Client feel | Your crosshair hits redstone wire anywhere on the floor of its block. | Only in the middle and on the sides it connects to. | As 1.8.9. |
| Aiming at Small Blocks | Client feel | Flowers are hit in the middle of the block, even if they are drawn beside it; torches, saplings, levers, tripwire hooks, vines on several sides, and rails on slopes in a bigger box. | Closer to how they look. | As 1.8.9. |
| Aiming With Full Buckets | Server rule | A full bucket ignores blocks you can walk through, so it pours behind grass and flowers. | It aims at what your crosshair is on, so it pours next to or on top of them. | As 1.8.9. |
| Outline of Stairs | Display | The outline goes around the whole block, although you aim at the steps. | It follows the steps. | As 1.8.9. |
| Mining While Using Items | Client feel | Mining stops while you use an item, and you cannot use one while mining. | As 1.8.9. | Holding attack keeps breaking blocks while you block, eat, or draw a bow, swinging your arm, and you can start to use an item while mining. |
| Spawner Mob | Display | A spawner draws every mob at the same size, lower in the cage. | Large mobs are shrunk to fit. | As 1.8.9. |
| Beacon Beam | Display | A beacon's glow is wider, the beam turns a little slower, keeps its width from afar, and ends at the top of the world. | It widens from afar and reaches far into the sky. | As 1.8.9. |
| End Portal Surface | Display | Sixteen layers on the portal's top only, whose texture shifts as you move, as if they lay deep below. | A pattern fixed on the screen, on the top and the bottom. | As 1.8.9. |
| Attack Sounds | Display | None. | Strong, sweeping, critical, and knockback hits and hits without damage sound different. On servers without the mod, you only hear your own hits. | As 1.8.9. |
| Armor Sounds | Display | None. | Putting on armor sounds like its material, for you and for others. | As 1.8.9. |
| Held Items in First Person | Display | Fishing rods are held like other items, a little higher; trapdoors and daylight detectors sit a little lower, and pressure plates higher. Furnaces, chests, and other blocks with a front show a side, and fence gates are turned. | Fishing rods are held lower and further in, and blocks with a front show it. | Items sit further left, most of all fishing rods and swords in a block-hit; blocks are turned by 90 degrees, so furnaces, pumpkins, and chests show their backs. |
| Held Items in Third Person | Display | Flat items in players' and mobs' hands face the other way than in 26.4.1, bows are larger, and fishing rods, fences, fence gates, buttons, anvils, carpets, and chests sit differently. Arms that block with a sword do not follow the head. | The positions since 1.9. | Every item sits differently, a fishing rod that is cast looks like a stick, and arms that block with a sword do not follow the head. |
| Sneaking Held Item | Display | A sneaking player's item slides along the arm, about half a pixel out of the hand. | It stays in the hand. | As 26.4.1. |
| Sneaking Bodies | Display | Your sneaking body is not drawn lower in third person and in the inventory; only other players are. | You are drawn 2/16 lower too. | As 1.8.9, but everyone is drawn 3/16 higher, so other players stand on the ground. |
| Hand Dip on Use | Display | Your hand only dips when a use changes the item or uses it up, so not when you block, eat, draw a bow, or cast a rod. | It dips at every use. | As 1.8.9. |
| Swing on Use | Display | Your arm only swings for clicks on blocks, fishing rods, and lighting creepers, so not when you throw an item, fill a bucket, or feed an animal. | It swings for most uses. Only you see these swings. | As 1.8.9. |
| Swing on Drop | Display | Your arm does not swing when you drop an item. | It swings. Only you see it. | As 1.8.9. |
| Hand on Item Changes | Display | Your hand goes down and up again whenever the item in it changes, such as after picking up more blocks. | As 1.8.9. | It stays up when only the count, name, or enchantments change. |
| Hand on Wear | Display | Your hand can go down and up again when only the durability of the item in it changes: with tools that have Unbreaking, when your game and the server disagree about it. | It stays up. | As 1.8.9. |
| Fishing Line | Display | In first person, the line starts at a fixed point near your eyes, whatever your field of view. | It starts at the tip of the rod on your screen. | In first person, the line starts further ahead of your eyes than in 1.8.9; in third person, slightly further from the body. |
| Hurt Tint | Display | Hurt and dying mobs and players turn 30% red. | As 1.8.9. | They turn 40% red. |
| Enchantment Glint | Display | Two layers of upright stripes move quickly against each other over enchanted items and armor. | One slow pattern of crossed stripes. | The stripes are wide and dim on held items, and bright in screens. |
| Potion Glint | Display | Those with an effect do. | Only enchanted ones do. | As 1.8.9. |
| Potion Colors | Display | The older colors, some of which are hard to tell apart. | Brighter colors that differ more. | As 1.8.9. |
| Particles of Several Effects | Display | All particles have one color, mixed from those of the effects. | Each particle has the color of one of the effects, and there are half as many. What others have is only known for sure in singleplayer and on servers with this mod. | As 1.8.9. |
| Block and Item Textures | Display | Its own textures. | The textures drawn anew for 1.14 and later. Chests, signs, beds, and armor change with them, and spawn eggs look like their mobs. | As 1.8.9. |
| Swing While Using Items | Display | The pose for blocking, eating, or drawing a bow stays still. | As 1.8.9. | The first-person swing turns the item in that pose. |
| Item Pickup | Display | An item that is picked up flies to half a block above the feet. | It flies to the middle of the body, 0.81 blocks above your feet. | An item you pick up flies to 1.12 blocks above your feet, but one that others pick up to half a block below their feet. |
| Thrown Items | Display | Snowballs, ender pearls, potions, and other thrown items are 1/8 of a block lower and mirrored. | They look as in your inventory. | As 26.4.1. |
| Fireballs | Display | The fireballs of ghasts are 2 blocks wide and those of blazes half a block, and they look equally bright from every side. | They are a quarter smaller, and darker from some sides. | As 1.8.9. |
| Dropped Items | Display | Dropped flat items touch the ground, and blocks stay 1/8 of a block above it. | All stay 1/16 above the ground, and flat copies in a stack are closer together. | Blocks touch the ground too, and stacks show other numbers of copies. |
| Flat Dropped Items | Display | Dropped flat items spin and have depth. | As 1.8.9. | With fast graphics, they are sprites that always face you. Fast graphics were an option, so presets leave this alone. |
| Air Bubbles | Display | Shown only underwater, and only those that are left. | Also shown while your air comes back, with empty bubbles for the air that is gone, and a sound when one pops. | As 1.8.9. |
| Effect Icons on the HUD | Display | The HUD shows no effects; they are only listed in the inventory. | Icons in the top right corner, beneficial ones above harmful ones. | As 1.8.9. |
| Effect List in the Inventory | Display | The inventory moves right while you have effects, and the list fills its left side. | The inventory stays in the middle, and the list is on its right, shortened when there is little room. | As 1.8.9. |
| Durability Bar | Display | A damaged item's bar goes from red to green through olive, over a dark track. | It goes from red to green through yellow. | As 1.8.9. |
| Tooltip Attributes | Display | Tooltips list attributes as blue "+N" lines, the item's own amounts with Sharpness counted, and say nothing about armor. | Green lines under a heading for the slot, with your own damage added; the attack speed, if Attack Cooldown is 26.4.1's; and the points of armor. | As 1.8.9. |
| Heart Flash | Display | Your hearts flash for a second after damage, and half a second if you heal in that time, with the lost hearts shown. | As 1.8.9. | They flash twice within half a second of damage, without the hearts you lost, and not when you heal. |
| Hunger Bar in Vehicles | Display | The hunger bar is hidden in every vehicle, also in boats and minecarts. | Only the health of a mount takes its place. | As 1.8.9. |
| Crosshair in Third Person | Display | The crosshair is drawn in third person too. | Only in first person. | As 1.8.9. |
| Chat Position | Display | The chat ends 28 pixels above the bottom of the screen, next to the hearts. | 40 pixels, above the hearts and the armor. | As 1.8.9. |
| Player List | Display | The list you see while you hold its key (Tab) shows only the players who are there, with their heads, and the server's header and footer. | As 1.8.9. | A grid with a slot for every player the server has room for, without heads, a header, or a footer. |
| Boss Bars | Display | One bar for all bosses, the health of the one drawn last. | One bar for each boss nearby, one below the other, purple for withers. | As 1.8.9. |
| GUI Scales | Display | Small, normal, large, and auto. Languages like Chinese only have even sizes. | Auto and every size that fits on the screen, as a number, in every language. | As 1.8.9. |
| Debug Keys | Display | No chunk borders and nothing to copy. F3 shows the debug screen when pressed. | F3+G shows chunk borders, F3+C copies your location as a command, F3+I the block or entity you look at, and F3+Q lists what works, as in 1.12 to 1.20. F3 alone works when released. | As 1.8.9. |
| Game Mode Switcher | Display | There is only the command /gamemode. | Hold F3 and press F4 to go through the modes, or use the mouse. Release F3 to get the mode. F3+N switches to spectating and back. | As 1.8.9. |
| Saved Hotbars | Display | Hotbars cannot be saved. | Hold C and press a number to save the hotbar, hold X and press it to load it. The keys can be changed in the controls. | As 1.8.9. |
| Creative Tabs | Display | Building blocks, decorations, redstone, transportation, and so on. | Building blocks, colored blocks, natural blocks, and so on, in 26.4.1's order. Saved hotbars have a page if Saved Hotbars is 26.4.1's, and tooltips name an item's pages. | As 1.8.9. |
| Trade List | Client feel | The arrows go through the trades one by one, and you put in the items yourself. | Click a trade in the list to select it. What it costs is put in for you, with the clicks you would need for it. A key (R) does so again. | As 1.8.9. |
| Recipe Book | Client feel | There is no such book. | A button opens the book. You can search it, and a click on a recipe puts what it takes into the grid, with the clicks you would need for it. A key (R) does so again. All recipes are known from the start. | As 1.8.9. |
| Command Hints | Display | The Tab key asks for the words that fit. | The list opens by itself once you pause. Up and Down select, Tab or a click fills in, Escape closes it. | As 1.8.9. |
| Pick Block From Inventory | Client feel | It only selects a block that is in your hotbar. | If the block is in the rest of your inventory, it swaps it into your hand. | As 1.8.9. |
| Armor Swapping | Client feel | Nothing. You have to take off the other piece first. | It swaps the two. | As 1.8.9. |

The kinds decide where a feature works:

- **Display** features only change what you see or hear, and always follow your own choice.
- **Client feel** features change how your player moves or when your input counts. On servers without the mod, the multiplayer mode decides whether they may work; servers with the mod suggest a version.
- **Server rule** features are computed by the server. They work in singleplayer, in worlds you open to LAN, and on servers with the mod; there, the server decides, and your game follows it.

## Options

The menus of 26.4.1 have options that 1.8.9 lacks. They and Swing on Clicks, which no version of the game has, are in a section of their own in the mod's settings, and start at the values at which 1.8.9 behaves. Presets leave them alone; they apply while the main toggle is on.

| Option | What it does |
| --- | --- |
| FOV Effects | How much sprinting, flying, speed, drawing a bow, water, and dying change the field of view. 1.8.9: 100%. |
| Distortion Effects | How much nausea and Nether portals distort the view. Below 100%, a green light at the edges of the screen shows nausea. 1.8.9: 100%. |
| Glint Speed, Glint Strength | How fast and how bright the enchantment glint is, while Enchantment Glint is 26.4.1's. |
| Attack Indicator | Where a bar or a sword shows how far your attack has charged, while Attack Cooldown is 26.4.1's: below the crosshair, next to the hotbar, or nowhere. |
| Swing on Clicks | Clicks while you block, eat, or draw a bow swing your arm too, on your screen only: they hit nothing, and the server is not told. Needs 1.7.10's Swing While Using Items. |
| Biome Blend | How many blocks around the colors of grass, leaves, and water are mixed from. 1.8.9: 3x3, up to 15x15. |
| Bold Outline | A bright line with a black border around the block you aim at. |
| Subtitles | The names of the sounds around you in the bottom right corner, with an arrow to those that are not in front of you. Works with the volume at zero. Sounds of other mods have no names unless those mods bring them. |
| Chat Drafts | A message you did not send is there again when you open the chat, in gray. Backspace deletes it at once. |
| Toggle Sneak | You sneak until you press the key again. |
| Toggle Attack, Toggle Use | The keys for attacking and using stay down until you press them again. Client feel: on servers without the mod only where the multiplayer mode allows it. |
| Left Main Hand | You hold things in your left hand, and the offhand is the right one. Other players with the mod see it if the server has the mod too. |
| Auto-Jump | You jump by yourself when you walk against something that is up to one block high. Client feel: on servers without the mod only where the multiplayer mode allows it. |
| Operator Items Tab | The creative inventory has another page with the command block, the minecart with one, and the barrier. |

## Usage

The mod adds these key bindings in **Options → Controls**; the first two are unbound by default:

- **Toggle version** turns the mod on or off and shows the new state above the hotbar. While it is off, everything behaves like 1.8.9.
- **Open version Settings** opens the configuration screen. **Mods → version → Config** opens it too.
- **Save Hotbar** (C) and **Load Hotbar** (X) work together with a number key in creative mode while Saved Hotbars is 26.4.1's. They do not take the key away from another binding that uses it too.
- **Swap Item With Offhand** (F) lets the hands change their items while Offhand is 26.4.1's on the server, and swaps a slot with the offhand if the cursor is on one. It leaves the key to other bindings too.
- **Repeat Last Recipe or Trade** (R) puts in what the recipe or trade you chose last takes once more, while Recipe Book or Trade List is 26.4.1's and that window is open. It leaves the key to other bindings too.
- **Advancements** (L) opens the advancements while they are 26.4.1's on the server, and also leaves the key to other bindings.

The configuration screen, from top to bottom:

- **Mode.** **Disabled**: every feature behaves like 1.8.9, and the toggle key changes nothing. **Custom**: the settings on the screen apply. **OneConfig**, only offered when [OneConfig](https://polyfrost.org/) is installed: the settings on the mod's OneConfig page apply. Until you choose a mode, OneConfig mode applies when OneConfig is installed and custom mode otherwise.
- **Presets.** **All 26.4.1**, **All 1.8.9**, and **All 1.7.10** set every feature at once. You can still change each one afterwards.
- **version.** The main toggle, the same one the toggle key switches.
- **One section per category**, with a button per feature that chooses its version. Its tooltip explains the feature, how the chosen version behaves, and its kind. Next to client feel and server rule features, **Follow Server** decides whether a server with the mod chooses the version for you (on by default). Turn it off to keep your own choice, even though your game and the server then disagree.
- **Options.** The [options](#options) that 1.8.9 lacks, as switches, lists, and sliders.
- **Newer Sounds and Textures.** How many of them are there; the button opens the screen described [below](#newer-sounds-and-textures).
- **Defaults**, **Reset to Default**, and **Multiplayer**, as in the author's other mods: the state of the main toggle a reset restores in singleplayer and on servers, whether every world or the first world after restarting the game starts from it, and the **Multiplayer Mode** (**Disabled** by default, **Whitelist**, or **Blacklist**) with its **Server List**, which decides on which servers without the mod the client feel and server rule features may work.

In OneConfig mode, the mod's own screen shows OneConfig's values greyed out, with a button that opens the mod's OneConfig page. That page has the main toggle, the presets, and the version and **Follow Server** setting of every feature. The main toggle, which is also the switch on the mod's card, is off at first, and the toggle key switches it. There are no defaults, reset rules, or multiplayer settings: once you turn the main toggle on, the features apply in singleplayer and on every server. Use OneConfig's profiles to vary them by server. The page is always in English, because OneConfig cannot draw Chinese. If you remove OneConfig, the custom settings apply until you install it again or choose another mode.

The mod's own settings are saved to `config/version.json` as soon as you change them, and OneConfig's to `version-oneconfig.json` in OneConfig's current profile. In singleplayer, and in worlds you open to LAN, the world follows your own choices; players who join your LAN world receive them as suggestions.

## Newer Sounds and Textures

Attack Sounds, Armor Sounds, Air Bubbles, Sweeping, Attack Cooldown, Enchantment Glint, Effect Icons on the HUD, Effect List in the Inventory, Boss Bars, Game Mode Switcher, Trade List, Recipe Book, Advancements, Offhand, Boats, Glowing Entities, Levitation and Slow Falling, Walking Enchantments, Lingering Potions, Tipped Arrows, Block and Item Textures, the option Distortion Effects, and the game rule `locatorBar` use sounds and textures of 26.4.1 that 1.8.9 does not have. They belong to Mojang, so the mod does not contain them. It gets them like this:

1. If a launcher has installed Minecraft 26.4.1 on your computer, the mod copies the files from there when the game starts. This works with the official launcher, and with others that keep their files in the same way next to the game's own.
2. Otherwise, the mod asks whether it may download them from Mojang's servers, as soon as you use one of these features. That is less than two megabytes; the whole game is not downloaded. You are asked once, and you can open the same screen from the settings at any time.
3. Without the files, you hear similar sounds of 1.8.9 and see simple textures drawn for this mod, and blocks and items keep the look of 1.8.9. Everything else works the same.

The files are kept in `newer-assets` in the game's folder. Delete that folder to remove them and to be asked again. Servers do not need any of this.

## Servers

A dedicated server with the mod applies the server rule features to everyone, and sends its versions of the client feel and server rule features to players who have the mod. Players without the mod can join too. Its settings are in `config/version-server.json`, which lists every feature; every feature starts on 1.8.9. Operators can change them while the server runs:

| Command | Effect |
| --- | --- |
| `/version rules` | Lists the server's version of each feature it suggests. Everyone may use it. |
| `/version set <feature> <version>` | Sets one feature, for example `/version set velocity_cutoff 26.4.1`. |
| `/version preset <version>` | Sets every feature to how `26.4.1`, `1.8.9`, or `1.7.10` behaved. |
| `/version reload` | Reads `config/version-server.json` again. |

In singleplayer and LAN worlds, the world follows the host's settings screen instead, and the commands that change settings say so.

## Advancements and Data Packs

While Advancements is 26.4.1's, a world has 49 of the newer game's advancements: all that 1.8.9 allows. Data packs can add more or replace them. Put a pack, a folder or a zip file with a `pack.mcmeta`, into the `datapacks` folder of the world. Advancements that ask for things 1.8.9 does not have are left out, and the log says which.

| Command | Effect |
| --- | --- |
| `/advancement grant <players> everything` | Gives all advancements. `revoke` instead of `grant` takes them back. |
| `/advancement grant <players> only <advancement> [criterion]` | Gives one advancement, or one part of it. |
| `/advancement grant <players> from <advancement>` | Gives it and everything behind it. `until` gives it and everything before it, and `through` both. |
| `/reload` | Reads the data packs again. |

## Servers of Other Versions

With [ViaForge](https://modrinth.com/mod/viaforge), a 1.8.9 client can join newer and older servers. Such a server takes you for a player of its own version and expects you to move like one. The mod knows from which version on each feature works the newer way, and treats that as the server's suggestion: on a 1.16.5 server, for example, your jumps are as high as in 1.16.5, and you fit under 1.5 blocks while sneaking. The multiplayer mode does not limit these servers; turn off **Follow Server** next to a feature to keep your own version instead. ViaForge is optional. ViaForge is no longer updated, and servers of 26.3 and later sometimes disconnect its players with the message "Invalid move player packet received". [ViaProxy](https://github.com/ViaVersion/ViaProxy) with a current ViaBackwards does not have this problem.

If a server supports 1.8.9 by itself, for example with ViaVersion and ViaBackwards, or you join through ViaProxy, it knows that you play 1.8.9. For the mod, it is then a server like any other. If a newer server has [version](https://github.com/urntt/version) 1.3.0 or newer, you also see what other players hold in the offhand, how they use it, who is left-handed, and lingering clouds. [version-extra](https://github.com/urntt/version-extra) shows more of what is on newer servers. A Fabric server with ViaFabric also needs version 1.3.0 or newer to let you in; without it, 1.8.9 clients currently time out while joining, so use ViaProxy or ViaForge there.

## Game Rules

Newer versions control much of what a world does with game rules. The mod adds those that 1.8.9 lacks to `/gamerule`, for each world. Except for `locatorBar`, they work without mods on the players' side, and the versions chosen for the features do not change them. Every rule starts on 1.8.9's behavior; the third column shows 26.4.1's default. For example, `/gamerule tntExplosionDropDecay false` makes TNT drop every block it destroys.

| Rule | Default | 26.4.1 | Effect |
| --- | --- | --- | --- |
| `allowEnteringNetherUsingPortals` | `true` | same | Nether portals take players and mobs to the nether. The way back always works. |
| `blockExplosionDropDecay` | `true` | same | Blocks that a bed blows up may drop nothing. |
| `commandBlocksEnabled` | `true` | same | Command blocks run. |
| `commandModificationBlockLimit` | `32768` | same | The most blocks one `/fill` or `/clone` may cover. |
| `disablePlayerMovementCheck` | `false` | same | The server no longer puts back players who move too far at once. |
| `doImmediateRespawn` | `false` | same | Players respawn without the death screen, except in hardcore. |
| `doVinesSpread` | `true` | same | Vines grow. |
| `doWeatherCycle` | `true` | same | The weather changes. |
| `drowningDamage` | `true` | same | Drowning hurts players. |
| `enderPearlsVanishOnDeath` | `true` | same | Ender pearls in the air vanish when their thrower dies. |
| `fallDamage` | `true` | same | Falling hurts players. |
| `fireDamage` | `true` | same | Fire and lava hurt players. |
| `fireSpreadRadiusAroundPlayer` | `-1` | `128` | Fire only spreads this close to a player; `-1` is everywhere. |
| `globalSoundEvents` | `true` | same | Everyone hears a wither appear and the ender dragon die. |
| `lavaSourceConversion` | `false` | same | Lava between two sources becomes a source. |
| `locatorBar` | `false` | `true` | Players with the mod see where the others are, in the place of the experience bar. The server tells them only the direction of players far away, and nothing about those who sneak, are invisible, or wear a pumpkin or a head. |
| `maxEntityCramming` | `0` | `24` | Entities that touch at least this many others suffocate; `0` is never. |
| `mobExplosionDropDecay` | `true` | same | Blocks that creepers, ghasts, and withers blow up may drop nothing. |
| `playersNetherPortalCreativeDelay` | `0` | same | How many ticks a portal takes in creative mode. |
| `playersNetherPortalDefaultDelay` | `80` | same | How many ticks a portal takes otherwise. |
| `playersSleepingPercentage` | `100` | same | The share of the players that has to sleep to skip the night. Any other value than `100` also shows how many sleep; above `100` nobody can skip it. |
| `pvp` | `true` | same | Players can hurt each other. |
| `snowAccumulationHeight` | `1` | same | The most layers of snow that pile up while it snows, up to 8. |
| `spawnMonsters` | `true` | same | Monsters appear, except from spawners. |
| `spawnRadius` | `-1` | `10` | How far from the world's spawn point players appear; `-1` keeps the area Forge uses. |
| `spawnerBlocksEnabled` | `true` | same | Spawners work. |
| `tntExplodes` | `true` | same | TNT can be lit and explodes. |
| `tntExplosionDropDecay` | `true` | `false` | Blocks that TNT blows up may drop nothing. Turn it off and TNT drops every block, as in 26.4.1. |
| `waterSourceConversion` | `true` | same | Water between two sources becomes a source. |

The names are written like those of 1.8.9's own rules; 26.4.1 writes them differently, for example `tnt_explosion_drop_decay`. Worlds keep the rules even if you remove the mod; they do nothing then.

## Development

Gradle runs on the JDK version set by `gradle_jdk_version` in `gradle.properties`. It compiles and runs the mod with the Java version set by `java_version` (Java 8, which Minecraft 1.8.9 requires), and downloads that JDK automatically if it is not installed.

Build the mod and run its unit tests:

```bash
./gradlew build
```

The jar is written to `build/libs/`. It includes [Mixin](https://github.com/SpongePowered/Mixin), which the mod uses to change the game and which Forge 1.8.9 does not ship.

Start the game with the mod:

```bash
./gradlew runClient
```

Run the client game tests, which start Minecraft and dedicated servers, create test worlds, and measure how the game behaves:

```bash
./gradlew runClientGameTest
```

The game tests need a display. On a headless Linux machine, run them under Xvfb with Mesa's OpenGL driver and `xrandr`, which the game's LWJGL 2 needs (`xvfb`, `libgl1-mesa-dri`, and `x11-xserver-utils` on Ubuntu):

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

With `-PviaForgeRuntime=true`, the tests run with ViaForge and join Mojang's 1.16.5 server through it. The build downloads that server from Mojang. With `-PoneConfigRuntime=true`, they run with OneConfig, which its own loader downloads, and also check OneConfig mode.

Screenshots taken by the tests are saved to `build/run/clientGameTest/screenshots/`.

## License

[MIT](LICENSE)

## 中文

[English](#english) | 中文

一个适用于 Minecraft Java 版 1.8.9 的 Forge 模组：游戏手感的每个部分都可以单独选择像哪个 Minecraft 版本，自由组合。

这是 [version](https://github.com/urntt/version) 的 Minecraft 1.8.9 Forge 版。原模组把 1.8.9 和 1.7.10 的手感带到最新版 Minecraft（Fabric），这个模组则反过来，把更新版本的行为带到 1.8.9。

**这个模组还在开发中。** 目前没有可以下载的版本。

- 每项功能都可以单独设成 1.8.9 或 26.4.1 的行为，有些还可以设成 1.7.10 的，也可以用预设一次设置所有功能。[docs/behavior.md](docs/behavior.md)（英文）说明了每一项。
- 一切默认都是 1.8.9 原本的行为，所以在你选择之前，安装本模组不会改变任何东西。
- 模组在单人游戏和服务器上都能单独使用。服务器也可以安装：这时服务端的规则对所有玩家生效，并把服务器的设置建议给装了本模组的玩家，玩家可以逐项跟随或拒绝。
- 模组可以和 [OptiFine](https://optifine.net/) 一起使用，已用 HD U M5 测试。OptiFine 本身就让点击瞄准镜头看着的方向，所以这时“选目标延迟”选哪个版本都一样。

## 风险

**在多人游戏中使用之前，请先阅读这一节。**

- **反作弊。** 很多功能会改变玩家的移动、攻击的时机、能打到哪些实体，或者和方块的碰撞。装有反作弊系统的服务器会按 1.8.9 的规则检查 1.8.9 客户端的移动，可能因此发现差异，把你拉回原位、踢出或封禁；有些功能还会带来优势，违反服务器的规则。本模组不会尝试隐藏自己，也不会绕过任何反作弊。请先查看服务器的规则，在多人游戏中使用的风险由你自己承担。
- **在服务器上默认关闭。** 在没装本模组的服务器上，会改变移动、时机、命中判定或服务端规则的功能，在你到多人游戏设置里允许这个服务器之前都不会生效。只改变画面或声音的功能不受限制。在 OneConfig 模式下，模组默认关闭，你在 OneConfig 里打开后会在所有服务器上生效。
- **和服务器不一致。** 如果你选的版本和服务器不同，或者拒绝了服务器的建议，你的游戏和服务器就按不同的规则运行，可能会被拉回、方块重新出现、打击不算数，或者卡住。
- **服务端规则影响所有人。** 在开启了服务端功能的服务器或世界里，它们会改变所有玩家和所有生物的规则。
- **不是真正的新版本。** 新版本的行为是在 1.8.9 里重新实现的，并不是运行新版本的代码，所以有些细节不可能完全一样。
- **其他模组。** 修改同样内容的模组（例如战斗、动画或协议模组）可能和本模组冲突。

## 功能

| 功能 | 类别 | 1.8.9 | 26.4.1 | 1.7.10 |
| --- | --- | --- | --- | --- |
| 小速度归零 | 客户端手感 | 每个方向的速度低于每刻 0.005 格时各自归零，所以最高能跳 1.24919 格。 | 水平速度低于 0.003 时归零，竖直速度低于 0.003 时归零，所以最高能跳 1.25220 格。 | 和 1.8.9 一样。 |
| 碰撞顺序 | 客户端手感 | 方块先挡住上下方向的移动，再挡东西方向，再挡南北方向。 | 先上下，再先处理移动得更多的那个方向。斜着走进墙角时，停下的位置不同。 | 和 1.8.9 一样。 |
| 上台阶 | 客户端手感 | 从移动前的位置把你抬高 0.6 格，所以紧贴着一整格方块落地时会走上去。 | 从落地后的位置依次尝试附近方块的顶面，所以会停在整格方块前面。 | 和 1.8.9 一样，但只能走上不高于 0.5 格的方块。 |
| 潜行边缘 | 客户端手感 | 潜行只在站在地面上时防止掉落，并且可以走下到下方一格以内的任何东西上。 | 潜行时只能往下走 0.6 格，刚离开地面时也生效。 | 和 1.8.9 一样。 |
| 脚下方块 | 客户端手感 | 地面有多滑，由身体中心正下方的方块决定，即使你其实站在别的方块上。中心悬空站在冰的边上时，滑得和在普通方块上一样远。 | 由实际托住你的方块决定。 | 和 1.8.9 一样。 |
| 跳跃爬梯子 | 客户端手感 | 只有贴着梯子往前走才会往上爬。 | 按住跳跃也会往上爬。 | 和 1.8.9 一样。 |
| 位置更新 | 客户端手感 | 你移动 0.03 格后，或者每秒一次，游戏才把你的位置告诉服务器。 | 移动 0.0002 格后，或者每秒一次。 | 和 1.8.9 一样。 |
| 疾跑：撞墙 | 客户端手感 | 碰到任何墙都会停止疾跑。 | 只有迎面撞墙才会停止；以很小的角度贴着墙擦过不会。 | 和 1.8.9 一样。 |
| 疾跑：减速输入 | 客户端手感 | 潜行或使用物品（比如拉弓）会停止疾跑。 | 它们只是让你不能开始疾跑。 | 和 1.8.9 一样。 |
| 疾跑：失明和浅水 | 客户端手感 | 失明和浅水都不会停止疾跑，在浅水里也能开始疾跑。失明只是让你不能开始疾跑。 | 两者都会停止疾跑，也让你不能开始疾跑。 | 和 1.8.9 一样。 |
| 疾跑：双击前进 | 客户端手感 | 双击前进只在地面上才会开始疾跑，只有使用物品会让第一下作废。 | 空中也可以，往后走或潜行也会让第一下作废。 | 和 1.8.9 一样，而且前进时连续松开两次潜行键也可以。 |
| 疾跑：限时 | 客户端手感 | 疾跑 30 秒后会自己停下，没按住疾跑键的话就变回走路。 | 可以一直疾跑。 | 和 1.8.9 一样。 |
| 潜行减速 | 客户端手感 | 按住潜行键时变慢，一松开就恢复，飞行时也一样。 | 按下后晚一刻才变慢，松开后晚一刻才恢复；飞行时潜行不会让你变慢。 | 和 1.8.9 一样。 |
| 潜行视线高度 | 服务端规则 | 潜行时眼睛高 1.54 格，只比站立时低 0.08 格。 | 1.27 格。 | 你自己是 1.54 格，服务器上仍是 1.62 格，所以射出的箭比瞄准的位置稍高。 |
| 潜行碰撞箱 | 服务端规则 | 潜行时仍然高 1.8 格，所以钻不进 1.5 格高的空隙。 | 潜行时高 1.5 格。 | 和 1.8.9 一样。 |
| 游泳和爬行 | 服务端规则 | 不会游泳也不会爬行：在水下疾跑，或者被卡在一格高的空隙里时，你仍然站着。 | 在水下疾跑会游泳，站着和潜行都容不下时会爬行。 | 和 1.8.9 一样。 |
| 疾跑飞行 | 客户端手感 | 飞行时疾跑快一倍。 | 和 1.8.9 一样。 | 飞行时疾跑不会更快。 |
| 水中下沉 | 客户端手感 | 下沉快 4 倍，最快每刻 0.1 格。 | 最快每刻下沉 0.025 格，疾跑时不下沉。 | 和 1.8.9 一样。 |
| 水中下潜 | 客户端手感 | 在水里按潜行键没有作用，只能自己慢慢下沉。 | 会往下潜，力度和按跳跃键上浮一样。 | 和 1.8.9 一样。 |
| 水中疾跑 | 客户端手感 | 水的阻力和走路时一样，所以在水里疾跑不会更快。 | 疾跑时水的阻力更小，在水里的速度几乎翻倍。 | 和 1.8.9 一样。 |
| 水流推力 | 客户端手感 | 流动的水总是沿水流方向用全力推你。 | 水浅于 0.4 格，或者碰到的几股水流方向不一致（比如在水流边缘）时，推得更弱。 | 和 1.8.9 一样。 |
| 水中爬梯子 | 客户端手感 | 在水里走向梯子不会往上爬。 | 和在陆地上一样能爬。 | 和 1.8.9 一样。 |
| 梯子上的活板门 | 客户端手感 | 爬到活板门下面就停住。 | 和下面的梯子在同一侧的打开的活板门，可以像梯子一样爬。 | 和 1.8.9 一样。 |
| 液体判定范围 | 客户端手感 | 水所在的方块要伸进你身体中间、离脚底和头顶都超过 0.4 格的部分才算，不管多深，比脚底低也算；岩浆还要离身体两侧超过 0.1 格。 | 高过你脚底的水和岩浆都算碰到你。 | 和 1.8.9 一样。 |
| 液体中跳跃 | 客户端手感 | 在水或岩浆里按住跳跃总是往上游，浅的地方也一样。 | 水或岩浆高出脚底不超过 0.4 格时，会从地上正常起跳。 | 和 1.8.9 一样。 |
| 液体中上岸 | 客户端手感 | 贴着上方有空间的墙时，不按跳跃也会被抬出水或岩浆。 | 只在按住跳跃或游泳时。 | 和 1.8.9 一样。 |
| 浅岩浆中的移动 | 客户端手感 | 浅岩浆让你下落和上升慢得和深岩浆一样。 | 深度不超过 0.4 格的岩浆慢得少一些，下沉也稍快。 | 和 1.8.9 一样。 |
| 岩浆流推力 | 客户端手感 | 流动的岩浆不会推你。 | 会沿着流向慢慢推你。 | 和 1.8.9 一样。 |
| 灵魂沙 | 客户端手感 | 碰到的每一块灵魂沙都让你减速，所以走在两块的接缝上减速两次。 | 只有脚下那一块让你减速一次。 | 和 1.8.9 一样。 |
| 移动途中的方块 | 客户端手感 | 只有移动结束时身处的方块才对你起作用，所以高速穿过蜘蛛网、梯子或藤蔓时不受影响。 | 移动路径上的每一个方块都起作用：穿过的蜘蛛网会让你停下，它和可攀爬的方块会抵消摔落。 | 和 1.8.9 一样。 |
| 实体推挤 | 服务端规则 | 生物之间相距 0.2 格就会互相推开。没有东西会推动你。 | 生物碰到时才互相推开，在梯子上时不会。生物和其他玩家也会推动你。 | 和 1.8.9 一样。 |
| 潜行镜头 | 显示 | 镜头立刻移动到视线高度，比如刚开始潜行时。 | 用几刻的时间平滑移动过去。 | 潜行时镜头一刻内降下去，再用几刻的时间升回来。 |
| 视角摇晃俯仰 | 显示 | 在空中时，视角摇晃还会让镜头上下倾斜，上升或下落越快倾斜越多。 | 不会。 | 和 1.8.9 一样。 |
| 受伤倾斜 | 显示 | 受伤时镜头总是往同一个方向倾斜。 | 倾斜方向取决于攻击来自哪边。只在单人游戏和装了本模组的服务器上有效，因为别的服务器不会告诉客户端。 | 和 1.8.9 一样。 |
| 选目标延迟 | 客户端手感 | 点击瞄准的是你上一刻看着的方向，所以快速转身后还能打到刚转开的东西。 | 点击瞄准的是镜头看着的方向。 | 和 26.4.1 一样。 |
| 鼠标原始输入 | 显示 | 游戏读取光标移动了多远，所以会套用系统的指针速度和“提高指针精确度”。 | 游戏读取鼠标本身移动了多远，不受指针设置影响。 | 和 1.8.9 一样。 |
| 电影视角的时机 | 显示 | 电影视角每刻跟随一次鼠标，所以移动鼠标后最多晚一刻视角才开始转。 | 每帧都跟随，移动鼠标的那一帧就开始转。 | 和 1.8.9 一样。 |
| 视角摇晃的时机 | 显示 | 视角摇晃在你移动之后马上跟上速度。 | 晚一刻才跟上。 | 和 1.8.9 一样。 |
| 判定框外扩 | 客户端手感 | 瞄准时，每个实体各方向都算大 0.1 格。 | 只算实体本身的碰撞箱。 | 和 1.8.9 一样。 |
| 创造模式攻击距离 | 客户端手感 | 创造模式下，能打到视线进入 5 格内最后一格空气的地方为止的实体，也就是 4 到 5 格。 | 总是 5 格。 | 和 1.8.9 一样。 |
| 打空后的延迟 | 客户端手感 | 什么都没打中之后，按住攻击键 10 刻内没有反应，同一刻里的第二次点击也会作废。 | 和 1.8.9 一样。 | 打空没有任何影响。 |
| 实体身后的方块 | 客户端手感 | 够得着的方块前面有个够不着的实体时，什么都瞄不中。 | 和 1.8.9 一样。 | 瞄中方块。 |
| 生物的移动 | 客户端手感 | 生物只跟随服务器。 | 和 1.8.9 一样。 | 你的游戏自己按速度移动生物，所以生物被打中后马上飞出去，再由服务器纠正。 |
| 其他人的移动 | 客户端手感 | 玩家和生物直线走向服务器发来的最新位置，3 刻走完，所以急停、变向和跳跃看起来不同。 | 依次走过服务器发来的每一个位置，玩家 2 刻走完。 | 和 1.8.9 一样。 |
| 挥手后手臂下沉 | 显示 | 挥手后手一直举着。 | 会往下沉，随着攻击蓄力再抬起。 | 和 1.8.9 一样。 |
| 攻击冷却 | 服务端规则 | 不管点得多快，每一下都是满伤害。 | 蓄力没满时伤害更低，最低五分之一。蓄满要的时间：空手 0.25 秒，剑约 0.6 秒，钻石斧 1 秒。准星下方的蓄力条或快捷栏旁的剑会显示进度。 | 和 1.8.9 一样。 |
| 横扫 | 服务端规则 | 剑只伤到目标。 | 在地面上且没有疾跑时，剑还会对目标旁边一格内的生物造成 1 点伤害并把它们击退。 | 和 1.8.9 一样。 |
| 暴击 | 服务端规则 | 疾跑时下落攻击也能暴击。 | 疾跑时不能暴击，而且要满蓄力。 | 和 1.8.9 一样。 |
| 击退 | 服务端规则 | 在空中被打也会往上飞；击退抗性是完全不被击退的概率；疾跑和击退附魔的额外击退直接叠加，还会往上推一点。 | 只有在地面上才会往上推；击退抗性按比例减弱每次击退；疾跑的额外击退要满蓄力。 | 和 1.8.9 一样，但被击中的玩家在服务器上会保留速度，所以连击的几下会叠加，推得更远。 |
| 攻击饥饿消耗 | 服务端规则 | 每次命中消耗 0.3 点饥饿值。 | 0.1 点。 | 和 1.8.9 一样。 |
| 武器伤害 | 服务端规则 | 剑加 4、斧加 3、镐加 2、锹加 1，木和金再加 0，石加 1，铁加 2，钻石加 3。 | 斧：木和金加 6，其余加 8。剑加 3、镐加 1、锹加 1.5，再按材质加同样的数值。改动从下次把武器拿到手上时生效。 | 和 1.8.9 一样。 |
| 锋利 | 服务端规则 | 锋利每级加 1.25 伤害。 | 1 级加 1，之后每级再加 0.5。 | 和 1.8.9 一样。 |
| 力量和虚弱 | 服务端规则 | 力量每级让攻击伤害乘以 1 + 1.3；虚弱减 0.5。 | 力量每级加 3；虚弱减 4。 | 和 1.8.9 一样。 |
| 护甲 | 服务端规则 | 每点护甲固定减少 4% 的伤害。 | 伤害越大，护甲减得越少；钻石盔甲的韧性会减轻这一点。 | 和 1.8.9 一样。 |
| 保护附魔 | 服务端规则 | 护甲上的保护类附魔叠加时带随机成分，最多减伤 80%。 | 每级固定，最多减伤 80%。 | 和 1.8.9 一样。 |
| 自然回血 | 服务端规则 | 饱食度 18 以上时每 4 秒回 1 点血，消耗 3 点饥饿值；饱食度满时不会回得更快。 | 饱食度满时用饱和度快速回血；慢速回血消耗 6 点。 | 和 1.8.9 一样。 |
| 附魔金苹果 | 服务端规则 | 再生 V 30 秒、伤害吸收 I，另有抗性提升和抗火。 | 再生 II 20 秒、伤害吸收 IV，另有同样的抗性提升和抗火。 | 和 1.8.9 一样。 |
| 剑格挡 | 服务端规则 | 使用剑会格挡：受到的伤害在算护甲前约减半。 | 剑不能格挡。这时服务器收不到你用剑的右键点击，所以服务器或其他模组绑在剑右键上的功能也用不了。 | 和 1.8.9 一样。 |
| 钓竿击中 | 服务端规则 | 浮漂打中生物时造成 0 伤害，会把它击退，然后钩住。玩家会忽略 0 伤害，所以不会被击退也不会被钩住，和原版 1.8.9 一样。 | 浮漂只钩住打中的东西。 | 和 1.8.9 一样。 |
| 钓起掉落物 | 服务端规则 | 浮漂会直接穿过掉落物。 | 会钩住，收竿时把它拉向你。 | 和 1.8.9 一样。 |
| 冲击与击退抗性 | 服务端规则 | 冲击附魔的箭把谁都推得一样远。 | 目标的击退抗性越高推得越近，铁傀儡完全推不动。 | 和 1.8.9 一样。 |
| 穿过水的摔落 | 服务端规则 | 一刻结束时在水里才会抵消摔落，所以快速穿过一层薄水后落地仍可能受伤。 | 一刻之内穿过的水也会抵消。 | 和 1.8.9 一样。 |
| 摔落伤害 | 服务端规则 | 落地那一刻下落的距离不算，伤害向上取整。 | 全部距离都算，伤害向下取整。 | 和 1.8.9 一样。 |
| 氧气恢复 | 服务端规则 | 离开水后，氧气立刻全部恢复。 | 氧气逐渐恢复，全部恢复最多需要 3.75 秒；有水下呼吸效果时，在水里也会恢复。 | 和 1.8.9 一样。 |
| 水中的箭 | 服务端规则 | 箭在水里每刻保留 60% 的速度。 | 和 1.8.9 一样。 | 80%，所以能射远一倍。 |
| 和平难度的饥饿值 | 服务端规则 | 和平难度会恢复生命值和饥饿值。 | 和 1.8.9 一样。 | 只恢复生命值。 |
| 位置的精度 | 服务端规则 | 服务器告诉你其他人的位置时精确到 1/32 格，某个方向移动满 1/8 格才发送，所以看到的位置最多差 1/8 格。 | 精确到 1/4096 格，几乎一动就发送。没装本模组的玩家只能精确到 1/32 格。 | 和 1.8.9 一样。 |
| 末影珍珠冷却 | 服务端规则 | 马上可以。创造模式扔不出去。 | 一秒后，物品上有遮罩显示还剩多久。创造模式也能扔。 | 和 1.8.9 一样。 |
| 缓冲落地 | 服务端规则 | 不能，和落在别的方块上一样疼。 | 干草块减少 80% 的伤害，床让摔落高度减半。 | 和 1.8.9 一样。 |
| 床的弹跳 | 服务端规则 | 不会。 | 会，比黏液块弹得低。潜行时不会弹。 | 和 1.8.9 一样。 |
| 黏液块的弹跳 | 服务端规则 | 按落下的速度弹起，掉落物不会弹。 | 按这一刻里落地的时机计算，弹得稍高一点。掉落物也会弹。 | 和 1.8.9 一样；没有黏液块。 |
| 床的重生点 | 服务端规则 | 在床上睡过之后。 | 右键点一下床就会设好，白天也可以。 | 和 1.8.9 一样。 |
| 怪物生成亮度 | 服务端规则 | 亮度不超过 7，所以一根火把只能保护一小片。 | 完全没有方块的光(下界除外)，火把照到的地方都不会生成。 | 和 1.8.9 一样。 |
| 经验球合并 | 服务端规则 | 不会，每个球都是单独的实体，太多时游戏会变卡。 | 数值相同的球会合并，捡的时候仍然一个一个地算。 | 和 1.8.9 一样。 |
| 编辑告示牌 | 服务端规则 | 不能。 | 右键点击就可以改。会执行命令的告示牌不受影响。 | 和 1.8.9 一样。 |
| 聊天长度 | 服务端规则 | 100 个字。 | 256 个字。只在确定服务器能接收时有效。 | 和 1.8.9 一样。 |
| 定位命令 /locate | 服务端规则 | 没有这个命令。 | /locate structure 会告诉你最近的村庄、要塞等结构在哪里。 | 和 1.8.9 一样。 |
| 游戏刻命令 /tick | 服务端规则 | 没有这个命令。 | /tick 可以冻结世界、逐刻前进、放慢或加速，玩家仍然可以活动。 | 和 1.8.9 一样。 |
| 进度 | 服务端规则 | 一张固定的成就表。 | 进度组成的树，数据包可以添加新的。按 L 键打开。没装模组的玩家仍然用成就。 | 和 1.8.9 一样。 |
| /execute 子命令 | 服务端规则 | /execute <实体> <x> <y> <z> [detect ……] <命令>。 | 还可以自由组合 as、at、positioned、facing、if、unless、store、run，并可以用 @s 指代执行者。 | 和 1.8.9 一样。 |
| 新版目标选择器 | 服务端规则 | @p、@a、@r、@e，选项写成 r=5、c=1、lm=10 等。 | 还有 @s 和 @n，以及 distance=..5、limit、sort、tag、nbt、scores 等选项，中间可以有空格。 | 和 1.8.9 一样。 |
| ^ 坐标 | 服务端规则 | 只有数字和 ~。 | 还可以写 ^左 ^上 ^前，跟着执行者面朝的方向走。/execute 的旧写法里不能用。 | 和 1.8.9 一样。 |
| 新版命令写法 | 服务端规则 | 效果和方块用数字写，经验用 /xp。 | 还可以用 /effect give 和 clear(可以写 infinite)、/experience add、set、query；/setblock、/fill、/clone、/testforblock 的方块可以写 wool[color=red]。 | 和 1.8.9 一样。 |
| 数据、物品和标签命令 | 服务端规则 | /entitydata 和 /blockdata 只能合并数据。 | /data 按路径读取、修改、删除数据，/item 修改任意格子里的物品，/tag 给实体打标签。 | 和 1.8.9 一样。 |
| 实体命令 | 服务端规则 | 没有这些命令。 | /attribute、/damage、/ride、/rotate、/swing、/spectate，属性和伤害类型是 1.8.9 有的那些。 | 和 1.8.9 一样。 |
| 世界命令 | 服务端规则 | 没有这些命令。 | /fillbiome 改生物群系，/forceload 让区块一直加载，/place 放一棵 1.8.9 的树、一座建筑等。 | 和 1.8.9 一样。 |
| 函数 | 服务端规则 | 只能写在命令方块里。 | /function 执行存档的 datapacks 文件夹里的命令文件，/schedule 定时执行，另有 /return 和 /random。 | 和 1.8.9 一样。 |
| 队伍命令 | 服务端规则 | 用 /scoreboard teams。 | 还有 /team，可以让队伍不推挤别人(实体推挤需为 26.4.1)，以及 /teammsg 队内聊天。 | 和 1.8.9 一样。 |
| Boss 栏和声音命令 | 服务端规则 | 没有这些命令。 | /bossbar 显示自定义的 Boss 栏，/stopsound 停止声音，/stopwatch 计时。装了模组的玩家才看得到这些 Boss 栏。 | 和 1.8.9 一样。 |
| 副手 | 服务端规则 | 只能用一只手里的物品。 | 右键时，主手的物品没用上，就用副手的。两样都没用上时，剑才会格挡。 | 和 1.8.9 一样。 |
| 船 | 服务端规则 | 只能坐一个。船朝玩家看的方向走，快速撞上东西会碎。 | 能坐两个，由前面的人划。左右键各划一支桨，船更快，撞了也不会碎。 | 和 1.8.9 一样。 |
| 发光效果 | 服务端规则 | 没有东西会发光。 | 可以用命令让实体发光；新版服务器上发光的实体也会显示出来。 | 和 1.8.9 一样。 |
| 飘浮和缓降 | 服务端规则 | 没有。 | 有。在服务器上，只有装了本模组的玩家会受到影响。 | 和 1.8.9 一样。 |
| 经验修补 | 服务端规则 | 没有。 | 有。可以向图书管理员买，也可以钓到。 | 和 1.8.9 一样。 |
| 横扫之刃 | 服务端规则 | 没有。 | 有，附魔台可以附上。横扫攻击也选 26.4.1 时才有用。 | 和 1.8.9 一样。 |
| 行走类附魔 | 服务端规则 | 没有。 | 有。冰霜行者可以买到或钓到，另外两个只能用命令或在创造模式里获得。 | 和 1.8.9 一样。 |
| 诅咒 | 服务端规则 | 没有。 | 有，可以买到或钓到。 | 和 1.8.9 一样。 |
| 滞留药水 | 服务端规则 | 没有。 | 创造模式物品栏里每种都有。酿造需要龙息。 | 和 1.8.9 一样。 |
| 药箭 | 服务端规则 | 没有。 | 用八支箭围住滞留药水合成。无限附魔对它不起作用。 | 和 1.8.9 一样。 |
| 挖掘疲劳 | 服务端规则 | III 级和 IV 级让挖掘变慢的程度是 26.4.1 的 10 倍。 | 每一级让挖掘速度乘 0.3。 | 每一级减去 20% 的速度，V 级时完全挖不动。 |
| 梯子的形状 | 服务端规则 | 梯子厚 2/16 格。 | 厚 3/16 格。 | 和 1.8.9 一样。 |
| 睡莲的形状 | 服务端规则 | 睡莲占满整格宽，高 0.25/16。 | 宽 14/16，高 1.5/16。 | 和 1.8.9 一样。 |
| 耕地的形状 | 服务端规则 | 耕地的碰撞箱是一整格，所以你站得比它高 1/16。 | 站在它 15/16 高的表面上。 | 和 1.8.9 一样。 |
| 玻璃板和铁栏杆的形状 | 服务端规则 | 不连接任何方块的玻璃板或铁栏杆是满格宽的十字。 | 是一根细柱。 | 和 1.8.9 一样。 |
| 末地传送门框架的形状 | 服务端规则 | 末地传送门框架上的眼睛宽 6/16，选中框不包括它。 | 宽 8/16。 | 和 1.8.9 一样。 |
| 酿造台的形状 | 服务端规则 | 酿造台的底座占满整格宽，选中框只有底座。 | 底座宽 14/16。 | 和 1.8.9 一样。 |
| 炼药锅的形状 | 服务端规则 | 炼药锅锅底高 5/16，下面没有空隙。 | 锅底高 4/16，下面是支脚。 | 和 1.8.9 一样。 |
| 漏斗的形状 | 服务端规则 | 漏斗下半是 10/16 高的整块，碗底就在它上面。 | 下面是窄漏斗口，碗底在 11/16。 | 和 1.8.9 一样。 |
| 铁砧的形状 | 服务端规则 | 铁砧是一个宽 12/16 的长方体。 | 分成底座、腰和宽 10/16 的顶面。 | 和 1.8.9 一样。 |
| 地毯和蛋糕 | 服务端规则 | 地毯高 1/16 格，蛋糕高 8/16 格。 | 和 1.8.9 一样。 | 地毯没有高度，蛋糕高 7/16 格。 |
| 方块碰撞箱互不影响 | 服务端规则 | 同一种方块共用一个碰撞箱。客户端、单人世界的服务端和区块渲染会同时改它，所以偶尔会掉进台阶和楼梯，箱子和铁砧可能用到另一个的碰撞箱。 | 每个方块各用各的。 | 和 1.8.9 一样。 |
| 活板门的放置 | 服务端规则 | 只能贴着方块的侧面，那个方块没了就会掉。 | 哪里都可以，也能放在地面上和天花板下，不需要支撑。 | 和 1.8.9 一样。 |
| 更多方块可以悬空放 | 服务端规则 | 下面必须有实心方块才能放，下面没了花盆就会掉。 | 哪里都可以放，也能悬空贴着别的方块放。 | 和 1.8.9 一样。 |
| 贴在玻璃等方块上 | 服务端规则 | 基本只有不透明的方块。玻璃、冰、海晶灯这类透光的方块不行。 | 只要那一面是完整的就行，例如玻璃。树叶除外。 | 和 1.8.9 一样。 |
| 箱子可以并排放 | 服务端规则 | 挨着的箱子都会合并，所以大箱子旁边不能再放。 | 不潜行时并排放下的才会合并。潜行放下的不合并，大箱子旁边也能继续放。潜行点击一个箱子的侧面，会和它合并。 | 和 1.8.9 一样。 |
| 方块含水 | 服务端规则 | 放下的方块会占掉水的位置，铁轨会被水冲走。 | 放进水源里的方块会保留水，水也会从里面流出来。用桶可以给方块灌水和取水，潜行时除外。敲掉方块后水还在。 | 和 1.8.9 一样。 |
| 作物的选取范围 | 客户端手感 | 准星只能点到作物最下面 4/16 格，不管长到多大。 | 和看起来一样高。 | 和 1.8.9 一样。 |
| 栅栏和墙的选取范围 | 客户端手感 | 一个长方体罩住所有连接，拐角处的空当也会被点到。 | 只有柱子和连出去的部分。 | 和 1.8.9 一样。 |
| 红石线的选取范围 | 客户端手感 | 整格地面都能点到红石线。 | 只有中间和连出去的方向。 | 和 1.8.9 一样。 |
| 小方块的选取范围 | 客户端手感 | 花的范围固定在格子中间，和画出来的位置对不上；火把、树苗、拉杆、绊线钩、连着几面的藤蔓和上坡铁轨大一圈。 | 更贴近看起来的样子。 | 和 1.8.9 一样。 |
| 装满的桶的瞄准 | 服务端规则 | 装满的桶不理会能穿过去的方块，所以会倒在草和花的后面。 | 准星指着什么就是什么，所以会倒在草和花的旁边或上面。 | 和 1.8.9 一样。 |
| 楼梯的选中框 | 显示 | 线框画成一整格，但能点到的范围仍是台阶的形状。 | 沿着台阶的形状画。 | 和 1.8.9 一样。 |
| 使用物品时挖掘 | 客户端手感 | 使用物品时挖掘会停下，挖掘时也不能使用物品。 | 和 1.8.9 一样。 | 格挡、吃喝或拉弓时按住攻击键会继续挖掘，同时挥手；挖掘时也能开始使用物品。 |
| 刷怪笼里的生物 | 显示 | 刷怪笼里所有生物一样大，位置更低。 | 大生物会缩小到放得下。 | 和 1.8.9 一样。 |
| 信标光柱 | 显示 | 信标的外层光晕更宽，光柱转得稍慢，远看不变宽，到世界顶部为止。 | 远处会变宽，一直延伸到很高的天上。 | 和 1.8.9 一样。 |
| 末地传送门表面 | 显示 | 只在顶面画 16 层，图案随视角移动，像在很深的下面。 | 图案固定在屏幕上，顶面和底面都画。 | 和 1.8.9 一样。 |
| 攻击音效 | 显示 | 没有。 | 重击、横扫、暴击、击退和没有造成伤害的攻击各有音效。在没装本模组的服务器上，只能听到自己攻击的音效。 | 和 1.8.9 一样。 |
| 盔甲穿戴音效 | 显示 | 没有。 | 你和别人穿上盔甲时，按材料播放音效。 | 和 1.8.9 一样。 |
| 第一人称手持物品 | 显示 | 钓竿和其他物品拿法一样，稍高一些；活板门和阳光探测器稍低，压力板更高。熔炉、箱子等有正面的方块露出侧面，栅栏门转了方向。 | 钓竿拿得更低、更靠里，有正面的方块露出正面。 | 物品更靠左，钓竿和格挡挥击时的剑最明显；方块转了 90 度，所以熔炉、南瓜和箱子露出的是背面。 |
| 第三人称手持物品 | 显示 | 玩家和生物手里的平面物品和 26.4.1 朝向相反，弓更大，钓竿、栅栏、栅栏门、按钮、铁砧、地毯和箱子的拿法不同。用剑格挡的手臂不跟着头转。 | 1.9 以来的拿法。 | 所有物品的拿法都不同，抛出的钓竿画成木棍，用剑格挡的手臂不跟着头转。 |
| 潜行时的手持物品 | 显示 | 潜行玩家手里的物品沿手臂滑开，偏离手约半个像素。 | 物品留在手里。 | 和 26.4.1 一样。 |
| 潜行时的身体 | 显示 | 第三人称和物品栏里，自己潜行时的身体不会画得更低，只有别的玩家会。 | 你自己也往下画 2/16 格。 | 和 1.8.9 一样，但所有人都高 3/16 格，所以别的玩家正好站在地上。 |
| 使用物品时手下沉 | 显示 | 只有物品用掉或变了，手才会往下沉一下；格挡、吃喝、拉弓和甩钓竿时不会。 | 每次使用都会。 | 和 1.8.9 一样。 |
| 点右键时挥手 | 显示 | 只有点击方块、使用钓竿和点燃苦力怕时才会挥手，所以扔东西、用桶装水或喂动物时不会。 | 大多数使用都会挥手。这些挥手只有你自己看得到。 | 和 1.8.9 一样。 |
| 丢物品时挥手 | 显示 | 丢出物品时不挥手。 | 会挥手，只有你自己看得到。 | 和 1.8.9 一样。 |
| 物品变化时的手 | 显示 | 手里的物品一变，手就放下再举起，例如又捡到同种方块时。 | 和 1.8.9 一样。 | 只有数量、名字或附魔变了时，手不会放下。 |
| 耐久变化时的手 | 显示 | 手里的物品只有耐久变了时，手也可能放下再举起：用带耐久附魔的工具时，你这边和服务器算的耐久会不同。 | 手不动。 | 和 1.8.9 一样。 |
| 鱼线 | 显示 | 第一人称时，鱼线从眼睛附近的固定位置开始，不管视野多大。 | 从屏幕上钓竿的尖端开始。 | 第一人称时，鱼线的起点比 1.8.9 更靠前；第三人称时离身体稍远一点。 |
| 受伤变红 | 显示 | 受伤和死亡的生物和玩家变得 30% 红。 | 和 1.8.9 一样。 | 变得 40% 红。 |
| 附魔光效 | 显示 | 附魔物品和盔甲上有两层竖条纹，朝不同方向快速移动。 | 一层缓慢移动的交叉条纹。 | 条纹在手里又宽又暗，在界面里很亮。 |
| 药水光效 | 显示 | 有效果的药水都会。 | 只有附魔的药水才会。 | 和 1.8.9 一样。 |
| 药水颜色 | 显示 | 旧的颜色，有些不容易分清。 | 更鲜艳，彼此更容易分清。 | 和 1.8.9 一样。 |
| 多种效果的粒子 | 显示 | 粒子都是一种颜色，由各效果的颜色混合而成。 | 每个粒子取其中一种效果的颜色，数量减半。别人有哪些效果，只有单人游戏和装了本模组的服务器上才能准确知道。 | 和 1.8.9 一样。 |
| 方块和物品材质 | 显示 | 自己的材质。 | 1.14 起重新绘制的材质。箱子、告示牌、床和盔甲也会一起变，刷怪蛋看起来像对应的生物。 | 和 1.8.9 一样。 |
| 使用物品时挥手 | 显示 | 格挡、吃喝或拉弓时，姿势保持不动。 | 和 1.8.9 一样。 | 第一人称的挥手会让物品在这个姿势里转动。 |
| 捡起物品 | 显示 | 捡起的物品飞向脚上方 0.5 格处。 | 飞向身体中间，你自己是脚上方 0.81 格。 | 自己捡起的物品飞向脚上方 1.12 格处，别人捡起的飞向对方脚下 0.5 格处。 |
| 扔出的物品 | 显示 | 雪球、末影珍珠、药水等扔出的物品低 1/8 格，并且左右相反。 | 和物品栏里的样子一样。 | 和 26.4.1 一样。 |
| 火球 | 显示 | 恶魂的火球宽 2 格，烈焰人的宽半格，从哪个方向看都一样亮。 | 小四分之一，从有些方向看会偏暗。 | 和 1.8.9 一样。 |
| 掉落物 | 显示 | 平面的掉落物贴着地面，方块离地 1/8 格。 | 都离地 1/16 格，一叠平面物品靠得更近。 | 方块也贴着地面，一叠显示的个数也不同。 |
| 平面掉落物 | 显示 | 平面的掉落物有厚度，会旋转。 | 和 1.8.9 一样。 | 用“快速”画质时，它们是始终朝向你的平面图。这在当时是一个选项，所以预设不会改这一项。 |
| 氧气泡 | 显示 | 只在水下显示，并且只显示剩下的。 | 氧气恢复时也显示，用空泡表示用掉的氧气，气泡破裂时有音效。 | 和 1.8.9 一样。 |
| HUD 上的效果图标 | 显示 | HUD 不显示效果，只在物品栏里列出。 | 在右上角显示图标，增益在上，减益在下。 | 和 1.8.9 一样。 |
| 物品栏里的效果列表 | 显示 | 有效果时物品栏右移，效果列在它的左边。 | 物品栏留在中间，效果列在右边，空间不够时缩短。 | 和 1.8.9 一样。 |
| 耐久条 | 显示 | 受损物品的耐久条从红到绿，中间是橄榄色，下面有暗色底条。 | 从红到绿，中间是黄色。 | 和 1.8.9 一样。 |
| 物品提示的属性 | 显示 | 物品提示用蓝色的“+N”行列出属性，是物品本身的数值并算上锋利；护甲没有说明。 | 绿色的行放在对应栏位的标题下，加上你自己的伤害；攻击冷却选 26.4.1 时还列出攻击速度；护甲列出护甲值。 | 和 1.8.9 一样。 |
| 血条闪烁 | 显示 | 受伤后闪一秒，这期间回血则再闪半秒，并显示刚失去的心。 | 和 1.8.9 一样。 | 受伤后半秒内闪两下，不显示刚失去的心，回血时不闪。 |
| 乘坐时的饱食度 | 显示 | 坐在任何东西上都不显示饱食度，船和矿车也一样。 | 只有坐骑的血量会取代它。 | 和 1.8.9 一样。 |
| 第三人称的准星 | 显示 | 第三人称下也显示准星。 | 只在第一人称显示。 | 和 1.8.9 一样。 |
| 聊天栏位置 | 显示 | 聊天栏在屏幕底部往上 28 像素处，和血条一样高。 | 40 像素处，在血条和护甲上方。 | 和 1.8.9 一样。 |
| 玩家列表 | 显示 | 按住 Tab 时，只列出在线的玩家，带头像，以及服务器的页眉和页脚。 | 和 1.8.9 一样。 | 按服务器的最大人数画满格子，没有头像、页眉和页脚。 |
| Boss 血条 | 显示 | 所有 Boss 共用一条，显示最后画出的那个的生命。 | 附近每个 Boss 各一条，从上往下排，凋灵的是紫色。 | 和 1.8.9 一样。 |
| 界面尺寸 | 显示 | 小、普通、大和自动。中文只有双数的大小。 | 自动，以及屏幕放得下的每一种大小，用数字表示，中文也有单数的。 | 和 1.8.9 一样。 |
| F3 快捷键 | 显示 | 没有区块边界，也不能复制。按下 F3 就打开调试界面。 | F3+G 显示区块边界，F3+C 把坐标复制成命令，F3+I 复制所看的方块或生物，F3+Q 列出能用的组合（和 1.12 到 1.20 一样）。单按 F3 时松开才生效。 | 和 1.8.9 一样。 |
| 游戏模式切换器 | 显示 | 只有 /gamemode 命令。 | 按住 F3，按 F4 依次选择，也可以用鼠标选，松开 F3 后切换。F3+N 切换到旁观模式，再按切回来。 | 和 1.8.9 一样。 |
| 保存快捷栏 | 显示 | 不能保存。 | 按住 C 再按数字保存快捷栏，按住 X 再按数字取出。按键可以在“控制”里改。 | 和 1.8.9 一样。 |
| 创造模式分类 | 显示 | 建筑方块、装饰性方块、红石、交通运输等。 | 建筑方块、染色方块、自然方块等，顺序也和 26.4.1 一样。“保存快捷栏”选 26.4.1 时多一页放保存好的快捷栏，物品提示里写着它在哪几页。 | 和 1.8.9 一样。 |
| 交易列表 | 客户端手感 | 用箭头逐个翻看，物品要自己放。 | 点列表里的一笔就能选中，需要的物品会自动放进去，也就是替你依次点那些格子。按 R 键可以再来一次。 | 和 1.8.9 一样。 |
| 配方书 | 客户端手感 | 没有这本书。 | 点按钮打开，可以搜索，点一下配方就会把材料摆进格子，也就是替你依次点那些格子。按 R 键可以再来一次。所有配方一开始就全部列出。 | 和 1.8.9 一样。 |
| 命令提示 | 显示 | 按 Tab 才会给出能用的词。 | 停下输入后列表会自己出现。上下方向键选择，按 Tab 或点击填入，按 Esc 关闭。 | 和 1.8.9 一样。 |
| 从背包选取方块 | 客户端手感 | 只能选中快捷栏里已有的方块。 | 方块在背包里时，会把它换到手上。 | 和 1.8.9 一样。 |
| 盔甲交换 | 客户端手感 | 没有反应，要先脱下身上那件。 | 直接和身上那件交换。 | 和 1.8.9 一样。 |

功能的类别决定它在哪里生效：

- **显示**类功能只改变你看到或听到的内容，始终使用你自己的选择。
- **客户端手感**类功能改变玩家的移动方式或输入生效的时机。在没装本模组的服务器上，由多人游戏模式决定它们能否生效；装了本模组的服务器会建议一个版本。
- **服务端规则**类功能由服务器计算。它们在单人游戏、你开放到局域网的世界和装了本模组的服务器上生效；在服务器上由服务器决定，你的游戏会跟随它。

## 选项

26.4.1 的菜单里有一些 1.8.9 没有的选项。它们和“点击时也挥手”（没有哪个版本有这一项）在本模组的设置里单独成一节，默认值和 1.8.9 的行为一样。预设不会改动它们；总开关开启时它们才生效。

| 选项 | 作用 |
| --- | --- |
| 视场角效果 | 疾跑、飞行、速度、拉弓、水和死亡改变视野的程度。1.8.9：100%。 |
| 屏幕扭曲效果 | 反胃和下界传送门扭曲画面的程度。低于 100% 时，屏幕边缘的绿光会表示反胃。1.8.9：100%。 |
| 附魔光效速度、附魔光效强度 | 附魔光效移动的快慢和亮度，在“附魔光效”选 26.4.1 时有效。 |
| 攻击指示器 | 在哪里显示攻击蓄力的进度：准星下方、快捷栏旁，或者不显示。在“攻击冷却”选 26.4.1 时有效。 |
| 点击时也挥手 | 格挡、吃喝或拉弓时点击也会挥手，只显示在你自己的画面上：打不到任何东西，也不会告诉服务器。“使用物品时挥手”设为 1.7.10 时才有效。 |
| 生物群系过渡 | 草、树叶和水的颜色按周围多少格混合。1.8.9：3×3，最大 15×15。 |
| 醒目线框 | 瞄准的方块用带黑边的亮色线框。 |
| 声音字幕 | 在右下角用文字显示周围的声音，不在前方的用箭头指出方向。音量为零时也有效。别的模组的声音没有名字，除非那个模组自带。 |
| 保存聊天草稿 | 没发出的消息在下次打开聊天栏时还在，显示为灰色。按一次退格键就会全部删除。 |
| 潜行：切换 | 按一下开始潜行，再按一下停止。 |
| 攻击：切换、使用：切换 | 攻击键和使用键按一下就一直按着，直到再按一下。属于客户端手感：在没装本模组的服务器上，只有多人游戏模式允许时才有效。 |
| 主手为左手 | 用左手拿东西，副手在右边。服务器也装了模组时，其他装了模组的玩家也会看到。 |
| 自动跳跃 | 客户端手感：走到不超过一格高的东西前面时自动跳上去。没装模组的服务器上，要多人模式允许才有效。 |
| 管理员用品标签页 | 创造模式物品栏多一页，放命令方块、命令方块矿车和屏障。 |

## 使用

模组在**选项 → 控制**中添加了这些按键，前两个默认没有绑定：

- **切换 version** 会开启或关闭模组，并在快捷栏上方显示新的状态。关闭时，一切都和 1.8.9 一样。
- **打开 version 设置**会打开设置界面。也可以从 **Mods → version → Config** 打开。
- **保存快捷栏**(C)和**加载快捷栏**(X)在创造模式里和数字键一起按，“保存快捷栏”选 26.4.1 时有效。别的功能也用这两个键时不会受影响。
- **与副手交换物品**(F)让两只手互换物品，服务器上的“副手”是 26.4.1 时有效；在物品栏里指着一个格子按，会把那格的物品和副手互换。别的功能也用这个键时同样不受影响。
- **重复上次的配方或交易**(R)把上次选的配方或交易需要的物品再放一次，“配方书”或“交易列表”是 26.4.1 并且开着那个界面时有效，同样不影响用这个键的别的功能。
- **进度**(L)打开进度界面，服务器上的“进度”是 26.4.1 时有效，同样不影响用这个键的别的功能。

设置界面从上到下依次是：

- **模式。** **禁用**：所有功能都和 1.8.9 一样，切换键也不会改变任何设置。**自定义**：使用界面上的设置。**OneConfig**（安装了 [OneConfig](https://polyfrost.org/) 才能选择）：使用本模组的 OneConfig 页面上的设置。在你选择模式之前，装了 OneConfig 就使用 OneConfig 模式，否则使用自定义模式。
- **预设。** **全部 26.4.1**、**全部 1.8.9** 和**全部 1.7.10** 会一次设置所有功能，之后仍可以逐项修改。
- **version。** 总开关，就是切换键切换的那个设置。
- **每个类别一节**，每项功能一个按钮，用来选择它的版本。按钮的提示会说明这项功能、所选版本的行为以及它的类别。客户端手感和服务端规则类功能旁边的**跟随服务器**决定是否由装了本模组的服务器替你选择版本（默认开启）。关闭后使用你自己的选择，即使你的游戏会和服务器不一致。
- **选项。** 1.8.9 没有的[选项](#选项)，是开关、列表和滑块。
- **新版音效和材质。** 显示已经有多少个；按钮会打开[下面](#新版音效和材质)说明的界面。
- **默认值**、**重置为默认**和**多人游戏**，和作者的其他模组一样：重置时在单人游戏和服务器上恢复的总开关状态；是否每个世界都从默认状态开始，或者重新启动游戏后的第一个世界从默认状态开始；以及**多人游戏模式**（默认**禁用**，可选**白名单**或**黑名单**）和**服务器列表**，决定在哪些没装本模组的服务器上，客户端手感和服务端规则类功能可以生效。

在 OneConfig 模式下，本模组自己的界面会变灰，显示 OneConfig 中的值，并提供一个按钮打开本模组的 OneConfig 页面。那个页面上有总开关、预设，以及每项功能的版本和**跟随服务器**设置。总开关（也就是模组卡片上的开关）默认关闭，切换键切换的就是它。那里没有默认值、重置规则和多人游戏设置：打开总开关后，各项功能在单人游戏和所有服务器上都生效，可以用 OneConfig 的配置档按服务器区分。这个页面始终是英文的，因为 OneConfig 显示不了中文。如果卸载了 OneConfig，会使用自定义设置，直到你重新安装它或选择其他模式。

本模组自己的设置一改就会保存到 `config/version.json`，OneConfig 的设置保存在它当前配置档的 `version-oneconfig.json` 里。在单人游戏和你开放到局域网的世界里，世界使用你自己的选择；加入你局域网世界的玩家会把它们当作建议收到。

## 新版音效和材质

攻击音效、盔甲穿戴音效、氧气泡、横扫、攻击冷却、附魔光效、HUD 上的效果图标、物品栏里的效果列表、Boss 血条、游戏模式切换器、交易列表、配方书、进度、副手、船、发光效果、飘浮和缓降、行走类附魔、滞留药水、药箭、方块和物品材质、“屏幕扭曲效果”选项，以及游戏规则 `locatorBar` 会用到 26.4.1 的音效和材质，1.8.9 里没有它们。它们属于 Mojang，所以本模组不自带，而是这样获取：

1. 如果启动器已经在你的电脑上安装了 Minecraft 26.4.1，模组会在游戏启动时从那里复制这些文件。官方启动器可以，用同样方式把文件放在游戏旁边的其他启动器也可以。
2. 否则，在你使用其中某项功能时，模组会询问能不能从 Mojang 的服务器下载它们。一共不到 2 MB，不会下载整个游戏。只会问一次，之后随时可以从设置里打开同一个界面。
3. 没有这些文件时，会播放 1.8.9 里相近的音效，显示为本模组画的简单材质，方块和物品保持 1.8.9 的样子，其他一切不变。

这些文件保存在游戏文件夹的 `newer-assets` 里。删除这个文件夹就会移除它们，并且会重新询问。服务器不需要这些文件。

## 服务器

装了本模组的专用服务器会对所有人应用服务端规则类功能，并把客户端手感和服务端规则类功能的版本发送给装了本模组的玩家。没装本模组的玩家也可以加入。服务器的设置在 `config/version-server.json` 里，其中列出了所有功能，默认都是 1.8.9。管理员可以在服务器运行时修改：

| 命令 | 作用 |
| --- | --- |
| `/version rules` | 列出服务器为每项建议的功能使用的版本。所有人都能用。 |
| `/version set <功能> <版本>` | 设置一项功能，例如 `/version set velocity_cutoff 26.4.1`。 |
| `/version preset <版本>` | 让所有功能都和 `26.4.1`、`1.8.9` 或 `1.7.10` 一样。 |
| `/version reload` | 重新读取 `config/version-server.json`。 |

在单人游戏和局域网世界里，世界跟随房主的设置界面，修改设置的命令会提示这一点。

## 进度和数据包

“进度”选 26.4.1 时，世界里有新版的 49 个进度，也就是 1.8.9 里能做到的全部。数据包可以增加或替换进度：把带有 `pack.mcmeta` 的文件夹或 zip 文件放进世界的 `datapacks` 文件夹。用到 1.8.9 没有的东西的进度会被略过，日志里会写明是哪些。

| 命令 | 作用 |
| --- | --- |
| `/advancement grant <玩家> everything` | 给予全部进度。把 `grant` 换成 `revoke` 就是收回。 |
| `/advancement grant <玩家> only <进度> [条件]` | 给予一个进度，或者它的一部分。 |
| `/advancement grant <玩家> from <进度>` | 给予它和它后面的全部进度。`until` 是它和它前面的，`through` 是两边都给。 |
| `/reload` | 重新读取数据包。 |

## 其他版本的服务器

装上 [ViaForge](https://modrinth.com/mod/viaforge) 后，1.8.9 客户端可以加入更新或更旧的服务器。这样的服务器会把你当成它那个版本的玩家，也按那个版本的方式要求你移动。本模组知道每项功能从哪个版本开始是新的行为，并把它当作服务器的建议：例如在 1.16.5 的服务器上，你能跳得和 1.16.5 一样高，潜行时能通过 1.5 格高的空隙。多人游戏模式不限制这些服务器；想用自己的版本，可以关闭功能旁边的**跟随服务器**。ViaForge 是可选的。ViaForge 已经不再更新，26.3 及以上的服务器有时会以“Invalid move player packet received”断开用它加入的玩家。[ViaProxy](https://github.com/ViaVersion/ViaProxy) 配合新版 ViaBackwards 没有这个问题。

如果服务器自己支持 1.8.9（例如装了 ViaVersion 和 ViaBackwards），或者你通过 ViaProxy 加入，它知道你用的是 1.8.9，对本模组来说和其他服务器一样。如果新版服务器装了 [version](https://github.com/urntt/version) 1.3.0 或更新版本，你还能看到其他玩家副手里的物品、他们怎样使用副手、谁是左撇子，以及滞留药水的云。[version-extra](https://github.com/urntt/version-extra) 能显示更多新版服务器上的东西。装了 ViaFabric 的 Fabric 服务器还要装 1.3.0 或更新版本的 version 才能让你进来；没装的话，1.8.9 客户端目前会在加入时超时，要用 ViaProxy 或 ViaForge。

## 游戏规则

更新的版本用游戏规则控制世界的很多行为。本模组把 1.8.9 没有的这些规则加进 `/gamerule`，每个世界单独设置。除 `locatorBar` 外，玩家不需要装本模组；它们也和各项功能选择的版本无关。每条规则默认都保持 1.8.9 的行为，第三列是 26.4.1 的默认值。例如 `/gamerule tntExplosionDropDecay false` 会让 TNT 掉落它炸掉的全部方块。

| 规则 | 默认值 | 26.4.1 | 作用 |
| --- | --- | --- | --- |
| `allowEnteringNetherUsingPortals` | `true` | 相同 | 下界传送门能把玩家和生物送到下界。返回主世界始终可以。 |
| `blockExplosionDropDecay` | `true` | 相同 | 床炸掉的方块可能什么都不掉落。 |
| `commandBlocksEnabled` | `true` | 相同 | 命令方块能运行。 |
| `commandModificationBlockLimit` | `32768` | 相同 | 一条 `/fill` 或 `/clone` 最多能覆盖多少个方块。 |
| `disablePlayerMovementCheck` | `false` | 相同 | 服务器不再拉回一次移动太远的玩家。 |
| `doImmediateRespawn` | `false` | 相同 | 玩家死亡后直接重生，不显示死亡界面（极限模式除外）。 |
| `doVinesSpread` | `true` | 相同 | 藤蔓会生长。 |
| `doWeatherCycle` | `true` | 相同 | 天气会变化。 |
| `drowningDamage` | `true` | 相同 | 溺水会伤害玩家。 |
| `enderPearlsVanishOnDeath` | `true` | 相同 | 投掷者死亡时，飞行中的末影珍珠会消失。 |
| `fallDamage` | `true` | 相同 | 摔落会伤害玩家。 |
| `fireDamage` | `true` | 相同 | 火和熔岩会伤害玩家。 |
| `fireSpreadRadiusAroundPlayer` | `-1` | `128` | 火只在玩家周围这么多格内蔓延；`-1` 表示任何地方。 |
| `globalSoundEvents` | `true` | 相同 | 所有人都能听到凋灵生成和末影龙死亡的声音。 |
| `lavaSourceConversion` | `false` | 相同 | 两个熔岩源之间的熔岩会变成熔岩源。 |
| `locatorBar` | `false` | `true` | 装有本模组的玩家会在经验条的位置看到其他玩家的方位。对远处的玩家，服务器只告知方向；潜行、隐身、戴着南瓜或头颅的玩家不会显示。 |
| `maxEntityCramming` | `0` | `24` | 同时碰到至少这么多个其他实体时会窒息；`0` 表示不会。 |
| `mobExplosionDropDecay` | `true` | 相同 | 苦力怕、恶魂和凋灵炸掉的方块可能什么都不掉落。 |
| `playersNetherPortalCreativeDelay` | `0` | 相同 | 创造模式下在传送门里要等多少刻。 |
| `playersNetherPortalDefaultDelay` | `80` | 相同 | 其他模式下在传送门里要等多少刻。 |
| `playersSleepingPercentage` | `100` | 相同 | 跳过夜晚需要多少比例的玩家睡觉。设成 `100` 以外的值时还会显示有多少人在睡；大于 `100` 时不能跳过。 |
| `pvp` | `true` | 相同 | 玩家可以互相伤害。 |
| `snowAccumulationHeight` | `1` | 相同 | 下雪时最多积多少层雪，最多 8 层。 |
| `spawnMonsters` | `true` | 相同 | 怪物会生成（刷怪笼不受影响）。 |
| `spawnRadius` | `-1` | `10` | 玩家出现在世界出生点周围多少格内；`-1` 使用 Forge 原本的范围。 |
| `spawnerBlocksEnabled` | `true` | 相同 | 刷怪笼能工作。 |
| `tntExplodes` | `true` | 相同 | TNT 可以点燃并爆炸。 |
| `tntExplosionDropDecay` | `true` | `false` | TNT 炸掉的方块可能什么都不掉落。关闭后 TNT 会掉落全部方块，和 26.4.1 一样。 |
| `waterSourceConversion` | `true` | 相同 | 两个水源之间的水会变成水源。 |

规则的名字按 1.8.9 自己的规则那样书写；26.4.1 的写法不同，例如 `tnt_explosion_drop_decay`。移除本模组后，世界仍会保留这些规则，但它们不再起作用。

## 开发

Gradle 使用 `gradle.properties` 里 `gradle_jdk_version` 指定的 JDK 版本运行，并用 `java_version` 指定的 Java 版本（Java 8，Minecraft 1.8.9 需要它）编译和运行模组。如果没有安装这个 JDK，Gradle 会自动下载。

构建模组并运行单元测试：

```bash
./gradlew build
```

生成的 jar 文件位于 `build/libs/`。它包含了 [Mixin](https://github.com/SpongePowered/Mixin)：模组用它来修改游戏，而 Forge 1.8.9 本身不带 Mixin。

启动带有本模组的游戏：

```bash
./gradlew runClient
```

运行客户端游戏测试。它会启动 Minecraft 和专用服务器、创建测试世界，并测量游戏的行为：

```bash
./gradlew runClientGameTest
```

游戏测试需要显示器。在没有显示器的 Linux 机器上，请在 Xvfb 下运行，并安装 Mesa 的 OpenGL 驱动和 `xrandr`，游戏使用的 LWJGL 2 需要它们（在 Ubuntu 上是 `xvfb`、`libgl1-mesa-dri` 和 `x11-xserver-utils`）：

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

加上 `-PviaForgeRuntime=true` 后，测试会带着 ViaForge 运行，并通过它加入 Mojang 的 1.16.5 服务器。构建时会从 Mojang 下载这个服务器。加上 `-PoneConfigRuntime=true` 后，测试会带着 OneConfig 运行（由它自己的加载器下载），同时检查 OneConfig 模式。

测试的截图保存在 `build/run/clientGameTest/screenshots/`。

## 许可证

[MIT](LICENSE)
