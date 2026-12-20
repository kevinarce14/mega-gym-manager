// URL base del backend. En desarrollo queda vacía y las llamadas van a /api (proxy de Vite).
// En producción se define VITE_API_URL con la URL de Render.
const API_URL = import.meta.env.VITE_API_URL ?? ''

export type HealthResponse = {
  status: 'UP' | 'DOWN'
  database: string
  schemaVersion: string | null
  serverTime: string
}

export async function fetchHealth(): Promise<HealthResponse> {
  let response: Response
  try {
    response = await fetch(`${API_URL}/api/health`)
  } catch {
    throw new Error('No se pudo conectar con el servidor.')
  }

  // 200 (UP) y 503 (DOWN) traen el JSON con el detalle. Cualquier otra cosa es un error.
  if (response.ok || response.status === 503) {
    return (await response.json()) as HealthResponse
  }
  throw new Error('El servidor no responde. ¿Está levantado el backend?')
}
