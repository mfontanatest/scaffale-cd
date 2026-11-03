package it.valleverde.scaffale.reservation;

import it.valleverde.closingdays.ClosingDays;
import it.valleverde.scaffale.book.BookRepository;
import it.valleverde.scaffale.copy.BookCopy;
import it.valleverde.scaffale.copy.CopyRepository;
import it.valleverde.scaffale.copy.CopyStatus;
import it.valleverde.scaffale.member.MemberRepository;
import it.valleverde.scaffale.web.ConflictException;
import it.valleverde.scaffale.web.NotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationService {

    private final ReservationRepository reservations;
    private final BookRepository books;
    private final CopyRepository copies;
    private final MemberRepository members;
    private final ClosingDays closingDays;
    private final ReservationRules rules;
    private final Clock clock;

    ReservationService(
            ReservationRepository reservations,
            BookRepository books,
            CopyRepository copies,
            MemberRepository members,
            ClosingDays closingDays,
            ReservationRules rules,
            Clock clock) {
        this.reservations = reservations;
        this.books = books;
        this.copies = copies;
        this.members = members;
        this.closingDays = closingDays;
        this.rules = rules;
        this.clock = clock;
    }

    /** Mette in coda la prenotazione; se c'è una copia libera, la mette subito da parte. */
    @Transactional
    public Reservation reserve(String isbn, String cardNumber) {
        if (books.find(isbn).isEmpty()) {
            throw new NotFoundException("Nessun libro con ISBN " + isbn);
        }
        if (members.find(cardNumber).isEmpty()) {
            throw new NotFoundException("Nessun iscritto con la tessera " + cardNumber);
        }
        if (queue(isbn).stream().anyMatch(r -> r.cardNumber().equals(cardNumber))) {
            throw new ConflictException("L'iscritto ha già prenotato questo libro");
        }
        long id = reservations.insert(isbn, cardNumber, OffsetDateTime.now(clock));
        copies.findByBook(isbn).stream()
                .filter(copy -> copy.status() == CopyStatus.AVAILABLE)
                .findFirst()
                .ifPresent(copy -> {
                    if (queue(isbn).getFirst().id() == id) {
                        holdFor(id, copy);
                    }
                });
        return reservations.find(id).orElseThrow();
    }

    public List<Reservation> queue(String isbn) {
        return reservations.queue(isbn);
    }

    /** La posizione nella coda del libro, da 1; 0 se la prenotazione non è più in coda. */
    public int position(Reservation reservation) {
        List<Reservation> queue = queue(reservation.isbn());
        for (int i = 0; i < queue.size(); i++) {
            if (queue.get(i).id() == reservation.id()) {
                return i + 1;
            }
        }
        return 0;
    }

    public boolean hasWaiting(String isbn) {
        return queue(isbn).stream().anyMatch(r -> r.status() == ReservationStatus.WAITING);
    }

    @Transactional
    public void cancel(long id) {
        Reservation reservation = reservations.find(id)
                .orElseThrow(() -> new NotFoundException("Nessuna prenotazione " + id));
        reservations.setStatus(id, ReservationStatus.CANCELLED);
        if (reservation.status() == ReservationStatus.READY) {
            copyReturned(copies.find(reservation.inventoryNumber()).orElseThrow());
        }
    }

    /** Una copia è tornata: va al primo in coda, se c'è, altrimenti sullo scaffale. */
    @Transactional
    public void copyReturned(BookCopy copy) {
        queue(copy.isbn()).stream()
                .filter(r -> r.status() == ReservationStatus.WAITING)
                .findFirst()
                .ifPresentOrElse(
                        first -> holdFor(first.id(), copy),
                        () -> copies.setStatus(copy.inventoryNumber(), CopyStatus.AVAILABLE));
    }

    /** Chi ha prenotato ritira la copia messa da parte per lui. */
    @Transactional
    public void collect(BookCopy copy, String cardNumber) {
        Reservation reservation = reservations.findReadyFor(copy.inventoryNumber())
                .orElseThrow(() -> new ConflictException("La copia " + copy.inventoryNumber() + " non è disponibile"));
        if (!reservation.cardNumber().equals(cardNumber)) {
            throw new ConflictException("La copia " + copy.inventoryNumber() + " è da parte per un altro iscritto");
        }
        reservations.setStatus(reservation.id(), ReservationStatus.COLLECTED);
    }

    private void holdFor(long reservationId, BookCopy copy) {
        LocalDate readyUntil = closingDays.nextOpenDay(LocalDate.now(clock).plusDays(rules.holdDays()));
        reservations.markReady(reservationId, copy.inventoryNumber(), readyUntil);
        copies.setStatus(copy.inventoryNumber(), CopyStatus.ON_HOLD);
    }
}
