import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App, type Book } from './App.tsx';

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

  // In quarantena: con poca CPU fallisce, per un timer reale e un'attesa che manca. Lo sistema il
  // modulo «Test e qualità automatici».
  it.skip('searches when the user stops typing', async () => {
    const fetchMock = answer(books.slice(0, 1));
    vi.stubGlobal('fetch', fetchMock);
    render(<App />);

    userEvent.type(screen.getByRole('searchbox', { name: 'Cerca per titolo o autore' }), 'calvino');
    // La ricerca parte 300 ms dopo l'ultimo tasto: 400 ms bastano.
    await new Promise((resolve) => setTimeout(resolve, 400));

    expect(fetchMock).toHaveBeenLastCalledWith('/api/books?q=calvino');
  });
});
