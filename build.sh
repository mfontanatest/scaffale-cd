#!/bin/sh
# Costruisce le 3 immagini di Scaffale: api, catalogo e avvisi.
# Ogni `docker build` esegue i test del suo componente: se un test fallisce, l'immagine non c'è.
set -e
cd "$(dirname "$0")"

# La versione è anno.mese.numero di commit, uguale per i 3 componenti.
VERSIONE="$(date +%Y).$(date +%-m).$(git rev-list --count HEAD)"
echo "==> versione $VERSIONE"
# -i.bak va bene per il sed di Linux e per quello del Mac. Poi i file .bak non servono più.
sed -i.bak "s/^version=.*/version=$VERSIONE/" api/gradle.properties
sed -i.bak "s/^  \"version\": \".*\"/  \"version\": \"$VERSIONE\"/" catalogo/package.json
sed -i.bak "s/^version = \".*\"/version = \"$VERSIONE\"/" avvisi/Cargo.toml
# Anche Cargo.lock ha la versione di avvisi: cargo --locked vuole Cargo.toml e Cargo.lock d'accordo.
sed -i.bak "/^name = \"avvisi\"$/{n;s/^version = \".*\"/version = \"$VERSIONE\"/;}" avvisi/Cargo.lock
rm -f api/gradle.properties.bak catalogo/package.json.bak avvisi/Cargo.toml.bak avvisi/Cargo.lock.bak
export TAG="$VERSIONE"
# Versione e commit vanno nelle etichette delle 3 immagini (vedi compose.yaml).
COMMIT="$(git rev-parse HEAD)"
export COMMIT

echo "==> api"
docker compose build api

echo "==> catalogo"
docker compose build catalogo

echo "==> avvisi"
docker compose build avvisi

echo "==> fatto: le immagini hanno il tag $TAG"
