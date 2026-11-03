/// <reference types="vitest/config" />
import react from '@vitejs/plugin-react';
import { defineConfig } from 'vite';

// Il catalogo online. In sviluppo (`npm run dev`) /api va ad api sulla porta 8080, come fa nginx
// nell'immagine.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: { '/api': 'http://localhost:8080' },
  },
  test: {
    environment: 'jsdom',
    // stopped-clock.ts: nei test l'orologio è fermo.
    setupFiles: ['./src/test/setup.ts', './src/test/stopped-clock.ts'],
    // Copertura: almeno l'80% delle righe in ogni file di src, quindi anche in ogni file nuovo, che
    // nessun test importa. I file di oggi sotto la soglia restano fuori, con il motivo: l'elenco si
    // accorcia, non si allunga.
    coverage: {
      enabled: true,
      provider: 'v8',
      reporter: ['text', 'html'],
      include: ['src/**/*.{ts,tsx}'],
      exclude: [
        'src/main.tsx', // avvia React nella pagina: lo prova il browser, non i test
        'src/test/**',
        'src/**/*.test.{ts,tsx}',
      ],
      thresholds: { perFile: true, lines: 80 },
    },
  },
});
