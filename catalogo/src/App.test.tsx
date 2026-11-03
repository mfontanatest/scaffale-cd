import { act, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App, SEARCH_DELAY_MS, type Book } from './App.tsx';

const books: Book[] = [
  { isbn: '9788815881397', title: 'Il barone rampante', author: 'Italo Calvino', publishedYear: 1957 },
  { isbn: '9788845568152', title: 'La luna e i falò', author: 'Cesare Pavese', publishedYear: null },
];

function answer(body: unknown) {
  return vi.fn().mockImplementation(() => Promise.resolve(Response.json(body)));
}

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('App', () => {
  it('shows the books of GET /api/books', async () => {
    const fetchMock = answer(books);
    vi.stubGlobal('fetch', fetchMock);

    render(<App />);

    const items = within(await screen.findByRole('list', { name: 'Libri' })).getAllByRole('listitem');
    expect(fetchMock).toHaveBeenCalledWith('/api/books');
    expect(items.map((item) => item.textContent)).toEqual([
      'Il barone rampante, Italo Calvino (1957)',
      'La luna e i falò, Cesare Pavese',
    ]);
  });

  it('says so when api does not answer', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('', { status: 502 })));

    render(<App />);

    expect(await screen.findByRole('alert')).toHaveTextContent('Il catalogo non risponde.');
  });

  it('searches when the user stops typing', async () => {
    const fetchMock = answer(books.slice(0, 1));
    vi.stubGlobal('fetch', fetchMock);
    // L'orologio dei test è fermo: userEvent lo fa avanzare fra un tasto e l'altro.
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime });
    render(<App />);

    // await: il test va avanti quando l'ultimo tasto è premuto.
    await user.type(screen.getByRole('searchbox', { name: 'Cerca per titolo o autore' }), 'calvino');
    // Un attimo prima della pausa la ricerca non è ancora partita: il test fa passare il tempo, non
    // lo aspetta.
    await act(() => vi.advanceTimersByTimeAsync(SEARCH_DELAY_MS - 1));
    expect(fetchMock).not.toHaveBeenCalledWith('/api/books?q=calvino');

    await act(() => vi.advanceTimersByTimeAsync(1));
    expect(fetchMock).toHaveBeenLastCalledWith('/api/books?q=calvino');
  });
});
