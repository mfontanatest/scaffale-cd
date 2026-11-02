package it.valleverde.scaffale.loan;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.valleverde.scaffale.TestData;
import java.time.LocalDate;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ReminderApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    // In quarantena: l'ultimo giorno del mese fallisce. Lo sistema il modulo
    // «Test e qualità automatici».
    @Disabled("Instabile: fallisce l'ultimo giorno del mese")
    @Test
    void listsTheLoansDueTomorrow() throws Exception {
        long loan = TestData.lend(mvc, TestData.newCopy(mvc, "9788845568152"), TestData.newMember(mvc));
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = LocalDate.of(today.getYear(), today.getMonth(), today.getDayOfMonth() + 1);
        jdbc.sql("update loan set due_on = :day where id = :id")
                .param("day", tomorrow)
                .param("id", loan)
                .update();

        mvc.perform(get("/api/reminders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) loan)));
    }
}
