# api

Il servizio dei prestiti della Biblioteca civica di Valle Verde: catalogo, copie, iscritti,
prestiti, rinnovi e prenotazioni. Lo usano il banco dei prestiti, il catalogo online e avvisi.

API REST in Java 25 con Spring Boot, PostgreSQL e Flyway.

## Come si lavora su api

L'immagine di api la costruisce `./build.sh`, nella cartella sopra (vedi il README di Scaffale).
Per lavorare su api fuori da Docker serve Java 25. Il database è in Docker:
`docker compose up -d db`, dalla cartella sopra, una volta.

1. Compila, esegui i test e crea il jar. Gradle compila anche `closing-days`, la libreria dei giorni
   di chiusura del Comune, dai sorgenti nella cartella `closing-days/`:

       ./gradlew clean build

2. Avvia il servizio:

       java -jar build/libs/scaffale-<versione>.jar

Il servizio risponde su http://localhost:8080. Per esempio:

    curl 'localhost:8080/api/books?q=calvino'
    curl -X POST localhost:8080/api/members -H 'Content-Type: application/json' \
      -d '{"cardNumber": "VV00001", "firstName": "Anna", "lastName": "Rossi"}'
    curl -X POST localhost:8080/api/loans -H 'Content-Type: application/json' \
      -d '{"inventoryNumber": "001001", "cardNumber": "VV00001"}'

## API

| Metodo | Percorso | Che cosa fa |
|---|---|---|
| GET | `/api/books?q=` | cerca nel catalogo, per titolo o autore |
| GET | `/api/books/{isbn}` | un libro |
| POST | `/api/books` | aggiunge un libro al catalogo |
| GET | `/api/books/{isbn}/copies` | le copie di un libro, con lo stato |
| POST | `/api/books/{isbn}/copies` | aggiunge una copia (numero d'inventario e collocazione) |
| GET | `/api/members/{cardNumber}` | un iscritto |
| POST | `/api/members` | iscrive una persona |
| POST | `/api/loans` | presta una copia (al massimo 5 prestiti per iscritto) |
| GET | `/api/loans?cardNumber=` | i prestiti aperti di un iscritto |
| POST | `/api/loans/{id}/return` | restituzione |
| POST | `/api/loans/{id}/renewal` | rinnovo di 15 giorni, una volta sola, se nessuno ha prenotato il libro |
| GET | `/api/reminders` | i prestiti che scadono domani (per avvisi) |
| POST | `/api/reservations` | prenota un libro |
| GET | `/api/books/{isbn}/reservations` | la coda delle prenotazioni di un libro |
| DELETE | `/api/reservations/{id}` | annulla una prenotazione |

## Problemi noti

- 2 test sono in quarantena, spenti con `@Disabled` e il motivo. `ReminderApiTest` fallisce
  l'ultimo giorno del mese. `theSecondReservationWaits` dipende dall'ordine dei test e dai dati
  rimasti nel database. Vedi «Problemi noti» nel README di Scaffale.
