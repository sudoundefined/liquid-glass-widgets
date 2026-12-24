#!/usr/bin/env bash
# Optional helper: downloads open-source Inter variable/static TTF weights into res/font/
# Run locally with internet access to replace the default system sans-serif fallback.
set -euo pipefail
FONT_DIR="$(cd "$(dirname "$0")/.." && pwd)/app/src/main/res/font"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

echo "Downloading Inter v4.0..."
curl -sSL "https://github.com/rsms/inter/releases/download/v4.0/Inter-4.0.zip" -o "$TMP_DIR/inter.zip"
unzip -q "$TMP_DIR/inter.zip" -d "$TMP_DIR/inter"
mkdir -p "$FONT_DIR"
cp "$TMP_DIR/inter/extras/ttf/Inter-Regular.ttf" "$FONT_DIR/inter_regular.ttf"
cp "$TMP_DIR/inter/extras/ttf/Inter-Medium.ttf" "$FONT_DIR/inter_medium.ttf"
cp "$TMP_DIR/inter/extras/ttf/Inter-SemiBold.ttf" "$FONT_DIR/inter_semibold.ttf"
cp "$TMP_DIR/inter/extras/ttf/Inter-Bold.ttf" "$FONT_DIR/inter_bold.ttf"
echo "Installed Inter fonts into $FONT_DIR"
