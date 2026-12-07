# Aurora Client

A Minecraft launcher (Java Edition) with a built-in mod installer, profiles, FPS boost, friends and its own in-game mod. Built with Electron, free and open source (GPL-3.0).

[Website](https://irgendwas.net/auroraclient/en/) · [Download](https://irgendwas.net/auroraclient/en/download/) · [Guide](https://irgendwas.net/auroraclient/en/docs/) · [FAQ](https://irgendwas.net/auroraclient/en/faq/) · [Changelog](https://irgendwas.net/auroraclient/en/changelog/) · [Discord](https://discord.gg/MWWBrPbUb3) · [Deutsch](https://irgendwas.net/auroraclient/)

> Aurora Client is an unofficial fan project by ItzPhenix and is not affiliated with Mojang or Microsoft. You need a copy of Minecraft: Java Edition.

## Download

Current releases, with SHA-256 checksums, are on the [download page](https://irgendwas.net/auroraclient/en/download/).

| System | Package |
|---|---|
| Windows 10/11 | Installer |
| Linux (x64), Raspberry Pi (64-bit) | `tar.gz` to extract, with an install script |
| macOS (Intel, Apple Silicon) | Package to extract, untested and not signed by Apple |

After installation the launcher updates itself.

## Features

- **Profiles:** Vanilla, Fabric, Quilt, Forge and NeoForge in one click, RAM slider, JVM presets, custom Java path. The launcher downloads Java and all game libraries itself.
- **Mods from Modrinth:** mods, modpacks (`.mrpack`), resource packs and shaders with search, dependencies and updates. Enable or disable content per instance, switch versions, add mods by drag and drop.
- **Import and export:** instances from Modrinth App, Prism, MultiMC, CurseForge, ATLauncher and `.minecraft`; settings profiles to take your setup to other PCs.
- **FPS boost:** presets with Sodium, Lithium, FerriteCore and more, plus tuned settings and JVM flags.
- **Friends and voice chat:** friend list, direct messages, open your world for friends without port forwarding, party voice chat, share modpacks, screenshots and clips.
- **Cosmetics and AuroraCoins:** capes, 3D wings, hats, auras, companions and emotes. Shop, quests and events.
- **Aurora+ and AuroraCloud (optional):** profiles on all your PCs, share screenshots by link, share worlds, 10 GB of cloud storage.
- **Gallery, clips, world backups, server browser, statistics, crash doctor, instance repair.**
- **Languages:** German and English.

The full list, including what is still missing, is on the [features page](https://irgendwas.net/auroraclient/en/features/).

## Aurora Boost (mod)

The mod runs on your side only and is installed by the launcher. It contains no cheat features and is compatible with Sodium and Iris.

| Minecraft | Loader | Folder |
|---|---|---|
| 26.3, 26.2, 26.1.2 | Fabric, Quilt | `mod/` |
| 1.20.1 | Fabric, Quilt | `mod-1.20.1/` |
| 1.20.1 | Forge | `mod-forge-1.20.1/` |

Highlights: minimap and world map with waypoints, crosshair editor, HUD with editor, zoom, fullbright, AFK mode, auto relog, shulker preview, tooltips, notes and timers, emotes, cosmetics, two menu styles with several color themes, and loading mods in-game without a restart. On 1.20.1 the world map, waypoints, freecam and cosmetics are still missing.

## Building

Requirements: [Node.js](https://nodejs.org/), and a JDK for the mod.

```bash
npm install
npm start
```

Launcher packages:

```bash
npm run dist          # Windows (NSIS)
npm run dist:linux    # Linux x64 and arm64
```

Mod for 26.x (JDK 25):

```bash
cd mod
./gradlew build -Pminecraft_version=26.3 -Pfabric_api_version=0.166.2+26.3 -Parchives_base_name=aurora-boost-26.3
```

Matching Fabric API versions: `26.2` with `0.161.0+26.2`, `26.1.2` with `0.155.3+26.1.2`. The 1.20.1 mod needs JDK 17 or newer, the Forge variant JDK 17.

Quick headless test: `npm run test:core` installs Fabric and Sodium and starts Minecraft briefly.

## Project layout

| Folder | Contents |
|---|---|
| `main.js`, `preload.js` | Electron main process |
| `renderer/` | Launcher UI (views, event themes, 3D preview, translations) |
| `src/core/` | Launcher logic: accounts, installation, loaders, Modrinth, import, cloud, updates |
| `mod/` | Aurora Boost for 26.x with a compat layer per Minecraft version |
| `mod-1.20.1/`, `mod-forge-1.20.1/` | Aurora Boost for 1.20.1 |
| `bundled-mods/` | Mod jars shipped with the launcher |
| `scripts/` | Helper scripts and generators for cosmetic models, capes and fonts |
| `website/` | Website source (German and English) |

The server side (Aurora Hub, cloud and deploy scripts) is not part of this repository.

## Help and contact

Questions, bugs or ideas? The fastest way is [Discord](https://discord.gg/MWWBrPbUb3). More ways to reach us are on the [contact page](https://irgendwas.net/auroraclient/en/kontakt/).

When reporting a bug, please include your launcher version, Minecraft version, loader, the profile's mod list and the console log (in the launcher under Console). Never post passwords or credentials.

You can also open an [issue](https://github.com/ItzPhenix/AuroraClient/issues) for bugs in the code or suggestions.

## License

[GPL-3.0](LICENSE), Copyright (c) 2026 ItzPhenix. Forks must stay open source under the same license. The name "Aurora Client", the logo and the cosmetics artwork are not covered and may not be used for forks without permission. Minecraft is a trademark of Mojang Studios.
