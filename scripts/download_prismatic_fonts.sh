#!/usr/bin/env bash
# Optional helper: downloads verified SIL Open Font License (OFL) Manrope & Roboto Flex
# variable fonts and license files from the official Google Fonts repository into
# app/src/main/res/font/. Run once on a machine with internet access.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
FONT_DIR="$ROOT_DIR/app/src/main/res/font"
LICENSE_DIR="$ROOT_DIR/app/src/main/assets/licenses"
mkdir -p "$FONT_DIR" "$LICENSE_DIR"

echo "Downloading Manrope variable font + OFL license..."
curl -fsSL "https://raw.githubusercontent.com/google/fonts/main/ofl/manrope/Manrope%5Bwght%5D.ttf" \
  -o "$FONT_DIR/manrope_variable.ttf"
curl -fsSL "https://raw.githubusercontent.com/google/fonts/main/ofl/manrope/OFL.txt" \
  -o "$LICENSE_DIR/MANROPE_OFL.txt"

echo "Downloading Roboto Flex variable font + OFL license..."
curl -fsSL "https://raw.githubusercontent.com/google/fonts/main/ofl/robotoflex/RobotoFlex%5BGRAD%2CXOPQ%2CXTRA%2CYOPQ%2CYTAS%2CYTDE%2CYTFI%2CYTLC%2CYTUC%2Copsz%2Cslnt%2Cwdth%2Cwght%5D.ttf" \
  -o "$FONT_DIR/roboto_flex_variable.ttf"
curl -fsSL "https://raw.githubusercontent.com/google/fonts/main/ofl/robotoflex/OFL.txt" \
  -o "$LICENSE_DIR/ROBOTOFLEX_OFL.txt"

echo "Verifying downloaded font binaries and OFL licenses..."
python3 - "$FONT_DIR" "$LICENSE_DIR" <<'PY'
import hashlib, os, sys
font_dir, lic_dir = sys.argv[1], sys.argv[2]
for name in ("manrope_variable.ttf", "roboto_flex_variable.ttf"):
    path = os.path.join(font_dir, name)
    data = open(path, "rb").read()
    magic = data[:4]
    assert len(data) > 50_000, f"{name} unexpectedly small ({len(data)} bytes)"
    assert magic in (b"\x00\x01\x00\x00", b"OTTO", b"true", b"ttcf"), f"{name} bad font magic: {magic!r}"
    print(f"FONT_OK {name}: {len(data):,} bytes, magic={magic.hex()}, sha256={hashlib.sha256(data).hexdigest()}")
for name in ("MANROPE_OFL.txt", "ROBOTOFLEX_OFL.txt"):
    path = os.path.join(lic_dir, name)
    text = open(path, "r", encoding="utf-8").read()
    assert "SIL OPEN FONT LICENSE" in text, f"{name} missing OFL header"
    print(f"LICENSE_OK {name}: {len(text):,} chars")
PY

cat <<'EOF'
Installed Manrope and Roboto Flex into app/src/main/res/font/.
Next: update PrismaticFonts in studio/PrismaticTokens.kt to bind:
  val Display: FontFamily = FontFamily(
      Font(R.font.manrope_variable, weight = FontWeight(650)),
      Font(R.font.manrope_variable, weight = FontWeight(700))
  )
  val Body: FontFamily = FontFamily(
      Font(R.font.roboto_flex_variable, weight = FontWeight(400)),
      Font(R.font.roboto_flex_variable, weight = FontWeight(550)),
      Font(R.font.roboto_flex_variable, weight = FontWeight(600))
  )
Keep FontFamily.SansSerif fallback in RemoteViews XML.
EOF
