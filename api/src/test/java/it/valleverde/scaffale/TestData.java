package it.valleverde.scaffale;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Dati nuovi per ogni test, così i test non si pestano i piedi. */
public final class TestData {

    private TestData() {
    }

    public static String isbn() {
        return "979" + String.format("%010d", ThreadLocalRandom.current().nextLong(10_000_000_000L));
    }

    public static String code() {
        return "T-" + UUID.randomUUID().toString().substring(0, 8);
    }

    public static String newMember(MockMvc mvc) throws Exception {
        String card = code();
        mvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cardNumber": "%s", "firstName": "Anna", "lastName": "Rossi",
                                 "email": "anna.rossi@example.org"}""".formatted(card)))
                .andExpect(status().isCreated());
        return card;
    }

    public static String newBook(MockMvc mvc) throws Exception {
        String isbn = isbn();
        mvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isbn": "%s", "title": "Le città invisibili", "author": "Italo Calvino",
                                 "publishedYear": 1972}""".formatted(isbn)))
                .andExpect(status().isCreated());
        return isbn;
    }

    public static String newCopy(MockMvc mvc, String isbn) throws Exception {
        String number = code();
        mvc.perform(post("/api/books/" + isbn + "/copies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inventoryNumber": "%s", "shelf": "NAR CAL 9"}""".formatted(number)))
                .andExpect(status().isCreated());
        return number;
    }

    public static long lend(MockMvc mvc, String inventoryNumber, String cardNumber) throws Exception {
        String body = mvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inventoryNumber": "%s", "cardNumber": "%s"}"""
                                .formatted(inventoryNumber, cardNumber)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }
}
