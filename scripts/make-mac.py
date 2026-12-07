#!/usr/bin/env python3
"""Baut die macOS-Pakete von Aurora Client auf Windows/Linux (electron-builder kann Mac-Builds nur auf einem Mac).

Nimmt die offiziellen Electron-Zips für macOS, ersetzt die Standard-App durch app.asar + bundled-mods, benennt die App um und
legt ein install-mac.command bei, das die App einmal lokal ad-hoc signiert (nötig, weil wir ohne Apple-Entwicklerkonto bauen).

Aufruf: python scripts/make-mac.py <version> <electron-zip-dir> <app.asar> <bundled-mods-dir> <ausgabe-dir>
"""
import io
import os
import re
import struct
import sys
import zipfile

version, zdir, asar, mods, out = sys.argv[1:6]
ICON = os.path.join(os.path.dirname(__file__), '..', 'build', 'icon.png')
APP = 'Aurora Client.app'

INSTALL = """#!/bin/sh
# Aurora Client für macOS installieren: nach ~/Applications kopieren, Quarantäne entfernen und lokal signieren.
cd "$(dirname "$0")" || exit 1
DEST="$HOME/Applications"
mkdir -p "$DEST"
rm -rf "$DEST/Aurora Client.app"
cp -R "Aurora Client.app" "$DEST/"
xattr -cr "$DEST/Aurora Client.app"
codesign --force --deep --sign - "$DEST/Aurora Client.app" 2>/dev/null
echo "Fertig. Aurora Client liegt in $DEST und startet jetzt."
open "$DEST/Aurora Client.app"
"""

README = """Aurora Client für macOS ({arch})

1. Doppelklick auf install-mac.command (beim ersten Mal: Rechtsklick -> Öffnen).
   Das Skript kopiert die App nach ~/Applications, entfernt die Download-Quarantäne und signiert sie lokal.
2. Java und die Spielbibliotheken lädt der Launcher beim ersten Start selbst.

Hinweis: Diese App ist nicht von Apple signiert oder notarisiert. Ohne das Skript meldet macOS „beschädigt“ oder blockiert den Start.
Manuell geht es mit:  xattr -cr "Aurora Client.app" && codesign --force --deep --sign - "Aurora Client.app"
"""


def icns(png):
    body = b'ic09' + struct.pack('>I', len(png) + 8) + png
    return b'icns' + struct.pack('>I', len(body) + 8) + body


def build(arch):
    src = os.path.join(zdir, 'electron-darwin-%s.zip' % arch)
    top = 'AuroraClient-%s-mac-%s' % (version, arch)
    dst = os.path.join(out, top + '.zip')
    asar_data = open(asar, 'rb').read()
    icon = icns(open(ICON, 'rb').read())
    with zipfile.ZipFile(src) as zin, zipfile.ZipFile(dst, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as zout:
        for info in zin.infolist():
            name = info.filename
            if name.startswith('Electron.app/'):
                new = top + '/' + APP + name[len('Electron.app'):]
            else:
                continue
            rel = name[len('Electron.app/'):]
            if rel == 'Contents/Resources/default_app.asar':
                continue
            data = zin.read(info)
            if rel == 'Contents/Info.plist':
                t = data.decode('utf-8')
                for key, val in (('CFBundleName', 'Aurora Client'), ('CFBundleDisplayName', 'Aurora Client'), ('CFBundleIdentifier', 'net.aurora.client')):
                    t, n = re.subn(r'(<key>%s</key>\s*<string>)[^<]*(</string>)' % key, r'\g<1>%s\g<2>' % val, t)
                    if n == 0 and key == 'CFBundleDisplayName':
                        t = t.replace('<key>CFBundleName</key>', '<key>CFBundleDisplayName</key><string>Aurora Client</string><key>CFBundleName</key>', 1)
                mic = 'Aurora Client braucht das Mikrofon für den Sprachchat.'
                t, n = re.subn(r'(<key>NSMicrophoneUsageDescription</key>\s*<string>)[^<]*(</string>)', r'\g<1>' + mic + r'\g<2>', t)
                if n == 0:
                    t = t.replace('</dict>\n</plist>', '<key>NSMicrophoneUsageDescription</key><string>' + mic + '</string></dict>\n</plist>')
                data = t.encode('utf-8')
            elif rel == 'Contents/Resources/electron.icns':
                data = icon
            zi = zipfile.ZipInfo(new, info.date_time)
            zi.external_attr = info.external_attr
            zi.compress_type = info.compress_type
            zi.create_system = 3
            zout.writestr(zi, data)
        base = top + '/' + APP + '/Contents/Resources/'
        zi = zipfile.ZipInfo(base + 'app.asar'); zi.external_attr = 0o100644 << 16; zi.create_system = 3
        zout.writestr(zi, asar_data)
        for f in sorted(os.listdir(mods)):
            p = os.path.join(mods, f)
            if os.path.isfile(p):
                zi = zipfile.ZipInfo(base + 'bundled-mods/' + f); zi.external_attr = 0o100644 << 16; zi.create_system = 3
                zout.writestr(zi, open(p, 'rb').read())
        zi = zipfile.ZipInfo(top + '/install-mac.command'); zi.external_attr = 0o100755 << 16; zi.create_system = 3
        zout.writestr(zi, INSTALL)
        zi = zipfile.ZipInfo(top + '/LIESMICH.txt'); zi.external_attr = 0o100644 << 16; zi.create_system = 3
        zout.writestr(zi, README.format(arch=arch))
    print(dst, os.path.getsize(dst))


for a in ('arm64', 'x64'):
    build(a)
