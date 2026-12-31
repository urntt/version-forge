# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Each version carries the targeted Minecraft version as build metadata, for example `1.0.0+1.8.9`.

## [Unreleased]

### Added

- Choose for each feature which Minecraft version it behaves like (26.4.1, 1.8.9, and for some 1.7.10), with presets, a main toggle, a configuration screen, and key bindings. Everything starts on 1.8.9's own behavior.
- Dedicated servers can install the mod: they apply the server rules to everyone, suggest their versions to players with the mod, and are configured with the `/version` command.
- A multiplayer mode that keeps every feature that changes movement, timing, or rules off on servers without the mod until you allow them.
- Velocity Cutoff: when a small speed counts as zero, which sets the highest jump.
- Collision Order and Step-Up: how blocks stop you in corners and how you step onto them, the latter also as in 1.7.10.
- Sneak Edge and Sneak Slowdown: when sneaking holds you on edges and when it slows you.
- Ground Block and Ladder Jump: which block decides how slippery the ground is, and whether holding jump climbs ladders.
- Position Updates: how far you move before your game tells the server.
- Sprint: Walls, Slow Input, Blindness and Water, Double Tap, and Time Limit: what starts and stops sprinting, the double tap also as in 1.7.10.
- Sneak Eye Height and Sneak Hitbox: how low your eyes and your head are while sneaking, and so which gaps you fit into.
- Swimming and Crawling: whether you swim when you sprint under water and crawl in gaps one block high.
- Sprint-Flying: whether sprinting makes you fly faster, which it did not in 1.7.10.
- Water Sinking, Diving, Sprinting in Water, Water Currents, and Ladders in Water: how you move in water.
- Shallow Lava and Lava Currents: how you move in lava.
- Fluid Box, Jumping in Fluids, and Leaving Fluids: which water and lava touch you, whether you jump in shallow ones, and when a wall lifts you out.
- Soul Sand and Blocks Along a Move: which soul sand slows you, and whether a fast move passes cobwebs and ladders by.
- Mining Fatigue: how much each level slows breaking blocks.
- Mining While Using Items: whether you can mine and block, eat, or draw a bow at once, as in 1.7.10.
- The shapes of ladders, lily pads, farmland, glass panes and iron bars, end portal frames, brewing stands, cauldrons, hoppers, and anvils, which you stand on, bump into, and aim at, and of carpets and cakes, as in 1.7.10.
- Boxes of Blocks: whether blocks of the same type can mix up their collision boxes, so that you fall into slabs (MC-73302).
- Aiming at Crops, Fences and Walls, Redstone Wire, and Small Blocks, and Outline of Stairs: whether your crosshair and the outline follow how these blocks look.
- Spawner Mob, Beacon Beam, and End Portal Surface: how these blocks are drawn.
- Held Items in First Person and in Third Person: where your hand and other players and mobs hold their items, and how an arm blocks with a sword, also as in 1.7.10.
- Sneaking Held Item and Sneaking Bodies: whether the item stays in a sneaking player's hand, and how low sneaking players are drawn.
- Hand Dip on Use, Swing on Use, and Swing on Drop: whether your hand moves when you use, throw, or drop something.
- Hand on Item Changes and Hand on Wear: when your hand goes down and up because the item in it changed.
- Swing While Using Items: 1.7.10's block-hitting, together with Mining While Using Items.
- Fishing Line, Hurt Tint, and Enchantment Glint: where the line starts, how red hurt mobs turn, and how enchanted items shimmer.
- Item Pickup, Thrown Items, Fireballs, Dropped Items, and Flat Dropped Items: how items look in the world.
- Entity Pushing: how mobs push each other apart, and whether mobs and other players push you.
- Sneak Camera, Bobbing Pitch, Bobbing Timing, and Hurt Tilt: how the camera moves when you sneak, walk, fall, and are hurt.
- Water on the Camera: how much the texture in front of the camera hides under water.
- Underwater Fog: how far you see under water, also as in 1.7.10.
- Targeting Delay: whether your clicks aim where the camera looks or where you looked at the last tick.
- Raw Mouse Input: whether your system's pointer speed and acceleration apply in the game.
- Cinematic Camera Timing: whether the cinematic camera follows the mouse every frame or every tick.
- Targeting Margin and Creative Reach: how close to an entity you have to aim, and how far you reach entities in creative mode.
- Delay After a Miss, Blocks Behind Entities, and Mob Movement: 1.7.10's clicks and mobs that fly off at once when hit.
- Movement of Others and Position Precision: how your game follows players and mobs, and how exactly the server tells where they are.
- Air Refill: whether your air comes back at once or bit by bit above the water.
- Attack Cooldown and Hand Dip: whether attacks have to charge after each swing, with the newer indicator below the crosshair or next to the hotbar, and whether your hand shows it.
- Critical Hits, Attack Exhaustion, and Knockback: whether sprinting players land critical hits, what a hit costs, and how it pushes, the last also as in 1.7.10, where the hits of a combo add up.
- Weapon Damage, Sharpness, and Strength and Weakness: how hard weapons, enchantments, and potions make you hit, which tooltips show.
- Armor, Protection Enchantments, and Sword Blocking: how much armor and its enchantments protect, and whether swords block.
- Natural Regeneration, Enchanted Golden Apple, and Food in Peaceful: how you heal and what the apple gives, the last as in 1.7.10.
- Fishing Rod Hits and Arrows in Water: whether a bobber pushes mobs and hooks players, and how far arrows fly in water.
- Fishing for Items and Punch Resistance: whether a bobber hooks dropped items, and how far Punch pushes iron golems and others who resist.
- Fall Damage and Falling Through Water: how the damage of a fall is counted, and whether water you pass through takes it away.
- Sweeping: whether sword hits also hurt mobs next to the target, with the newer particle.
- Attack Sounds and Armor Sounds: the newer sounds of hitting and of putting on armor.
- Air Bubbles: the newer air bubbles, which also show while your air comes back, with empty ones and a sound when one pops.
- Effect Icons on the HUD and Effect List in the Inventory: whether icons in the corner show your effects, and where the inventory lists them.
- Durability Bar and Tooltip Attributes: the color of the bar of a worn item, and how tooltips list damage, attack speed, and armor.
- Hunger Bar in Vehicles, Crosshair in Third Person, and Chat Position: whether boats hide the hunger bar, whether the crosshair is drawn in third person, and how high the chat is.
- Heart Flash and Player List: how your hearts flash when you are hurt and what the list of players looks like, also as in 1.7.10.
- Boss Bars and GUI Scales: a bar for every boss, and every size of the interface that fits on the screen.
- Debug Keys and Game Mode Switcher: F3+G shows chunk borders, F3+C and F3+I copy locations, blocks, and entities as commands, F3+Q lists these keys, F3+F4 opens a screen that changes your game mode, and F3+N switches to spectating and back.
- Saved Hotbars: nine hotbars for creative mode that you can use in every world.
- Creative Tabs: the creative inventory with the pages and the order of 26.4.1, and an option for a page with command blocks and barriers.
- Offhand: a second hand with its own slot. Other players with the mod see what it does.
- Boats: rowed with two oars, faster, unbreakable by crashes, and with room for two.
- Trade List and Command Hints: a list of a villager's trades that also puts in what they cost, and a list of what can come next in a command.
- Recipe Book: a list of all recipes next to the inventory and the crafting table, which also puts in what they take. The key R repeats the last recipe, or trade.
- Advancements: 49 advancements in five trees instead of the achievements, for players with the mod. Data packs can add more. The key L opens them, and administrators have `/advancement` and `/reload`.
- Ender Pearl Cooldown, Monster Spawn Light, Experience Orb Merging, and Bed Respawn Point: newer rules for pearls, monsters, experience, and beds.
- Slime Block Bounces: how high you bounce, and whether dropped items do.
- Aiming With Full Buckets: whether water lands behind grass and flowers or on them.
- Soft Landing, Bouncy Beds, Free Trapdoors, Trapdoors on Ladders, and Editing Signs: newer uses of hay bales, beds, trapdoors, and signs.
- Placing Without Support and Attaching to Glass: fence gates, pumpkins, flower pots, and beds in the air, and torches, levers, rails, and the like on every whole face.
- Chests Side by Side: chests that you put next to each other while sneaking stay apart, also next to a large one.
- Waterlogged Blocks: slabs, stairs, fences, signs, chests, and similar blocks can have water in them, which flows out of them.
- Locate Command and Tick Command: `/locate structure` finds villages, strongholds, and other structures, and `/tick` freezes the world, moves it step by step, and changes its speed.
- Newer commands: `/execute` with `as`, `if`, `store`, and the rest, selectors such as `@s` and `@e[distance=..5]`, `^ ^ ^1`, `/effect give`, `/experience`, blocks like `wool[color=red]`, and `/data`, `/item`, `/tag`, `/attribute`, `/damage`, `/ride`, `/rotate`, `/spectate`, `/swing`, `/fillbiome`, `/forceload`, `/place`, `/team`, `/teammsg`, `/bossbar`, `/stopsound`, and `/stopwatch`. Commands in 1.8.9's form go on to work.
- Functions: files with commands in the world's `datapacks` folder, with `/function`, `/schedule`, `/return`, and `/random`.
- Glowing Entities and Levitation and Slow Falling: three newer status effects, the first of which shows through walls.
- Mending, Sweeping Edge, and Walking Enchantments (Frost Walker, Soul Speed, and Swift Sneak): newer enchantments. Players without the mod can still join and only miss their names.
- Curses: armor that cannot be taken off, and items that are gone when their owner dies.
- Lingering Potions and Tipped Arrows: splash potions that leave a cloud, and arrows that carry a potion.
- Potion Glint, Potion Colors, and Particles of Several Effects: whether potions shimmer, their newer, brighter colors, and whether particles mix them.
- Block and Item Textures: the newer look of the blocks and items that 1.8.9 already has.
- Mob Textures and Screen Textures: the newer look of mobs, the title, buttons, and some icons.
- Chat Length, Pick Block From Inventory, and Armor Swapping: longer messages, and items that swap places without opening the inventory.
- The newer sounds and textures that these features use come from your own copy of 26.4.1 or, if you allow it, from Mojang's servers. Without them, the mod uses similar sounds of 1.8.9 and its own drawings.
- With OneConfig installed, OneConfig mode lets it manage the main toggle, which is off at first there, the presets, and the version and "follow server" setting of every feature.
- With ViaForge, servers of other versions get what they expect: each feature follows the version of the server you join, unless you decline it.
- On newer servers with [version](https://github.com/urntt/version) 1.3.0 or newer that let 1.8.9 clients in, you see the offhands of other players and lingering clouds.
- Options of 26.4.1 that 1.8.9 lacks: FOV Effects, Distortion Effects, Glint Speed and Strength, Attack Indicator, Biome Blend, Bold Outline, Subtitles, Chat Drafts, Left Main Hand, Auto-Jump, Sprint Window, and keys for sneaking, attacking, and using that switch instead of being held.
- Swing on Clicks: an option that swings your arm on your own screen when you click while blocking, eating, or drawing a bow.
- 29 game rules of newer versions for each world, such as `tntExplosionDropDecay` (whether TNT drops every block it destroys), `maxEntityCramming`, `playersSleepingPercentage`, `doImmediateRespawn`, and `locatorBar`, which shows players with the mod where the others are. They start on 1.8.9's behavior.
