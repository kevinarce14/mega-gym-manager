import { useEffect, useEffectEvent, useRef, useState } from 'react'
import { googleClientId, loadGoogle } from '../lib/googleSignIn'

/** El ancho máximo que admite el botón de Google. */
const MAX_WIDTH = 400

type Props = {
  /** Recibe el ID token: el backend lo verifica y abre la sesión. */
  onCredential: (credential: string) => void
}

/** El botón lo dibuja Google (es un requisito suyo): acá solo se le da el lugar. */
export function GoogleSignInButton({ onCredential }: Props) {
  const containerRef = useRef<HTMLDivElement>(null)
  const [failed, setFailed] = useState(false)
  // Siempre llama al onCredential más nuevo, sin tener que volver a dibujar el botón.
  const handleCredential = useEffectEvent(onCredential)

  useEffect(() => {
    let active = true
    loadGoogle()
      .then((google) => {
        const container = containerRef.current
        if (!active || !container) return
        google.initialize({
          client_id: googleClientId(),
          callback: ({ credential }) => {
            if (active) handleCredential(credential)
          },
        })
        google.renderButton(container, {
          theme: 'outline',
          size: 'large',
          text: 'signin_with',
          locale: 'es-419',
          width: Math.min(container.clientWidth, MAX_WIDTH),
        })
      })
      .catch(() => {
        if (active) setFailed(true)
      })
    return () => {
      active = false
    }
  }, [])

  if (failed) {
    return (
      <p className="text-sm text-neutral-600">
        No se pudo cargar el inicio con Google. Entrá con tu usuario y contraseña.
      </p>
    )
  }
  // Alto fijo: el formulario no salta cuando aparece el botón.
  return <div ref={containerRef} className="flex h-11 justify-center" />
}
