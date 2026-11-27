#!/bin/sh
# Baut das Debian-Paket dentaku_<VERSION>_amd64.deb aus dem Release-Bundle (:desktop:createReleaseDistributable).
#   /opt/dentaku (inkl. Java-Laufzeit), /usr/bin/dentaku -> /opt/dentaku/bin/dentaku,
#   hicolor-Icons (256 px PNG + SVG), /usr/share/applications/dentaku.desktop (Office;Calculator;)
# Aufruf aus dem Projektordner:  desktop/packaging/build-deb.sh [Zielordner]   (Standard: /mnt/bunker)
set -e
cd "$(dirname "$0")/../.."
VERSION=$(sed -n 's/.*versionName = "\([^"]*\)".*/\1/p' app/build.gradle.kts)
OUT="${1:-/mnt/bunker}"
SRC=desktop/build/compose/binaries/main-release/app/dentaku
[ -x "$SRC/bin/dentaku" ] || { echo "Erst ./gradlew :desktop:createReleaseDistributable ausführen"; exit 1; }
WORK=$(mktemp -d)
R="$WORK/dentaku_${VERSION}_amd64"
mkdir -p "$R/DEBIAN" "$R/opt" "$R/usr/bin" "$R/usr/share/applications" \
    "$R/usr/share/icons/hicolor/256x256/apps" "$R/usr/share/icons/hicolor/scalable/apps" "$R/usr/share/doc/dentaku"
cp -a "$SRC" "$R/opt/dentaku"
ln -s /opt/dentaku/bin/dentaku "$R/usr/bin/dentaku"
install -m644 desktop/packaging/dentaku.png "$R/usr/share/icons/hicolor/256x256/apps/dentaku.png"
install -m644 desktop/packaging/dentaku.svg "$R/usr/share/icons/hicolor/scalable/apps/dentaku.svg"
install -m644 desktop/packaging/dentaku.desktop "$R/usr/share/applications/dentaku.desktop"
install -m644 desktop/packaging/copyright "$R/usr/share/doc/dentaku/copyright"
printf 'dentaku (%s) stable; urgency=low\n\n  * Release %s, see https://github.com/meshchosei/dentaku/releases\n\n -- AHGH <178297952+meshchosei@users.noreply.github.com>  %s\n' \
    "$VERSION" "$VERSION" "$(LC_ALL=C date -R)" | gzip -9n > "$R/usr/share/doc/dentaku/changelog.gz"
SIZE=$(du -sk "$R/opt" "$R/usr" | awk '{s+=$1} END {print s}')
sed -e "s/@VERSION@/$VERSION/" -e "s/@SIZE@/$SIZE/" desktop/packaging/control.in > "$R/DEBIAN/control"
find "$R" -type d -exec chmod 755 {} +
find "$R/opt" "$R/usr/share" -type f -exec chmod 644 {} +
chmod 644 "$R/DEBIAN/control"
chmod 755 "$R/opt/dentaku/bin/dentaku"
find "$R/opt/dentaku/lib" -type f \( -name "*.so" -o -name "jspawnhelper" -o -path "*/runtime/bin/*" \) -exec chmod 755 {} +
dpkg-deb --root-owner-group -Zxz --build "$R" "$WORK/dentaku_${VERSION}_amd64.deb" >/dev/null
cp "$WORK/dentaku_${VERSION}_amd64.deb" "$OUT/"
rm -rf "$WORK"
sha256sum "$OUT/dentaku_${VERSION}_amd64.deb"
