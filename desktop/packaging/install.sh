#!/bin/sh
# dentaku: Startereintrag für das aktuelle Benutzerkonto anlegen (Menü/Startprogramme).
# Aufruf aus dem entpackten Ordner:  ./install.sh   – Entfernen:  ./install.sh --uninstall
set -e
DIR="$(cd "$(dirname "$0")" && pwd)"
APPS="${XDG_DATA_HOME:-$HOME/.local/share}/applications"
if [ "$1" = "--uninstall" ]; then
    rm -f "$APPS/dentaku.desktop"
    echo "dentaku-Starter entfernt."
    exit 0
fi
mkdir -p "$APPS"
sed "s|@DIR@|$DIR|g" "$DIR/dentaku.desktop.in" > "$APPS/dentaku.desktop"
chmod +x "$APPS/dentaku.desktop"
command -v update-desktop-database >/dev/null 2>&1 && update-desktop-database "$APPS" >/dev/null 2>&1 || true
echo "dentaku-Starter angelegt: $APPS/dentaku.desktop"
