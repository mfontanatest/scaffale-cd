# syntax=docker/dockerfile:1
# L'immagine di avvisi: test e build con cargo, poi un'immagine Debian con il solo programma.
FROM rust:1.100.0 AS build
WORKDIR /src
# Gli strumenti del quality gate: Clippy, llvm-tools per la copertura e cargo-llvm-cov, a una
# versione fissa.
RUN rustup component add clippy llvm-tools \
    && cargo install cargo-llvm-cov --version 0.9.1 --locked
COPY . .
# Il quality gate, poi il programma: se un controllo fallisce l'immagine non c'è. --locked usa le
# versioni di Cargo.lock e si ferma se Cargo.lock manca o non corrisponde a Cargo.toml.
# - Clippy, con gli avvisi del compilatore: -D warnings fa di ogni avviso un errore. Il livello è qui
#   e non nel codice, così un Rust più nuovo con un avviso nuovo non ferma chi lavora sul suo
#   computer: lo ferma la build.
# - I test con la copertura: almeno l'80% delle righe, e al massimo le righe senza test di oggi.
#   main.rs avvia solo il servizio: lo prova docker compose, non i test.
RUN cargo clippy --release --locked --all-targets -- -D warnings \
    && cargo llvm-cov --release --locked --ignore-filename-regex main.rs --show-missing-lines \
       --fail-under-lines 80 --fail-uncovered-lines 5 \
    && cargo build --release --locked && cp target/release/avvisi /avvisi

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
