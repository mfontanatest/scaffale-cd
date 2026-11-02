# syntax=docker/dockerfile:1
# L'immagine di avvisi: test e build con cargo, poi un'immagine Debian con il solo programma.
FROM rust:1.100.0 AS build
WORKDIR /src
COPY . .
# I test, poi il programma: se un test fallisce l'immagine non c'è. --locked usa le versioni di
# Cargo.lock e si ferma se Cargo.lock manca o non corrisponde a Cargo.toml.
RUN cargo test --release --locked && cargo build --release --locked && cp target/release/avvisi /avvisi

# L'immagine finale ha solo il programma: niente Rust né cargo.
FROM debian:13.7-slim
# La versione e il commit li passa chi costruisce l'immagine: build.sh, poi la pipeline.
# Senza, è un'immagine di sviluppo.
ARG VERSION=0.0.0-dev
ARG COMMIT=sconosciuto
LABEL org.opencontainers.image.title="scaffale-avvisi" \
      org.opencontainers.image.version="$VERSION" \
      org.opencontainers.image.revision="$COMMIT"
# Il servizio gira con un utente senza privilegi, non come root.
RUN useradd --system --no-create-home avvisi
COPY --from=build /avvisi /usr/local/bin/avvisi
USER avvisi
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["/usr/local/bin/avvisi"]
