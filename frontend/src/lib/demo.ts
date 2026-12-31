/**
 * Demo: la misma app con VITE_DEMO=true. Online está publicada aparte, en Vercel; en la computadora se
 * abre con "npm run demo", que lee .env.demo.
 * Es una función, y no una constante, para poder cambiarla en los tests.
 */
export function isDemo() {
  return import.meta.env.VITE_DEMO === 'true'
}

/** Acceso público a la demo: no es un secreto (ver application-demo.yml en el backend). */
export const DEMO_CREDENTIALS = { username: 'demo', password: 'megagym-demo' }
