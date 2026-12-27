#!/usr/bin/env bash
# Genera los SVG de docs/diagramas: diagramas Mermaid (src/*.mmd) y tarjetas (src/tarjetas.json)
# arquitectura (src/arquitectura.py) y las ideas que explica el manual (src/conceptos.py)
# Sin argumentos todos, o solo los indicados por nombre
# Uso: scripts/diagramas.sh | scripts/diagramas.sh 04-estados-eleccion 30-http-salud-y-cuentas
# Requiere Node y npx, y Python 3 para las tarjetas; en contenedores sin sandbox, PUPPETEER_CONFIG apunta a un JSON
# con "args": ["--no-sandbox"]
set -eo pipefail
cd "$(dirname "$0")/../docs/diagramas"

names=("$@")
if [ ${#names[@]} -eq 0 ]; then
  for source in src/*.mmd; do names+=("$(basename "$source" .mmd)"); done
  python3 src/tarjetas.py
  python3 src/arquitectura.py
  python3 -B src/conceptos.py
fi

for name in "${names[@]}"; do
  # Sin fuente Mermaid, la dibuja Python: la carpeta del SVG dice cuál de los tres
  if [ ! -f "src/$name.mmd" ]; then
    if [ -f "arquitectura/$name.svg" ]; then python3 src/arquitectura.py "$name"
    elif [ -f "conceptos/$name.svg" ]; then python3 -B src/conceptos.py "$name"
    else python3 src/tarjetas.py "$name"; fi
    continue
  fi
  npx -y @mermaid-js/mermaid-cli@12 -q ${PUPPETEER_CONFIG:+-p "$PUPPETEER_CONFIG"} -c src/mermaid-config.json -b white -i "src/$name.mmd" -o "$name.svg"
  # Tamaño fijo según el viewBox: sin él, algunos visores lo muestran diminuto o a todo el ancho
  view_box=$(grep -o '<svg[^>]*>' "$name.svg" | head -1 | grep -o 'viewBox="[^"]*"' | cut -d'"' -f2)
  read -r _ _ width height <<< "$view_box"
  perl -pi -e "s/width=\"100%\"/width=\"$width\" height=\"$height\"/" "$name.svg"
  echo "docs/diagramas/$name.svg"
done
