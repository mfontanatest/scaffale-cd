// Il quality gate del catalogo: ogni regola ha il livello error, quindi ferma docker build e la
// pipeline. Il codice di oggi rispetta tutte le regole: un errore viene solo da codice nuovo o cambiato.
import js from '@eslint/js';
import { defineConfig } from 'eslint/config';
import tseslint from 'typescript-eslint';

export default defineConfig(
  { ignores: ['dist/', 'coverage/'] },
  // Bug comuni: le regole consigliate di ESLint e di typescript-eslint, tutte. Un'eccezione si scrive
  // sulla riga, con eslint-disable-next-line e il motivo.
  js.configs.recommended,
  tseslint.configs.recommended,
  // Stile: quello del codice del catalogo. ESLint segna queste regole come deprecate, perché oggi lo
  // stile si controlla di solito con Prettier.
  {
    rules: {
      indent: ['error', 2, { SwitchCase: 1 }],
      quotes: ['error', 'single', { avoidEscape: true }],
      semi: ['error', 'always'],
      // Un if senza graffe solo se sta su una riga, come nel catalogo.
      curly: ['error', 'multi-line'],
      'brace-style': ['error', '1tbs', { allowSingleLine: true }],
      'max-len': ['error', { code: 120 }],
      'no-tabs': 'error',
    },
  },
  // Ogni promessa del codice e dei test è attesa con await: un'azione di userEvent senza await
  // continua mentre il test va avanti (il test instabile della ricerca). La regola vuole i tipi.
  {
    files: ['src/**/*.{ts,tsx}'],
    languageOptions: {
      parserOptions: { projectService: true, tsconfigRootDir: import.meta.dirname },
    },
    rules: { '@typescript-eslint/no-floating-promises': 'error' },
  },
);
