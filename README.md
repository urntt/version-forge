# version

## English

English | [中文](#中文)

A Forge mod for Minecraft: Java Edition 1.8.9 that lets you choose, for each part of how the game feels, which Minecraft version it behaves like, and combine the choices freely.

This is the Minecraft 1.8.9 Forge counterpart of [version](https://github.com/urntt/version), which brings the feel of 1.8.9 and 1.7.10 to the latest Minecraft release on Fabric. This mod goes the other way: it brings newer behavior to 1.8.9.

**This mod is in early development.** It has no features yet, and there is no release to download.

## Risks

**Read this before using the mod in multiplayer.**

- **Anti-cheat.** Many of the planned features change how your player moves, when your attacks happen, which entities your hits reach, or how you collide with blocks. Servers that run anti-cheat systems expect a 1.8.9 client to move like 1.8.9. They may detect the difference and set your movement back, kick you, or ban you, and some features give an advantage that breaks a server's rules. The mod does not try to hide itself from or bypass any anti-cheat. Check each server's rules first, and use it in multiplayer at your own risk.
- **Disabled on servers by default.** Features that change movement, timing, hit detection, or collisions stay off on servers until you allow the server in the mod's settings. Features that only change what you see or hear are not limited.
- **Disagreeing with the server.** If you choose a different version than the server uses, your game and the server work by different rules. Expect rubber-banding, blocks that reappear, hits that do not count, or getting stuck.
- **Not the newer game.** The newer behavior is reproduced inside 1.8.9, not by running newer code, so some details cannot be identical.
- **Other mods.** Mods that change the same things, such as combat, animation, or protocol mods, may conflict with this one.

## Development

Gradle runs on the JDK version set by `gradle_jdk_version` in `gradle.properties`. It compiles and runs the mod with the Java version set by `java_version` (Java 8, which Minecraft 1.8.9 requires), and downloads that JDK automatically if it is not installed.

Build the mod:

```bash
./gradlew build
```

The jar is written to `build/libs/`. It includes [Mixin](https://github.com/SpongePowered/Mixin), which the mod uses to change the game and which Forge 1.8.9 does not ship.

Start the game with the mod:

```bash
./gradlew runClient
```

Run the client game tests, which start Minecraft, create test worlds, and measure how the game behaves:

```bash
./gradlew runClientGameTest
```

The game tests need a display. On a headless Linux machine, run them under Xvfb with Mesa's OpenGL driver and `xrandr`, which the game's LWJGL 2 needs (`xvfb`, `libgl1-mesa-dri`, and `x11-xserver-utils` on Ubuntu):

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

Screenshots taken by the tests are saved to `build/run/clientGameTest/screenshots/`.

## License

[MIT](LICENSE)

## 中文

[English](#english) | 中文

一个适用于 Minecraft Java 版 1.8.9 的 Forge 模组：游戏手感的每个部分都可以单独选择像哪个 Minecraft 版本，自由组合。

这是 [version](https://github.com/urntt/version) 的 Minecraft 1.8.9 Forge 版。原模组把 1.8.9 和 1.7.10 的手感带到最新版 Minecraft（Fabric），这个模组则反过来，把更新版本的行为带到 1.8.9。

**这个模组还在开发初期。** 目前没有任何功能，也没有可以下载的版本。

## 风险

**在多人游戏中使用之前，请先阅读这一节。**

- **反作弊。** 计划中的很多功能会改变玩家的移动、攻击的时机、能打到哪些实体，或者和方块的碰撞。装有反作弊系统的服务器会按 1.8.9 的规则检查 1.8.9 客户端的移动，可能因此发现差异，把你拉回原位、踢出或封禁；有些功能还会带来优势，违反服务器的规则。本模组不会尝试隐藏自己，也不会绕过任何反作弊。请先查看服务器的规则，在多人游戏中使用的风险由你自己承担。
- **在服务器上默认关闭。** 会改变移动、时机、命中判定或碰撞的功能，在你到模组设置里允许某个服务器之前，都不会在服务器上生效。只改变画面或声音的功能不受限制。
- **和服务器不一致。** 如果你选的版本和服务器不同，你的游戏和服务器就按不同的规则运行，可能会被拉回、方块重新出现、打击不算数，或者卡住。
- **不是真正的新版本。** 新版本的行为是在 1.8.9 里重新实现的，并不是运行新版本的代码，所以有些细节不可能完全一样。
- **其他模组。** 修改同样内容的模组（例如战斗、动画或协议模组）可能和本模组冲突。

## 开发

Gradle 使用 `gradle.properties` 里 `gradle_jdk_version` 指定的 JDK 版本运行，并用 `java_version` 指定的 Java 版本（Java 8，Minecraft 1.8.9 需要它）编译和运行模组。如果没有安装这个 JDK，Gradle 会自动下载。

构建模组：

```bash
./gradlew build
```

生成的 jar 文件位于 `build/libs/`。它包含了 [Mixin](https://github.com/SpongePowered/Mixin)：模组用它来修改游戏，而 Forge 1.8.9 本身不带 Mixin。

启动带有本模组的游戏：

```bash
./gradlew runClient
```

运行客户端游戏测试。它会启动 Minecraft、创建测试世界，并测量游戏的行为：

```bash
./gradlew runClientGameTest
```

游戏测试需要显示器。在没有显示器的 Linux 机器上，请在 Xvfb 下运行，并安装 Mesa 的 OpenGL 驱动和 `xrandr`，游戏使用的 LWJGL 2 需要它们（在 Ubuntu 上是 `xvfb`、`libgl1-mesa-dri` 和 `x11-xserver-utils`）：

```bash
xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest
```

测试的截图保存在 `build/run/clientGameTest/screenshots/`。

## 许可证

[MIT](LICENSE)
