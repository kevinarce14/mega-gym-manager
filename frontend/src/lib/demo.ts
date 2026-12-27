/**
 * Demo online: la misma app publicada en otro proyecto de Vercel, con VITE_DEMO=true.
 * Es una función, y no una constante, para poder cambiarla en los tests.
 */
export function isDemo() {
  return import.meta.env.VITE_DEMO === 'true'
}

/** Acceso público a la demo: no es un secreto (ver application-demo.yml en el backend). */
export const DEMO_CREDENTIALS = { username: 'demo', password: 'megagym-demo' }
