# Aurora Client Rust Edition (Horizon) – Rechtliche Hinweise / Legal notice

## Kein offizielles Minecraft-Produkt / Not an official Minecraft product

Aurora Client ist ein inoffizielles Fan-Projekt. NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT. „Minecraft“ ist eine Marke von Mojang AB.

## Was dieses Programm enthält und was nicht

- Es enthält **keine** Dateien von Minecraft, keine Mojang-Bibliotheken, keine Spielressourcen und keine Java-Laufzeit.
- Beim Start lädt der Rechner der Nutzerin oder des Nutzers diese Dateien direkt von den Servern von Mojang und Microsoft (`piston-meta.mojang.com`, `libraries.minecraft.net`, `resources.download.minecraft.net`, `launchermeta.mojang.com`). Die Prüfsummen (SHA-1) aus den Mojang-Manifesten werden kontrolliert.
- Fabric und Quilt werden bei Bedarf von `meta.fabricmc.net` bzw. `meta.quiltmc.org` geladen.
- Modrinth wird über die öffentliche API (`api.modrinth.com`) abgefragt, mit identifizierendem User-Agent.
- Das Spiel startet nur mit einem Microsoft-Konto, das Minecraft: Java Edition besitzt. Es gibt bewusst **keinen** Offline- oder Cracked-Modus.

## Anmeldung

Die Anmeldung nutzt den offiziellen Microsoft-Gerätecode-Ablauf (Xbox Live, XSTS, Minecraft Services). Aurora Client sieht dein Passwort nie. Die Tokens liegen lokal in `config.json` im Datenordner (Windows: `%APPDATA%\AuroraClientRust`) und werden nur an Microsoft und Mojang gesendet.

## Vor dem ersten Start

Beim ersten Spielstart bestätigt die Nutzerin oder der Nutzer, Minecraft: Java Edition zu besitzen und die Minecraft-EULA (https://www.minecraft.net/eula) sowie die Nutzungsrichtlinien (https://www.minecraft.net/usage-guidelines) zu akzeptieren.

## Lizenz

Der Quellcode steht unter der GNU General Public License v3.0 (siehe `LICENSE`). Bibliotheken von Dritten stehen unter ihren eigenen Lizenzen, siehe `THIRD_PARTY_LICENSES.md` (alle mit GPL-3.0 vereinbar). Für `alloc-stdlib` (BSD-3-Clause), `selectors` (MPL-2.0) und die `webview2-com`-Crates (MIT) liegt in den Paketen keine eigene Lizenzdatei, die Lizenz steht in der Tabelle.

Der Name „Aurora Client“ und das Logo sind nicht Teil der GPL-Lizenz des Quellcodes.

## Datenschutz

Die Rust Edition sendet keine Telemetrie. Netzwerkverbindungen gehen nur zu den oben genannten Diensten sowie zu `api.mcsrvstat.us` (Serverstatus) und `launchercontent.mojang.com` (Patchnotes).
