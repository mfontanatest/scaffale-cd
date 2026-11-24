package it.valleverde.scaffale.book;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class BookRepository {

    private final JdbcClient jdbc;

    BookRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Book> search(String text) {
        String pattern = "%" + text.toLowerCase() + "%";
        return jdbc.sql("""
                        select isbn, title, coalesce(authors, author) as author, published_year from book
                        where lower(title) like :pattern or lower(coalesce(authors, author)) like :pattern
                        order by coalesce(authors, author), title""")
                .param("pattern", pattern)
                .query(Book.class)
                .list();
    }

    public Optional<Book> find(String isbn) {
        return jdbc.sql("""
                        select isbn, title, coalesce(authors, author) as author, published_year from book
                        where isbn = :isbn""")
                .param("isbn", isbn)
                .query(Book.class)
                .optional();
    }

    // Fino alla migrazione che toglie author, il libro va in tutte e 2 le colonne: la versione
    // precedente di api legge ancora author.
    public void insert(Book book) {
        jdbc.sql("""
                        insert into book (isbn, title, author, authors, published_year)
                        values (:isbn, :title, :author, :author, :year)""")
                .param("isbn", book.isbn())
                .param("title", book.title())
                .param("author", book.author())
                .param("year", book.publishedYear())
                .update();
    }
}
