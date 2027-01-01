import { inviteEmployee } from '../api/employees'
import { useQrCode } from '../lib/useQrCode'
import { Button } from './Button'
import { FormStatus } from './FormStatus'
import { QrCode } from './QrCode'

/** El QR que escanea el empleado nuevo. La pantalla que lo muestra detecta cuándo lo usó. */
export function EmployeeQr({ name, onCancel }: { name: string; onCancel: () => void }) {
  const { data, error, isExpired, isFetching, renew } = useQrCode(['employee-invitation', name], () =>
    inviteEmployee(name),
  )
  // El código va después del "#": el navegador no manda esa parte al servidor, así no queda en sus registros.
  const url = data && `${window.location.origin}/empleado#${data.token}`

  return (
    <div className="space-y-3">
      <FormStatus error={error?.message} />
      {url && !isExpired && (
        <>
          <p>
            Pedile a {name} que lo escanee con la cámara de su teléfono y elija su cuenta de Google. Vence en 15
            minutos.
          </p>
          <QrCode text={url} label={`Código QR para ${name}`} className="mx-auto w-full max-w-72" />
          <p role="status" className="text-center font-semibold">
            Esperando a {name}…
          </p>
        </>
      )}
      {isExpired && <p role="status">El código venció.</p>}
      {(isExpired || error) && (
        <Button onClick={() => void renew()} disabled={isFetching}>
          Generar otro código
        </Button>
      )}
      {!url && !error && <p>Generando el código…</p>}
      <button type="button" onClick={onCancel} className="min-h-12 w-full font-medium underline">
        Cancelar
      </button>
    </div>
  )
}
