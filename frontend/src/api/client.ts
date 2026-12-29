import { clearSession, getSessionState } from '../auth/session'

// URL base del backend. En desarrollo queda vacía y las llamadas van a /api (proxy de Vite).
// En producción se define VITE_API_URL con la URL de Render.
const API_URL = import.meta.env.VITE_API_URL ?? ''

/** Despierta al servidor si estaba apagado por falta de uso. No importa si falla: es solo para ganar tiempo. */
export function wakeServer() {
  fetch(`${API_URL}/api/health/live`).catch(() => {})
}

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
  /** Se manda como JSON, salvo que sea un FormData (archivos). */
  body?: unknown
  signal?: AbortSignal
  /** El pedido se completa aunque la página se cierre o quede en segundo plano. */
  keepalive?: boolean
  /** Sin el token: páginas que usa el socio. Un token vencido haría fallar hasta las rutas públicas. */
  anonymous?: boolean
}

/** Llamadas que devuelven JSON (o nada, con un 204). */
export async function apiRequest<T>(path: string, options?: RequestOptions): Promise<T> {
  const response = await sendRequest(path, options)
  return (response.status === 204 ? undefined : await response.json()) as T
}

/** Llamadas que devuelven un archivo, como la foto de un socio. */
export async function apiRequestBlob(path: string, options?: RequestOptions): Promise<Blob> {
  const response = await sendRequest(path, options, 'image/*, application/json') // JSON: los errores
  return response.blob()
}

/**
 * Todas las llamadas a la API pasan por acá. Se ocupa de:
 * - agregar el token de la sesión,
 * - convertir los errores del backend (Problem Details) en ApiError,
 * - cerrar la sesión si el backend responde que el token ya no sirve (401).
 */
async function sendRequest(path: string, options: RequestOptions = {}, accept = 'application/json') {
  const { method = 'GET', body, signal, keepalive, anonymous } = options
  const token = anonymous ? undefined : getSessionState().session?.accessToken

  const headers = new Headers({ Accept: accept })
  if (token) headers.set('Authorization', `Bearer ${token}`)
  // Con un FormData, el Content-Type lo pone el navegador: lleva el separador entre las partes.
  const isForm = body instanceof FormData
  if (body !== undefined && !isForm) headers.set('Content-Type', 'application/json')

  let response: Response
  try {
    response = await fetch(`${API_URL}${path}`, {
      method,
      headers,
      body: isForm ? body : body === undefined ? undefined : JSON.stringify(body),
      signal,
      keepalive,
    })
  } catch (error) {
    // TanStack Query cancela las consultas que ya no hacen falta: eso no es una falla de conexión.
    if (signal?.aborted) throw error
    throw new ApiError(0, 'No se pudo conectar con el servidor. Revisá tu conexión a internet.')
  }

  if (response.ok) return response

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
