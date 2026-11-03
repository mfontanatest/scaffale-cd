import { useEffect, useState } from 'react';

// Un libro come lo restituisce GET /api/books di api (il record Book di Scaffale).
export type Book = {
  isbn: string;
  title: string;
  author: string;
  publishedYear: number | null;
};

type State = { status: 'loading' } | { status: 'error' } | { status: 'ready'; books: Book[] };

// La ricerca parte quando chi scrive si ferma per 300 ms: così non chiede ad api una lettera alla volta.
export const SEARCH_DELAY_MS = 300;

// L'indirizzo della ricerca: esportato per i suoi test unitari.
export function booksUrl(query: string) {
  return query === '' ? '/api/books' : `/api/books?q=${encodeURIComponent(query)}`;
}

// Il catalogo: l'elenco dei libri della biblioteca, letto da api, con la ricerca per titolo o autore.
export function App() {
  const [query, setQuery] = useState('');
  const [search, setSearch] = useState('');
  const [state, setState] = useState<State>({ status: 'loading' });

  useEffect(() => {
    const timer = setTimeout(() => setSearch(query.trim()), SEARCH_DELAY_MS);
    return () => clearTimeout(timer);
  }, [query]);

  useEffect(() => {
    let active = true;
    fetch(booksUrl(search))
      .then((response) => {
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        return response.json() as Promise<Book[]>;
      })
      .then((books) => active && setState({ status: 'ready', books }))
      .catch(() => active && setState({ status: 'error' }));
    return () => {
      active = false;
    };
  }, [search]);

  return (
    <main>
      <h1>Il catalogo della biblioteca</h1>
      <input
        type="search"
        aria-label="Cerca per titolo o autore"
        value={query}
        onChange={(event) => setQuery(event.target.value)}
      />
      {state.status === 'loading' && <p>Carico il catalogo…</p>}
      {state.status === 'error' && <p role="alert">Il catalogo non risponde.</p>}
      {state.status === 'ready' && (
        <ul aria-label="Libri">
          {state.books.map((book) => (
            <li key={book.isbn}>
              <cite>{book.title}</cite>, {book.author}
              {book.publishedYear !== null && ` (${book.publishedYear})`}
            </li>
          ))}
        </ul>
      )}
    </main>
  );
}
