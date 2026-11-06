# Il rilascio sul server del Comune

Le note di Marco. Il rilascio si fa dal mio computer, con l'accesso SSH al server.

1. Costruisci le 3 immagini. `build.sh` stampa la versione alla fine:

   ```sh
   ./build.sh
   ```

   ```text
   ==> fatto: le immagini hanno il tag 2026.11.67
   ```

2. Salva le 3 immagini in un file:

   ```sh
   docker save scaffale/api:2026.11.67 scaffale/catalogo:2026.11.67 scaffale/avvisi:2026.11.67 \
     | gzip > scaffale-2026.11.67.tar.gz
   ```

3. Copia sul server il file delle immagini e `compose.server.yaml`:

   ```sh
   scp scaffale-2026.11.67.tar.gz rilascio/compose.server.yaml marco@scaffale.comune.valleverde.example:
   ```

4. Sul server, carica le immagini e avvia la versione nuova:

   ```sh
   gunzip -c scaffale-2026.11.67.tar.gz | docker load
   TAG=2026.11.67 docker compose -f compose.server.yaml up -d
   ```

Sul server oggi c'è la 2026.11.67. Prima c'era la 2026.10.63.
