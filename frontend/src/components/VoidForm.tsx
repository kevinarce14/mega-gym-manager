import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { TextField } from './TextField'

type VoidFormProps = {
  /** Qué se anula, para lectores de pantalla: en la lista hay varios botones "Anular". */
  label: string
  explanation: string
  placeholder: string
  onVoid: (reason: string) => Promise<unknown>
  onVoided: () => void
}

/** Botón "Anular" de un pago cargado por error. Pide el motivo, que queda guardado. */
export function VoidForm({ label, explanation, placeholder, onVoid, onVoided }: VoidFormProps) {
  const [isOpen, setIsOpen] = useState(false)
  const [reason, setReason] = useState('')
  const [isReasonMissing, setIsReasonMissing] = useState(false)
  const mutation = useMutation({ mutationFn: onVoid, onSuccess: onVoided })

  if (!isOpen) {
    return (
      <button
        type="button"
        aria-label={label}
        onClick={() => setIsOpen(true)}
        className="min-h-11 text-sm font-medium text-neutral-600 underline"
      >
        Anular
      </button>
    )
  }

  return (
    <form
      noValidate
      onSubmit={(event) => {
        event.preventDefault()
        const text = reason.trim()
        setIsReasonMissing(!text)
        if (text) mutation.mutate(text)
      }}
      className="mt-2 space-y-3 border-t border-neutral-300 pt-3"
    >
      <p>{explanation}</p>
      <TextField
        label="Motivo de la anulación"
        placeholder={placeholder}
        autoFocus
        autoComplete="off"
        maxLength={255}
        value={reason}
        error={isReasonMissing ? 'Indicá el motivo' : undefined}
        onChange={(event) => setReason(event.target.value)}
      />
      {mutation.isError && (
        <p role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
          {mutation.error.message}
        </p>
      )}
      <div className="flex gap-3">
        <button
          type="button"
          onClick={() => {
            setIsOpen(false)
            setIsReasonMissing(false)
            mutation.reset()
          }}
          disabled={mutation.isPending}
          className="min-h-12 flex-1 rounded-xl border border-neutral-400 font-bold"
        >
          Cancelar
        </button>
        <button
          type="submit"
          disabled={mutation.isPending || mutation.isSuccess}
          className="min-h-12 flex-1 rounded-xl bg-status-expired font-bold text-white disabled:opacity-60"
        >
          {mutation.isPending ? 'Anulando…' : 'Anular pago'}
        </button>
      </div>
    </form>
  )
}
