# syntax=docker/dockerfile:1
# L'immagine di api: `docker build` compila, esegue i test e crea l'immagine.
#
# I test vogliono PostgreSQL. Lo stage `build` parte dall'immagine di PostgreSQL e ci aggiunge il JDK:
# nello stesso RUN avvia un PostgreSQL nuovo e vuoto, esegue i test, crea il jar e ferma il database.
# Se un test fallisce, il RUN fallisce e l'immagine non c'è.
#
# L'immagine è per amd64 e per arm64. Il jar è uguale per tutte e 2: lo stage `build` gira sempre
# sull'architettura di chi costruisce ($BUILDPLATFORM), senza emulazione, e i test girano una volta.
FROM --platform=$BUILDPLATFORM eclipse-temurin:25.0.5_8-jdk AS jdk
FROM --platform=$BUILDPLATFORM postgres:17.11 AS build
COPY --from=jdk /opt/java/openjdk /opt/java/openjdk
ENV JAVA_HOME=/opt/java/openjdk \
    PATH=/opt/java/openjdk/bin:$PATH
# Tutto gira come utente postgres: PostgreSQL non parte come root.
WORKDIR /src
RUN chown postgres:postgres /src
USER postgres
# Prima Gradle scarica sé stesso, nella versione del wrapper, e le dipendenze, con i soli file della
# build: il layer resta uguale finché questi file non cambiano. La cache di Docker conserva il layer,
# e la pipeline può salvarla e riusarla su un runner nuovo (modulo «La pipeline di CI»). Una build
# successiva con quella cache non scarica niente da Maven Central. Questo Dockerfile non usa una
# cache montata con --mount=type=cache: quella resta solo sul computer che costruisce, la pipeline
# non la salva, e ogni runner nuovo riscarica tutto.
COPY --chown=postgres:postgres gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY --chown=postgres:postgres gradle gradle
# closing-days si costruisce con api, dai suoi sorgenti (includeBuild in settings.gradle.kts):
# servono anche i suoi file della build.
COPY --chown=postgres:postgres closing-days/settings.gradle.kts closing-days/build.gradle.kts closing-days/
# Uno script di init aggiunge a ogni progetto il task scaricaDipendenze. Il task risolve ogni
# configurazione di Gradle, cioè ogni elenco di dipendenze, come quelle della compilazione o dei
# test: scarica le librerie senza compilare. I plugin li scarica Gradle quando legge i file della
# build.
RUN printf '%s\n' \
        'allprojects {' \
        '    tasks.register("scaricaDipendenze") {' \
        '        val daRisolvere = configurations.filter { it.isCanBeResolved }' \
        '        doLast { daRisolvere.forEach { it.resolve() } }' \
        '    }' \
        '}' > /tmp/scarica.gradle.kts \
    && ./gradlew --no-daemon --quiet --init-script /tmp/scarica.gradle.kts \
        scaricaDipendenze :closing-days:scaricaDipendenze
COPY --chown=postgres:postgres closing-days closing-days
COPY --chown=postgres:postgres config config
COPY --chown=postgres:postgres src src
# --offline: le dipendenze sono già nel layer di scaricaDipendenze. Se ne manca una, Gradle si ferma
# con «No cached version of … available for offline mode», invece di scaricarla a ogni build.
RUN <<'EOF'
set -e
initdb -D /tmp/pg -U scaffale --auth=trust > /dev/null
pg_ctl -D /tmp/pg -o "-c listen_addresses=localhost" -l /tmp/pg.log -w start > /dev/null
createdb -U scaffale scaffale
esito=0
./gradlew --no-daemon --offline build || esito=$?
pg_ctl -D /tmp/pg -m fast -w stop > /dev/null
echo "==> test: $(cat build/test-results/test/*.xml closing-days/build/test-results/test/*.xml | grep -c '<testcase ') eseguiti"
if [ "$esito" -ne 0 ]; then
  echo "==> le cause più frequenti, dai rapporti dei test:"
  grep -ho -e 'Caused by: [^&]*' -e '<failure message="[^"]*"' build/test-results/test/*.xml closing-days/build/test-results/test/*.xml \
    | awk 'length < 200' | sort | uniq -c | sort -rn | head -5
fi
[ "$esito" -eq 0 ]
cp "$(ls build/libs/scaffale-*.jar | grep -v -- -plain)" app.jar
EOF

# L'immagine finale ha solo Java (JRE) e il jar: niente JDK, Gradle né PostgreSQL. È per
# l'architettura richiesta ($TARGETPLATFORM).
FROM eclipse-temurin:25.0.5_8-jre
# La versione e il commit li passa chi costruisce l'immagine: build.sh, poi la pipeline.
# Senza, è un'immagine di sviluppo.
ARG VERSION=0.0.0-dev
ARG COMMIT=sconosciuto
LABEL org.opencontainers.image.title="scaffale-api" \
      org.opencontainers.image.version="$VERSION" \
      org.opencontainers.image.revision="$COMMIT"
# Il servizio gira con un utente senza privilegi, non come root.
RUN useradd --system --no-create-home --uid 10001 scaffale
COPY --from=build /src/app.jar /app/app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
