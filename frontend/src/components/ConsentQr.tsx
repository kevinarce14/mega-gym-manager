import { createConsentLink } from '../api/consents'
import type { Member } from '../api/members'
import { useQrCode } from '../lib/useQrCode'
import { Button } from './Button'
import { QrCode } from './QrCode'

type ConsentQrProps = {
  member: Member
  minor: boolean
  onCancel: () => void
}

/** Código para que el socio responda desde su teléfono. La pantalla que lo muestra detecta la respuesta. */
export function ConsentQr({ member, minor, onCancel }: ConsentQrProps) {
  const { data, error, isExpired, isFetching, renew } = useQrCode(['consent-link', member.id, minor], () =>
    createConsentLink(member.id, minor),
  )

  // El código va después del "#": el navegador no manda esa parte al servidor, así no queda en sus registros.
  const url = data && `${window.location.origin}/permiso#${data.token}`
  const message = `¡Hola ${member.firstName}! Para guardar tu foto en el gimnasio, leé el aviso y respondé desde este enlace (vence en 15 minutos): ${url}`

  return (
    <div className="space-y-3">
      {error && (
        <p role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
          {error.message}
        </p>
      )}
      {url && !isExpired && (
        <>
          <p>
            {data.minor
              ? 'Pedile a un adulto responsable que lo escanee con la cámara de su teléfono. Va a necesitar su DNI.'
              : 'Pedile que lo escanee con la cámara de su teléfono. Confirma con su DNI.'}
          </p>
          <QrCode text={url} label="Código QR para el socio" className="mx-auto w-full max-w-72" />
          <p role="status" className="text-center font-semibold">
            Esperando la respuesta…
          </p>
          <a
            href={`https://wa.me/${member.phone}?text=${encodeURIComponent(message)}`}
            target="_blank"
            rel="noopener noreferrer"
            className="flex min-h-12 items-center justify-center rounded-xl border-2 border-brand-black px-4 text-center font-bold"
          >
            Mandárselo por WhatsApp
          </a>
        </>
      )}
      {isExpired && <p role="status">El código venció.</p>}
      {(isExpired || error) && <Button onClick={() => void renew()} disabled={isFetching}>
          Generar otro código
        </Button>}
      {!url && !error && <p>Generando el código…</p>}
      <button type="button" onClick={onCancel} className="min-h-12 w-full font-medium underline">
        Elegir otra opción
      </button>
    </div>
  )
}
