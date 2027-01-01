import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { loadEnv } from 'vite'
import { VitePWA } from 'vite-plugin-pwa'
import { defineConfig } from 'vitest/config'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  // La demo se instala con otro nombre, para no confundirla con la app real en el mismo celular.
  const isDemo = loadEnv(mode, process.cwd()).VITE_DEMO === 'true'

  // El ID de cliente de Google se escribe una sola vez, en el .env de la raíz (el que lee el backend).
  // En los tests no se lee, para que den lo mismo en cualquier computadora.
  if (mode !== 'test' && !process.env.VITE_GOOGLE_CLIENT_ID) {
    process.env.VITE_GOOGLE_CLIENT_ID = loadEnv(mode, '..', 'GOOGLE_CLIENT_ID').GOOGLE_CLIENT_ID ?? ''
  }

  const appName = isDemo ? 'MEGA GYM DEMO' : 'MEGA GYM'

  return {
    plugins: [
      react(),
      tailwindcss(),
      // El título de la pestaña y el nombre al instalarla en iPhone.
      { name: 'app-name', transformIndexHtml: (html) => html.replaceAll('%APP_NAME%', appName) },
      // PWA: genera el manifiesto (nombre e íconos para instalarla) y el service worker, que guarda los
      // archivos de la app en el celular para que abra rápido. Funciona solo en el build de producción.
      VitePWA({
        registerType: 'prompt', // pregunta antes de actualizar (ver UpdateNotice)
        manifest: {
          name: appName,
          short_name: appName, // el que se ve debajo del ícono
          description: 'Gestión de socios y cuotas',
          lang: 'es-AR',
          display: 'standalone', // se abre sin la barra del navegador
          background_color: '#242424', // el fondo del logo, para la pantalla de inicio
          theme_color: '#0a0a0a',
          icons: [
            { src: '/icons/icon-192.png', sizes: '192x192', type: 'image/png' },
            { src: '/megagym.logo.png', sizes: '512x512', type: 'image/png' },
            // "maskable": con margen, porque Android recorta el ícono en círculo.
            { src: '/icons/icon-maskable-512.png', sizes: '512x512', type: 'image/png', purpose: 'maskable' },
          ],
        },
        workbox: {
          // Solo los archivos de la app. El service worker no guarda los datos de los socios: siempre
          // se piden al backend, para no mostrar deudas viejas.
          globPatterns: ['**/*.{js,css,html}', 'icons/{arm,favicon}.png', 'icons/logo.webp'],
          navigateFallbackDenylist: [/^\/api\//],
        },
      }),
    ],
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
  }
})
