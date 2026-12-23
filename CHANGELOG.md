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
