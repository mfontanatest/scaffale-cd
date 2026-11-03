package it.valleverde.scaffale.reservation;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ReservationRepository {

    private static final String COLUMNS =
            "id, isbn, card_number, reserved_at, status, inventory_number, ready_until";

    private final JdbcClient jdbc;

    ReservationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public long insert(String isbn, String cardNumber, OffsetDateTime reservedAt) {
        var keys = new GeneratedKeyHolder();
        jdbc.sql("""
                        insert into reservation (isbn, card_number, reserved_at, status)
                        values (:isbn, :card, :reservedAt, 'WAITING')""")
                .param("isbn", isbn)
                .param("card", cardNumber)
                .param("reservedAt", reservedAt)
                .update(keys, "id");
        // getKey() può restituire null: meglio un errore chiaro che un NullPointerException.
        Number id = keys.getKey();
        if (id == null) {
            throw new IllegalStateException("Il database non ha restituito l'id della prenotazione");
        }
        return id.longValue();
    }

    public Optional<Reservation> find(long id) {
        return jdbc.sql("select " + COLUMNS + " from reservation where id = :id")
                .param("id", id)
                .query(Reservation.class)
                .optional();
    }

    /** Le prenotazioni ancora aperte di un libro, in ordine di arrivo. */
    public List<Reservation> queue(String isbn) {
        return jdbc.sql("select " + COLUMNS
                        + " from reservation where isbn = :isbn and status in ('WAITING', 'READY') order by id")
                .param("isbn", isbn)
                .query(Reservation.class)
                .list();
    }

    public Optional<Reservation> findReadyFor(String inventoryNumber) {
        return jdbc.sql("select " + COLUMNS + " from reservation where inventory_number = :number and status = 'READY'")
                .param("number", inventoryNumber)
                .query(Reservation.class)
                .optional();
    }

    public void markReady(long id, String inventoryNumber, LocalDate readyUntil) {
        jdbc.sql("update reservation set status = 'READY', inventory_number = :number, ready_until = :until"
                        + " where id = :id")
                .param("number", inventoryNumber)
                .param("until", readyUntil)
                .param("id", id)
                .update();
    }

    public void setStatus(long id, ReservationStatus status) {
        jdbc.sql("update reservation set status = :status where id = :id")
                .param("status", status.name())
                .param("id", id)
                .update();
    }
}
