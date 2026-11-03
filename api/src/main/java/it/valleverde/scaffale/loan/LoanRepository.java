package it.valleverde.scaffale.loan;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class LoanRepository {

    private static final String COLUMNS =
            "id, inventory_number, card_number, loaned_on, due_on, returned_on, renewals";

    private final JdbcClient jdbc;

    LoanRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public long insert(String inventoryNumber, String cardNumber, LocalDate loanedOn, LocalDate dueOn) {
        var keys = new GeneratedKeyHolder();
        jdbc.sql("""
                        insert into loan (inventory_number, card_number, loaned_on, due_on)
                        values (:number, :card, :loanedOn, :dueOn)""")
                .param("number", inventoryNumber)
                .param("card", cardNumber)
                .param("loanedOn", loanedOn)
                .param("dueOn", dueOn)
                .update(keys, "id");
        // getKey() può restituire null: meglio un errore chiaro che un NullPointerException.
        Number id = keys.getKey();
        if (id == null) {
            throw new IllegalStateException("Il database non ha restituito l'id del prestito");
        }
        return id.longValue();
    }

    public Optional<Loan> find(long id) {
        return jdbc.sql("select " + COLUMNS + " from loan where id = :id")
                .param("id", id)
                .query(Loan.class)
                .optional();
    }

    public List<Loan> findOpenByMember(String cardNumber) {
        return jdbc.sql("select " + COLUMNS
                        + " from loan where card_number = :card and returned_on is null order by due_on")
                .param("card", cardNumber)
                .query(Loan.class)
                .list();
    }

    public int countOpenByMember(String cardNumber) {
        return jdbc.sql("select count(*) from loan where card_number = :card and returned_on is null")
                .param("card", cardNumber)
                .query(Integer.class)
                .single();
    }

    public List<Loan> findDueOn(LocalDate day) {
        return jdbc.sql("select " + COLUMNS + " from loan where due_on = :day and returned_on is null order by id")
                .param("day", day)
                .query(Loan.class)
                .list();
    }

    public void markReturned(long id, LocalDate returnedOn) {
        jdbc.sql("update loan set returned_on = :returnedOn where id = :id")
                .param("returnedOn", returnedOn)
                .param("id", id)
                .update();
    }

    public void renew(long id, LocalDate dueOn) {
        jdbc.sql("update loan set due_on = :dueOn, renewals = renewals + 1 where id = :id")
                .param("dueOn", dueOn)
                .param("id", id)
                .update();
    }
}
