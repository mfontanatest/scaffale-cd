package it.valleverde.scaffale.loan;

import it.valleverde.scaffale.copy.BookCopy;
import it.valleverde.scaffale.copy.CopyRepository;
import it.valleverde.scaffale.copy.CopyStatus;
import it.valleverde.scaffale.member.MemberRepository;
import it.valleverde.scaffale.reservation.ReservationService;
import it.valleverde.scaffale.web.ConflictException;
import it.valleverde.scaffale.web.NotFoundException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanService {

    private final LoanRepository loans;
    private final CopyRepository copies;
    private final ReservationService reservations;
    private final MemberRepository members;
    private final DueDates dueDates;
    private final LoanRules rules;
    private final Clock clock;

    LoanService(
            LoanRepository loans,
            CopyRepository copies,
            ReservationService reservations,
            MemberRepository members,
            DueDates dueDates,
            LoanRules rules,
            Clock clock) {
        this.loans = loans;
        this.copies = copies;
        this.reservations = reservations;
        this.members = members;
        this.dueDates = dueDates;
        this.rules = rules;
        this.clock = clock;
    }

    @Transactional
    public Loan lend(String inventoryNumber, String cardNumber) {
        if (loans.countOpenByMember(cardNumber) >= rules.maxActive()) {
            throw new ConflictException("L'iscritto ha già " + rules.maxActive() + " libri in prestito");
        }
        BookCopy copy = copies.find(inventoryNumber)
                .orElseThrow(() -> new NotFoundException(
                        "Nessuna copia con il numero d'inventario " + inventoryNumber));
        if (members.find(cardNumber).isEmpty()) {
            throw new NotFoundException("Nessun iscritto con la tessera " + cardNumber);
        }
        if (copy.status() == CopyStatus.ON_HOLD) {
            // La copia è da parte: la può prendere solo chi l'ha prenotata.
            reservations.collect(copy, cardNumber);
        } else if (copy.status() != CopyStatus.AVAILABLE) {
            throw new ConflictException("La copia " + inventoryNumber + " non è disponibile");
        }
        LocalDate today = LocalDate.now(clock);
        long id = loans.insert(inventoryNumber, cardNumber, today, dueDates.firstDueDate(today));
        copies.setStatus(inventoryNumber, CopyStatus.ON_LOAN);
        return loans.find(id).orElseThrow();
    }

    @Transactional
    public Loan returnCopy(long loanId) {
        Loan loan = openLoan(loanId);
        loans.markReturned(loanId, LocalDate.now(clock));
        BookCopy copy = copies.find(loan.inventoryNumber()).orElseThrow();
        // Se qualcuno aspetta il libro, la copia resta da parte per lui.
        reservations.copyReturned(copy);
        return loans.find(loanId).orElseThrow();
    }

    @Transactional
    public Loan renew(long loanId) {
        Loan loan = openLoan(loanId);
        if (loan.renewals() >= 1) {
            throw new ConflictException("Il prestito è già stato rinnovato una volta");
        }
        if (loan.dueOn().isBefore(LocalDate.now(clock))) {
            throw new ConflictException("Il prestito è scaduto il " + loan.dueOn() + ": non si può rinnovare");
        }
        BookCopy copy = copies.find(loan.inventoryNumber()).orElseThrow();
        if (reservations.hasWaiting(copy.isbn())) {
            throw new ConflictException("Il libro è prenotato da un altro iscritto: non si può rinnovare");
        }
        loans.renew(loanId, dueDates.renewedDueDate(loan.dueOn()));
        return loans.find(loanId).orElseThrow();
    }

    public List<Loan> openLoans(String cardNumber) {
        return loans.findOpenByMember(cardNumber);
    }

    // Per il promemoria che parte la sera: i prestiti che scadono domani.
    public List<Loan> dueTomorrow() {
        return loans.findDueOn(LocalDate.now(clock).plusDays(1));
    }

    private Loan openLoan(long loanId) {
        Loan loan = loans.find(loanId).orElseThrow(() -> new NotFoundException("Nessun prestito " + loanId));
        if (loan.returnedOn() != null) {
            throw new ConflictException("Il prestito " + loanId + " è già chiuso");
        }
        return loan;
    }
}
