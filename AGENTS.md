# AGENTS.md

Instructions for AI coding agents working in this repository. `CLAUDE.md` imports this file, so keep all agent guidance here.

## Project

`version` is a [Forge](https://files.minecraftforge.net/) mod for Minecraft: Java Edition 1.8.9 that lets the player choose, for each part of how the game feels and behaves, which Minecraft version it behaves like, and combine the choices freely.

It is the 1.8.9 Forge counterpart of [urntt/version](https://github.com/urntt/version), the Fabric mod that brings the behavior of 1.8.9 and 1.7.10 to the latest release. This mod goes the other way: it brings newer behavior to 1.8.9.

Related repositories, all by the same author:

- [urntt/version](https://github.com/urntt/version) is the source of the features, their names, and their verified behavior (`docs/behavior.md` there names the methods of both versions), and the model for the feature registry, the presets, and the settings. Keep the two mods consistent where they overlap. Its code targets a different loader and Minecraft version, so port the logic rather than copying files.
- [urntt/invisibility-forge](https://github.com/urntt/invisibility-forge) and [urntt/nojumpdelay-forge](https://github.com/urntt/nojumpdelay-forge) are the models for a 1.8.9 Forge mod: the build, Mixin in the jar, the configuration screen, the configuration modes, the OneConfig integration, the tests, and CI. [urntt/dglab-forge](https://github.com/urntt/dglab-forge) shows how to build a OneConfig page in code.
- [urntt/hiteffect](https://github.com/urntt/hiteffect), [urntt/sprint](https://github.com/urntt/sprint), and [urntt/nojumpdelay-forge](https://github.com/urntt/nojumpdelay-forge) own their features. Do not reimplement them here.

## Project decisions

These decisions are settled. Do not deviate from them without the user's explicit approval.

### Minecraft and toolchain

- The only target is Minecraft 1.8.9 with Forge 11.15.1.2318, the final Forge build for 1.8.9. This repository is never ported to other Minecraft versions; newer versions are covered by urntt/version.
- `gradle.properties` is the single source of truth for the mod, Minecraft, Forge, MCP mappings, Gradle plugin, Mixin, and Java versions. `settings.gradle.kts`, `build.gradle.kts`, `mcmod.info`, `version.properties` (where Forge reads the mod version), the mixin configs, and the CI workflows read them from there; do not restate them elsewhere. The one exception is `@Mod(acceptedMinecraftVersions = "[1.8.9]")`, which must be a compile-time constant and repeats the fixed target.
- Java: the mod is compiled for and runs on Java 8 (`java_version`), which Gradle provisions as a toolchain. Gradle itself runs on a newer JDK (`gradle_jdk_version`), because Loom requires it.
- Build setup, as in urntt/invisibility-forge: Essential's fork of Architectury Loom (the `gg.essential.loom` plugin) with MCP `stable_22` mappings and the Gradle Kotlin DSL, plus the Gradle Shadow plugin (`com.gradleup.shadow`), which bundles Mixin into the jar before Loom remaps it.
- Pin every plugin version to a release; do not use dynamic versions such as `0.10.0.+`.

### Identity

| Item | Value |
| --- | --- |
| Mod ID | `version` |
| Display name | `version` |
| Maven group | `com.urntt` |
| Base package | `com.urntt.version` |
| Version format | `<SemVer>+1.8.9`, for example `1.0.0+1.8.9` |
| License | MIT |

The mod version itself follows [Semantic Versioning](https://semver.org/); the `+1.8.9` suffix is build metadata naming the Minecraft version. Version numbers start at `1.0.0`, independent of urntt/version's releases.

### Distribution

- Releases are published only as GitHub Releases. Do not publish to Modrinth, CurseForge, or any other mod platform, and do not add publishing tooling for them.
- `README.md` must clearly state the risks, in both languages:
  - Many features change player movement, attack timing, hit detection, or collisions. Servers with anti-cheat systems expect a 1.8.9 client to move like 1.8.9, so they may detect the difference and set the player back, kick them, or ban them, and some features give an advantage that breaks a server's rules. The mod does not try to hide itself from or bypass any anti-cheat.
  - Those features are disabled on servers without the mod until the player allows the server.
  - On a server or in a world with the mod, the server rule features change the rules for everyone.
  - Choosing a different version than the server makes the client and the server disagree: rubber-banding, ghost blocks, hits that do not register, or getting stuck.
  - The newer behavior is reproduced inside 1.8.9, not by running newer code, so some details cannot be identical.
  - Other mods that change the same behavior may conflict.
- The mod must never try to hide itself from or bypass server anti-cheat systems.

### Scope and behavior

- **Reference behavior.** The behavior of every version is taken from the real code of that version, not from memory, wikis, or other mods. It is reimplemented in this mod's own code; decompiled Minecraft code is never copied or committed.
- **Low-level details first.** What the user means by the feel of a version is mostly a sum of small, low-level differences, each barely noticeable alone (for example the velocity cutoff that makes 1.8.9's highest jump 1.24919 blocks and the newer one 1.25220). Each such difference is its own feature, so players can combine them; do not merge them into broad features.
- **Verification.** Every feature is verified in the decompiled code of the versions it offers before it is implemented, and proven in game by a measurement that differs between its variants. A difference that the code does not show is not a feature.
- **Which features.** The user chose from a checklist of urntt/version's features: every one that 1.8.9 can show, with its 1.7.10 version where urntt/version has one. The attack sounds and the armor sounds were left out at first, because 1.8.9 does not have their sounds, and joined once the user approved where to get them (see "Newer sounds and textures"). In addition the user wants newer mechanics that 1.8.9 lacks, such as the recipe book, the offhand, and glowing; those come from a second checklist, of which the user chose all 48, and a third one about potions, enchantments, how blocks are placed, the creative inventory, and commands, of which they chose everything as well. Whatever would keep players without the mod off a server belongs in [urntt/version-extra](https://github.com/urntt/version-extra) instead: the shield, the elytra, the totem of undying, the grindstone, the smithing table with the upgrade of equipment, netherite, and the greater world height; its `AGENTS.md` lists all of it. From a fourth list, the user chose ten small differences: the sneak key in water, slime blocks, Punch, fishing for items, full buckets, particles of several effects, the key that repeats a recipe, clicks while using an item, the attack indicator next to the hotbar, and more F3 combinations. Lingering potions stay here, as marked splash potions, and are brewed with dragon's breath, an item of version-extra. The advancements of the second checklist belong here too, since they keep nobody off a server: those that 1.8.9 can reach. Last of all, the user wants a switch that gives the blocks and items 1.8.9 already has their textures of 26.4.1, whose files come from where the others do (see "Newer sounds and textures"). Ask before building any mechanic that is not on a checklist.
- **Features.** The feature registry (`com.urntt.version.feature`, `Features.ALL`) is the single source of the features: their ids, categories, kinds, and versions. The configuration file, the settings screen, the network sync, the command, and the tests are all derived from it; do not list features anywhere else in code. The ids, categories, and kinds are those of urntt/version, so that both mods understand each other's suggestions.
  - Kinds decide where a feature applies and who decides:
    - **Display**: only changes what the client draws or plays, or how the player's own mouse input is scaled. It always follows the player's own choice, everywhere.
    - **Client feel**: changes the local player's movement, input timing, or hit detection, or where the client moves other entities. On a server without the mod it is limited by the multiplayer mode; a server with the mod suggests a version.
    - **Server rule**: computed by the server (damage, knockback, armor, regeneration, collision shapes, poses). The server applies its own setting; the client's prediction and display follow the server's suggestion unless the player declines it.
  - Each feature lists the versions whose behavior it can reproduce, in release order: 1.8.9, which is vanilla here (`GameVersion.VANILLA`), and 26.4.1, whose code the newer behavior is taken from (`Feature.of`); and 1.7.10 where it behaved differently from 1.8.9 (`Feature.ofAll`). A version a feature does not offer behaved like 1.8.9 (`Feature.behaviorOf`), which presets use.
  - `Choices` holds a version per feature; a feature without an entry follows vanilla. Presets ("All 26.4.1", "All 1.8.9", "All 1.7.10") set every feature to how a version behaved. They are actions, not a stored mode: afterwards each feature can be changed on its own.
- **Game rules.** What 26.4.1 controls with a game rule is a game rule here too, not a feature: each world sets it with `/gamerule`, and neither the presets nor the main toggle touch it. `NewerGameRule` is the single source of these rules. They start on 1.8.9's behavior, as the features do, even where 26.4.1's default differs. A rule only decides what 26.4.1's rule decides; for example, `maxEntityCramming` harms crammed entities, while how entities push each other is a feature.
- **Options.** What 26.4.1 controls with an option in its menus is an option here too, not a feature, since no version has only one of its values: presets leave the options alone, and each starts at the value at which the game behaves like 1.8.9. `NewerOption` is the single source of these options. They apply while the main toggle is on: display options everywhere, client feel options (toggling the attack and use keys) also need the multiplayer mode's permission on servers without the mod. No server suggests a value for them. Toggle Sprint is one of them although urntt/sprint has such a key, as the user asked: urntt/sprint does not exist for 1.8.9. One option is of no version, as the user asked: Swing on Clicks, which urntt/version offers as a version of Swing While Using Items.
- **Newer sounds and textures.** Some features need sounds or textures that 1.8.9 lacks. They are Mojang's, so neither the jar nor the repository contains them. The user approved this plan:
  - `features.json` in `assets/version/newer_assets` lists what each feature or option uses, by the names of the newer release, and under `replaces` which of 1.8.9's textures they take the place of. `./gradlew updateNewerAssets -PnewerMinecraft=<version>` writes `files.json` from it, with the size, the hash, and the place of each file; it needs the internet. Run it again after changing `features.json`.
  - When the game starts, the mod looks for the files in the player's own copy of the newer release, in the folders of the usual launchers, without asking.
  - Whatever is still missing can be downloaded from Mojang's own servers, never from anywhere else. Only the files themselves are downloaded, even from the client's jar. The mod asks before the first download, and only once a feature that needs a missing file follows its newer version: when the title screen opens or the settings close. The answer is kept. Only files with the recorded hash are used.
  - Until then, or if the player declines, the mod uses what is in its jar under the same names: drawings of its own, and in `sounds.json` similar sounds of 1.8.9. Blocks, items, mobs, and screens of 1.8.9 keep their textures. A sound event changes only once all of its newer sounds are there.
  - The files are kept in `newer-assets` in the game's folder, together with the answer. version-extra uses the same folder in the same way, so the player answers once; keep both mods' code for it in step.
  - Servers never need any of this.
- **Defaults.** Every feature defaults to 1.8.9's own behavior, so installing the mod changes nothing until the player picks something. The main toggle is on by default, because it then changes nothing either.
- **Dedicated servers.** The mod also runs on dedicated servers, as the user decided. Players and servers may each have the mod without the other (`acceptableRemoteVersions = "*"`), so nothing may require the other side: never register blocks, items, or entities, and never send anything 1.8.9 cannot read to a client without the mod. Newer enchantments (`NewerEnchantment`) and status effects (`NewerEffect`) are registered, always, because Forge lets clients without them join and the numbers must not depend on settings; while their feature follows 1.8.9, nobody can get them and they do nothing. A 1.8.9 client leaves out an enchantment it does not know, but crashes when it is told of such an effect, so the server only tells clients with the mod.
- **Server suggestions.** A server with the mod sends each client with the mod the version it applies for every client feel and server rule feature (`SuggestionsPayload`, on the channel `version:suggestions`), on join and whenever its settings change. A client with the mod shows itself by registering the channel, which Forge does while it logs in. For each such feature the client has a "follow server" setting, on by default: while it is on, the server's version applies on the client; while it is off, the player's own version applies even though it disagrees with the server. Only a server that sends the payload counts as a server with the mod. The channel and the format are those of urntt/version, so that both mods understand each other through a proxy or a protocol mod; keep them in step.
- **Glowing.** The server marks glowing entities with 26.4.1's entity flag, which every client ignores or knows, and tells clients with the mod the color of the outline (`GlowPayload`, on the channel `version:glow`), because 1.8.9's clients do not know the teams of mobs and items.
- **Hits.** What a hit is, only the server knows: whether it hurt, swept, or was critical. A server with the mod therefore tells each client with the mod within 32 blocks about every player's hit (`AttackPayload`, on the channel `version:attack`), for the attack sounds and the sweep's particle, and greets a client that joins on the same channel. On a server that has not greeted it, the client works out the player's own hits.
- **Movement the server checks.** Features that change how blocks stop a move, or anything else the server computes again for a player, also apply on the server with the server's version, through `VersionRules.version(feature, entity)`.
- **Singleplayer and LAN.** The integrated server applies the host's own effective versions. In a world the host opened to LAN, the other players receive the host's versions as the server's suggestions.
- **Servers without the mod.** The multiplayer mode is a hard limit for client feel and server rule features: on a server it rules out, they behave like 1.8.9. `DISABLED` (the default) rules out every such server, `WHITELIST` allows only servers in the server list, and `BLACKLIST` allows every server except those in it. Display features are not limited. On a server with the mod the multiplayer mode does not apply, because the server's suggestions take its place.
- **Via.** The user wants the mod to work with ViaVersion and its relatives.
  - *On the client*, [ViaForge](https://github.com/urntt/ViaForge) lets a 1.8.9 client join newer servers. The server then takes the client for one of the version chosen there and expects its movement, so that version acts as the server's suggestion, as ViaFabricPlus's does in urntt/version: a feature follows the newer behavior if the target version is at least the one that introduced it, and 1.8.9 otherwise. Each feature therefore records the protocol version its newer behavior came with (`Protocol`), or that no server expects it (`Feature.display`). The multiplayer mode does not limit such a server, and the suggestions of a server with the mod win. Only the `com.urntt.version.client.compat.viaforge` package references ViaForge's and ViaVersion's classes; the rest of the mod asks `compat.ViaForgeBridge`.
  - *On the server or a proxy*, ViaVersion with ViaBackwards and ViaRewind lets a 1.8.9 client join a newer server. That server and its anti-cheat know that the client runs 1.8.9, so nothing is allowed that would not be allowed without Via: the multiplayer mode still decides. ViaVersion announces the real version in the channels `vv:server_details`, `vv:proxy_details`, `vv:mod_details`, and `vv:app_details`; the mod may read them to show the version and for what the server computes anyway, such as the attack cooldown. It does not do so yet.
  - *Newer servers with urntt/version* tell this mod how others use their arms (`ArmsPayload`), and of lingering clouds (`CloudPayload`, the same message as its own servers send). What an offhand holds comes in the game's packet for the main hand of the entity `-1 - id`, so that ViaVersion translates the item (`ReceivedOffhandMixin`). Change these formats in both repositories together, and keep the bytes in the tests of both the same.
  - No Via mod runs on a Forge 1.8.9 server. Newer clients join one through a proxy with ViaVersion, or ViaProxy, in front of it; server rules apply to them too.
  - Behind a proxy a player changes servers without a new connection, so suggestions end when the new server sends its brand (`MC|Brand`), which comes before any suggestion (`ServerBrandMixin`).
- **Configuration modes**, shown as the first button of the configuration screen:
  - Disabled: every feature behaves like 1.8.9, and the toggle key changes nothing and says so.
  - Custom: the mod's own settings apply: the main toggle, the features with their "follow server" settings, and the scene rules.
  - OneConfig: the settings registered with OneConfig apply, with the custom defaults except that the main toggle is off. It has no scene rules: once the main toggle is on, the features apply in singleplayer and on every server. The main toggle is the switch on the mod's card (OneConfig's own `enabled` field). The page is built from the feature registry in code (`VersionOneConfig`, with OneConfig's widgets bound in `BoundOptions`): a general tab with the main toggle, the presets, and buttons for the mod's screens, and a tab per category, where each feature that servers suggest a version for shares its row with its "follow server" checkbox. The page is always in English, because OneConfig 0.2.2's fonts have no Chinese characters. The mod's own screen shows the settings greyed out with the values OneConfig applies, without the defaults, reset, and multiplayer sections, next to an "Open in OneConfig" button, and the mode button's tooltip repeats the multiplayer warning. This mode is only offered when OneConfig is installed.
  - The mode is stored only once the player picks one with the mode button. Until then, OneConfig mode applies while OneConfig is installed and Custom mode otherwise. If the configuration file selects OneConfig mode but OneConfig is missing, the mod behaves as in Custom mode and keeps the saved mode until the player changes it.
- `VersionController` is the single owner of which version a feature follows on the client. It combines the configuration mode, the main toggle, the scene, the multiplayer mode, the server's suggestions, and the player's "follow server" settings, and reads the settings through suppliers, so the unit tests can give it any. Mixins only ask the controller (client) or `ServerRules` (server) through `VersionRules`. They ask many times in every frame, so the settings are only read into `Choices` and `SceneRules` when they change.
- Reset rules restore the scene's default of the main toggle when the player joins a world: "reset on world exit" for every world, and "reset on game exit" for the first world after the game starts. Both are off by default. They never change the features.
- Server list entries match the connected address by host (case-insensitive, after IDN conversion, and required to be a valid domain name or IP address) and by port only when the entry specifies one.
- **Key bindings**, both unbound by default, in the mod's own category: `key.version.toggle` flips and saves the main toggle and shows the new state on the action bar; `key.version.open_settings` opens the configuration screen. Keep the names stable, so players keep their bindings.
- **Server settings.** A dedicated server stores its versions in `config/version-server.json`; every change is written immediately, and the file is read when the server starts. `ServerRules` owns them. The integrated server reads an immutable snapshot of the host's effective versions instead.
- **Command.** `/version rules` shows the server's versions to everyone; `/version set <feature> <version>`, `/version preset <version>`, and `/version reload` need an operator and only change settings through `ServerRules`. In singleplayer and LAN worlds they say that the host's settings apply. Newer commands such as `/locate` (`NewerCommand`) are always registered, but the server only knows and lists them while their feature follows 26.4.1; `UnknownCommandMixin` answers as for any unknown command otherwise.
- Text the server sends must be readable on clients without the mod, and 1.8.9 has no fallback for a missing translation: build it with `ServerTexts`, which sends a translation only to clients that told Forge they have the mod, and the text in the server's language to the others.
- **Not in scope.** New blocks, items, and world generation (urntt/version-extra has those the user wants), protocol translation, behavior that no Minecraft version had, and the features of the author's other mods.

### Localization

- All user-facing text uses translation keys. Never hard-code display strings.
- Provide translations in `assets/version/lang/en_US.lang` and `zh_CN.lang` (the 1.8.9 `.lang` format), and keep both complete whenever a translation key is added or changed. Follow the names and wording of urntt/version.
- Never open a screen of the mod in place of the first title screen: Forge's loading screen ends right after that one opens and leaves OpenGL's textures off while the game believes that they are on, which only the title screen repairs when it is drawn. Open the screen after that, as `NewerAssetEvents` does.
- 1.8.9 cannot show a character whose glyph starts in the right half of its cell, such as the fullwidth left parenthesis: it moves the rest of the line far off the screen. Use ASCII parentheses; `TranslationsTest` checks every character.
- The description in `mcmod.info` is English only, because Forge does not translate mod metadata.

### Dependencies

- Required: Minecraft Forge only.
- Bundled: [Mixin](https://github.com/SpongePowered/Mixin) `0.7.11-SNAPSHOT`, the version Forge 1.8.9 mods bundle, as in urntt/invisibility-forge. Forge 1.8.9 does not ship Mixin, so the jar contains its runtime classes (without its annotation processor), and its manifest names Mixin's tweaker (`TweakClass`) and the mod's mixin config (`MixinConfigs`), with `FMLCorePluginContainsFMLMod` and `ForceLoadAsMod` so Forge still loads the jar as a mod. Mixin's own license travels with it as `META-INF/LICENSE_mixin.txt`. The refmap is written at build time by the annotation processor of the Mixin `0.8.5` release (`mixin_processor_version`, its `processor` jar), with Loom's legacy mixin annotation processor integration.
- [MixinExtras](https://github.com/LlamaLad7/MixinExtras) cannot be bundled: it needs Mixin 0.8, and versions 0.1.1 and 0.5.5 both fail to start with Mixin 0.7.11 (`NoSuchMethodError`). Mixins use only what Mixin 0.7.11 offers.
- Optional: [ViaForge](https://github.com/urntt/ViaForge) (see "Via"), compile-only and never bundled. This is the user's fork, which carries on the archived original from 4.5.0 on. Its version is in `gradle.properties`, and the build takes the jar from its GitHub release. Update it when the fork has a new release.
- Optional: [OneConfig](https://polyfrost.org/) 0.2.2, the only line released for Forge 1.8.9, compile-only and never bundled. Only the `com.urntt.version.client.compat.oneconfig` package references its classes; the rest of the mod asks `compat.OneConfigBridge`. Its file is `version-oneconfig.json`, distinct from the mod's own `version.json`. OneConfig's Gson stores static fields too, so every field of `VersionOneConfig` that is no setting is `transient`.
- OptiFine is neither a dependency nor part of the build or the tests, because it must not be redistributed. When that was last checked by hand, every mixin applied with all of its versions for 1.8.9 (HD_U_H5 to M6_pre2), and the game tests passed in a normal game with M5.
- Code must work with the libraries bundled with Minecraft 1.8.9 (for example Guava 17 and Gson 2.2.4) and with the Java 8 language level.
- Do not add other dependencies without the user's explicit approval.

### Implementation

- Language: Java only.
- Source sets: `src/main` holds the mod, `src/test` the unit tests, and `src/gametest` a development-only test mod with its own mixins that only the `runClientGameTest` task loads. Forge finds a development mod's assets next to its classes, so the build puts resources into the classes directory.
- Forge 1.8.9 loads one jar on both sides. Classes that only a client has are referenced only from `com.urntt.version.client` and from the mixins under `mixin.client`, which `mixins.version.json` lists under `client`; `VersionMod` reaches them through `CommonProxy`. A dedicated server fails on any other reference, in part only in its log, which `VersionServerGameTest` checks.
- Network events arrive on network threads. The client applies them in their order at the start of the next tick (`ClientEventHandler`); the server queues them with `addScheduledTask`.
- `docs/behavior.md` records each feature's verified behavior and the methods of every version where it lives. Update it in the same change as the feature.
- `combat/OtherEquipment` is for other mods, which tell it how their equipment follows the newer game. version-extra looks its methods up by name, as it does with those of the offhand (`hand/Offhand`, `hand/TwoHandedPlayer`, `client/hand/Hands`, `client/hand/DrawnHand`), so that neither mod needs the other; keep their names and arguments. It also tells `world/WorldHeights` how far down its worlds go, so ask that class and not for 0 and 256.
- Change the game with mixins. The only class transformer is `BlockBoxTransformer`, because every class, also of other mods, may read the box of a block, and a mixin only reaches the classes it names. `CorePlugin` starts it; the jar's manifest names that class, and the run configurations pass it with `fml.coreMods.load`. It does so through `LateTweaker`, because in a normal game Mixin starts the plugin before Forge gives the fields the names that the transformer looks for. A development environment has other names and another order, so what the transformer does there says nothing about a normal game.
- Read the code that a mixin targets as Forge patches it, not only vanilla's: Forge changes many methods of 1.8.9 and replaces some classes, for example the HUD (`GuiIngameForge`) and when the held item is raised again (`Item.shouldCauseReequipAnimation`).
- The mod must also work with OptiFine, which replaces many of the game's classes before mixins see them. Injections into rendering, the camera, chunks, and textures can fail to apply there, which crashes the game. Compare such a method with OptiFine's version of it; where they differ, inject what both have in common, or give both ways one `@Group` with `min = 1, max = 1`. Do not ask the game for anything that needs its settings in a static initializer, because OptiFine's hooks may run before they exist.
- Mixins: name handler methods `version$<what>`. Avoid `@Overwrite`. Never add an override of an inherited method to a vanilla class in a mixin; inject into the class that declares the method instead. Read the whole method before injecting into it, and pick the injection point that depends on the least of its structure. Mark every other method and field a mixin adds with `@Unique`: Mixin otherwise keeps only one of two methods with the same name in one class, and only logs that. `VersionClientGameTest` looks for this in the log.
- The icon is the same as urntt/version's. Its source is `art/icon.svg`. `src/main/resources/assets/version/icon.png` is rendered from it at 512 x 512 pixels with a transparent background; render it again whenever the SVG changes, and keep both identical to urntt/version's.

### Testing

- The client game tests in `src/gametest` start Minecraft, create superflat worlds, and measure the game. `VersionGameTestMod` lists them. Run them with `./gradlew runClientGameTest`, which starts from a fresh run directory and fails if the game exits with a non-zero code; `-PgameTests=<class>,<class>` runs only those classes, and `-PgameTests=1/3` the first of three parts of all of them. `README.md` describes how to run them on a headless machine.
- `ClientGameTestContext` makes the client and the test take turns: at the end of each tick the client waits until the test lets it run on, so a test that waits a tick and then reads a value sees every tick exactly once. Work for the client runs between two ticks (`runOnClient`, `computeOnClient`). The integrated server keeps its own pace.
- The unit tests in `src/test` cover everything that needs no running game: the registry, choices and presets, the controller's rules for each kind of feature in each scene, the configuration files, the payloads' formats, the address matching, where the newer sounds and textures come from (with a server on the same machine), and that both translations hold exactly the keys in use. `./gradlew build` runs them.
- `VersionClientGameTest` checks the metadata, that Mixin applied every method, the defaults, the settings screens in both languages with the length of every tooltip, the keys, and that a hosted world follows its host. `StartQuestion` runs before every test and checks that a player who needs the newer sounds and textures is asked as the game starts, and can see the question. `VersionAssetsGameTest` downloads the newer sounds and textures from Mojang's servers, so it needs the internet and a computer without an installed copy of the newer release; every other test answers the question with "no". Each category of features has a class of its own that measures them, and so do the game rules about the world, players, and mobs. `JumpHeight` measures the highest jump, 1.24919 blocks in vanilla, which proves that measurements are exact.
- `VersionServerGameTest` joins real dedicated servers, one with the mod and one without it. `DedicatedServer` starts them in processes of their own with the test's class path, because the game's classes in the client process lack the dedicated server; their logs are in `build/run/clientGameTest/server-*/server.log`.
- With `-PviaForgeRuntime=true`, the tests run with ViaForge, and `VersionViaForgeGameTest` joins Mojang's 1.16.5 server through it. The build downloads that server, checked against the SHA-1 in `gradle.properties`; it is never committed or bundled, and the test accepts the Minecraft EULA only for that local server. ViaForge is a coremod that only starts from the `mods` folder, so the build copies it there instead of adding it to the class path. CI runs the tests without extra mods, with ViaForge, and with OneConfig.
- With `-PoneConfigRuntime=true`, the tests run with OneConfig, which Polyfrost's launch wrapper downloads as the game starts, and `VersionOneConfigGameTest` checks its page, its file, and OneConfig mode. The other tests change the mod's own settings, so `StartQuestion` then chooses custom mode for them.
- Every test must be shown to be able to fail: break what it checks, see it fail, and restore it.
- A successful build does not prove that a mixin has the intended effect; only the client game tests do. Keep them passing and extend them when behavior changes.

### CI, releases, and changelog

- GitHub Actions (`.github/workflows/build.yml`) builds the project and runs the client game tests on every push and pull request, in three jobs per variant (without extra mods, with ViaForge, and with OneConfig), each with a third of the game tests, and uploads the jar, the screenshots, and the logs of the test servers.
- Both workflows cache Gradle's dependencies through `actions/setup-java` and share that cache. The cache key covers the Gradle files and `gradle.properties` without `mod_version`, so a release build restores what the CI build of the same commit downloaded.
- Maintain `CHANGELOG.md` following [Keep a Changelog](https://keepachangelog.com/). Record every user-visible change under `Unreleased` in the same change that introduces it.
- `.github/workflows/release.yml` builds the mod and publishes a GitHub Release for the project version, with the jar attached and the matching `CHANGELOG.md` section as release notes. It runs when a tag `v<version>` (for example `v1.0.0+1.8.9`) is pushed, or when started manually on a branch, in which case it creates that tag on the branch's latest commit. It fails if a pushed tag does not match the project version, if the changelog has no section for the version, or if the release already exists.
- Release only when the user asks. To release, set `mod_version` in `gradle.properties`, rename `Unreleased` in `CHANGELOG.md` to `[<version>] - <YYYY-MM-DD>` above a new empty `Unreleased` section, commit, and push. Then start the release workflow on `main`. Claude Code cloud sessions cannot push tags, so start the workflow through the GitHub Actions API instead.

## Engineering principles

- Fix root causes, not symptoms. Diagnose the underlying cause before implementing a permanent fix. If an immediate mitigation is necessary, treat it as temporary and follow through with a root-cause fix.
- Prefer configuration-driven design for values that are expected to vary by environment, deployment, or product requirements. Avoid unexplained or duplicated magic values, but do not introduce configuration where a well-named constant is the clearer source of truth.
- Preserve a single source of truth and clear ownership for data, state, configuration, business logic, and authoritative documentation. Avoid duplicating canonical information across multiple locations.
- Do not maintain parallel legacy and replacement implementations without an explicit migration and removal plan.

## Documentation

- Keep documentation aligned with the code. When a code change affects documented behavior, APIs, architecture, configuration, workflows, or usage, update the relevant documentation in the same change.
- Keep each document's responsibility clear. For example, use `README.md` for project overview and usage, and `VISION.md` for product direction, architectural principles, or long-term decisions.
- Always specify a language identifier for fenced code blocks in Markdown.

## Language

- Communicate with the user in Chinese, including explanations, progress updates, and user-facing planning.
- Use English for development artifacts, including source code, comments, docstrings, documentation, READMEs, Git branch names, commit messages, and other deliverables intended to live in the repository.
- As an exception, `README.md` may include a Simplified Chinese translation alongside the English text.

## Git

- Do not change or override the Git author or committer identity. When an identity must be configured for commits created during the task, use:
  - Name: `urntt`
  - Email: `urntts@gmail.com`
- Do all actions on the user's behalf. Do not rewrite existing commit authorship unless explicitly requested. Do not add `Co-Authored-By` trailers or session links to commit messages or pull request descriptions.
- Develop on `main` and push directly to it. Branches and pull requests are not required.
- Because changes land on `main` without review, make sure `./gradlew build` and the client game test pass locally before pushing.
- If a branch is used, give it a category-based prefix that reflects the purpose of the change, such as `feat/`, `fix/`, `refactor/`, `docs/`, `test/`, or `chore/`.
- Follow the [Conventional Commits](https://www.conventionalcommits.org/) specification for commit messages.
