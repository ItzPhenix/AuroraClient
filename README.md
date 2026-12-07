# Aurora Client

Ein Minecraft-Launcher (Java Edition) mit Mod-Installer, Profilen, FPS-Boost, Freunden und eigenem In-Game-Mod. Gebaut mit Electron, kostenlos und quelloffen (MIT).

[Website](https://irgendwas.net/auroraclient/) · [Download](https://irgendwas.net/auroraclient/download/) · [Anleitung](https://irgendwas.net/auroraclient/docs/) · [FAQ](https://irgendwas.net/auroraclient/faq/) · [Changelog](https://irgendwas.net/auroraclient/changelog/) · [Discord](https://discord.gg/MWWBrPbUb3) · [English](https://irgendwas.net/auroraclient/en/)

> Aurora Client ist ein privates Fan-Projekt von ItzPhenix und nicht mit Mojang oder Microsoft verbunden. Du brauchst eine Minecraft: Java Edition.

## Download

Aktuelle Versionen mit SHA-256-Prüfsumme gibt es auf der [Download-Seite](https://irgendwas.net/auroraclient/download/).

| System | Paket |
|---|---|
| Windows 10/11 | Installer |
| Linux (x64), Raspberry Pi (64 Bit) | `tar.gz` zum Entpacken, mit Installations-Skript |
| macOS (Intel, Apple Silicon) | Paket zum Entpacken, ungetestet und nicht von Apple signiert |

Nach der Installation aktualisiert sich der Launcher selbst.

## Was drin ist

- **Profile:** Vanilla, Fabric, Quilt, Forge und NeoForge mit einem Klick, RAM-Regler, JVM-Presets, eigener Java-Pfad. Java und Bibliotheken lädt der Launcher selbst.
- **Mods von Modrinth:** Mods, Modpacks (`.mrpack`), Resourcepacks und Shader mit Suche, Abhängigkeiten und Updates. Inhalte pro Instanz an- und ausschalten, Versionen wechseln, Mods per Drag & Drop.
- **Import und Export:** Instanzen aus Modrinth App, Prism, MultiMC, CurseForge, ATLauncher und `.minecraft`; Einstellungsprofile zum Mitnehmen auf andere PCs.
- **FPS-Boost:** Presets mit Sodium, Lithium, FerriteCore und weiteren, optimierte Einstellungen und JVM-Flags.
- **Freunde und Sprachchat:** Freundesliste, Direktnachrichten, Welt für Freunde öffnen ohne Portfreigabe, Party mit Sprachchat, Modpacks, Screenshots und Clips teilen.
- **Cosmetics und AuroraCoins:** Umhänge, 3D-Flügel, Hüte, Auren, Begleiter, Emotes. Shop, Quests und Events.
- **Aurora+ und AuroraCloud (optional):** Profile auf allen PCs, Screenshots per Link teilen, Welten teilen, 10 GB Cloud-Speicher.
- **Galerie, Clips, Welten-Backups, Server-Browser, Statistik, Crash-Doktor, Instanz reparieren.**
- **Mehrsprachig:** Deutsch und Englisch.

Eine vollständige Liste, auch mit dem, was noch fehlt, steht auf der [Features-Seite](https://irgendwas.net/auroraclient/features/).

## Aurora Boost (Mod)

Der Fabric-Mod läuft nur bei dir und wird vom Launcher installiert. Er enthält keine Cheat-Funktionen und ist mit Sodium und Iris kompatibel.

| Minecraft | Loader | Ordner |
|---|---|---|
| 26.3, 26.2, 26.1.2 | Fabric, Quilt | `mod/` |
| 1.20.1 | Fabric, Quilt | `mod-1.20.1/` |
| 1.20.1 | Forge | `mod-forge-1.20.1/` |

Auswahl: Minimap und Weltkarte mit Wegpunkten, Fadenkreuz-Editor, HUD mit Editor, Zoom, Fullbright, AFK-Modus, Auto-Relog, Shulker-Vorschau, Tooltips, Notizen und Timer, Emotes, Cosmetics, zwei Menü-Stile mit mehreren Farbdesigns und Mods im Spiel nachladen. Auf 1.20.1 fehlen noch Weltkarte, Wegpunkte, Freecam und Cosmetics.

## Selbst bauen

Voraussetzungen: [Node.js](https://nodejs.org/) und für den Mod ein JDK.

```bash
npm install
npm start
```

Launcher-Pakete:

```bash
npm run dist          # Windows (NSIS)
npm run dist:linux    # Linux x64 und arm64
```

Mod für 26.x (JDK 25):

```bash
cd mod
./gradlew build -Pminecraft_version=26.3 -Pfabric_api_version=0.166.2+26.3 -Parchives_base_name=aurora-boost-26.3
```

Passende Fabric-API-Versionen: `26.2` mit `0.161.0+26.2`, `26.1.2` mit `0.155.3+26.1.2`. Der Mod für 1.20.1 braucht JDK 17 oder neuer, die Forge-Variante JDK 17.

Schneller Test ohne Oberfläche: `npm run test:core` installiert Fabric und Sodium und startet Minecraft kurz.

## Aufbau

| Ordner | Inhalt |
|---|---|
| `main.js`, `preload.js` | Electron-Hauptprozess |
| `renderer/` | Oberfläche des Launchers (Ansichten, Event-Designs, 3D-Vorschau, Übersetzungen) |
| `src/core/` | Launcher-Logik: Konten, Installation, Loader, Modrinth, Import, Cloud, Updates |
| `mod/` | Aurora Boost für 26.x mit Compat-Schicht je Minecraft-Version |
| `mod-1.20.1/`, `mod-forge-1.20.1/` | Aurora Boost für 1.20.1 |
| `bundled-mods/` | Mod-Jars, die der Launcher mitliefert |
| `scripts/` | Hilfsskripte und Generatoren für Cosmetics-Modelle, Capes und Schriften |
| `website/` | Quelle der Website (Deutsch und Englisch) |

Der Server-Teil (Aurora Hub, Cloud und Deploy-Skripte) liegt nicht in diesem Repository.

## Hilfe und Kontakt

Fragen, Fehler oder Ideen? Am schnellsten im [Discord](https://discord.gg/MWWBrPbUb3). Weitere Wege stehen auf der [Kontaktseite](https://irgendwas.net/auroraclient/kontakt/).

Bei einem Fehler helfen diese Angaben: Launcher-Version, Minecraft-Version, Loader, Mod-Liste des Profils und das Konsolen-Log (im Launcher unter Konsole). Bitte poste keine Passwörter oder Zugangsdaten.

Fehler im Code oder Vorschläge kannst du auch als [Issue](https://github.com/ItzPhenix/AuroraClient/issues) melden.

## English

Aurora Client is a Minecraft Java Edition launcher with a built-in mod installer (Modrinth), profiles for Vanilla, Fabric, Quilt, Forge and NeoForge, FPS presets, friends with voice chat, cosmetics and its own in-game mod, Aurora Boost. It is free, open source (MIT) and available in German and English. Downloads, docs and FAQ are on the [website](https://irgendwas.net/auroraclient/en/). Questions and bug reports: [Discord](https://discord.gg/MWWBrPbUb3) or [Issues](https://github.com/ItzPhenix/AuroraClient/issues). This is an unofficial fan project and is not affiliated with Mojang or Microsoft.

## Lizenz

[MIT](LICENSE), Copyright (c) 2026 ItzPhenix. Minecraft ist eine Marke von Mojang Studios.
