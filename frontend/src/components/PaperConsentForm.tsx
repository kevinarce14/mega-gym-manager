import { useState, type FormEvent } from 'react'
import type { PhotoConsentInput } from '../api/consents'
import { todayIso } from '../lib/format'
import { Button } from './Button'
import { TextField } from './TextField'

type PaperConsentFormProps = {
  minor: boolean
  isSaving: boolean
  onSave: (input: PhotoConsentInput) => void
  onCancel: () => void
}

/** El socio (o un adulto, si es menor) firmó la hoja: se anota la fecha y quién firmó. */
export function PaperConsentForm({ minor, isSaving, onSave, onCancel }: PaperConsentFormProps) {
  const [signedOn, setSignedOn] = useState(todayIso())
  const [guardianName, setGuardianName] = useState('')
  const [guardianDni, setGuardianDni] = useState('')

  function submit(event: FormEvent) {
    event.preventDefault()
    onSave({
      accepted: true,
      signedOn,
      guardianName: minor ? guardianName : null,
      guardianDni: minor ? guardianDni : null,
    })
  }

  return (
    <form onSubmit={submit} className="space-y-4">
      <p>Guardá la hoja firmada: es la prueba de que aceptó.</p>
      <TextField
        label="Fecha de la firma"
        type="date"
        required
        max={todayIso()}
        value={signedOn}
        onChange={(event) => setSignedOn(event.target.value)}
      />
      {minor && (
        <>
          <TextField
            label="Nombre y apellido del adulto"
            required
            maxLength={160}
            autoComplete="off"
            autoCapitalize="words"
            value={guardianName}
            onChange={(event) => setGuardianName(event.target.value)}
          />
          <TextField
            label="DNI del adulto"
            required
            maxLength={12}
            inputMode="numeric"
            autoComplete="off"
            value={guardianDni}
            onChange={(event) => setGuardianDni(event.target.value)}
          />
        </>
      )}
      <Button type="submit" disabled={isSaving}>
        {isSaving ? 'Guardando…' : 'Guardar'}
      </Button>
      <button type="button" onClick={onCancel} className="min-h-12 w-full font-medium underline">
        Elegir otra opción
      </button>
    </form>
  )
}
