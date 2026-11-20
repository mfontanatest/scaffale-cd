# syntax=docker/dockerfile:1
# L'immagine di avvisi: test e build con cargo, poi un'immagine Debian con il solo programma.
#
# L'immagine è per amd64 e per arm64. Lo stage `build` gira sempre sull'architettura di chi costruisce
# ($BUILDPLATFORM), senza emulazione: i controlli girano lì, poi cargo compila il programma per
# l'architettura richiesta.
FROM --platform=$BUILDPLATFORM rust:1.100.0 AS build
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
       --fail-under-lines 80 --fail-uncovered-lines 5
# Il programma, per l'architettura richiesta ($TARGETARCH): amd64 o arm64. cargo compila per musl, la
# libreria C che Rust porta con sé, e collega con rust-lld, il linker di Rust. Così lo stesso comando
# compila per tutte e 2 le architetture, senza un compilatore C dell'altra architettura, e il
# programma non dipende dalle librerie dell'immagine finale.
ARG TARGETARCH
RUN case "$TARGETARCH" in \
      amd64) cpu=x86_64 ;; \
      arm64) cpu=aarch64 ;; \
      *) echo "architettura non prevista: $TARGETARCH" >&2; exit 1 ;; \
    esac \
    && rustup target add "$cpu-unknown-linux-musl" \
    && cargo build --release --locked --target "$cpu-unknown-linux-musl" \
       --config "target.$cpu-unknown-linux-musl.linker='rust-lld'" \
    && cp "target/$cpu-unknown-linux-musl/release/avvisi" /avvisi

# L'immagine finale ha solo il programma: niente Rust né cargo. È per l'architettura richiesta
# ($TARGETPLATFORM).
FROM debian:13.7-slim
# La versione e il commit li passa chi costruisce l'immagine: build.sh, poi la pipeline.
# Senza, è un'immagine di sviluppo.
ARG VERSION=0.0.0-dev
ARG COMMIT=sconosciuto
LABEL org.opencontainers.image.title="scaffale-avvisi" \
      org.opencontainers.image.version="$VERSION" \
      org.opencontainers.image.revision="$COMMIT"
# Il servizio gira con un utente senza privilegi, non come root.
RUN useradd --system --no-create-home --uid 10001 avvisi
COPY --from=build /avvisi /usr/local/bin/avvisi
USER 10001
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["/usr/local/bin/avvisi"]
