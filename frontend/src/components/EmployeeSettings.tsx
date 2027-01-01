import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { approveEmployee, fetchEmployees, revokeEmployee, type Employee } from '../api/employees'
import { Button } from './Button'
import { EmployeeQr } from './EmployeeQr'
import { ErrorMessage } from './ErrorMessage'
import { FormStatus } from './FormStatus'
import { TextField } from './TextField'

const QUERY_KEY = ['employees']
const POLL_EVERY = 3000

/** Invitación en curso. pendingIds: los que ya esperaban aprobación, para reconocer al que acaba de llegar. */
type Invite = { name: string; pendingIds: number[] }

const hasArrived = (invite: Invite, employees: Employee[] = []) =>
  employees.some(({ id, pending }) => pending && !invite.pendingIds.includes(id))

/** Invitar empleados con un QR, aprobarlos y quitarles el acceso. */
export function EmployeeSettings() {
  const [isNaming, setIsNaming] = useState(false)
  const [invite, setInvite] = useState<Invite>()
  const query = useQuery({
    queryKey: QUERY_KEY,
    queryFn: ({ signal }) => fetchEmployees(signal),
    staleTime: 0,
    refetchInterval: invite ? POLL_EVERY : false, // mientras se ve el QR, para enterarse de que lo usó
  })

  // El empleado ya usó el QR: se cierra y queda a la vista para aprobarlo.
  if (invite && hasArrived(invite, query.data)) setInvite(undefined)

  if (query.isPending) return <p className="text-neutral-400">Cargando empleados…</p>
  if (!query.data) return <ErrorMessage error={query.error} onRetry={() => void query.refetch()} />

  const employees = query.data
  const pending = employees.filter((employee) => employee.pending)
  const active = employees.filter((employee) => !employee.pending)

  return (
    <div className="space-y-4">
      {pending.length > 0 && (
        <section aria-label="Esperan tu aprobación" className="rounded-2xl bg-amber-100 p-5 text-neutral-900">
          <h2 className="text-lg font-bold">Esperan tu aprobación</h2>
          <p className="mt-1">Aprobá solo si reconocés la cuenta. Si no, rechazala.</p>
          <ul className="mt-2 divide-y divide-amber-300">
            {pending.map((employee) => (
              <PendingEmployee key={employee.id} employee={employee} />
            ))}
          </ul>
        </section>
      )}

      <section aria-label="Empleados" className="rounded-2xl bg-white p-5 text-neutral-900">
        <h2 className="text-lg font-bold">Empleados</h2>
        <p className="mt-1 text-neutral-600">
          Pueden cobrar y registrar socios. No ven Reportes ni Configuración, y no pueden anular cobros ni dar de baja.
        </p>
        {active.length > 0 ? (
          <ul className="mt-2 divide-y divide-neutral-200">
            {active.map((employee) => (
              <ActiveEmployee key={employee.id} employee={employee} />
            ))}
          </ul>
        ) : (
          <p className="mt-3">Todavía no hay empleados con acceso.</p>
        )}
        <div className="mt-3">
          {invite ? (
            <EmployeeQr name={invite.name} onCancel={() => setInvite(undefined)} />
          ) : isNaming ? (
            <NameForm
              onCancel={() => setIsNaming(false)}
              onSubmit={(name) => {
                setIsNaming(false)
                setInvite({ name, pendingIds: pending.map(({ id }) => id) })
              }}
            />
          ) : (
            <button
              type="button"
              onClick={() => setIsNaming(true)}
              className="min-h-12 w-full rounded-xl border-2 border-brand-black font-bold"
            >
              Agregar empleado
            </button>
          )}
        </div>
      </section>
    </div>
  )
}

function NameForm({ onSubmit, onCancel }: { onSubmit: (name: string) => void; onCancel: () => void }) {
  const [name, setName] = useState('')
  const [error, setError] = useState<string>()

  return (
    <form
      noValidate
      aria-label="Agregar empleado"
      onSubmit={(event) => {
        event.preventDefault()
        if (name.trim()) onSubmit(name.trim())
        else setError('Escribí el nombre del empleado')
      }}
      className="space-y-4"
    >
      <TextField
        label="Nombre y apellido del empleado"
        autoComplete="off"
        autoCapitalize="words"
        maxLength={80}
        autoFocus
        value={name}
        error={error}
        onChange={(event) => setName(event.target.value)}
      />
      <Button type="submit">Mostrar el QR</Button>
      <button type="button" onClick={onCancel} className="min-h-11 font-medium underline">
        Cancelar
      </button>
    </form>
  )
}

/** Aprobar o sacar a alguien. Espera la lista nueva antes de terminar, para que no se vea el dato viejo. */
function useEmployeeAction(action: (id: number) => Promise<unknown>) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: action,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: QUERY_KEY }),
  })
}

function EmployeeData({ employee }: { employee: Employee }) {
  return (
    <span className="block min-w-0">
      <span className="block font-bold break-words">{employee.name}</span>
      <span className="block break-all text-neutral-700">{employee.email}</span>
    </span>
  )
}

function PendingEmployee({ employee }: { employee: Employee }) {
  const approve = useEmployeeAction(approveEmployee)
  const reject = useEmployeeAction(revokeEmployee)
  const isPending = approve.isPending || reject.isPending

  return (
    <li className="space-y-3 py-3">
      <EmployeeData employee={employee} />
      <FormStatus error={(approve.error ?? reject.error)?.message} />
      <div className="flex gap-3">
        <button
          type="button"
          aria-label={`Rechazar a ${employee.name}`}
          onClick={() => {
            approve.reset()
            reject.mutate(employee.id)
          }}
          disabled={isPending}
          className="min-h-12 flex-1 rounded-xl border-2 border-brand-black font-bold disabled:opacity-60"
        >
          Rechazar
        </button>
        <button
          type="button"
          aria-label={`Aprobar a ${employee.name}`}
          onClick={() => {
            reject.reset()
            approve.mutate(employee.id)
          }}
          disabled={isPending}
          className="min-h-12 flex-1 rounded-xl bg-brand-orange font-bold text-brand-black disabled:opacity-60"
        >
          Aprobar
        </button>
      </div>
    </li>
  )
}

function ActiveEmployee({ employee }: { employee: Employee }) {
  const [isConfirming, setIsConfirming] = useState(false)
  const revoke = useEmployeeAction(revokeEmployee)

  if (!isConfirming) {
    return (
      <li className="flex items-center justify-between gap-3 py-3">
        <EmployeeData employee={employee} />
        <button
          type="button"
          aria-label={`Quitar acceso a ${employee.name}`}
          onClick={() => setIsConfirming(true)}
          className="min-h-11 shrink-0 px-2 font-medium text-status-expired underline"
        >
          Quitar acceso
        </button>
      </li>
    )
  }

  return (
    <li className="space-y-3 py-3">
      <p className="font-bold">¿Quitarle el acceso a {employee.name}?</p>
      <p>Deja de poder usar la app en el momento. Los cobros que registró se conservan.</p>
      <FormStatus error={revoke.error?.message} />
      <div className="flex gap-3">
        <button
          type="button"
          autoFocus
          onClick={() => {
            revoke.reset()
            setIsConfirming(false)
          }}
          disabled={revoke.isPending}
          className="min-h-12 flex-1 rounded-xl border border-neutral-400 font-bold"
        >
          Cancelar
        </button>
        <button
          type="button"
          onClick={() => revoke.mutate(employee.id)}
          disabled={revoke.isPending}
          className="min-h-12 flex-1 rounded-xl bg-status-expired font-bold text-white disabled:opacity-60"
        >
          {revoke.isPending ? 'Quitando…' : 'Sí, quitar'}
        </button>
      </div>
    </li>
  )
}
