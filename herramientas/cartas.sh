#!/usr/bin/env bash
# Cartas: convierte los SVG de las cartas en PNG para la app (res/drawable-nodpi/carta_NN.png).
# Android no dibuja SVG con degradados, recortes y texto; Chrome sin ventana sí.
#
# Fuentes: el catálogo (el-ermitanho.github.io/cartas/NN-*.svg) y, para las cartas que aún
# no están ahí, docs/carta.svg del repo de la app (ver EXTRA).
#
# Uso: herramientas/cartas.sh [carpeta-de-los-arcanos]   (por defecto, la carpeta de arriba del repo)
set -euo pipefail

raiz=$(cd "$(dirname "$0")/.." && pwd)
arcanos=${1:-$(dirname "$raiz")}
salida="$raiz/app/src/main/res/drawable-nodpi"
ancho=420 alto=690 # 1,5 × el viewBox de 280 × 460: nítida en una carta de ~140 dp a xxhdpi

# Cartas que todavía no están en el catálogo: número → repo con docs/carta.svg.
declare -A EXTRA=([12]=el-colgado-android [14]=templanza-android)

chrome=""
for c in "/c/Program Files/Google/Chrome/Application/chrome.exe" \
         "/c/Program Files (x86)/Microsoft/Edge/Application/msedge.exe" \
         "$(command -v google-chrome chromium msedge 2>/dev/null | head -1)"; do
  [ -n "$c" ] && [ -x "$c" ] && { chrome=$c; break; }
done
[ -n "$chrome" ] || { echo "No encontré Chrome ni Edge" >&2; exit 1; }

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$salida"

# Ruta que entiende Chrome en Windows (C:/...) o tal cual en otros sistemas.
nativa() { command -v cygpath >/dev/null && cygpath -m "$1" || printf '%s' "$1"; }

render() { # $1 = svg, $2 = número
  local png="$salida/carta_$(printf '%02d' "$2").png"
  cat >"$tmp/c.html" <<EOF
<!DOCTYPE html><html><body style="margin:0;background:transparent">
<img src="file:///$(nativa "$1")" width="$ancho" height="$alto" style="display:block"></body></html>
EOF
  "$chrome" --headless=new --disable-gpu --hide-scrollbars --default-background-color=00000000 \
    --window-size="$ancho,$alto" --screenshot="$(nativa "$png")" "file:///$(nativa "$tmp/c.html")" >/dev/null 2>&1
  [ -s "$png" ] || { echo "Falló carta $2 ($1)" >&2; exit 1; }
  echo "carta_$(printf '%02d' "$2").png ← ${1#"$arcanos"/}"
}

for svg in "$arcanos"/el-ermitanho.github.io/cartas/[0-9][0-9]-*.svg; do
  base=$(basename "$svg")
  [ "$base" = "21-el-transeunte.svg" ] && continue # súbdito de El Mundo, no es carta del mazo
  render "$svg" "$((10#${base:0:2}))"
done
for n in "${!EXTRA[@]}"; do
  render "$arcanos/${EXTRA[$n]}/docs/carta.svg" "$n"
done
