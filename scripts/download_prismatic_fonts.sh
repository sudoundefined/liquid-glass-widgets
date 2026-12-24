#!/usr/bin/env bash
# Optional helper: downloads verified SIL Open Font License (OFL) Manrope & Roboto Flex
# variable fonts and license files from the official Google Fonts repository into
# app/src/main/res/font/. Run once on a machine with internet access.
set -euo pipefail

FONT_DIR="$(cd "$(dirname "$0")/.." && pwd)/app/src/main/res/font"
mkdir -p "$FONT_DIR"

echo "Downloading Manrope variable font + OFL license..."
curl -sSL "https://raw.githubusercontent.com/google/fonts/main/ofl/manrope/Manrope%5Bwght%5D.ttf" \
  -o "$FONT_DIR/manrope_variable.ttf"
curl -sSL "https://raw.githubusercontent.com/google/fonts/main/ofl/manrope/OFL.txt" \
  -o "$FONT_DIR/MANROPE_OFL.txt"

echo "Downloading Roboto Flex variable font + OFL license..."
curl -sSL "https://raw.githubusercontent.com/google/fonts/main/ofl/robotoflex/RobotoFlex%5BGRAD%2CXOPQ%2CXTRA%2CYOPQ%2CYTAS%2CYTDE%2CYTFI%2CYTLC%2CYTUC%2Copsz%2Cslnt%2Cwdth%2Cwght%5D.ttf" \
  -o "$FONT_DIR/roboto_flex_variable.ttf"
curl -sSL "https://raw.githubusercontent.com/google/fonts/main/ofl/robotoflex/OFL.txt" \
  -o "$FONT_DIR/ROBOTOFLEX_OFL.txt"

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
