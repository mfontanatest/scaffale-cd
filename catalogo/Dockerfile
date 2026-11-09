# syntax=docker/dockerfile:1
# L'immagine del catalogo: test e build con Node, poi nginx con i file statici.
# L'immagine è per amd64 e per arm64. I file statici sono uguali per tutte e 2: lo stage `build` gira
# sempre sull'architettura di chi costruisce ($BUILDPLATFORM), senza emulazione.
FROM --platform=$BUILDPLATFORM node:24.22.3 AS build
WORKDIR /src
# Prima package.json e package-lock.json: npm ci installa esattamente le versioni del lockfile, e
# Docker riusa questo passo finché i 2 file non cambiano.
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# Il quality gate, poi la build: se un controllo fallisce l'immagine non c'è. I test di Vitest con
# la copertura (vite.config.ts), ESLint (eslint.config.js), e il controllo dei tipi di tsc nella
# build.
RUN npx vitest run && npx eslint . && npm run build

# L'immagine finale ha solo nginx e i file statici: niente Node né node_modules. È la variante di
# nginx che gira con un utente senza privilegi.
FROM nginxinc/nginx-unprivileged:1.30.6
# La versione e il commit li passa chi costruisce l'immagine: build.sh, poi la pipeline.
# Senza, è un'immagine di sviluppo.
ARG VERSION=0.0.0-dev
ARG COMMIT=sconosciuto
LABEL org.opencontainers.image.title="scaffale-catalogo" \
      org.opencontainers.image.version="$VERSION" \
      org.opencontainers.image.revision="$COMMIT"
# nginx scrive la configurazione dal modello all'avvio, con le variabili d'ambiente (vedi compose.yaml).
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /src/dist /usr/share/nginx/html
USER nginx
EXPOSE 8080
