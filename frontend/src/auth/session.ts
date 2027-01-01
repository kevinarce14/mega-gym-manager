// Guarda la sesión (el JWT del backend) fuera de React, para que la use también el cliente HTTP.
//
// Va en localStorage para que el dueño no tenga que iniciar sesión cada vez que abre la app.
// Riesgo conocido: un script malicioso inyectado en la página podría leerlo. Por eso el token
// vence solo (15 h) y nunca se inserta HTML sin escapar (dangerouslySetInnerHTML).

const STORAGE_KEY = 'megagym.session'

export type Session = {
  accessToken: string
  expiresAt: string
  username: string
  /** "Juan Pérez", o el usuario si no tiene nombre cargado. Falta en las sesiones guardadas antes. */
  name?: string
  /** Falta en las sesiones guardadas antes de que existieran los empleados. */
  role?: 'ADMIN' | 'EMPLOYEE'
}

type SessionState = {
  session: Session | null
  /** true si la sesión se cerró sola (venció), para explicarlo en el login. */
  expired: boolean
}

function readStorage(): SessionState {
  try {
    const session = JSON.parse(localStorage.getItem(STORAGE_KEY) ?? 'null') as Session | null
    if (!session?.accessToken) return { session: null, expired: false }
    // Si expiresAt no es una fecha válida, la comparación da false y la sesión se descarta.
    if (Date.parse(session.expiresAt) > Date.now()) return { session, expired: false }
    return { session: null, expired: true }
  } catch {
    return { session: null, expired: false }
  }
}

let state = readStorage()
const listeners = new Set<() => void>()

function setState(next: SessionState) {
  state = next
  listeners.forEach((listener) => listener())
}

export function getSessionState() {
  return state
}

export function saveSession(session: Session) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(session))
  setState({ session, expired: false })
}

export function clearSession({ expired = false } = {}) {
  localStorage.removeItem(STORAGE_KEY)
  setState({ session: null, expired })
}

/** Avisa cada vez que cambia la sesión. Devuelve la función para dejar de escuchar. */
export function subscribeToSession(listener: () => void) {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

// El evento "storage" llega cuando OTRA pestaña cambia localStorage: si se cierra sesión en una,
// se cierra en todas. (key es null cuando se borra todo el almacenamiento).
window.addEventListener('storage', (event) => {
  if (event.key === STORAGE_KEY || event.key === null) setState(readStorage())
})
