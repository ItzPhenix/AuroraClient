#!/bin/sh
set -e
DIR="$(cd "$(dirname "$0")" && pwd)"
APPS="$HOME/.local/share/applications"
BIN="$HOME/.local/bin"
if [ "$1" = "--remove" ]; then
  rm -f "$APPS/aurora-client.desktop" "$BIN/aurora-client"
  echo "Aurora Client wurde aus dem Startmenü entfernt (Ordner $DIR bleibt bestehen)."
  exit 0
fi
EXE="$DIR/aurora-client"
[ -x "$EXE" ] || EXE="$DIR/AuroraClient"
[ -x "$EXE" ] || { echo "Programmdatei nicht gefunden in $DIR"; exit 1; }
mkdir -p "$APPS" "$BIN"
ICON="$DIR/resources/app.asar"
cat > "$APPS/aurora-client.desktop" <<DESK
[Desktop Entry]
Type=Application
Name=Aurora Client
Comment=Minecraft Launcher mit Mod-Installer und Freunden
Exec="$EXE" %U
Terminal=false
Categories=Game;
StartupWMClass=Aurora Client
DESK
ln -sf "$EXE" "$BIN/aurora-client"
echo "Fertig. Aurora Client findest du jetzt im Startmenü (oder mit dem Befehl: aurora-client)."
echo "Raspberry Pi: Java wird beim ersten Start automatisch heruntergeladen; empfohlen sind ein 64-Bit-System und mindestens 4 GB RAM."
