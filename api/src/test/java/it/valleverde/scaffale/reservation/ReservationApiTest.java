package it.valleverde.scaffale.reservation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.valleverde.scaffale.TestData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ReservationApiTest {

    @Autowired
    MockMvc mvc;

    // Ogni test prenota un libro suo, con una copia sola: l'esito non dipende dai test girati prima.
    @Test
    void reservesABook() throws Exception {
        String isbn = TestData.newBook(mvc);
        TestData.newCopy(mvc, isbn);

        reserve(isbn, TestData.newMember(mvc))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.position").value(1));
    }

    @Test
    void theSecondReservationWaits() throws Exception {
        String isbn = TestData.newBook(mvc);
        TestData.newCopy(mvc, isbn);
        reserve(isbn, TestData.newMember(mvc)).andExpect(jsonPath("$.status").value("READY"));

        reserve(isbn, TestData.newMember(mvc))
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
