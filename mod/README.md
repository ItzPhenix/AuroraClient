# Aurora Boost

Clientseitige Fabric-Mod (Minecraft 26.3, Fabric Loader ≥ 0.20.1, Fabric API) des Aurora Client:
FPS-Boost, HUD und Komfortfunktionen. Ohne Cheats und serverfreundlich.

## Bauen

Benötigt ein JDK 25. Lokal liegt es unter `.tools/jdk`. Der Ordner ist nicht im Repo; Temurin 25 von adoptium.net dort entpacken.

```bash
cd mod
JAVA_HOME=$PWD/.tools/jdk ./gradlew build bundle
```

`bundle` kopiert die Jar nach `../bundled-mods/aurora-boost-mc26.3.jar` und aktualisiert `../bundled-mods/manifest.json`.
Die Sprachdateien werden aus `scripts/lang.js` erzeugt (`node scripts/lang.js`).

## Testen im Spiel

```bash
node mod/scripts/ingame-test.js            # Aurora Boost + Fabric API
node mod/scripts/ingame-test.js --sodium   # zusätzlich mit Sodium
```

Das Skript nutzt nur die Instanz `smoke-test`. Es startet Minecraft mit `-Daurora.boost.selftest=true`
und durchläuft dabei diese Schritte: Menü mit allen Tabs, HUD-Editor, eine Testwelt anlegen, HUD, Zoom, Fullbright,
ein Preset anwenden, Todespunkt und Chat-Zeitstempel.
Anschließend prüft es die Logs und den von Mixin exportierten Bytecode, nämlich ob jede Injektion wirklich aufgerufen wird.
Logs und Screenshots landen in `mod/test-logs/`.

### Klicktest mit echten Eingaben (Windows)

```bash
node mod/scripts/ingame-clicktest.js            # Aurora Boost + Fabric API
node mod/scripts/ingame-clicktest.js --sodium   # zusätzlich mit Sodium
```

Startet das Spiel mit `-Daurora.boost.clicktest=true` und steuert es über echte Windows-Eingaben
(`scripts/win-input.ps1`, `SendInput`). Während des Tests (ca. 2 Minuten) gehören Maus und Tastatur dem Test.
Die Mod schreibt dabei nur ihren Zustand (`clicktest-state.json`: Bildschirm, Widget-Positionen, Werte) und
protokolliert Mausereignisse als `CLICKTEST`-Zeilen. Geprüft werden: Menü mit Rechts-Shift öffnen und schließen
(Hauptmenü und Welt), Tabs, Schalter, Slider (Klick, Ziehen über den Rand und außerhalb loslassen), Cycle-Knöpfe
(Links- und Rechtsklick), Preset-Knöpfe, Mausrad, Tooltips, Esc, HUD-Editor (Ziehen, Rechtsklick, Zurücksetzen,
Fertig), das Speichern in `config/aurora_boost.json` sowie die Freigabe der Maus beim Öffnen in einer Welt.

Hinweis zu 26.3: Minecraft nutzt SDL3. Maustasten kommen als links = 1, Mitte = 2, rechts = 3 an (bis 1.21 mit GLFW
war links = 0). Im Code immer `UiWidget.LEFT`/`RIGHT` bzw. `InputConstants.MOUSE_BUTTON_*` verwenden.

## Aufbau

- `config/`: `AuroraConfig` (JSON in `config/aurora_boost.json`) und `HudAnchor`
- `feature/`: AutoBoost, FpsLimiter, Presets, Zoom, CpsCounter, FrameStats (1%-Low) und Comfort
- `hud/`: `HudManager` und die einzelnen Elemente unter `hud/elements/`
- `gui/`: `AuroraScreen` (Tabs), `HudEditScreen` und kleine, selbst gezeichnete Widgets
- `mixin/`: alle Injektionen mit `require = 0`. Fällt eine weg (z. B. durch eine andere Mod), lädt das Spiel trotzdem
