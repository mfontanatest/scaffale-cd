package it.valleverde.scaffale.loan;

import static org.assertj.core.api.Assertions.assertThat;

import it.valleverde.closingdays.ClosingDays;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

// Test unitari: senza Spring, con le chiusure della biblioteca e le regole dei prestiti scritte nel test.
class DueDatesTest {

    private final DueDates dueDates = new DueDates(ClosingDays.library(), new LoanRules(5, 30, 15));

    @Test
    void aDueDateOnAHolidayMovesToTheNextOpenDay() {
        // 1 aprile + 30 giorni = 1 maggio, festa: si va al 2 maggio, sabato, aperto.
        assertThat(dueDates.firstDueDate(LocalDate.of(2026, 4, 1))).isEqualTo(LocalDate.of(2026, 5, 2));
    }

    @Test
    void aDueDateInTheSummerClosureMovesToItsEnd() {
        // 15 luglio + 30 giorni = 14 agosto, biblioteca chiusa fino al 23: lunedì 24.
        assertThat(dueDates.firstDueDate(LocalDate.of(2026, 7, 15))).isEqualTo(LocalDate.of(2026, 8, 24));
    }

    @Test
    void aRenewalSkipsChristmas() {
        // 10 dicembre + 15 giorni = Natale; poi Santo Stefano e la domenica: lunedì 28.
        assertThat(dueDates.renewedDueDate(LocalDate.of(2026, 12, 10))).isEqualTo(LocalDate.of(2026, 12, 28));
    }
}
