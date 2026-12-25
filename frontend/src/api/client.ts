import { clearSession, getSessionState } from '../auth/session'

// URL base del backend. En desarrollo queda vacía y las llamadas van a /api (proxy de Vite).
// En producción se define VITE_API_URL con la URL de Render.
const API_URL = import.meta.env.VITE_API_URL ?? ''

/** Error con un mensaje en español listo para mostrar. status 0 = no hubo respuesta. */
export class ApiError extends Error {
  readonly status: number
  /** Mensajes por campo cuando falla la validación del backend. Ejemplo: { phone: "..." } */
  readonly fieldErrors: Record<string, string>
  /** Id del socio dado de baja que ya tiene ese DNI: se puede reactivar en vez de crear otro. */
  readonly inactiveMemberId?: number

  constructor(
    status: number,
    message: string,
    fieldErrors: Record<string, string> = {},
    inactiveMemberId?: number,
  ) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
    this.inactiveMemberId = inactiveMemberId
  }
}

type RequestOptions = {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  body?: unknown
  signal?: AbortSignal
  /** El pedido se completa aunque la página se cierre o quede en segundo plano. */
  keepalive?: boolean
}

/**
 * Todas las llamadas a la API pasan por acá. Se ocupa de:
 * - agregar el token de la sesión,
 * - convertir los errores del backend (Problem Details) en ApiError,
 * - cerrar la sesión si el backend responde que el token ya no sirve (401).
 */
export async function apiRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', body, signal, keepalive } = options
  const token = getSessionState().session?.accessToken

  const headers = new Headers({ Accept: 'application/json' })
  if (token) headers.set('Authorization', `Bearer ${token}`)
  if (body !== undefined) headers.set('Content-Type', 'application/json')

  let response: Response
  try {
    response = await fetch(`${API_URL}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      signal,
      keepalive,
    })
  } catch (error) {
    // TanStack Query cancela las consultas que ya no hacen falta: eso no es una falla de conexión.
    if (signal?.aborted) throw error
    throw new ApiError(0, 'No se pudo conectar con el servidor. Revisá tu conexión a internet.')
  }

  if (response.ok) {
    return (response.status === 204 ? undefined : await response.json()) as T
  }

  // Solo si se mandó un token y sigue siendo el actual: un 401 del login es "contraseña incorrecta",
  // y la respuesta tardía de una sesión anterior no tiene que cerrar la nueva.
  if (response.status === 401 && token && getSessionState().session?.accessToken === token) {
    clearSession({ expired: true })
  }
  throw await toApiError(response)
}

async function toApiError(response: Response) {
  const problem = (await response.json().catch(() => null)) as {
    detail?: string
    errors?: Record<string, string>
    inactiveMemberId?: number
  } | null

  // Sin "detail", la respuesta no es de nuestra API: por ejemplo, el proxy con el backend apagado.
  const fallback =
    response.status >= 500
      ? 'El servidor no responde. Intentá de nuevo en unos minutos.'
      : 'No se pudo completar la operación.'
  return new ApiError(
    response.status,
    problem?.detail ?? fallback,
    problem?.errors,
    problem?.inactiveMemberId,
  )
}
