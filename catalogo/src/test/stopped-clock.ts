// In ogni test l'orologio è fermo alla sera
// dell'ultimo giorno di ottobre: il tempo passa solo quando il test lo fa avanzare, con
// vi.advanceTimersByTime o vi.advanceTimersByTimeAsync. Un test che aspetta il tempo vero, per
// esempio con un setTimeout di 400 ms, aspetta per sempre e fallisce dopo 5 secondi. Un test che
// torna all'orologio vero, con vi.useRealTimers, fallisce alla fine.
import { afterEach, beforeEach, expect, vi } from 'vitest';

type WithJest = typeof globalThis & { jest?: { advanceTimersByTime(ms: number): void } };

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(2026, 9, 31, 23, 59, 59) });
  // Mentre aspetta (findBy…, waitFor), Testing Library fa avanzare da sola l'orologio fermo, se
  // trova l'oggetto jest: qui è quello di Vitest.
  (globalThis as WithJest).jest = { advanceTimersByTime: (ms) => vi.advanceTimersByTime(ms) };
});

afterEach(() => {
  const stopped = vi.isFakeTimers();
  delete (globalThis as WithJest).jest;
  vi.useRealTimers();
  expect(stopped, "il test è tornato all'orologio vero").toBe(true);
});
