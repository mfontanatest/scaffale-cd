# Scaffale

Il servizio dei prestiti della Biblioteca civica di Valle Verde. Un repository, 3 componenti:

| Cartella | Che cosa fa | Linguaggio | Chi lo segue |
|---|---|---|---|
| `api/` | l'API dei prestiti: libri, copie, iscritti, prestiti, rinnovi, prenotazioni | Java 25, Spring Boot, PostgreSQL | Marco, Luca, Sara |
| `catalogo/` | il catalogo online, per il pubblico | TypeScript, React, Vite | Elena |
| `avvisi/` | i promemoria dei prestiti che scadono domani | Rust, Axum | Luca |

## Come si costruisce

Serve Docker. Un comando costruisce le 3 immagini:

    ./build.sh

Lo script scrive la versione (anno.mese.numero di commit) nei file dei 3 componenti. Poi costruisce
le 3 immagini, una dopo l'altra. Ogni `docker build` esegue anche i test del suo componente.

## Come si avvia

    docker compose up -d

| Indirizzo | Che cosa |
|---|---|
| http://localhost:18080 | il catalogo, e `/api/` passa ad api |
| http://localhost:18081/api/books | api |
| http://localhost:18082/reminders | avvisi: i promemoria di domani |
| `localhost:5432` | PostgreSQL (utente e password `scaffale`) |

    docker compose down -v    # ferma tutto e cancella il database

## Rilascio

Lo fa Marco dal suo computer. Esegue `./build.sh` e salva le immagini con `docker save`. Poi copia
le immagini sul server del Comune e le avvia con lo stesso `compose.yaml`. Il commit con la nuova
versione va su `main`.

## Per chi arriva

Da novembre 2026 Scaffale passa a un altro gruppo di lavoro: Marco va sul progetto dello sportello
unico, noi 3 restiamo per le domande. I problemi di ogni componente sono nel suo README, quando
ce l'ha. I branch aperti sono 2, a metà: guardateli prima di buttarli.

- `catalogo-online`, di Elena: la ricerca per autore nel catalogo.
- `statistiche`, di Luca: i prestiti per mese per la Regione.

Elena, Luca e Sara
