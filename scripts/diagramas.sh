#!/usr/bin/env bash
# Genera los SVG de docs/diagramas desde sus fuentes Mermaid; sin argumentos todos, o solo los indicados
# Uso: scripts/diagramas.sh | scripts/diagramas.sh 03-modulos 09-modelo-fisico
# Requiere Node y npx; en contenedores sin sandbox, PUPPETEER_CONFIG apunta a un JSON con "args": ["--no-sandbox"]
set -eo pipefail
cd "$(dirname "$0")/../docs/diagramas"

names=("$@")
if [ ${#names[@]} -eq 0 ]; then
  for source in src/*.mmd; do names+=("$(basename "$source" .mmd)"); done
fi

for name in "${names[@]}"; do
  npx -y @mermaid-js/mermaid-cli@12 -q ${PUPPETEER_CONFIG:+-p "$PUPPETEER_CONFIG"} -c src/mermaid-config.json -b white -i "src/$name.mmd" -o "$name.svg"
  # Tamaño fijo según el viewBox: sin él, algunos visores lo muestran diminuto o a todo el ancho
  view_box=$(grep -o '<svg[^>]*>' "$name.svg" | head -1 | grep -o 'viewBox="[^"]*"' | cut -d'"' -f2)
  read -r _ _ width height <<< "$view_box"
  perl -pi -e "s/width=\"100%\"/width=\"$width\" height=\"$height\"/" "$name.svg"
  echo "docs/diagramas/$name.svg"
done
