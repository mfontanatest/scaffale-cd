package it.valleverde.scaffale.reservation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.valleverde.scaffale.TestData;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

// Il contesto si ricrea dopo ogni test, così le prenotazioni non si influenzano (Luca, settembre).
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ReservationApiTest {

    // Il sentiero dei nidi di ragno: una copia sola.
    static final String SENTIERO = "9788898698790";

    @Autowired
    MockMvc mvc;

    @Test
    void reservesABook() throws Exception {
        String card = TestData.newMember(mvc);

        reserve(SENTIERO, card)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.position").value(1));
    }

    // In quarantena: dipende dall'ordine dei test e dai dati rimasti nel database.
    // Lo sistema il modulo «Test e qualità automatici».
    @Disabled("Instabile: dipende dai dati lasciati da reservesABook")
    @Test
    void theSecondReservationWaits() throws Exception {
        String card = TestData.newMember(mvc);

        reserve(SENTIERO, card)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.position").value(2));
    }

    @Test
    void aReturnedCopyIsHeldForTheFirstInTheQueue() throws Exception {
        String isbn = TestData.newBook(mvc);
        String copy = TestData.newCopy(mvc, isbn);
        String first = TestData.newMember(mvc);
        String waiting = TestData.newMember(mvc);
        long loan = TestData.lend(mvc, copy, first);
        reserve(isbn, waiting).andExpect(jsonPath("$.status").value("WAITING"));

        mvc.perform(post("/api/loans/" + loan + "/return")).andExpect(status().isOk());

        lend(copy, TestData.newMember(mvc)).andExpect(status().isConflict());
        lend(copy, waiting).andExpect(status().isCreated());
    }

    private org.springframework.test.web.servlet.ResultActions reserve(String isbn, String card) throws Exception {
        return mvc.perform(post("/api/reservations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"isbn": "%s", "cardNumber": "%s"}""".formatted(isbn, card)));
    }

    private org.springframework.test.web.servlet.ResultActions lend(String copy, String card) throws Exception {
        return mvc.perform(post("/api/loans")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"inventoryNumber": "%s", "cardNumber": "%s"}""".formatted(copy, card)));
    }
}
