// Test unitari: la funzione booksUrl, senza React e senza fetch.
import { expect, it } from 'vitest';
import { booksUrl } from './App.tsx';

it('asks for all the books without a search', () => {
  expect(booksUrl('')).toBe('/api/books');
});

it('puts the search in the address', () => {
  expect(booksUrl('il barone')).toBe('/api/books?q=il%20barone');
});

it('encodes the characters that would change the address', () => {
  expect(booksUrl('a&b=c?')).toBe('/api/books?q=a%26b%3Dc%3F');
});
