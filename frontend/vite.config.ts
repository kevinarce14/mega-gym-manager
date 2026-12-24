import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  test: {
    environment: 'jsdom', // simula el navegador (DOM, localStorage) en los tests
  },
  server: {
    port: 5173,
    strictPort: true,
    // En desarrollo, todo lo que empiece con /api se reenvía al backend.
    // Para el navegador es el mismo origen (localhost:5173), así que no hay CORS.
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
