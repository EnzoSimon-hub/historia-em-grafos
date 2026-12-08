import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

/* A API Spring Boot roda na porta 8080 e não libera CORS. O proxy faz o
   navegador falar só com o Vite (porta 5173), que repassa /api para a API. */
const proxy = { '/api': 'http://localhost:8080' };

export default defineConfig({
  plugins: [react()],
  server: { proxy },
  preview: { proxy },
  test: {
    environment: 'jsdom',
    setupFiles: './src/testes/preparar.js'
  }
});