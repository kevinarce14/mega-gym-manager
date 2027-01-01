// Biblioteca oficial de Google para iniciar sesión (Google Identity Services). Google pide cargarla
// desde su servidor, no desde npm. Se descarga solo al abrir el login.
const SCRIPT_URL = 'https://accounts.google.com/gsi/client'

/** Lo que usamos de la biblioteca. */
type GoogleIdentity = {
  initialize: (options: { client_id: string; callback: (response: { credential: string }) => void }) => void
  renderButton: (container: HTMLElement, options: Record<string, string | number>) => void
}

declare global {
  interface Window {
    google?: { accounts: { id: GoogleIdentity } }
  }
}

/**
 * Identifica a MEGA GYM ante Google. Vacío: no se ofrece entrar con Google.
 * Es una función, y no una constante, para poder cambiarla en los tests.
 */
export function googleClientId() {
  return import.meta.env.VITE_GOOGLE_CLIENT_ID ?? ''
}

let loading: Promise<GoogleIdentity> | undefined

export function loadGoogle(): Promise<GoogleIdentity> {
  if (window.google) return Promise.resolve(window.google.accounts.id)

  loading ??= new Promise<GoogleIdentity>((resolve, reject) => {
    const script = document.createElement('script')
    script.src = SCRIPT_URL
    script.async = true
    const fail = () => {
      // Se olvida el intento: al volver a entrar al login, prueba de nuevo.
      loading = undefined
      script.remove()
      reject(new Error('No se pudo cargar la biblioteca de Google.'))
    }
    script.onload = () => (window.google ? resolve(window.google.accounts.id) : fail())
    script.onerror = fail
    document.head.append(script)
  })
  return loading
}
