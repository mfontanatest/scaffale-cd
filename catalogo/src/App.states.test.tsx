// Test di componente: gli stati del catalogo e la ricerca, con fetch finto e l'orologio fermo.
import { act, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App, SEARCH_DELAY_MS, type Book } from './App.tsx';

function answer(body: Book[]) {
  return vi.fn().mockImplementation(() => Promise.resolve(Response.json(body)));
}

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('App, the states', () => {
  it('says that it is loading while api has not answered', () => {
    // Una risposta che non arriva mai: il catalogo resta nello stato di caricamento.
    vi.stubGlobal('fetch', vi.fn().mockReturnValue(new Promise(() => undefined)));

    render(<App />);

    expect(screen.getByText('Carico il catalogo…')).toBeInTheDocument();
  });

  it('shows an empty list when api has no books', async () => {
    vi.stubGlobal('fetch', answer([]));

    render(<App />);

    const list = await screen.findByRole('list', { name: 'Libri' });
    expect(within(list).queryAllByRole('listitem')).toHaveLength(0);
  });

  it('says so when the network fails', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));

    render(<App />);

    expect(await screen.findByRole('alert')).toHaveTextContent('Il catalogo non risponde.');
  });
});

describe('App, the search', () => {
  it('does not search for spaces only', async () => {
    const fetchMock = answer([]);
    vi.stubGlobal('fetch', fetchMock);
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime });
    render(<App />);

    await user.type(screen.getByRole('searchbox', { name: 'Cerca per titolo o autore' }), '   ');
    await act(() => vi.advanceTimersByTimeAsync(SEARCH_DELAY_MS));

    expect(fetchMock).toHaveBeenCalledTimes(1);
    expect(fetchMock).toHaveBeenCalledWith('/api/books');
  });

  it('searches without the spaces around the words', async () => {
    const fetchMock = answer([]);
    vi.stubGlobal('fetch', fetchMock);
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime });
    render(<App />);

    await user.type(screen.getByRole('searchbox', { name: 'Cerca per titolo o autore' }), '  calvino ');
    await act(() => vi.advanceTimersByTimeAsync(SEARCH_DELAY_MS));

    expect(fetchMock).toHaveBeenLastCalledWith('/api/books?q=calvino');
  });
});
