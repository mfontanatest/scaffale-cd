package it.valleverde.scaffale.loan;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.valleverde.scaffale.TestData;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

// Il promemoria parte la sera: l'orologio dei test è fermo alla sera dell'ultimo giorno di
// ottobre, così il caso più difficile, il cambio di mese, si prova ogni giorno.
@SpringBootTest
@AutoConfigureMockMvc
class ReminderApiTest {

    static final ZoneId ROME = ZoneId.of("Europe/Rome");
    static final LocalDateTime LAST_EVENING_OF_OCTOBER = LocalDateTime.of(2026, 10, 31, 20, 0);

    @TestConfiguration
    static class FixedClock {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(LAST_EVENING_OF_OCTOBER.atZone(ROME).toInstant(), ROME);
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Test
    void listsTheLoansDueTomorrow() throws Exception {
        long loan = TestData.lend(mvc, TestData.newCopy(mvc, "9788845568152"), TestData.newMember(mvc));
        dueOn(loan, LocalDate.of(2026, 11, 1));

        mvc.perform(get("/api/reminders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) loan)));
    }

    @Test
    void leavesOutTheLoansDueLater() throws Exception {
        long loan = TestData.lend(mvc, TestData.newCopy(mvc, "9788845568152"), TestData.newMember(mvc));
        dueOn(loan, LocalDate.of(2026, 11, 2));

        mvc.perform(get("/api/reminders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", not(hasItem((int) loan))));
    }

    private void dueOn(long loan, LocalDate day) {
        jdbc.sql("update loan set due_on = :day where id = :id")
                .param("day", day)
                .param("id", loan)
                .update();
    }
}
