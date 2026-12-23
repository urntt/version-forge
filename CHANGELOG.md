# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Each version carries the targeted Minecraft version as build metadata, for example `1.0.0+1.8.9`.

## [Unreleased]

### Added

- Choose for each feature which Minecraft version it behaves like (26.4.1, 1.8.9, and for some 1.7.10), with presets, a main toggle, a configuration screen, and key bindings. Everything starts on 1.8.9's own behavior.
- Dedicated servers can install the mod: they apply the server rules to everyone, suggest their versions to players with the mod, and are configured with the `/version` command.
- A multiplayer mode that keeps every feature that changes movement, timing, or rules off on servers without the mod until you allow them.
- Velocity Cutoff: when a small speed counts as zero, which sets the highest jump.
- Mining Fatigue: how much each level slows breaking blocks.
- Entity Pushing: how mobs push each other apart, and whether mobs and other players push you.
- Air Refill: whether your air comes back at once or bit by bit above the water.
- Sweeping: whether sword hits also hurt mobs next to the target, with the newer particle.
- Attack Sounds and Armor Sounds: the newer sounds of hitting and of putting on armor.
- Air Bubbles: the newer air bubbles, which also show while your air comes back, with empty ones and a sound when one pops.
- The newer sounds and textures that these features use come from your own copy of 26.4.1 or, if you allow it, from Mojang's servers. Without them, the mod uses similar sounds of 1.8.9 and its own drawings.
- 28 game rules of newer versions for each world, such as `tntExplosionDropDecay` (whether TNT drops every block it destroys), `maxEntityCramming`, `playersSleepingPercentage`, and `doImmediateRespawn`. They start on 1.8.9's behavior.
